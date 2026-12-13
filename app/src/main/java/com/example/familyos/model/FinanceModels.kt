package com.example.familyos.model

import org.json.JSONArray
import org.json.JSONObject

enum class FinanceScope(val label: String) {
  FAMILY_SHARED("Family Shared"),
  PERSONAL_PRIVATE("Personal Private");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: FinanceScope = FAMILY_SHARED): FinanceScope =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class HouseholdStructureType(val label: String) {
  SOLO("Solo"),
  COUPLE("Couple"),
  SINGLE_PARENT("Single Parent"),
  FAMILY("Family");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: HouseholdStructureType = FAMILY): HouseholdStructureType =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class FinanceAccountMode(val label: String) {
  WORKING("Working Income"),
  STUDENT_SAVINGS("Student / Savings");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: FinanceAccountMode = WORKING): FinanceAccountMode =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class MoneyLocationType(val label: String) {
  BANK_CHECKING("Checking Bank"),
  BANK_SAVINGS("High-Yield / Savings"),
  DEBIT_CARD("Debit Card"),
  CASH_SAFE("Cash / Home Safe"),
  INVESTMENT("Brokerage / Investment");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: MoneyLocationType = BANK_CHECKING): MoneyLocationType =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class DepositFrequency(val label: String, val periodsPerMonth: Double) {
  WEEKLY("Weekly", 4.333),
  BIWEEKLY("Every 2 Weeks", 2.167),
  SEMIMONTHLY("Twice Monthly", 2.0),
  MONTHLY("Monthly", 1.0);

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: DepositFrequency = MONTHLY): DepositFrequency =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class AccountTxDirection(val label: String) {
  DEPOSIT("Deposit"),
  WITHDRAWAL("Withdrawal"),
  TRANSFER("Transfer"),
  CARD_PAYMENT("Card Payment");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: AccountTxDirection = WITHDRAWAL): AccountTxDirection =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class AccountTxCategory(val label: String) {
  PAYCHECK("Paycheck & Income"),
  GROCERY("Groceries & Kitchen"),
  BILL("Bills & Utilities"),
  SUBSCRIPTION("Subscriptions"),
  CREDIT_CARD_PAYMENT("Credit Card Payment"),
  MILESTONE_CONTRIBUTION("Milestone Savings"),
  WISHLIST_PURCHASE("Goal Purchase"),
  HOME_BANK_TOPUP("Home Bank Backing"),
  HOME_BANK_PAYOUT("Home Bank Payout"),
  GIFT("Gifts & Celebration"),
  SAVINGS_TRANSFER("Internal Transfer"),
  RECEIPT_EXPENSE("Scanned Receipt"),
  OTHER("Other");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: AccountTxCategory = OTHER): AccountTxCategory =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class ExpenseOwnershipScope(val label: String) {
  PERSONAL("Personal"),
  SHARED("Shared"),
  HOUSEHOLD("Household");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: ExpenseOwnershipScope = HOUSEHOLD): ExpenseOwnershipScope =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class ExpenseCategory(val label: String) {
  HOUSING("Housing & Rent"),
  UTILITIES("Utilities & Internet"),
  FOOD("Groceries & Dining"),
  SUBSCRIPTIONS("Subscriptions"),
  TRANSPORT("Auto & Transport"),
  INSURANCE("Insurance & Health"),
  DEBT("Loans & Debt"),
  FAMILY_CARE("Childcare & Family"),
  GIFTS("Gifts & Occasions"),
  SAVINGS("Automated Savings"),
  OTHER("Other");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: ExpenseCategory = OTHER): ExpenseCategory =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class FinanceMilestoneType(val label: String) {
  EMERGENCY_FUND("Emergency Fund"),
  CAR("Family Vehicle"),
  BIGGER_PLACE("Home / Bigger Place"),
  FUTURE_CHILDREN("Future Children & Education"),
  INVESTMENT("Wealth & Investments"),
  EDUCATION("Learning & Tuition"),
  VACATION("Family Sabbatical / Trip"),
  CUSTOM("Custom Milestone");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: FinanceMilestoneType = CUSTOM): FinanceMilestoneType =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class GoalDurationType(val label: String) {
  ONE_TIME("One-Time Buy"),
  SHORT_TERM_SAVINGS("Short-Term Goal"),
  LONG_TERM_MILESTONE("Long-Term Milestone");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: GoalDurationType = ONE_TIME): GoalDurationType =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class FinancePriority(val label: String, val sortRank: Int) {
  HIGH("High Priority", 0),
  MEDIUM("Medium Priority", 1),
  LOW("Low Priority", 2);

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: FinancePriority = MEDIUM): FinancePriority =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class ReminderType(val label: String) {
  BILL_DUE("Bill Due"),
  CARD_DUE("Card Due"),
  CHECK_IN("Monthly Check-In"),
  DEPOSIT_EXPECTED("Paycheck Deposit"),
  MILESTONE_DEADLINE("Milestone Deadline"),
  HOME_BANK_ALLOWANCE("Allowance Run"),
  CUSTOM("Custom Reminder");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: ReminderType = CUSTOM): ReminderType =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class HomeBankAccountType(val label: String) {
  TREASURY_BACKING("Treasury Backing"),
  SPEND_JAR("Spend Jar"),
  SAVE_JAR("Save Jar"),
  GIVE_JAR("Give Jar"),
  SHARED_GOAL("Shared Family Goal"),
  LOAN_ACCOUNT("Family Loan");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: HomeBankAccountType = SPEND_JAR): HomeBankAccountType =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class TransferRequestType(val label: String) {
  ALLOWANCE("Allowance Payout"),
  SPEND_WITHDRAWAL("Cash / Spend Withdrawal"),
  INTERNAL_TRANSFER("Jar-to-Jar Transfer"),
  GOAL_CONTRIBUTION("Shared Goal Deposit"),
  PURCHASE_REQUEST("Parent Purchase Request"),
  LOAN_REPAYMENT("Loan Repayment"),
  CHORE_BONUS("Chore / Routine Bonus");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: TransferRequestType = SPEND_WITHDRAWAL): TransferRequestType =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class TransferRequestStatus(val label: String) {
  PENDING_REAL_ACTION("Awaiting Approval"),
  MARKED_PAID("Paid — Confirm Receipt"),
  SETTLED("Settled"),
  DECLINED("Declined"),
  CANCELLED("Cancelled");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: TransferRequestStatus = PENDING_REAL_ACTION): TransferRequestStatus =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class PayoutMethod(val label: String) {
  INTERNAL_JAR_ONLY("Internal Jar Ledger"),
  CASH_HANDOFF("Cash Handoff"),
  DEBIT_CARD("Family Debit Card"),
  BANK_TRANSFER("Real Bank Transfer"),
  PARENT_PURCHASED("Parent Purchased");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: PayoutMethod = CASH_HANDOFF): PayoutMethod =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class HomeBankTxDirection(val label: String) {
  CREDIT("Credit"),
  DEBIT("Debit");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: HomeBankTxDirection = CREDIT): HomeBankTxDirection =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class HomeBankTxCategory(val label: String) {
  TREASURY_DEPOSIT("Treasury Deposit"),
  ALLOWANCE("Allowance"),
  INTEREST("Monthly Save Interest"),
  CHORE_BONUS("Chore Reward Bonus"),
  SPEND_PAYOUT("Spend Payout"),
  JAR_TRANSFER("Jar Transfer"),
  GOAL_CONTRIBUTION("Goal Contribution"),
  LOAN_DISBURSAL("Loan Disbursal"),
  LOAN_REPAYMENT("Loan Repayment"),
  GIVE_DONATION("Give / Charity"),
  ADJUSTMENT("Audit Adjustment");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: HomeBankTxCategory = ADJUSTMENT): HomeBankTxCategory =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class HomeBankRuleType(val label: String) {
  ALLOWANCE_SPLIT("Weekly / Monthly Allowance"),
  SAVE_INTEREST("Save Jar Monthly APY"),
  CHORE_POINT_CONVERSION("Chore Points -> Cash"),
  SPEND_CAP("Auto-Approval Spend Cap"),
  TREASURY_FLOOR("Treasury Minimum Floor");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: HomeBankRuleType = ALLOWANCE_SPLIT): HomeBankRuleType =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class AllowanceFrequency(val label: String) {
  WEEKLY("Weekly"),
  BIWEEKLY("Every 2 Weeks"),
  MONTHLY("Monthly");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: AllowanceFrequency = WEEKLY): AllowanceFrequency =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

