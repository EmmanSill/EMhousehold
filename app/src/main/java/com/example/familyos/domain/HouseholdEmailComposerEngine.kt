package com.example.familyos.domain

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.EmailDraftPreview
import com.example.familyos.model.EmailTemplateType
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.ReminderSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Pure JVM Smart Email Composer Engine + Android multi-attachment email launcher.
 * Builds structured household briefings, grocery lists, home care requests, relationship care
 * recaps, and caregiver handover emails ready to send with PDF and .ics attachments.
 */
object HouseholdEmailComposerEngine {

  data class HouseholdEmailSnapshot(
    val householdName: String,
    val familyMembers: List<FamilyMember> = emptyList(),
    val calendarEvents: List<FamilyCalendarEvent> = emptyList(),
    val plannedMeals: List<PlannedMeal> = emptyList(),
    val recipesMap: Map<String, Recipe> = emptyMap(),
    val groceryItems: List<GroceryItem> = emptyList(),
    val inventory: List<InventoryItem> = emptyList(),
    val chores: List<HouseholdChore> = emptyList(),
    val maintenanceTasks: List<MaintenanceTask> = emptyList(),
    val upcomingRelationships: List<UpcomingRelationshipDate> = emptyList(),
    val emergencyContactsSummary: List<String> = emptyList(),
    val foodBudget: FoodBudget = FoodBudget(),
    val weeklyFoodSpendCents: Int = 0,
    val annualGiftSpendCents: Int = 0,
    val reminderSettings: ReminderSettings = ReminderSettings(),
    val financeSummary: CashFlowSummary? = null,
    val financeUnpaidBillsCount: Int = 0,
    val homeBankBackingHealthy: Boolean = true,
    val nowMillis: Long = System.currentTimeMillis()
  )

