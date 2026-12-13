package com.example.familyos.data.remote

import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.HealthMedicineSnapshot
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.RolesAndParentingSnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure JSON row mappers targeting the 34 normalized PostgreSQL tables defined in
 * `supabase/migrations/202612110001..0004`.
 */
object SupabaseDomainSyncMapper {

  private fun formatMillisIsoDate(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
  }

  // 1. Core Identity & Settings
  fun buildHouseholdMembersRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.familyMembers.forEach { m ->
        put(
          JSONObject()
            .put("household_id", householdId)
            .put("member_id", m.id)
            .put("display_name", m.name)
            .put("role", m.role.ifBlank { "Member" })
            .put("is_admin", m.role.contains("Admin", ignoreCase = true) || m.role.contains("Parent", ignoreCase = true))
            .put("avatar_color_hex", m.avatarColorHex.ifBlank { "#1E1B4B" })
            .put("roles_visibility_mode", "ALL_MEMBERS")
        )
      }
    }

  fun buildHouseholdSettingsRow(householdId: String, userId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().put(
      JSONObject()
        .put("household_id", householdId)
        .put(
          "branding_json",
          JSONObject()
            .put("householdName", snap.householdName)
            .put("currencySymbol", snap.currencySymbol.ifBlank { "$" })
            .put("appTitle", snap.appBranding.appName)
        )
        .put(
          "preferences_json",
          JSONObject()
            .put("anchorDate", snap.anchorDate)
            .put("weeklyFoodBudgetCents", snap.foodBudget.weeklyBudgetCents)
        )
        .apply { if (userId.isNotBlank()) put("updated_by", userId) }
    )

  // 2. Kitchen: Recipes, Planned Meals, Inventory, Groceries, Food Waste
  fun buildRecipeRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.recipes.forEach { r ->
        put(
          JSONObject()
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
        )
      }
    }

  fun buildPlannedMealRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray {
    val recipeTitles = snap.recipes.associate { it.id to it.title }
    val memberNames = snap.familyMembers.associate { it.id to it.name }
    return JSONArray().apply {
      snap.plannedMeals.forEach { m ->
        put(
          JSONObject()
            .put("id", m.id)
            .put("household_id", householdId)
            .put("date_iso", m.dateString)
            .put("meal_slot", m.mealType.name)
            .put("recipe_id", m.recipeId.orEmpty())
            .put("recipe_title", m.customTitle.ifBlank { recipeTitles[m.recipeId].orEmpty() })
            .put("prep_status", m.prepStatus.name)
            .put("assigned_member_name", memberNames[m.assignedMemberId].orEmpty())
        )
      }
    }
  }

  fun buildInventoryRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.inventoryItems.forEach { inv ->
        put(
          JSONObject()
            .put("id", inv.id)
            .put("household_id", householdId)
            .put("name", inv.name)
            .put("category", inv.category.name)
            .put("quantity", inv.quantity)
            .put("unit", inv.unit)
            .put("storage_location", inv.location.displayName)
            .put("expiration_date", inv.expirationDate)
            .put("needs_restock", inv.quantity <= inv.minStockLevel)
        )
      }
    }

  fun buildGroceryRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.groceryItems.forEach { g ->
        put(
          JSONObject()
            .put("id", g.id)
            .put("household_id", householdId)
            .put("name", g.name)
            .put("category", g.category.displayName)
            .put("quantity", g.quantity)
            .put("unit", g.unit)
            .put("is_purchased", g.isPurchased)
            .put("storage_location", g.storageLocationName)
            .put("restock_reason", g.restockReason.badgeLabel)
        )
      }
    }

  fun buildFoodWasteRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.wasteRecords.forEach { w ->
        put(
          JSONObject()
            .put("id", w.id)
            .put("household_id", householdId)
            .put("item_name", w.itemName)
            .put("reason", w.reason)
            .put("estimated_cost_cents", w.estimatedLossCents)
            .put("recorded_date", formatMillisIsoDate(w.timestampMillis))
        )
      }
    }

  // 3. Chores, Supplies, Maintenance, Notes & Calendar
  fun buildChoreRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.chores.filter { !it.isDeleted }.forEach { ch ->
        put(
          JSONObject()
            .put("id", ch.id)
            .put("household_id", householdId)
            .put("title", ch.title)
            .put("zone", ch.zone.name)
            .put("assigned_member_name", ch.assignedMemberName.ifBlank { ch.assignedMemberNames.joinToString(", ") })
            .put("due_date", ch.dueDateString)
            .put("due_time", ch.dueTime)
            .put("points", ch.points)
            .put("status", ch.status.name)
            .put("is_deleted", false)
        )
      }
    }

  fun buildChoreSupplyRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.choreSupplies.forEach { s ->
        put(
          JSONObject()
            .put("id", s.id)
            .put("household_id", householdId)
            .put("name", s.name)
            .put("quantity", s.quantity)
            .put("unit", s.unit)
            .put("stock_level", s.stockLevel.name)
        )
      }
    }

  fun buildMaintenanceRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.maintenanceTasks.forEach { t ->
        put(
          JSONObject()
            .put("id", t.id)
            .put("household_id", householdId)
            .put("title", t.title)
            .put("system_category", t.systemCategory.name)
            .put("assigned_member_name", t.assignedMemberName)
            .put("due_date", t.dueDateString)
            .put("schedule_type", t.scheduleType.name)
            .put("status", t.status.name)
        )
      }
    }

  fun buildHouseholdNoteRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.householdNotes.forEach { n ->
        put(
          JSONObject()
            .put("id", n.id)
            .put("household_id", householdId)
            .put("title", n.title)
            .put("body", n.body)
            .put("is_completed", n.completed)
            .put("is_pinned", n.pinned)
        )
      }
    }

  fun buildCalendarEventRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.calendarEvents.forEach { e ->
        put(
          JSONObject()
            .put("id", e.id)
            .put("household_id", householdId)
            .put("title", e.title)
            .put("date_iso", e.dateString)
            .put("time_label", if (e.allDay) "All day" else "${e.startTime}-${e.endTime}")
            .put("category", e.eventCategory.name)
            .put("notes", e.locationOrNote)
        )
      }
    }

  // 4. Finance & Home Bank
  fun buildFinanceAccountRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.moneyLocations.forEach { loc ->
        put(
          JSONObject()
            .put("id", loc.id)
            .put("household_id", householdId)
            .put("name", loc.name)
            .put("account_type", loc.type.name)
            .put("scope", loc.scope.name)
            .put("institution_name", loc.institutionName)
            .put("balance_cents", loc.balanceCents)
            .put("annual_yield_percent", loc.annualYieldPercent)
        )
      }
    }

  fun buildRecurringBillRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.recurringExpenses.forEach { b ->
        put(
          JSONObject()
            .put("id", b.id)
            .put("household_id", householdId)
            .put("name", b.name)
            .put("category", b.category.name)
            .put("scope", b.scope.name)
            .put("amount_cents", b.amountCents)
            .put("due_day_of_month", b.dueDayOfMonth)
            .put("paid_this_month", b.paidThisMonth)
            .put("is_auto_pay", b.isAutoPay)
        )
      }
    }

  fun buildCreditCardRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.creditCards.forEach { cc ->
        put(
          JSONObject()
            .put("id", cc.id)
            .put("household_id", householdId)
            .put("nickname", cc.nickname)
            .put("issuer", cc.issuer)
            .put("scope", cc.scope.name)
            .put("statement_balance_cents", cc.statementBalanceCents)
            .put("credit_limit_cents", cc.creditLimitCents)
            .put("due_day_of_month", cc.dueDayOfMonth)
            .put("apr_percent", cc.aprPercent)
        )
      }
    }

  fun buildHomeBankRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.homeBankAccounts.forEach { hb ->
        put(
          JSONObject()
            .put("id", hb.id)
            .put("household_id", householdId)
            .put("member_id", hb.ownerMemberId)
            .put("member_name", hb.ownerName)
            .put("jar_type", hb.accountType.name)
            .put("balance_cents", hb.balanceCents)
        )
      }
    }

  // 5. Health, Medicine Cabinet & Complaints
  fun buildHealthScheduleRows(householdId: String, snap: HealthMedicineSnapshot): JSONArray =
    JSONArray().apply {
      snap.schedules.forEach { s ->
        put(
          JSONObject()
            .put("id", s.id)
            .put("household_id", householdId)
            .put("member_id", s.memberId)
            .put("member_name", s.memberName)
            .put("name", s.name)
            .put("kind", s.kind.name)
            .put("dosage", s.dosage)
            .put("instructions", s.instructions)
            .put("purpose", s.purpose)
            .put("frequency", s.frequency.name)
            .put("reminder_times", JSONArray(s.reminderTimes))
            .put("reminder_enabled", s.reminderEnabled)
            .put("active", s.active)
        )
      }
    }

  fun buildHealthDoseLogRows(householdId: String, snap: HealthMedicineSnapshot): JSONArray =
    JSONArray().apply {
      snap.doseLogs.takeLast(150).forEach { l ->
        put(
          JSONObject()
            .put("id", l.id)
            .put("household_id", householdId)
            .put("schedule_id", l.scheduleId)
            .put("member_name", l.memberName)
            .put("medication_name", l.medicationName)
            .put("date_key", l.dateKey)
            .put("scheduled_time", l.scheduledTime)
            .put("status", l.status.name)
            .put("logged_at_millis", l.loggedAtMillis)
        )
      }
    }

  fun buildHealthComplaintRows(householdId: String, snap: HealthMedicineSnapshot): JSONArray =
    JSONArray().apply {
      snap.complaints.forEach { comp ->
        put(
          JSONObject()
            .put("id", comp.id)
            .put("household_id", householdId)
            .put("member_id", comp.memberId)
            .put("member_name", comp.memberName)
            .put("title", comp.title)
            .put("body_area", comp.bodyAreaOrCategory)
            .put("symptoms", comp.symptoms)
            .put("severity", comp.severity.name)
            .put("status", comp.status.name)
            .put("onset_date", comp.onsetDateLabel)
            .put("doctor_note", comp.doctorFollowUpNote)
            .put("treatments_json", JSONArray().apply {
              comp.treatments.forEach { t ->
                put(
                  JSONObject()
                    .put("name", t.name)
                    .put("isAlternative", t.isAlternativeRemedy)
                    .put("relief", t.reliefRating.displayName)
                )
              }
            })
        )
      }
    }

  fun buildMedicineCabinetRows(householdId: String, snap: HealthMedicineSnapshot): JSONArray =
    JSONArray().apply {
      snap.cabinetItems.forEach { c ->
        put(
          JSONObject()
            .put("id", c.id)
            .put("household_id", householdId)
            .put("name", c.name)
            .put("active_ingredient", c.activeIngredientOrHerb)
            .put("category", c.category.name)
            .put("is_alternative_remedy", c.isAlternativeRemedy)
            .put("quantity_on_hand", c.quantityOnHand)
            .put("unit_label", c.unitLabel)
            .put("low_stock_threshold", c.lowStockThreshold)
            .put("expiry_date_iso", c.expiryDateIso)
            .put("storage_location", c.storageLocation)
            .put("age_safety_notes", c.ageAndSafetyNotes)
            .put("assigned_member_name", c.assignedMemberName)
        )
      }
    }

  // 6. Roles & Parenting
  fun buildRoleCharterRows(householdId: String, snap: RolesAndParentingSnapshot): JSONArray =
    JSONArray().apply {
      snap.charters.forEach { ch ->
        put(
          JSONObject()
            .put("id", ch.memberId.ifBlank { "charter_${ch.memberName.lowercase(Locale.US)}" })
            .put("household_id", householdId)
            .put("member_id", ch.memberId)
            .put("member_name", ch.memberName)
            .put("household_mission", ch.householdMission)
            .put("roles_json", JSONArray(ch.roles.map { it.effectiveTitle }))
        )
      }
    }

  fun buildPreBirthChecklistRows(householdId: String, snap: RolesAndParentingSnapshot): JSONArray =
    JSONArray().apply {
      snap.preBirthChecklist.forEach { item ->
        put(
          JSONObject()
            .put("id", item.id)
            .put("household_id", householdId)
            .put("phase", item.phase.name)
            .put("title", item.title)
            .put("notes", item.notes)
            .put("due_target", item.dueTarget)
            .put("completed", item.completed)
        )
      }
    }

  fun buildPreBirthBudgetRows(householdId: String, snap: RolesAndParentingSnapshot): JSONArray =
    JSONArray().apply {
      snap.preBirthBudget.forEach { b ->
        put(
          JSONObject()
            .put("id", b.id)
            .put("household_id", householdId)
            .put("category", b.category.name)
            .put("title", b.title)
            .put("estimated_cents", b.estimatedCents)
            .put("saved_cents", b.savedCents)
            .put("spent_cents", b.spentCents)
            .put("purchased", b.purchased)
        )
      }
    }

  fun buildCoreValuesRows(householdId: String, snap: RolesAndParentingSnapshot): JSONArray =
    JSONArray().apply {
      snap.coreValues.forEach { v ->
        put(
          JSONObject()
            .put("id", v.id)
            .put("household_id", householdId)
            .put("title", v.title)
            .put("tagline", v.tagline)
            .put("why_it_matters", v.whyItMatters)
            .put("modeling_notes", v.howParentsModel)
        )
      }
    }

  fun buildTrainingMilestoneRows(householdId: String, snap: RolesAndParentingSnapshot): JSONArray =
    JSONArray().apply {
      snap.trainingMilestones.forEach { m ->
        put(
          JSONObject()
            .put("id", m.id)
            .put("household_id", householdId)
            .put("stage", m.stage.name)
            .put("focus_area", m.focusArea.name)
            .put("title", m.title)
            .put("coaching_tip", m.coachingTip)
            .put("mastered", m.mastered)
        )
      }
    }

  // 7. Productivity: Checklists, Routines & Goals
  fun buildChecklistRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.checklists.forEach { c ->
        put(
          JSONObject()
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
        )
      }
    }

  fun buildRoutineRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.routines.forEach { r ->
        put(
          JSONObject()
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
        )
      }
    }

  fun buildGoalRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.householdGoals.forEach { g ->
        val completedMilestones = g.milestones.count { it.completed }
        val pct = if (g.milestones.isEmpty()) 0 else (completedMilestones * 100) / g.milestones.size
        put(
          JSONObject()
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
        )
      }
    }

  // 8. Lifestyle: Wardrobe, Library, Relationships, Emergency Readiness
  fun buildWardrobeRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.wardrobeItems.forEach { w ->
        put(
          JSONObject()
            .put("id", w.id)
            .put("household_id", householdId)
            .put("owner_name", w.ownerMemberName)
            .put("name", w.name)
            .put("category", w.category.name)
            .put("season", w.season.name)
            .put("is_favorite", false)
        )
      }
    }

  fun buildLibraryBookRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.libraryBooks.forEach { b ->
        put(
          JSONObject()
            .put("id", b.id)
            .put("household_id", householdId)
            .put("title", b.title)
            .put("author", b.author)
            .put("owner_name", b.ownerMemberId)
            .put("pages_read", b.currentPage)
            .put("total_pages", b.totalPages)
        )
      }
    }

  fun buildRelationshipPeopleRows(householdId: String, snap: HouseholdPrintDataSnapshot): JSONArray =
    JSONArray().apply {
      snap.relationshipPeople.forEach { p ->
        put(
          JSONObject()
            .put("id", p.id)
            .put("household_id", householdId)
            .put("name", p.fullName)
            .put("category", p.category.name)
            .put("phone", p.phone)
            .put("is_emergency_contact", false)
            .put("notes", p.sharedNotes)
        )
      }
    }

  fun buildEmergencyReadinessRow(householdId: String, snap: EmergencyReadinessSnapshot): JSONArray =
    JSONArray().put(
      JSONObject()
        .put("household_id", householdId)
        .put("hotlines_json", JSONArray().apply {
          snap.nationalEmergencyContacts.forEach { h ->
            put(JSONObject().put("label", h.label).put("number", h.number).put("category", h.category.shortLabel))
          }
        })
        .put("medical_cards_json", JSONArray().apply {
          snap.medicalCards.forEach { c ->
            put(
              JSONObject()
                .put("memberName", c.memberName)
                .put("bloodType", c.bloodType)
                .put("allergies", c.allergies)
            )
          }
        })
        .put("home_spots_json", JSONArray().apply {
          snap.supplies.forEach { s ->
            put(
              JSONObject()
                .put("name", s.name)
                .put("location", s.locationNote)
                .put("ready", s.quantityPacked >= s.quantityTarget)
            )
          }
        })
    )
}
