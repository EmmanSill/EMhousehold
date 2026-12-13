package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.repository.FinanceRepository
import com.example.familyos.domain.BuyAffordabilityStatus
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.HomeBankBackingAudit
import com.example.familyos.domain.HouseholdPrintPacketEngine
import com.example.familyos.model.*
import com.example.familyos.ui.screens.FinanceBillsAndCardsTabContent
import com.example.familyos.ui.screens.FinanceHomeBankTabContent
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FinanceSystemTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun migration27To28_createsFinanceTablesPreservingPriorData_andRepositoryDualScopeCrud() = runBlocking {
    val dbFile = context.getDatabasePath("test_mig_27_28_finance.db")
    dbFile.parentFile?.mkdirs()
    dbFile.delete()

    val preSqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
    try {
      preSqlite.execSQL("CREATE TABLE planned_meals (id TEXT NOT NULL PRIMARY KEY, dateString TEXT NOT NULL)")
      preSqlite.execSQL("INSERT INTO planned_meals VALUES ('meal_keep_28', '2026-12-06')")
      preSqlite.version = 27
    } finally {
      preSqlite.close()
    }

    val openHelper: SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbFile.absolutePath)
        .callback(object : SupportSQLiteOpenHelper.Callback(28) {
          override fun onCreate(db: SupportSQLiteDatabase) = Unit
          override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
            AppDatabase.MIGRATION_27_28.migrate(db)
          }
        })
        .build()
    )
    try {
      val migrated = openHelper.writableDatabase
      migrated.query("SELECT id FROM planned_meals WHERE id = 'meal_keep_28'").use { c ->
        assertTrue(c.moveToFirst())
      }
      val expectedTables = listOf(
        "finance_profiles", "money_locations", "recurring_deposits", "account_transactions",
        "recurring_expenses", "credit_cards", "finance_milestones", "finance_wishlist_items",
        "goal_installments", "finance_reminders", "monthly_check_ins",
        "home_bank_accounts", "home_bank_transfer_requests", "home_bank_transactions",
        "home_bank_rules", "finance_access_members", "finance_governance_rules"
      )
      expectedTables.forEach { table ->
        migrated.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { c ->
          assertTrue("Missing table $table", c.moveToFirst())
        }
      }
    } finally {
      openHelper.close()
      dbFile.delete()
    }

    val roomDb = AppDatabase.createInMemoryDatabase(context)
    try {
      val repo = FinanceRepository(roomDb)
      val sharedLoc = MoneyLocation(
        id = "loc_shared_1",
        scope = FinanceScope.FAMILY_SHARED,
        name = "Joint Checking",
        balanceCents = 420_000L,
        countsTowardHomeBankBacking = true
      )
      val privateLoc = MoneyLocation(
        id = "loc_priv_1",
        scope = FinanceScope.PERSONAL_PRIVATE,
        ownerUid = "uid_1",
        name = "Private Buffer",
        balanceCents = 95_000L
      )
      repo.saveMoneyLocation(sharedLoc)
      repo.saveMoneyLocation(privateLoc)
      val allLocs = repo.moneyLocations.first()
      assertEquals(2, allLocs.size)
      assertTrue(allLocs.any { it.scope == FinanceScope.FAMILY_SHARED && it.countsTowardHomeBankBacking })
      assertTrue(allLocs.any { it.scope == FinanceScope.PERSONAL_PRIVATE && it.ownerUid == "uid_1" })

      val spendJar = HomeBankAccount(
        id = "hba_leo_spend",
        ownerMemberId = "mem_leo",
        ownerName = "Leo",
        accountType = HomeBankAccountType.SPEND_JAR,
        title = "Leo Spend Jar",
        balanceCents = 2_500L
      )
      repo.saveHomeBankAccount(spendJar)
      assertEquals(1, repo.getHomeBankAccountsSnapshot().size)
    } finally {
      roomDb.close()
    }
  }

  @Test
  fun calculationEngine_computesCashFlowPayoffCompoundingHomeBankAndMerchantRules() {
    val profile = FinancialProfile(monthlyIncomeCents = 700_000L, emergencyTargetMonths = 6)
    val locations = listOf(
      MoneyLocation(id = "loc_chk", name = "Checking", type = MoneyLocationType.BANK_CHECKING, balanceCents = 600_000L, countsTowardHomeBankBacking = true),
      MoneyLocation(id = "loc_hysa", name = "HYSA", type = MoneyLocationType.BANK_SAVINGS, balanceCents = 1_800_000L),
      MoneyLocation(id = "loc_inv", name = "Index", type = MoneyLocationType.INVESTMENT, balanceCents = 2_500_000L)
    )
    val bills = listOf(
      RecurringExpense(id = "b1", name = "Rent", amountCents = 220_000L, paidThisMonth = true),
      RecurringExpense(id = "b2", name = "Power", amountCents = 18_000L, paidThisMonth = false),
      RecurringExpense(id = "b3", name = "Music", amountCents = 1_500L, isSubscription = true, paidThisMonth = false)
    )
    val card = CreditCardAccount(
      id = "cc1",
      nickname = "Rewards Visa",
      statementBalanceCents = 300_000L,
      creditLimitCents = 1_000_000L,
      aprPercent = 24.0,
      minimumPaymentCents = 10_000L,
      plannedMonthlyPaymentCents = 25_000L
    )
    val summary = FinanceCalculationEngine.computeCashFlowSummary(
      profile = profile,
      locations = locations,
      deposits = emptyList(),
      expenses = bills,
      creditCards = listOf(card),
      milestones = listOf(CoupleMilestone(id = "m1", title = "Home", targetAmountCents = 5_000_000L, savedSoFarCents = 1_000_000L, monthlyContributionCents = 50_000L)),
      foodBudget = FoodBudget(weeklyBudgetCents = 20_000, monthlyBudgetCents = 80_000),
      purchasedGroceriesThisMonthCents = 45_000L,
      annualGiftBudgetCents = 120_000L
    )
    assertEquals(2_400_000L, summary.totalLiquidCashCents)
    assertEquals(2_500_000L, summary.totalInvestmentsCents)
    assertEquals(300_000L, summary.totalCreditCardDebtCents)
    assertEquals(4_600_000L, summary.totalNetTrackedCents)
    assertTrue(summary.estimatedMonthlySurplusCents > 0L)
    assertTrue(summary.healthScore in 50..100)

    val basePayoff = FinanceCalculationEngine.projectCreditCardPayoff(card)
    val boostedPayoff = FinanceCalculationEngine.projectCreditCardPayoff(card, overrideMonthlyPaymentCents = 50_000L)
    assertFalse(basePayoff.isMinimumTooLow)
    assertEquals(30.0, basePayoff.utilizationPercent, 0.01)
    assertTrue(boostedPayoff.monthsToPayoff < basePayoff.monthsToPayoff)
    assertTrue(boostedPayoff.totalInterestCents < basePayoff.totalInterestCents)

    val minTooLow = FinanceCalculationEngine.projectCreditCardPayoff(card, overrideMonthlyPaymentCents = 2_000L)
    assertTrue(minTooLow.isMinimumTooLow)

    val fv = FinanceCalculationEngine.projectMilestoneFutureValue(100_000L, 10_000L, 6.0, 12)
    assertTrue(fv > 220_000L)
    val eta = FinanceCalculationEngine.estimateMonthsToTarget(100_000L, 250_000L, 10_000L, 6.0)
    assertNotNull(eta)
    assertTrue(eta!! in 10..15)

    val fundedGoal = FinanceWishlistItem(title = "Air Purifier", priceCents = 25_000L, savedForGoalCents = 25_000L, coolingOffDays = 3)
    assertEquals(BuyAffordabilityStatus.COOLING_OFF, FinanceCalculationEngine.evaluateBuyVsSave(fundedGoal, summary).status)

    val bigGoal = FinanceWishlistItem(title = "Cargo Bike", priceCents = 400_000L, savedForGoalCents = 50_000L, monthlyInstallmentCents = 35_000L)
    assertEquals(BuyAffordabilityStatus.SAVE_PLAN, FinanceCalculationEngine.evaluateBuyVsSave(bigGoal, summary).status)

    val split = FinanceCalculationEngine.computeAllowanceSplit(1_003L, 50, 35, 15)
    assertEquals(1_003L, split.spendCents + split.saveCents + split.giveCents)

    val cappedInterest = FinanceCalculationEngine.computeCappedMonthlySaveInterestCents(
      balanceCents = 2_000_000L,
      apyPercent = 6.0,
      monthlyCapCents = 2_500L,
      interestLocked = false
    )
    assertEquals(2_500L, cappedInterest)
    assertEquals(
      0L,
      FinanceCalculationEngine.computeCappedMonthlySaveInterestCents(2_000_000L, 6.0, 2_500L, interestLocked = true)
    )

    val matched = FinanceCalculationEngine.suggestCategoryForMerchant(
      "TRADER JOE #104",
      FinanceGovernanceRules.defaultMerchantRules()
    )
    assertEquals(AccountTxCategory.GROCERY, matched?.category)

    val now = 1_700_000_000_000L
    val dup = FinanceCalculationEngine.findPossibleDuplicateTransaction(
      amountCents = 4_299L,
      timestampMillis = now + 3_600_000L,
      existingTxs = listOf(AccountTransaction(id = "tx1", amountCents = 4_299L, timestampMillis = now))
    )
    assertNotNull(dup)
  }

  @Test
  fun homeBankAuditAndPrintCenterFinanceSheets_renderColorAndInkSaverBitmaps() {
    val audit = FinanceCalculationEngine.auditHomeBankBacking(
      locations = listOf(MoneyLocation(id = "loc1", balanceCents = 50_000L, countsTowardHomeBankBacking = true)),
      accounts = listOf(
        HomeBankAccount(id = "j1", accountType = HomeBankAccountType.SPEND_JAR, balanceCents = 12_000L, pendingHoldCents = 2_000L),
        HomeBankAccount(id = "j2", accountType = HomeBankAccountType.SAVE_JAR, balanceCents = 18_000L)
      ),
      governanceRules = FinanceGovernanceRules(homeBankTreasuryFloorCents = 10_000L)
    )
    assertEquals(50_000L, audit.backedRealMoneyCents)
    assertEquals(30_000L, audit.virtualJarLiabilityCents)
    assertEquals(2_000L, audit.pendingHoldsTotalCents)
    assertTrue(audit.isFullyBacked)
    assertTrue(audit.isAboveTreasuryFloor)

    val snapshot = HouseholdPrintDataSnapshot(
      householdName = "FamilyOS Demo",
      financialProfile = FinancialProfile(displayName = "Demo Household", monthlyIncomeCents = 650_000L),
      moneyLocations = listOf(MoneyLocation(id = "loc1", name = "Checking", balanceCents = 250_000L, countsTowardHomeBankBacking = true)),
      recurringExpenses = listOf(RecurringExpense(id = "e1", name = "Electric", amountCents = 14_500L, dueDayOfMonth = 12)),
      creditCards = listOf(CreditCardAccount(id = "c1", nickname = "Sapphire", statementBalanceCents = 45_000L, creditLimitCents = 500_000L, aprPercent = 18.99)),
      homeBankAccounts = listOf(HomeBankAccount(id = "j1", ownerName = "Leo", title = "Leo Spend", balanceCents = 3_500L)),
      homeBankTransferRequests = listOf(HomeBankTransferRequest(id = "r1", requesterName = "Leo", title = "Lego Kit", amountCents = 1_500L))
    )

    val financeSheets = listOf(
      PrintableSheetType.FINANCE_CASHFLOW_CONTINUITY,
      PrintableSheetType.BILLS_CARDS_SCHEDULE,
      PrintableSheetType.HOME_BANK_JARS_LEDGER
    )
    financeSheets.forEach { sheet ->
      val colorBmp = HouseholdPrintPacketEngine.renderSheetBitmap(
        sheet = sheet,
        snapshot = snapshot,
        options = PrintRenderOptions(inkMode = PrintInkMode.COLOR, paperSize = PrintPaperSize.US_LETTER),
        scale = 0.5f,
        context = context
      )
      val bwBmp = HouseholdPrintPacketEngine.renderSheetBitmap(
        sheet = sheet,
        snapshot = snapshot,
        options = PrintRenderOptions(inkMode = PrintInkMode.INK_SAVER, paperSize = PrintPaperSize.A4),
        scale = 0.5f,
        context = context
      )
      assertTrue(colorBmp.width > 100 && colorBmp.height > 100)
      assertTrue(bwBmp.width > 100 && bwBmp.height > 100)
    }
  }

  @Test
  fun composeFinanceTabs_renderHomeBankAndBillsCardsUi() {
    composeTestRule.setContent {
      MyApplicationTheme {
        FinanceHomeBankTabContent(
          currencyCode = "USD",
          backingAudit = HomeBankBackingAudit(
            backedRealMoneyCents = 60_000L,
            virtualJarLiabilityCents = 25_000L,
            pendingHoldsTotalCents = 1_500L,
            backingDeltaCents = 35_000L,
            treasuryFloorCents = 10_000L,
            isFullyBacked = true,
            isAboveTreasuryFloor = true
          ),
          accounts = listOf(
            HomeBankAccount(id = "j1", ownerName = "Leo", title = "Leo Spend", balanceCents = 2_500L, pendingHoldCents = 500L)
          ),
          transferRequests = emptyList(),
          transactions = emptyList(),
          rules = emptyList(),
          activeAccessMember = FinanceAccessMember(id = "adm", canManageHomeBank = true, canApproveTransfers = true),
          onAddJar = {},
          onEditJar = {},
          onRequestTransfer = {},
          onDirectCreditJar = {},
          onMarkPaid = {},
          onSettleOrCancel = { _, _ -> },
          onAddRule = {},
          onDeleteRule = {},
          onRunAllowancesNow = {},
          onApplyInterestNow = {},
          onOpenChoreConversion = {}
        )
      }
    }
    composeTestRule.onNodeWithTag("homebank_treasury_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("homebank_jars_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("homebank_add_jar_btn").assertIsDisplayed()
  }
}