  fun buildDraft(
    template: EmailTemplateType,
    snapshot: HouseholdEmailSnapshot
  ): EmailDraftPreview {
    val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val prettyFmt = SimpleDateFormat("EEE, MMM d", Locale.US)
    val todayStr = dateFmt.format(Date(snapshot.nowMillis))
    val todayPretty = prettyFmt.format(Date(snapshot.nowMillis))
    val weekEndStr = dateFmt.format(
      Calendar.getInstance().apply {
        timeInMillis = snapshot.nowMillis
        add(Calendar.DAY_OF_YEAR, 7)
      }.time
    )
    val household = snapshot.householdName.ifBlank { "Our Family" }
    val currency = snapshot.foodBudget.currencySymbol.ifBlank { "$" }

    return when (template) {
      EmailTemplateType.WEEKLY_FAMILY_BRIEFING -> {
        val weekEvents = snapshot.calendarEvents.filter { it.dateString in todayStr..weekEndStr }.sortedWith(compareBy({ it.dateString }, { it.startTime }))
        val weekMeals = snapshot.plannedMeals.filter { it.dateString in todayStr..weekEndStr }.sortedWith(compareBy({ it.dateString }, { it.servingTime }))
        val pendingChores = snapshot.chores.filter { !it.isDeleted && it.status == ChoreStatus.PENDING }.take(8)
        val dueMaint = snapshot.maintenanceTasks.filter { it.status != MaintenanceTaskStatus.COMPLETED && it.dueDateString <= weekEndStr }.take(6)
        val relSoon = snapshot.upcomingRelationships.filter { it.daysUntil in 0..14 }.take(6)
        val unpurchased = snapshot.groceryItems.filter { !it.isPurchased }

        val body = buildString {
          appendLine("Hi everyone,")
          appendLine()
          appendLine("Here is our $household Weekly Briefing starting $todayPretty:")
          appendLine()
          appendLine("CALENDAR EVENTS (${weekEvents.size})")
          if (weekEvents.isEmpty()) {
            appendLine("• No calendar events scheduled this week yet.")
          } else {
            weekEvents.take(10).forEach { ev ->
              val timePart = if (ev.allDay) "All-day" else "${ev.startTime}–${ev.endTime}"
              val locPart = if (ev.locationOrNote.isNotBlank()) " @ ${ev.locationOrNote}" else ""
              appendLine("• ${ev.dateString} ($timePart): ${ev.title}$locPart")
            }
          }
          appendLine()
          appendLine("MEAL PLAN (${weekMeals.size})")
          if (weekMeals.isEmpty()) {
            appendLine("• No meals planned for this week yet.")
          } else {
            weekMeals.take(10).forEach { meal ->
              val title = meal.customTitle.ifBlank { meal.recipeId?.let { snapshot.recipesMap[it]?.title } ?: "Planned Meal" }
              appendLine("• ${meal.dateString} ${meal.mealType.displayName} (${meal.servingTime}): $title")
            }
          }
          appendLine()
          appendLine("CHORES & HOME CARE")
          if (pendingChores.isEmpty() && dueMaint.isEmpty()) {
            appendLine("• All chores and home maintenance tasks are caught up!")
          } else {
            pendingChores.forEach { ch ->
              appendLine("• Chore: ${ch.title} (Due ${ch.dueDateString} • ${ch.assigneesDisplayLabel.ifBlank { "Anyone" }})")
            }
            dueMaint.forEach { m ->
              appendLine("• Home Maintenance: ${m.title} (${m.systemCategory.displayName} • Due ${m.dueDateString})")
            }
          }
          if (relSoon.isNotEmpty()) {
            appendLine()
            appendLine("UPCOMING BIRTHDAYS & CELEBRATIONS")
            relSoon.forEach { rel ->
              val whenText = if (rel.daysUntil == 0) "Today" else if (rel.daysUntil == 1) "Tomorrow" else "In ${rel.daysUntil} days"
              appendLine("• ${rel.title} ($whenText • ${rel.nextOccurrenceDateString})")
            }
          }
          if (unpurchased.isNotEmpty()) {
            val est = CareOutreachHelper.formatGiftAmount(unpurchased.sumOf { it.estimatedCostCents }, currency)
            appendLine()
            appendLine("GROCERY LIST SNAPSHOT: ${unpurchased.size} item(s) pending (Est. $est)")
          }
          snapshot.financeSummary?.let { fin ->
            appendLine()
            appendLine("FINANCE & HOME BANK PULSE")
            appendLine("• Liquid Cash: ${FinanceCalculationEngine.formatCurrencyCents(fin.totalLiquidCashCents)} | Net Worth: ${FinanceCalculationEngine.formatCurrencyCents(fin.totalNetTrackedCents)}")
            appendLine("• Monthly Surplus: ${FinanceCalculationEngine.formatCurrencyCents(fin.estimatedMonthlySurplusCents)} | Unpaid Bills Remaining: ${snapshot.financeUnpaidBillsCount} (${FinanceCalculationEngine.formatCurrencyCents(fin.unpaidBillsRemainingThisMonthCents)})")
            appendLine("• Emergency Runway: ${"%.1f".format(fin.emergencyRunwayMonths)} mo | Home Bank Treasury: ${if (snapshot.homeBankBackingHealthy) "Fully Backed" else "Needs Top-Up"}")
          }
          appendLine()
          appendLine("Sent from FamilyOS")
        }

        EmailDraftPreview(
          template = template,
          subject = "$household Weekly Briefing — Week of $todayPretty",
          body = body,
          highlightsCount = weekEvents.size + weekMeals.size + pendingChores.size + relSoon.size,
          suggestedPdfSheetIds = listOf("WEEKLY_MEAL_SCHEDULE", "FAMILY_CALENDAR_NOTES", "WEEKLY_CHORE_CHART", "RELATIONSHIPS_DATES_CALENDAR"),
          suggestedIcsWindowDays = 7
        )
      }

      EmailTemplateType.TODAY_SNAPSHOT -> {
        val todayEvents = snapshot.calendarEvents.filter { it.dateString == todayStr }.sortedBy { it.startTime }
        val todayMeals = snapshot.plannedMeals.filter { it.dateString == todayStr }.sortedBy { it.servingTime }
        val todayChores = snapshot.chores.filter { !it.isDeleted && it.status == ChoreStatus.PENDING && it.dueDateString <= todayStr }
        val expiring = GoogleCalendarConnector.findExpiringInventoryItems(snapshot.inventory, snapshot.reminderSettings.expiryWarningHours)

        val body = buildString {
          appendLine("Good morning $household,")
          appendLine()
          appendLine("Here is today's snapshot for $todayPretty:")
          appendLine()
          appendLine("TODAY'S SCHEDULE (${todayEvents.size})")
          if (todayEvents.isEmpty()) appendLine("• Open calendar today.")
          todayEvents.forEach { ev ->
            val timePart = if (ev.allDay) "All-day" else "${ev.startTime}–${ev.endTime}"
            appendLine("• $timePart — ${ev.title}${if (ev.locationOrNote.isNotBlank()) " (${ev.locationOrNote})" else ""}")
          }
          appendLine()
          appendLine("TODAY'S MEALS (${todayMeals.size})")
          if (todayMeals.isEmpty()) appendLine("• No meals assigned for today.")
          todayMeals.forEach { meal ->
            val title = meal.customTitle.ifBlank { meal.recipeId?.let { snapshot.recipesMap[it]?.title } ?: "Meal" }
            appendLine("• ${meal.mealType.displayName} at ${meal.servingTime}: $title")
          }
          if (todayChores.isNotEmpty()) {
            appendLine()
            appendLine("PRIORITY CHORES (${todayChores.size})")
            todayChores.take(8).forEach { ch ->
              appendLine("• ${ch.title} — ${ch.assigneesDisplayLabel.ifBlank { "Household" }}")
            }
          }
          if (expiring.isNotEmpty()) {
            appendLine()
            appendLine("USE SOON IN FRIDGE/PANTRY")
            expiring.take(5).forEach { item ->
              appendLine("• ${item.name} (Expires ${item.expirationDate})")
            }
          }
          appendLine()
          appendLine("Have a calm, coordinated day — FamilyOS")
        }

        EmailDraftPreview(
          template = template,
          subject = "$household Today's Plan — $todayPretty",
          body = body,
          highlightsCount = todayEvents.size + todayMeals.size + todayChores.size,
          suggestedPdfSheetIds = listOf("FAMILY_CALENDAR_NOTES", "WEEKLY_MEAL_SCHEDULE"),
          suggestedIcsWindowDays = 1
        )
      }

      EmailTemplateType.GROCERY_RESTOCK -> {
        val unpurchased = snapshot.groceryItems.filter { !it.isPurchased }
        val grouped = unpurchased.groupBy { it.category.displayName }.toSortedMap()
        val estTotal = CareOutreachHelper.formatGiftAmount(unpurchased.sumOf { it.estimatedCostCents }, currency)
        val expiring = GoogleCalendarConnector.findExpiringInventoryItems(snapshot.inventory, snapshot.reminderSettings.expiryWarningHours)

        val body = buildString {
          appendLine("Hi $household,")
          appendLine()
          appendLine("Here is our current Grocery & Pantry Restock list (${unpurchased.size} items • Est. $estTotal):")
          appendLine()
          if (grouped.isEmpty()) {
            appendLine("• Everything on the grocery list is currently purchased!")
          } else {
            grouped.forEach { (category, items) ->
              appendLine(category.uppercase(Locale.US))
              items.forEach { item ->
                val priceTag = if (item.estimatedCostCents > 0) {
                  " (${CareOutreachHelper.formatGiftAmount(item.estimatedCostCents, currency)})"
                } else ""
                appendLine("  [ ] ${item.name} — ${UnitConverter.formatQuantity(item.quantity)} ${item.unit}$priceTag")
              }
              appendLine()
            }
          }
          if (expiring.isNotEmpty()) {
            appendLine("EXPIRING SOON AT HOME (Don't re-buy / cook soon)")
            expiring.take(6).forEach { item ->
              appendLine("• ${item.name} (${item.location.displayName}, expires ${item.expirationDate})")
            }
            appendLine()
          }
          appendLine("Weekly Food Budget: ${CareOutreachHelper.formatGiftAmount(snapshot.weeklyFoodSpendCents, currency)} / ${CareOutreachHelper.formatGiftAmount(snapshot.foodBudget.weeklyBudgetCents, currency)}")
          appendLine("Sent from FamilyOS")
        }

        EmailDraftPreview(
          template = template,
          subject = "$household Grocery List (${unpurchased.size} items • Est. $estTotal)",
          body = body,
          highlightsCount = unpurchased.size + expiring.size,
          suggestedPdfSheetIds = listOf("SHOPPING_LIST", "HOUSEHOLD_BUDGET_SUMMARY"),
          suggestedIcsWindowDays = 7
        )
      }

      EmailTemplateType.HOME_MAINTENANCE_REQUEST -> {
        val activeTasks = snapshot.maintenanceTasks
          .filter { it.status != MaintenanceTaskStatus.COMPLETED }
          .sortedBy { it.dueDateString }
        val overdue = activeTasks.filter { it.dueDateString < todayStr || it.status == MaintenanceTaskStatus.OVERDUE }
        val upcoming = activeTasks.filter { it !in overdue }.take(10)

        val body = buildString {
          appendLine("Hello,")
          appendLine()
          appendLine("Here is our $household Home Maintenance & Service Checklist as of $todayPretty:")
          appendLine()
          if (overdue.isNotEmpty()) {
            appendLine("OVERDUE / PRIORITY (${overdue.size})")
            overdue.forEach { t ->
              val est = if (t.estimatedCostCents > 0) " • Est. ${CareOutreachHelper.formatGiftAmount(t.estimatedCostCents, currency)}" else ""
              appendLine("• [!] ${t.title} (${t.systemCategory.displayName}) — Due ${t.dueDateString}$est")
              if (t.notes.isNotBlank()) appendLine("      Notes: ${t.notes}")
            }
            appendLine()
          }
          appendLine("UPCOMING SCHEDULED MAINTENANCE (${upcoming.size})")
          if (upcoming.isEmpty()) {
            appendLine("• No upcoming maintenance tasks scheduled.")
          } else {
            upcoming.forEach { t ->
              val who = t.assignedMemberName.ifBlank { "Unassigned" }
              appendLine("• [ ] ${t.title} (${t.systemCategory.displayName}) — Due ${t.dueDateString} • $who")
              if (t.notes.isNotBlank()) appendLine("      Notes: ${t.notes}")
            }
          }
          appendLine()
          appendLine("Best regards,")
          appendLine("$household (via FamilyOS)")
        }

        EmailDraftPreview(
          template = template,
          subject = "$household Home Maintenance Checklist (${activeTasks.size} active items)",
          body = body,
          highlightsCount = activeTasks.size,
          suggestedPdfSheetIds = listOf("HOME_MAINTENANCE_CHECKLIST"),
          suggestedIcsWindowDays = 30
        )
      }

      EmailTemplateType.RELATIONSHIPS_CARE -> {
        val upcoming = snapshot.upcomingRelationships.take(12)
        val giftTotalPlanned = upcoming.filter { it.includeGift }.sumOf { it.perGiftAmountCents }
        val body = buildString {
          appendLine("Hi $household,")
          appendLine()
          appendLine("Here are our upcoming Family Birthdays, Anniversaries & Celebrations:")
          appendLine()
          if (upcoming.isEmpty()) {
            appendLine("• No upcoming relationship milestones in this window.")
          } else {
            upcoming.forEach { rel ->
              val whenStr = when (rel.daysUntil) {
                0 -> "TODAY"
                1 -> "Tomorrow"
                else -> "In ${rel.daysUntil} days (${rel.nextOccurrenceDateString})"
              }
              val giftPart = if (rel.includeGift && rel.perGiftAmountCents > 0) {
                " • Gift est. ${CareOutreachHelper.formatGiftAmount(rel.perGiftAmountCents, currency)}"
              } else ""
              appendLine("• ${rel.title} — $whenStr • Care via ${rel.preferredCareChannel.shortLabel}$giftPart")
            }
          }
          appendLine()
          appendLine("ANNUAL GIFT BUDGET SNAPSHOT")
          appendLine("• Planned upcoming gifts: ${CareOutreachHelper.formatGiftAmount(giftTotalPlanned, currency)}")
          appendLine("• Annual gift budget spent/planned: ${CareOutreachHelper.formatGiftAmount(snapshot.annualGiftSpendCents, currency)} / ${CareOutreachHelper.formatGiftAmount(snapshot.foodBudget.annualGiftBudgetCents, currency)}")
          appendLine()
          appendLine("Warmly,")
          appendLine("$household (via FamilyOS)")
        }

        EmailDraftPreview(
          template = template,
          subject = "$household Celebrations & Care Calendar (${upcoming.size} upcoming)",
          body = body,
          highlightsCount = upcoming.size,
          suggestedPdfSheetIds = listOf("RELATIONSHIPS_DATES_CALENDAR", "GIFT_BUDGET_ALLOCATION"),
          suggestedIcsWindowDays = 30
        )
      }

      EmailTemplateType.CAREGIVER_HANDOVER -> {
        val threeDayEnd = dateFmt.format(
          Calendar.getInstance().apply {
            timeInMillis = snapshot.nowMillis
            add(Calendar.DAY_OF_YEAR, 3)
          }.time
        )
        val nearEvents = snapshot.calendarEvents.filter { it.dateString in todayStr..threeDayEnd }.sortedWith(compareBy({ it.dateString }, { it.startTime }))
        val nearMeals = snapshot.plannedMeals.filter { it.dateString in todayStr..threeDayEnd }.sortedWith(compareBy({ it.dateString }, { it.servingTime }))

        val body = buildString {
          appendLine("Hi there,")
          appendLine()
          appendLine("Thank you for helping care for $household! Here is our handover sheet starting $todayPretty:")
          appendLine()
          appendLine("HOUSEHOLD MEMBERS & DIETARY NOTES")
          if (snapshot.familyMembers.isEmpty()) {
            appendLine("• See attached household profile sheet.")
          } else {
            snapshot.familyMembers.forEach { m ->
              val allergyText = if (m.allergies.isNotEmpty()) " • Allergies: ${m.allergies.joinToString(", ")}" else ""
              val dietText = if (m.dietaryRestrictions.isNotEmpty()) " • Diet: ${m.dietaryRestrictions.joinToString(", ")}" else ""
              appendLine("• ${m.name} (${m.role})$allergyText$dietText")
            }
          }
          appendLine()
          appendLine("EMERGENCY CONTACTS")
          if (snapshot.emergencyContactsSummary.isEmpty()) {
            appendLine("• Please reach out to parents directly in case of any urgent question.")
          } else {
            snapshot.emergencyContactsSummary.forEach { line -> appendLine("• $line") }
          }
          appendLine()
          appendLine("NEXT 3 DAYS SCHEDULE (${nearEvents.size})")
          if (nearEvents.isEmpty()) appendLine("• No scheduled external events.")
          nearEvents.forEach { ev ->
            val timePart = if (ev.allDay) "All-day" else "${ev.startTime}–${ev.endTime}"
            appendLine("• ${ev.dateString} $timePart: ${ev.title}${if (ev.locationOrNote.isNotBlank()) " @ ${ev.locationOrNote}" else ""}")
          }
          appendLine()
          appendLine("MEALS PLAN (${nearMeals.size})")
          if (nearMeals.isEmpty()) appendLine("• Meals are flexible — check kitchen fridge notes.")
          nearMeals.forEach { meal ->
            val title = meal.customTitle.ifBlank { meal.recipeId?.let { snapshot.recipesMap[it]?.title } ?: "Meal" }
            appendLine("• ${meal.dateString} ${meal.mealType.displayName} (${meal.servingTime}): $title")
          }
          appendLine()
          appendLine("Thank you so much — $household")
        }

        EmailDraftPreview(
          template = template,
          subject = "$household Caregiver & Babysitter Handover — $todayPretty",
          body = body,
          highlightsCount = nearEvents.size + nearMeals.size + snapshot.emergencyContactsSummary.size,
          suggestedPdfSheetIds = listOf("EMERGENCY_EXTERNAL_CONTACTS", "FAMILY_CALENDAR_NOTES", "WEEKLY_MEAL_SCHEDULE"),
          suggestedIcsWindowDays = 3
        )
      }
    }
  }