enum class FinanceAccessRole(val label: String) {
  ADMIN("Household Admin"),
  PARTNER("Co-Manager Partner"),
  TEEN("Teen Member"),
  JUNIOR("Junior Member"),
  VIEWER("Read-Only Viewer");

  companion object {
    fun fromNameOrDefault(raw: String?, fallback: FinanceAccessRole = JUNIOR): FinanceAccessRole =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
  }
}

data class FinancialProfile(
  val id: String = "main",
  val userId: String = "",
  val scope: FinanceScope = FinanceScope.FAMILY_SHARED,
  val ownerUid: String = "",
  val displayName: String = "Family Finances",
  val householdType: HouseholdStructureType = HouseholdStructureType.FAMILY,
  val accountMode: FinanceAccountMode = FinanceAccountMode.WORKING,
  val monthlyIncomeCents: Long = 0L,
  val incomeIncludesPartner: Boolean = true,
  val partnerName: String = "",
  val partnerMonthlyIncomeCents: Long = 0L,
  val cashReserveCents: Long = 0L,
  val savingsReserveCents: Long = 0L,
  val emergencyTargetMonths: Int = 6,
  val payDayOfMonth: Int = 1,
  val checkInDayOfMonth: Int = 15,
  val coupleCheckInNotes: String = "",
  val currencyCode: String = "USD",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class MoneyLocation(
  val id: String = "",
  val userId: String = "",
  val scope: FinanceScope = FinanceScope.FAMILY_SHARED,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val name: String = "",
  val type: MoneyLocationType = MoneyLocationType.BANK_CHECKING,
  val institutionName: String = "",
  val last4Digits: String = "",
  val balanceCents: Long = 0L,
  val linkedAccountId: String = "",
  val annualYieldPercent: Double = 0.0,
  val storageLocationNote: String = "",
  val ownerMemberId: String = "",
  val ownerLabel: String = "Household",
  val countsTowardHomeBankBacking: Boolean = false,
  val lastVerifiedAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class RecurringDeposit(
  val id: String = "",
  val userId: String = "",
  val scope: FinanceScope = FinanceScope.FAMILY_SHARED,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val title: String = "",
  val targetAccountId: String = "",
  val amountCents: Long = 0L,
  val frequency: DepositFrequency = DepositFrequency.MONTHLY,
  val nextPayDayOfMonth: Int = 1,
  val nextPayDateMillis: Long? = null,
  val ownerLabel: String = "Household",
  val isVariable: Boolean = false,
  val expectedAmountCents: Long = 0L,
  val isEnabled: Boolean = true,
  val lastPostedAtMillis: Long? = null,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class AccountTransaction(
  val id: String = "",
  val userId: String = "",
  val scope: FinanceScope = FinanceScope.FAMILY_SHARED,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val accountId: String = "",
  val counterpartyAccountId: String? = null,
  val creditCardId: String? = null,
  val direction: AccountTxDirection = AccountTxDirection.WITHDRAWAL,
  val category: AccountTxCategory = AccountTxCategory.OTHER,
  val amountCents: Long = 0L,
  val note: String = "",
  val linkedEntityId: String? = null,
  val receiptImageUri: String = "",
  val timestampMillis: Long = System.currentTimeMillis()
)

data class RecurringExpense(
  val id: String = "",
  val userId: String = "",
  val scope: FinanceScope = FinanceScope.FAMILY_SHARED,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val name: String = "",
  val category: ExpenseCategory = ExpenseCategory.UTILITIES,
  val ownershipScope: ExpenseOwnershipScope = ExpenseOwnershipScope.HOUSEHOLD,
  val amountCents: Long = 0L,
  val dueDayOfMonth: Int = 1,
  val isAutoPay: Boolean = true,
  val isSubscription: Boolean = false,
  val paidThisMonth: Boolean = false,
  val lastPaidDateIso: String = "",
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class CreditCardAccount(
  val id: String = "",
  val userId: String = "",
  val scope: FinanceScope = FinanceScope.FAMILY_SHARED,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val nickname: String = "",
  val issuer: String = "",
  val statementBalanceCents: Long = 0L,
  val creditLimitCents: Long = 0L,
  val aprPercent: Double = 19.99,
  val minimumPaymentCents: Long = 0L,
  val plannedMonthlyPaymentCents: Long = 0L,
  val dueDayOfMonth: Int = 15,
  val autopayEnabled: Boolean = false,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class CoupleMilestone(
  val id: String = "",
  val userId: String = "",
  val scope: FinanceScope = FinanceScope.FAMILY_SHARED,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val type: FinanceMilestoneType = FinanceMilestoneType.EMERGENCY_FUND,
  val title: String = "",
  val targetAmountCents: Long = 0L,
  val savedSoFarCents: Long = 0L,
  val monthlyContributionCents: Long = 0L,
  val expectedAnnualReturnPercent: Double = 4.0,
  val targetDateEpochMillis: Long? = null,
  val priorityRank: Int = 1,
  val visionImageUri: String = "",
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class FinanceWishlistItem(
  val id: String = "",
  val userId: String = "",
  val scope: FinanceScope = FinanceScope.FAMILY_SHARED,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val title: String = "",
  val category: String = "Family",
  val priceCents: Long = 0L,
  val savedForGoalCents: Long = 0L,
  val durationType: GoalDurationType = GoalDurationType.SHORT_TERM_SAVINGS,
  val monthlyInstallmentCents: Long = 0L,
  val priority: FinancePriority = FinancePriority.MEDIUM,
  val priorityRank: Int = 1,
  val isSavingsGoal: Boolean = true,
  val purchased: Boolean = false,
  val targetDateIso: String = "",
  val coolingOffDays: Int = 3,
  val linkedFamilyWishlistId: String = "",
  val visionImageUri: String = "",
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class GoalInstallment(
  val id: String = "",
  val userId: String = "",
  val scope: FinanceScope = FinanceScope.FAMILY_SHARED,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val parentGoalId: String = "",
  val parentGoalType: String = "WISHLIST",
  val monthNumber: Int = 1,
  val amountCents: Long = 0L,
  val paid: Boolean = false,
  val dueDateEpochMillis: Long? = null,
  val paidDateIso: String = "",
  val note: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class ScheduledFinanceReminder(
  val id: String = "",
  val userId: String = "",
  val scope: FinanceScope = FinanceScope.FAMILY_SHARED,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val title: String = "",
  val reminderType: ReminderType = ReminderType.CUSTOM,
  val dueDateEpochMillis: Long = System.currentTimeMillis(),
  val repeatMonthly: Boolean = true,
  val amountCents: Long? = null,
  val linkedEntityId: String? = null,
  val completedThisMonth: Boolean = false,
  val isEnabled: Boolean = true,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class MonthlyCheckIn(
  val id: String = "",
  val userId: String = "",
  val scope: FinanceScope = FinanceScope.FAMILY_SHARED,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val monthKey: String = "",
  val cashSnapshotCents: Long = 0L,
  val totalBillsPaidCents: Long = 0L,
  val totalDebtBalanceCents: Long = 0L,
  val totalSavingsCents: Long = 0L,
  val grocerySpendSnapshotCents: Long = 0L,
  val incomeWasConsistent: Boolean = true,
  val stressScore: Int = 2,
  val highlights: String = "",
  val nextMonthFocus: String = "",
  val timestampMillis: Long = System.currentTimeMillis()
)

data class HomeBankAccount(
  val id: String = "",
  val ownerMemberId: String = "",
  val ownerUid: String = "",
  val ownerName: String = "",
  val accountType: HomeBankAccountType = HomeBankAccountType.SPEND_JAR,
  val title: String = "",
  val balanceCents: Long = 0L,
  val pendingHoldCents: Long = 0L,
  val targetCents: Long? = null,
  val interestApyPercent: Double = 0.0,
  val isLocked: Boolean = false,
  val colorHex: String = "#4F46E5",
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
) {
  val availableBalanceCents: Long get() = (balanceCents - pendingHoldCents).coerceAtLeast(0L)
}

data class HomeBankTransferRequest(
  val id: String = "",
  val requesterMemberId: String = "",
  val requesterUid: String = "",
  val requesterName: String = "",
  val sourceAccountId: String = "",
  val destinationAccountId: String? = null,
  val requestType: TransferRequestType = TransferRequestType.SPEND_WITHDRAWAL,
  val amountCents: Long = 0L,
  val title: String = "",
  val note: String = "",
  val status: TransferRequestStatus = TransferRequestStatus.PENDING_REAL_ACTION,
  val payoutMethod: PayoutMethod = PayoutMethod.CASH_HANDOFF,
  val reviewedByUid: String? = null,
  val reviewedByName: String? = null,
  val reviewedAtMillis: Long? = null,
  val settledAtMillis: Long? = null,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class HomeBankTransaction(
  val id: String = "",
  val accountId: String = "",
  val memberUid: String = "",
  val memberName: String = "",
  val direction: HomeBankTxDirection = HomeBankTxDirection.CREDIT,
  val category: HomeBankTxCategory = HomeBankTxCategory.ALLOWANCE,
  val amountCents: Long = 0L,
  val runningBalanceCents: Long = 0L,
  val counterpartyAccountId: String? = null,
  val relatedTransferRequestId: String? = null,
  val note: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val createdAtMillis: Long = System.currentTimeMillis()
)

data class HomeBankRule(
  val id: String = "",
  val targetMemberId: String = "",
  val targetMemberName: String = "",
  val ruleType: HomeBankRuleType = HomeBankRuleType.ALLOWANCE_SPLIT,
  val title: String = "",
  val frequency: AllowanceFrequency = AllowanceFrequency.WEEKLY,
  val amountCents: Long = 0L,
  val spendPercent: Int = 50,
  val savePercent: Int = 35,
  val givePercent: Int = 15,
  val apyPercent: Double = 3.0,
  val monthlyInterestCapCents: Long = 2_500L,
  val autoApproveUnderCents: Long = 0L,
  val centsPerChorePoint: Int = 5,
  val lastRunMonthKey: String = "",
  val isEnabled: Boolean = true,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class FinanceAccessMember(
  val id: String = "",
  val memberUid: String = "",
  val familyMemberId: String = "",
  val displayName: String = "",
  val email: String = "",
  val role: FinanceAccessRole = FinanceAccessRole.PARTNER,
  val categoryLabel: String = "Adult",
  val status: String = "ACTIVE",
  val isHouseholdCreator: Boolean = false,
  val customOverrides: Boolean = false,
  val canViewHouseholdOverview: Boolean = true,
  val canViewBudgetAndBills: Boolean = true,
  val canEditBudgetAndBills: Boolean = true,
  val canViewMilestonesAndWishlist: Boolean = true,
  val canEditMilestonesAndWishlist: Boolean = true,
  val canViewAccountsAndCashFlow: Boolean = true,
  val canEditAccountsAndCashFlow: Boolean = false,
  val canManageHomeBank: Boolean = false,
  val canApproveTransfers: Boolean = false,
  val canManageFamilyAndRoles: Boolean = false,
  val canUseAiAdvisor: Boolean = true,
  val hideHouseholdBankBalances: Boolean = false,
  val lockSaveAndGiveJars: Boolean = false,
  val maxTransferRequestCents: Long = 5_000L,
  val allowancePaused: Boolean = false,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class MerchantCategoryRule(
  val id: String = "",
  val merchantKeyword: String = "",
  val category: AccountTxCategory = AccountTxCategory.GROCERY,
  val defaultNote: String = ""
)

data class FinanceGovernanceRules(
  val id: String = "rules",
  val householdDailySpendLimitCents: Long = 0L,
  val singleTransactionAlertCents: Long = 25_000L,
  val parentApprovalAboveCents: Long = 2_500L,
  val lockHomeBankInterest: Boolean = false,
  val homeBankInterestMonthlyCapCents: Long = 2_500L,
  val homeBankTreasuryFloorCents: Long = 10_000L,
  val allowAiAdvisor: Boolean = true,
  val allowPushNotifications: Boolean = true,
  val merchantRules: List<MerchantCategoryRule> = defaultMerchantRules(),
  val updatedAtMillis: Long = System.currentTimeMillis()
) {
  companion object {
    fun defaultMerchantRules(): List<MerchantCategoryRule> = listOf(
      MerchantCategoryRule("mr_grocery_1", "trader joe", AccountTxCategory.GROCERY, "Groceries"),
      MerchantCategoryRule("mr_grocery_2", "whole foods", AccountTxCategory.GROCERY, "Groceries"),
      MerchantCategoryRule("mr_grocery_3", "costco", AccountTxCategory.GROCERY, "Household Bulk"),
      MerchantCategoryRule("mr_bill_1", "electric", AccountTxCategory.BILL, "Electric Utility"),
      MerchantCategoryRule("mr_sub_1", "spotify", AccountTxCategory.SUBSCRIPTION, "Streaming Subscription")
    )
  }
}

data class FinanceGovernanceSecurity(
  val id: String = "security",
  val blockedMemberUids: List<String> = emptyList(),
  val requireAdminConfirmationForLargeTransfer: Boolean = true,
  val auditExportEnabled: Boolean = true,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class ReceiptScanResult(
  val merchantName: String = "",
  val dateIso: String = "",
  val totalCents: Long = 0L,
  val taxCents: Long = 0L,
  val category: AccountTxCategory = AccountTxCategory.RECEIPT_EXPENSE,
  val lineItemsSummary: String = "",
  val suggestedNote: String = "",
  val confidenceNote: String = ""
)

data class FinanceAiAuditReport(
  val headline: String = "",
  val healthScore: Int = 75,
  val runwaySummary: String = "",
  val keyRisks: List<String> = emptyList(),
  val topRecommendations: List<String> = emptyList(),
  val debtOrBillQuickWins: List<String> = emptyList(),
  val homeBankSummary: String = ""
)

sealed interface FinanceAiUiState {
  data object Idle : FinanceAiUiState
  data class Loading(val stepLabel: String) : FinanceAiUiState
  data class ChatSuccess(val prompt: String, val responseMarkdown: String) : FinanceAiUiState
  data class AuditSuccess(val report: FinanceAiAuditReport) : FinanceAiUiState
  data class ReceiptSuccess(val receipt: ReceiptScanResult, val previewUri: String = "") : FinanceAiUiState
  data class Error(val message: String) : FinanceAiUiState
}

object FinanceJsonCodec {
  fun encodeStringList(items: List<String>): String {
    val arr = JSONArray()
    items.forEach { arr.put(it) }
    return arr.toString()
  }

  fun decodeStringList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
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

  fun encodeMerchantRules(rules: List<MerchantCategoryRule>): String {
    val arr = JSONArray()
    rules.forEach { r ->
      arr.put(
        JSONObject().apply {
          put("id", r.id)
          put("merchantKeyword", r.merchantKeyword)
          put("category", r.category.name)
          put("defaultNote", r.defaultNote)
        }
      )
    }
    return arr.toString()
  }

  fun decodeMerchantRules(raw: String?): List<MerchantCategoryRule> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.optJSONObject(i) ?: continue
          add(
            MerchantCategoryRule(
              id = o.optString("id"),
              merchantKeyword = o.optString("merchantKeyword"),
              category = AccountTxCategory.fromNameOrDefault(o.optString("category")),
              defaultNote = o.optString("defaultNote")
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}
