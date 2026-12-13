package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.FinanceGovernanceRulesEntity
import com.example.familyos.data.local.HouseholdBackupSnapshot
import com.example.familyos.data.local.StorageBackupManager
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.GoogleCalendarConnector
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.CalendarEventCategory
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FinanceGovernanceRules
import com.example.familyos.model.FinanceScope
import com.example.familyos.model.FinancialProfile
import com.example.familyos.model.HomeBankAccount
import com.example.familyos.model.HomeBankAccountType
import com.example.familyos.model.MoneyLocation
import com.example.familyos.model.MoneyLocationType
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecurringExpense
import com.example.familyos.model.ResettableSpace
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReliabilityAndBackupHardeningTest {

  @Test
  fun suspendRunCatching_rethrowsCancellationExceptionAndCapturesStandardFailures() = runBlocking {
    val failedResult = suspendRunCatching {
      throw IllegalStateException("transient network failure")
    }
    assertTrue(failedResult.isFailure)
    assertEquals("transient network failure", failedResult.exceptionOrNull()?.message)

    var cancellationRethrown = false
    try {
      suspendRunCatching {
        throw CancellationException("scope cancelled")
      }
    } catch (_: CancellationException) {
      cancellationRethrown = true
    }
    assertTrue("suspendRunCatching must never swallow CancellationException", cancellationRethrown)
  }

  @Test
  fun databaseHealthAuditor_tracksAll17FinanceTablesAndRepairsMalformedMerchantRulesJson() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db, context)
    try {
      db.financeDao().upsertGovernanceRules(
        FinanceGovernanceRulesEntity(
          id = "rules",
          merchantRulesJson = "{not-a-json-array"
        )
      )

      val report = repo.auditDatabaseHealth(context)
      assertEquals(28, report.schemaVersion)
      val expectedFinanceTables = listOf(
        "finance_profiles",
        "money_locations",
        "recurring_deposits",
        "account_transactions",
        "recurring_expenses",
        "credit_cards",
        "finance_milestones",
        "finance_wishlist_items",
        "goal_installments",
        "finance_reminders",
        "monthly_check_ins",
        "home_bank_accounts",
        "home_bank_transfer_requests",
        "home_bank_transactions",
        "home_bank_rules",
        "finance_access_members",
        "finance_governance_rules"
      )
      expectedFinanceTables.forEach { table ->
        assertTrue("Expected Finance table $table in DatabaseHealthReport", table in report.tableCounts)
      }
      assertTrue(report.malformedJsonRows >= 1)
      assertFalse(report.isHealthy)

      val repair = repo.runDatabaseIntegrityRepair(context, resetFailedSync = true)
      assertTrue(repair.normalizedMalformedJsonRows >= 1)

      val after = repo.auditDatabaseHealth(context)
      assertTrue(after.isHealthy)
      assertEquals("[]", db.financeDao().getGovernanceRulesOnce().firstOrNull()?.merchantRulesJson)
    } finally {
      db.close()
    }
  }

  @Test
  fun financeBackupRoundTripAndSpaceWipe_preservesNonFinanceDataAndWipesFinanceCleanly() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db, context)
    try {
      val profile = FinancialProfile(
        id = "fin_prof_1",
        displayName = "Rivera Household Finance",
        monthlyIncomeCents = 850_000L,
        scope = FinanceScope.FAMILY_SHARED
      )
      val checking = MoneyLocation(
        id = "loc_checking_1",
        name = "Family Checking",
        type = MoneyLocationType.BANK_CHECKING,
        balanceCents = 420_000L,
        countsTowardHomeBankBacking = true
      )
      val bill = RecurringExpense(
        id = "exp_internet_1",
        name = "Fiber Internet",
        amountCents = 7_500L,
        dueDayOfMonth = 12
      )
      val jar = HomeBankAccount(
        id = "hb_jar_1",
        ownerMemberId = "mem_kid",
        ownerName = "Maya",
        accountType = HomeBankAccountType.SAVE_JAR,
        title = "Maya Save Jar",
        balanceCents = 12_500L
      )
      val governance = FinanceGovernanceRules(
        id = "rules",
        parentApprovalAboveCents = 3_000L,
        homeBankTreasuryFloorCents = 25_000L
      )

      val snapshot = HouseholdBackupSnapshot(
        householdName = "Rivera Hearth",
        familyMembers = listOf(FamilyMember(id = "mem_1", name = "Alex", role = "Parent")),
        recipes = listOf(
          Recipe(
            id = "rec_keep_fin",
            title = "Sunday Pasta",
            description = "Homemade marinara",
            category = RecipeCategory.DINNER,
            prepTimeMinutes = 15,
            cookTimeMinutes = 30,
            servings = 4
          )
        ),
        financeProfiles = listOf(profile),
        financeMoneyLocations = listOf(checking),
        financeRecurringExpenses = listOf(bill),
        homeBankAccounts = listOf(jar),
        financeGovernanceRules = governance
      )

      val json = StorageBackupManager.serializeSnapshot(snapshot)
      val decoded = StorageBackupManager.deserializeSnapshot(json)
      assertNotNull(decoded)
      assertEquals(1, decoded!!.financeProfiles.size)
      assertEquals(1, decoded.financeMoneyLocations.size)
      assertEquals(1, decoded.financeRecurringExpenses.size)
      assertEquals(1, decoded.homeBankAccounts.size)
      assertEquals(3_000L, decoded.financeGovernanceRules?.parentApprovalAboveCents)

      repo.restoreFromBackupSnapshot(decoded)
      assertEquals(1, db.financeDao().observeProfiles().first().size)
      assertEquals(1, db.financeDao().observeMoneyLocations().first().size)
      assertEquals(1, db.financeDao().observeRecurringExpenses().first().size)
      assertEquals(1, db.financeDao().observeHomeBankAccounts().first().size)
      assertEquals(25_000L, db.financeDao().getGovernanceRulesOnce().firstOrNull()?.homeBankTreasuryFloorCents)

      assertTrue(ResettableSpace.FINANCE in ResettableSpace.entries)
      repo.wipeSpacesData(setOf(ResettableSpace.FINANCE), wipeMemberProfiles = false)

      assertTrue(db.financeDao().observeProfiles().first().isEmpty())
      assertTrue(db.financeDao().observeMoneyLocations().first().isEmpty())
      assertTrue(db.financeDao().observeRecurringExpenses().first().isEmpty())
      assertTrue(db.financeDao().observeHomeBankAccounts().first().isEmpty())
      assertEquals(1, repo.getCurrentRecipesSnapshot().size)
      assertEquals(1, repo.getCurrentMembersSnapshot().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun googleCalendarConnector_calculatesTimedAndAllDayEpochRangesAndDescriptions() {
    val timedEvent = FamilyCalendarEvent(
      id = "cal_timed_1",
      title = "Soccer Practice",
      dateString = "2026-12-10",
      allDay = false,
      startTime = "16:30",
      endTime = "18:00",
      eventCategory = CalendarEventCategory.FAMILY,
      memberNames = listOf("Alex", "Maya"),
      locationOrNote = "West Field"
    )
    val (startMillis, endMillis) = GoogleCalendarConnector.calculateEventEpochRange(timedEvent)
    assertEquals(90 * 60_000L, endMillis - startMillis)

    val description = GoogleCalendarConnector.buildFamilyEventCalendarDescription(timedEvent)
    assertTrue(description.contains("Soccer Practice"))
    assertTrue(description.contains("Alex, Maya"))
    assertTrue(description.contains("familyos://calendar"))

    val allDayEvent = timedEvent.copy(id = "cal_allday_1", allDay = true)
    val (adStart, adEnd) = GoogleCalendarConnector.calculateEventEpochRange(allDayEvent)
    assertEquals(24 * 60 * 60_000L, adEnd - adStart)
  }
}