  /**
   * Opens the user's preferred Android email app pre-filled with recipients, subject, body,
   * and optional FileProvider attachments (PDF packets and/or .ics calendar files).
   */
  fun launchEmailWithAttachments(
    context: Context,
    recipients: List<String>,
    subject: String,
    body: String,
    attachmentUris: List<Uri> = emptyList()
  ): Result<String> = runCatching {
    val cleanRecipients = recipients
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .distinct()
      .toTypedArray()

    if (attachmentUris.isEmpty()) {
      val toSegment = cleanRecipients.joinToString(",")
      val mailtoUri = Uri.parse(
        "mailto:${Uri.encode(toSegment)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
      )
      val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
        putExtra(Intent.EXTRA_EMAIL, cleanRecipients)
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      return@runCatching if (cleanRecipients.isNotEmpty()) {
        "Opened email draft to ${cleanRecipients.size} recipient(s)"
      } else {
        "Opened email draft composer"
      }
    }

    val emailIntent = if (attachmentUris.size == 1) {
      val singleUri = attachmentUris.first()
      Intent(Intent.ACTION_SEND).apply {
        type = "message/rfc822"
        putExtra(Intent.EXTRA_EMAIL, cleanRecipients)
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
        putExtra(Intent.EXTRA_STREAM, singleUri)
        clipData = ClipData.newUri(context.contentResolver, "FamilyOS Attachment", singleUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    } else {
      val uriList = ArrayList(attachmentUris)
      val clip = ClipData.newUri(context.contentResolver, "FamilyOS Attachment", uriList.first())
      for (i in 1 until uriList.size) {
        clip.addItem(ClipData.Item(uriList[i]))
      }
      Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = "message/rfc822"
        putExtra(Intent.EXTRA_EMAIL, cleanRecipients)
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uriList)
        clipData = clip
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    }

    val chooser = Intent.createChooser(emailIntent, "Send FamilyOS Email").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(chooser)
    "Opened email composer with ${attachmentUris.size} attachment(s)"
  }
}
