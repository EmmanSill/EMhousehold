package com.example.familyos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.familyos.model.AccountTransaction
import com.example.familyos.model.AccountTxCategory
import com.example.familyos.model.AccountTxDirection
import com.example.familyos.model.AllowanceFrequency
import com.example.familyos.model.CoupleMilestone
import com.example.familyos.model.DepositFrequency
import com.example.familyos.model.ExpenseCategory
import com.example.familyos.model.ExpenseOwnershipScope
import com.example.familyos.model.FinanceAccessMember
import com.example.familyos.model.FinanceAccessRole
import com.example.familyos.model.FinanceAccountMode
import com.example.familyos.model.FinanceGovernanceRules
import com.example.familyos.model.FinanceJsonCodec
import com.example.familyos.model.FinancePriority
import com.example.familyos.model.FinanceScope
import com.example.familyos.model.FinanceWishlistItem
import com.example.familyos.model.FinancialProfile
import com.example.familyos.model.GoalDurationType
import com.example.familyos.model.GoalInstallment
import com.example.familyos.model.HomeBankAccount
import com.example.familyos.model.HomeBankAccountType
import com.example.familyos.model.HomeBankRule
import com.example.familyos.model.HomeBankRuleType
import com.example.familyos.model.HomeBankTransaction
import com.example.familyos.model.HomeBankTxCategory
import com.example.familyos.model.HomeBankTxDirection
import com.example.familyos.model.HomeBankTransferRequest
import com.example.familyos.model.HouseholdStructureType
import com.example.familyos.model.FinanceMilestoneType
import com.example.familyos.model.MoneyLocation
import com.example.familyos.model.MoneyLocationType
import com.example.familyos.model.MonthlyCheckIn
import com.example.familyos.model.PayoutMethod
import com.example.familyos.model.CreditCardAccount
import com.example.familyos.model.RecurringDeposit
import com.example.familyos.model.RecurringExpense
import com.example.familyos.model.ReminderType
import com.example.familyos.model.ScheduledFinanceReminder
import com.example.familyos.model.TransferRequestStatus
import com.example.familyos.model.TransferRequestType

@Entity(
  tableName = "finance_profiles",
  indices = [Index(value = ["scope"])]
)
data class FinancialProfileEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val scope: String = FinanceScope.FAMILY_SHARED.name,
  val ownerUid: String = "",
  val displayName: String = "Family Finances",
  val householdType: String = HouseholdStructureType.FAMILY.name,
  val accountMode: String = FinanceAccountMode.WORKING.name,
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

@Entity(
  tableName = "money_locations",
  indices = [Index(value = ["scope"]), Index(value = ["type"])]
)
data class MoneyLocationEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val scope: String = FinanceScope.FAMILY_SHARED.name,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val name: String = "",
  val type: String = MoneyLocationType.BANK_CHECKING.name,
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

@Entity(
  tableName = "recurring_deposits",
  indices = [Index(value = ["scope"]), Index(value = ["targetAccountId"])]
)
data class RecurringDepositEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val scope: String = FinanceScope.FAMILY_SHARED.name,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val title: String = "",
  val targetAccountId: String = "",
  val amountCents: Long = 0L,
  val frequency: String = DepositFrequency.MONTHLY.name,
  val nextPayDayOfMonth: Int = 1,
  val nextPayDateMillis: Long? = null,
  val ownerLabel: String = "Household",
  val isVariable: Boolean = false,
  val expectedAmountCents: Long = 0L,
  val isEnabled: Boolean = true,
  val lastPostedAtMillis: Long? = null,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "account_transactions",
  indices = [Index(value = ["scope"]), Index(value = ["accountId"]), Index(value = ["timestampMillis"])]
)
data class AccountTransactionEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val scope: String = FinanceScope.FAMILY_SHARED.name,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val accountId: String = "",
  val counterpartyAccountId: String? = null,
  val creditCardId: String? = null,
  val direction: String = AccountTxDirection.WITHDRAWAL.name,
  val category: String = AccountTxCategory.OTHER.name,
  val amountCents: Long = 0L,
  val note: String = "",
  val linkedEntityId: String? = null,
  val receiptImageUri: String = "",
  val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "recurring_expenses",
  indices = [Index(value = ["scope"]), Index(value = ["dueDayOfMonth"])]
)
data class RecurringExpenseEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val scope: String = FinanceScope.FAMILY_SHARED.name,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val name: String = "",
  val category: String = ExpenseCategory.UTILITIES.name,
  val ownershipScope: String = ExpenseOwnershipScope.HOUSEHOLD.name,
  val amountCents: Long = 0L,
  val dueDayOfMonth: Int = 1,
  val isAutoPay: Boolean = true,
  val isSubscription: Boolean = false,
  val paidThisMonth: Boolean = false,
  val lastPaidDateIso: String = "",
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "credit_cards",
  indices = [Index(value = ["scope"])]
)
data class CreditCardEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val scope: String = FinanceScope.FAMILY_SHARED.name,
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

@Entity(
  tableName = "finance_milestones",
  indices = [Index(value = ["scope"]), Index(value = ["priorityRank"])]
)
data class CoupleMilestoneEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val scope: String = FinanceScope.FAMILY_SHARED.name,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val type: String = FinanceMilestoneType.EMERGENCY_FUND.name,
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

@Entity(
  tableName = "finance_wishlist_items",
  indices = [Index(value = ["scope"]), Index(value = ["priorityRank"])]
)
data class FinanceWishlistItemEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val scope: String = FinanceScope.FAMILY_SHARED.name,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val title: String = "",
  val category: String = "Family",
  val priceCents: Long = 0L,
  val savedForGoalCents: Long = 0L,
  val durationType: String = GoalDurationType.SHORT_TERM_SAVINGS.name,
  val monthlyInstallmentCents: Long = 0L,
  val priority: String = FinancePriority.MEDIUM.name,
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

@Entity(
  tableName = "goal_installments",
  indices = [Index(value = ["parentGoalId"]), Index(value = ["scope"])]
)
data class GoalInstallmentEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val scope: String = FinanceScope.FAMILY_SHARED.name,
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

@Entity(
  tableName = "finance_reminders",
  indices = [Index(value = ["scope"]), Index(value = ["dueDateEpochMillis"])]
)
data class ScheduledFinanceReminderEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val scope: String = FinanceScope.FAMILY_SHARED.name,
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val title: String = "",
  val reminderType: String = ReminderType.CUSTOM.name,
  val dueDateEpochMillis: Long = System.currentTimeMillis(),
  val repeatMonthly: Boolean = true,
  val amountCents: Long? = null,
  val linkedEntityId: String? = null,
  val completedThisMonth: Boolean = false,
  val isEnabled: Boolean = true,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "monthly_check_ins",
  indices = [Index(value = ["scope"]), Index(value = ["timestampMillis"])]
)
data class MonthlyCheckInEntity(
  @PrimaryKey val id: String,
  val userId: String = "",
  val scope: String = FinanceScope.FAMILY_SHARED.name,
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

@Entity(
  tableName = "home_bank_accounts",
  indices = [Index(value = ["ownerMemberId"]), Index(value = ["accountType"])]
)
data class HomeBankAccountEntity(
  @PrimaryKey val id: String,
  val ownerMemberId: String = "",
  val ownerUid: String = "",
  val ownerName: String = "",
  val accountType: String = HomeBankAccountType.SPEND_JAR.name,
  val title: String = "",
  val balanceCents: Long = 0L,
  val pendingHoldCents: Long = 0L,
  val targetCents: Long? = null,
  val interestApyPercent: Double = 0.0,
  val isLocked: Boolean = false,
  val colorHex: String = "#4F46E5",
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "home_bank_transfer_requests",
  indices = [Index(value = ["status"]), Index(value = ["sourceAccountId"])]
)
data class HomeBankTransferRequestEntity(
  @PrimaryKey val id: String,
  val requesterMemberId: String = "",
  val requesterUid: String = "",
  val requesterName: String = "",
  val sourceAccountId: String = "",
  val destinationAccountId: String? = null,
  val requestType: String = TransferRequestType.SPEND_WITHDRAWAL.name,
  val amountCents: Long = 0L,
  val title: String = "",
  val note: String = "",
  val status: String = TransferRequestStatus.PENDING_REAL_ACTION.name,
  val payoutMethod: String = PayoutMethod.CASH_HANDOFF.name,
  val reviewedByUid: String? = null,
  val reviewedByName: String? = null,
  val reviewedAtMillis: Long? = null,
  val settledAtMillis: Long? = null,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "home_bank_transactions",
  indices = [Index(value = ["accountId"]), Index(value = ["createdAtMillis"])]
)
data class HomeBankTransactionEntity(
  @PrimaryKey val id: String,
  val accountId: String = "",
  val memberUid: String = "",
  val memberName: String = "",
  val direction: String = HomeBankTxDirection.CREDIT.name,
  val category: String = HomeBankTxCategory.ALLOWANCE.name,
  val amountCents: Long = 0L,
  val runningBalanceCents: Long = 0L,
  val counterpartyAccountId: String? = null,
  val relatedTransferRequestId: String? = null,
  val note: String = "",
  val createdByUid: String = "",
  val createdByName: String = "",
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "home_bank_rules",
  indices = [Index(value = ["targetMemberId"]), Index(value = ["ruleType"])]
)
data class HomeBankRuleEntity(
  @PrimaryKey val id: String,
  val targetMemberId: String = "",
  val targetMemberName: String = "",
  val ruleType: String = HomeBankRuleType.ALLOWANCE_SPLIT.name,
  val title: String = "",
  val frequency: String = AllowanceFrequency.WEEKLY.name,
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

@Entity(
  tableName = "finance_access_members",
  indices = [Index(value = ["memberUid"])]
)
data class FinanceAccessMemberEntity(
  @PrimaryKey val id: String,
  val memberUid: String = "",
  val familyMemberId: String = "",
  val displayName: String = "",
  val email: String = "",
  val role: String = FinanceAccessRole.PARTNER.name,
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

@Entity(tableName = "finance_governance_rules")
data class FinanceGovernanceRulesEntity(
  @PrimaryKey val id: String = "rules",
  val householdDailySpendLimitCents: Long = 0L,
  val singleTransactionAlertCents: Long = 25_000L,
  val parentApprovalAboveCents: Long = 2_500L,
  val lockHomeBankInterest: Boolean = false,
  val homeBankInterestMonthlyCapCents: Long = 2_500L,
  val homeBankTreasuryFloorCents: Long = 10_000L,
  val allowAiAdvisor: Boolean = true,
  val allowPushNotifications: Boolean = true,
  val merchantRulesJson: String = "[]",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

fun FinancialProfileEntity.toDomain() = FinancialProfile(
  id = id,
  userId = userId,
  scope = FinanceScope.fromNameOrDefault(scope),
  ownerUid = ownerUid,
  displayName = displayName,
  householdType = HouseholdStructureType.fromNameOrDefault(householdType),
  accountMode = FinanceAccountMode.fromNameOrDefault(accountMode),
  monthlyIncomeCents = monthlyIncomeCents,
  incomeIncludesPartner = incomeIncludesPartner,
  partnerName = partnerName,
  partnerMonthlyIncomeCents = partnerMonthlyIncomeCents,
  cashReserveCents = cashReserveCents,
  savingsReserveCents = savingsReserveCents,
  emergencyTargetMonths = emergencyTargetMonths,
  payDayOfMonth = payDayOfMonth,
  checkInDayOfMonth = checkInDayOfMonth,
  coupleCheckInNotes = coupleCheckInNotes,
  currencyCode = currencyCode,
  updatedAtMillis = updatedAtMillis
)

fun FinancialProfile.toEntity() = FinancialProfileEntity(
  id = id,
  userId = userId,
  scope = scope.name,
  ownerUid = ownerUid,
  displayName = displayName,
  householdType = householdType.name,
  accountMode = accountMode.name,
  monthlyIncomeCents = monthlyIncomeCents,
  incomeIncludesPartner = incomeIncludesPartner,
  partnerName = partnerName,
  partnerMonthlyIncomeCents = partnerMonthlyIncomeCents,
  cashReserveCents = cashReserveCents,
  savingsReserveCents = savingsReserveCents,
  emergencyTargetMonths = emergencyTargetMonths,
  payDayOfMonth = payDayOfMonth,
  checkInDayOfMonth = checkInDayOfMonth,
  coupleCheckInNotes = coupleCheckInNotes,
  currencyCode = currencyCode,
  updatedAtMillis = updatedAtMillis
)

fun MoneyLocationEntity.toDomain() = MoneyLocation(
  id = id,
  userId = userId,
  scope = FinanceScope.fromNameOrDefault(scope),
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  name = name,
  type = MoneyLocationType.fromNameOrDefault(type),
  institutionName = institutionName,
  last4Digits = last4Digits,
  balanceCents = balanceCents,
  linkedAccountId = linkedAccountId,
  annualYieldPercent = annualYieldPercent,
  storageLocationNote = storageLocationNote,
  ownerMemberId = ownerMemberId,
  ownerLabel = ownerLabel,
  countsTowardHomeBankBacking = countsTowardHomeBankBacking,
  lastVerifiedAtMillis = lastVerifiedAtMillis,
  updatedAtMillis = updatedAtMillis
)

fun MoneyLocation.toEntity() = MoneyLocationEntity(
  id = id,
  userId = userId,
  scope = scope.name,
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  name = name,
  type = type.name,
  institutionName = institutionName,
  last4Digits = last4Digits,
  balanceCents = balanceCents,
  linkedAccountId = linkedAccountId,
  annualYieldPercent = annualYieldPercent,
  storageLocationNote = storageLocationNote,
  ownerMemberId = ownerMemberId,
  ownerLabel = ownerLabel,
  countsTowardHomeBankBacking = countsTowardHomeBankBacking,
  lastVerifiedAtMillis = lastVerifiedAtMillis,
  updatedAtMillis = updatedAtMillis
)

fun RecurringDepositEntity.toDomain() = RecurringDeposit(
  id = id,
  userId = userId,
  scope = FinanceScope.fromNameOrDefault(scope),
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  title = title,
  targetAccountId = targetAccountId,
  amountCents = amountCents,
  frequency = DepositFrequency.fromNameOrDefault(frequency),
  nextPayDayOfMonth = nextPayDayOfMonth,
  nextPayDateMillis = nextPayDateMillis,
  ownerLabel = ownerLabel,
  isVariable = isVariable,
  expectedAmountCents = expectedAmountCents,
  isEnabled = isEnabled,
  lastPostedAtMillis = lastPostedAtMillis,
  updatedAtMillis = updatedAtMillis
)

fun RecurringDeposit.toEntity() = RecurringDepositEntity(
  id = id,
  userId = userId,
  scope = scope.name,
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  title = title,
  targetAccountId = targetAccountId,
  amountCents = amountCents,
  frequency = frequency.name,
  nextPayDayOfMonth = nextPayDayOfMonth,
  nextPayDateMillis = nextPayDateMillis,
  ownerLabel = ownerLabel,
  isVariable = isVariable,
  expectedAmountCents = expectedAmountCents,
  isEnabled = isEnabled,
  lastPostedAtMillis = lastPostedAtMillis,
  updatedAtMillis = updatedAtMillis
)

fun AccountTransactionEntity.toDomain() = AccountTransaction(
  id = id,
  userId = userId,
  scope = FinanceScope.fromNameOrDefault(scope),
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  accountId = accountId,
  counterpartyAccountId = counterpartyAccountId,
  creditCardId = creditCardId,
  direction = AccountTxDirection.fromNameOrDefault(direction),
  category = AccountTxCategory.fromNameOrDefault(category),
  amountCents = amountCents,
  note = note,
  linkedEntityId = linkedEntityId,
  receiptImageUri = receiptImageUri,
  timestampMillis = timestampMillis
)

fun AccountTransaction.toEntity() = AccountTransactionEntity(
  id = id,
  userId = userId,
  scope = scope.name,
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  accountId = accountId,
  counterpartyAccountId = counterpartyAccountId,
  creditCardId = creditCardId,
  direction = direction.name,
  category = category.name,
  amountCents = amountCents,
  note = note,
  linkedEntityId = linkedEntityId,
  receiptImageUri = receiptImageUri,
  timestampMillis = timestampMillis
)

fun RecurringExpenseEntity.toDomain() = RecurringExpense(
  id = id,
  userId = userId,
  scope = FinanceScope.fromNameOrDefault(scope),
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  name = name,
  category = ExpenseCategory.fromNameOrDefault(category),
  ownershipScope = ExpenseOwnershipScope.fromNameOrDefault(ownershipScope),
  amountCents = amountCents,
  dueDayOfMonth = dueDayOfMonth,
  isAutoPay = isAutoPay,
  isSubscription = isSubscription,
  paidThisMonth = paidThisMonth,
  lastPaidDateIso = lastPaidDateIso,
  notes = notes,
  updatedAtMillis = updatedAtMillis
)

fun RecurringExpense.toEntity() = RecurringExpenseEntity(
  id = id,
  userId = userId,
  scope = scope.name,
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  name = name,
  category = category.name,
  ownershipScope = ownershipScope.name,
  amountCents = amountCents,
  dueDayOfMonth = dueDayOfMonth,
  isAutoPay = isAutoPay,
  isSubscription = isSubscription,
  paidThisMonth = paidThisMonth,
  lastPaidDateIso = lastPaidDateIso,
  notes = notes,
  updatedAtMillis = updatedAtMillis
)

fun CreditCardEntity.toDomain() = CreditCardAccount(
  id = id,
  userId = userId,
  scope = FinanceScope.fromNameOrDefault(scope),
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  nickname = nickname,
  issuer = issuer,
  statementBalanceCents = statementBalanceCents,
  creditLimitCents = creditLimitCents,
  aprPercent = aprPercent,
  minimumPaymentCents = minimumPaymentCents,
  plannedMonthlyPaymentCents = plannedMonthlyPaymentCents,
  dueDayOfMonth = dueDayOfMonth,
  autopayEnabled = autopayEnabled,
  updatedAtMillis = updatedAtMillis
)

fun CreditCardAccount.toEntity() = CreditCardEntity(
  id = id,
  userId = userId,
  scope = scope.name,
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  nickname = nickname,
  issuer = issuer,
  statementBalanceCents = statementBalanceCents,
  creditLimitCents = creditLimitCents,
  aprPercent = aprPercent,
  minimumPaymentCents = minimumPaymentCents,
  plannedMonthlyPaymentCents = plannedMonthlyPaymentCents,
  dueDayOfMonth = dueDayOfMonth,
  autopayEnabled = autopayEnabled,
  updatedAtMillis = updatedAtMillis
)

fun CoupleMilestoneEntity.toDomain() = CoupleMilestone(
  id = id,
  userId = userId,
  scope = FinanceScope.fromNameOrDefault(scope),
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  type = FinanceMilestoneType.fromNameOrDefault(type),
  title = title,
  targetAmountCents = targetAmountCents,
  savedSoFarCents = savedSoFarCents,
  monthlyContributionCents = monthlyContributionCents,
  expectedAnnualReturnPercent = expectedAnnualReturnPercent,
  targetDateEpochMillis = targetDateEpochMillis,
  priorityRank = priorityRank,
  visionImageUri = visionImageUri,
  notes = notes,
  updatedAtMillis = updatedAtMillis
)

fun CoupleMilestone.toEntity() = CoupleMilestoneEntity(
  id = id,
  userId = userId,
  scope = scope.name,
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  type = type.name,
  title = title,
  targetAmountCents = targetAmountCents,
  savedSoFarCents = savedSoFarCents,
  monthlyContributionCents = monthlyContributionCents,
  expectedAnnualReturnPercent = expectedAnnualReturnPercent,
  targetDateEpochMillis = targetDateEpochMillis,
  priorityRank = priorityRank,
  visionImageUri = visionImageUri,
  notes = notes,
  updatedAtMillis = updatedAtMillis
)

fun FinanceWishlistItemEntity.toDomain() = FinanceWishlistItem(
  id = id,
  userId = userId,
  scope = FinanceScope.fromNameOrDefault(scope),
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  title = title,
  category = category,
  priceCents = priceCents,
  savedForGoalCents = savedForGoalCents,
  durationType = GoalDurationType.fromNameOrDefault(durationType),
  monthlyInstallmentCents = monthlyInstallmentCents,
  priority = FinancePriority.fromNameOrDefault(priority),
  priorityRank = priorityRank,
  isSavingsGoal = isSavingsGoal,
  purchased = purchased,
  targetDateIso = targetDateIso,
  coolingOffDays = coolingOffDays,
  linkedFamilyWishlistId = linkedFamilyWishlistId,
  visionImageUri = visionImageUri,
  notes = notes,
  updatedAtMillis = updatedAtMillis
)

fun FinanceWishlistItem.toEntity() = FinanceWishlistItemEntity(
  id = id,
  userId = userId,
  scope = scope.name,
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  title = title,
  category = category,
  priceCents = priceCents,
  savedForGoalCents = savedForGoalCents,
  durationType = durationType.name,
  monthlyInstallmentCents = monthlyInstallmentCents,
  priority = priority.name,
  priorityRank = priorityRank,
  isSavingsGoal = isSavingsGoal,
  purchased = purchased,
  targetDateIso = targetDateIso,
  coolingOffDays = coolingOffDays,
  linkedFamilyWishlistId = linkedFamilyWishlistId,
  visionImageUri = visionImageUri,
  notes = notes,
  updatedAtMillis = updatedAtMillis
)

fun GoalInstallmentEntity.toDomain() = GoalInstallment(
  id = id,
  userId = userId,
  scope = FinanceScope.fromNameOrDefault(scope),
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  parentGoalId = parentGoalId,
  parentGoalType = parentGoalType,
  monthNumber = monthNumber,
  amountCents = amountCents,
  paid = paid,
  dueDateEpochMillis = dueDateEpochMillis,
  paidDateIso = paidDateIso,
  note = note,
  updatedAtMillis = updatedAtMillis
)

fun GoalInstallment.toEntity() = GoalInstallmentEntity(
  id = id,
  userId = userId,
  scope = scope.name,
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  parentGoalId = parentGoalId,
  parentGoalType = parentGoalType,
  monthNumber = monthNumber,
  amountCents = amountCents,
  paid = paid,
  dueDateEpochMillis = dueDateEpochMillis,
  paidDateIso = paidDateIso,
  note = note,
  updatedAtMillis = updatedAtMillis
)

fun ScheduledFinanceReminderEntity.toDomain() = ScheduledFinanceReminder(
  id = id,
  userId = userId,
  scope = FinanceScope.fromNameOrDefault(scope),
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  title = title,
  reminderType = ReminderType.fromNameOrDefault(reminderType),
  dueDateEpochMillis = dueDateEpochMillis,
  repeatMonthly = repeatMonthly,
  amountCents = amountCents,
  linkedEntityId = linkedEntityId,
  completedThisMonth = completedThisMonth,
  isEnabled = isEnabled,
  updatedAtMillis = updatedAtMillis
)

fun ScheduledFinanceReminder.toEntity() = ScheduledFinanceReminderEntity(
  id = id,
  userId = userId,
  scope = scope.name,
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  title = title,
  reminderType = reminderType.name,
  dueDateEpochMillis = dueDateEpochMillis,
  repeatMonthly = repeatMonthly,
  amountCents = amountCents,
  linkedEntityId = linkedEntityId,
  completedThisMonth = completedThisMonth,
  isEnabled = isEnabled,
  updatedAtMillis = updatedAtMillis
)

fun MonthlyCheckInEntity.toDomain() = MonthlyCheckIn(
  id = id,
  userId = userId,
  scope = FinanceScope.fromNameOrDefault(scope),
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  monthKey = monthKey,
  cashSnapshotCents = cashSnapshotCents,
  totalBillsPaidCents = totalBillsPaidCents,
  totalDebtBalanceCents = totalDebtBalanceCents,
  totalSavingsCents = totalSavingsCents,
  grocerySpendSnapshotCents = grocerySpendSnapshotCents,
  incomeWasConsistent = incomeWasConsistent,
  stressScore = stressScore,
  highlights = highlights,
  nextMonthFocus = nextMonthFocus,
  timestampMillis = timestampMillis
)

fun MonthlyCheckIn.toEntity() = MonthlyCheckInEntity(
  id = id,
  userId = userId,
  scope = scope.name,
  ownerUid = ownerUid,
  createdByUid = createdByUid,
  createdByName = createdByName,
  monthKey = monthKey,
  cashSnapshotCents = cashSnapshotCents,
  totalBillsPaidCents = totalBillsPaidCents,
  totalDebtBalanceCents = totalDebtBalanceCents,
  totalSavingsCents = totalSavingsCents,
  grocerySpendSnapshotCents = grocerySpendSnapshotCents,
  incomeWasConsistent = incomeWasConsistent,
  stressScore = stressScore,
  highlights = highlights,
  nextMonthFocus = nextMonthFocus,
  timestampMillis = timestampMillis
)

fun HomeBankAccountEntity.toDomain() = HomeBankAccount(
  id = id,
  ownerMemberId = ownerMemberId,
  ownerUid = ownerUid,
  ownerName = ownerName,
  accountType = HomeBankAccountType.fromNameOrDefault(accountType),
  title = title,
  balanceCents = balanceCents,
  pendingHoldCents = pendingHoldCents,
  targetCents = targetCents,
  interestApyPercent = interestApyPercent,
  isLocked = isLocked,
  colorHex = colorHex,
  notes = notes,
  updatedAtMillis = updatedAtMillis
)

fun HomeBankAccount.toEntity() = HomeBankAccountEntity(
  id = id,
  ownerMemberId = ownerMemberId,
  ownerUid = ownerUid,
  ownerName = ownerName,
  accountType = accountType.name,
  title = title,
  balanceCents = balanceCents,
  pendingHoldCents = pendingHoldCents,
  targetCents = targetCents,
  interestApyPercent = interestApyPercent,
  isLocked = isLocked,
  colorHex = colorHex,
  notes = notes,
  updatedAtMillis = updatedAtMillis
)

fun HomeBankTransferRequestEntity.toDomain() = HomeBankTransferRequest(
  id = id,
  requesterMemberId = requesterMemberId,
  requesterUid = requesterUid,
  requesterName = requesterName,
  sourceAccountId = sourceAccountId,
  destinationAccountId = destinationAccountId,
  requestType = TransferRequestType.fromNameOrDefault(requestType),
  amountCents = amountCents,
  title = title,
  note = note,
  status = TransferRequestStatus.fromNameOrDefault(status),
  payoutMethod = PayoutMethod.fromNameOrDefault(payoutMethod),
  reviewedByUid = reviewedByUid,
  reviewedByName = reviewedByName,
  reviewedAtMillis = reviewedAtMillis,
  settledAtMillis = settledAtMillis,
  updatedAtMillis = updatedAtMillis
)

fun HomeBankTransferRequest.toEntity() = HomeBankTransferRequestEntity(
  id = id,
  requesterMemberId = requesterMemberId,
  requesterUid = requesterUid,
  requesterName = requesterName,
  sourceAccountId = sourceAccountId,
  destinationAccountId = destinationAccountId,
  requestType = requestType.name,
  amountCents = amountCents,
  title = title,
  note = note,
  status = status.name,
  payoutMethod = payoutMethod.name,
  reviewedByUid = reviewedByUid,
  reviewedByName = reviewedByName,
  reviewedAtMillis = reviewedAtMillis,
  settledAtMillis = settledAtMillis,
  updatedAtMillis = updatedAtMillis
)

fun HomeBankTransactionEntity.toDomain() = HomeBankTransaction(
  id = id,
  accountId = accountId,
  memberUid = memberUid,
  memberName = memberName,
  direction = HomeBankTxDirection.fromNameOrDefault(direction),
  category = HomeBankTxCategory.fromNameOrDefault(category),
  amountCents = amountCents,
  runningBalanceCents = runningBalanceCents,
  counterpartyAccountId = counterpartyAccountId,
  relatedTransferRequestId = relatedTransferRequestId,
  note = note,
  createdByUid = createdByUid,
  createdByName = createdByName,
  createdAtMillis = createdAtMillis
)

fun HomeBankTransaction.toEntity() = HomeBankTransactionEntity(
  id = id,
  accountId = accountId,
  memberUid = memberUid,
  memberName = memberName,
  direction = direction.name,
  category = category.name,
  amountCents = amountCents,
  runningBalanceCents = runningBalanceCents,
  counterpartyAccountId = counterpartyAccountId,
  relatedTransferRequestId = relatedTransferRequestId,
  note = note,
  createdByUid = createdByUid,
  createdByName = createdByName,
  createdAtMillis = createdAtMillis
)

fun HomeBankRuleEntity.toDomain() = HomeBankRule(
  id = id,
  targetMemberId = targetMemberId,
  targetMemberName = targetMemberName,
  ruleType = HomeBankRuleType.fromNameOrDefault(ruleType),
  title = title,
  frequency = AllowanceFrequency.fromNameOrDefault(frequency),
  amountCents = amountCents,
  spendPercent = spendPercent,
  savePercent = savePercent,
  givePercent = givePercent,
  apyPercent = apyPercent,
  monthlyInterestCapCents = monthlyInterestCapCents,
  autoApproveUnderCents = autoApproveUnderCents,
  centsPerChorePoint = centsPerChorePoint,
  lastRunMonthKey = lastRunMonthKey,
  isEnabled = isEnabled,
  updatedAtMillis = updatedAtMillis
)

fun HomeBankRule.toEntity() = HomeBankRuleEntity(
  id = id,
  targetMemberId = targetMemberId,
  targetMemberName = targetMemberName,
  ruleType = ruleType.name,
  title = title,
  frequency = frequency.name,
  amountCents = amountCents,
  spendPercent = spendPercent,
  savePercent = savePercent,
  givePercent = givePercent,
  apyPercent = apyPercent,
  monthlyInterestCapCents = monthlyInterestCapCents,
  autoApproveUnderCents = autoApproveUnderCents,
  centsPerChorePoint = centsPerChorePoint,
  lastRunMonthKey = lastRunMonthKey,
  isEnabled = isEnabled,
  updatedAtMillis = updatedAtMillis
)

fun FinanceAccessMemberEntity.toDomain() = FinanceAccessMember(
  id = id,
  memberUid = memberUid,
  familyMemberId = familyMemberId,
  displayName = displayName,
  email = email,
  role = FinanceAccessRole.fromNameOrDefault(role),
  categoryLabel = categoryLabel,
  status = status,
  isHouseholdCreator = isHouseholdCreator,
  customOverrides = customOverrides,
  canViewHouseholdOverview = canViewHouseholdOverview,
  canViewBudgetAndBills = canViewBudgetAndBills,
  canEditBudgetAndBills = canEditBudgetAndBills,
  canViewMilestonesAndWishlist = canViewMilestonesAndWishlist,
  canEditMilestonesAndWishlist = canEditMilestonesAndWishlist,
  canViewAccountsAndCashFlow = canViewAccountsAndCashFlow,
  canEditAccountsAndCashFlow = canEditAccountsAndCashFlow,
  canManageHomeBank = canManageHomeBank,
  canApproveTransfers = canApproveTransfers,
  canManageFamilyAndRoles = canManageFamilyAndRoles,
  canUseAiAdvisor = canUseAiAdvisor,
  hideHouseholdBankBalances = hideHouseholdBankBalances,
  lockSaveAndGiveJars = lockSaveAndGiveJars,
  maxTransferRequestCents = maxTransferRequestCents,
  allowancePaused = allowancePaused,
  updatedAtMillis = updatedAtMillis
)

fun FinanceAccessMember.toEntity() = FinanceAccessMemberEntity(
  id = id,
  memberUid = memberUid,
  familyMemberId = familyMemberId,
  displayName = displayName,
  email = email,
  role = role.name,
  categoryLabel = categoryLabel,
  status = status,
  isHouseholdCreator = isHouseholdCreator,
  customOverrides = customOverrides,
  canViewHouseholdOverview = canViewHouseholdOverview,
  canViewBudgetAndBills = canViewBudgetAndBills,
  canEditBudgetAndBills = canEditBudgetAndBills,
  canViewMilestonesAndWishlist = canViewMilestonesAndWishlist,
  canEditMilestonesAndWishlist = canEditMilestonesAndWishlist,
  canViewAccountsAndCashFlow = canViewAccountsAndCashFlow,
  canEditAccountsAndCashFlow = canEditAccountsAndCashFlow,
  canManageHomeBank = canManageHomeBank,
  canApproveTransfers = canApproveTransfers,
  canManageFamilyAndRoles = canManageFamilyAndRoles,
  canUseAiAdvisor = canUseAiAdvisor,
  hideHouseholdBankBalances = hideHouseholdBankBalances,
  lockSaveAndGiveJars = lockSaveAndGiveJars,
  maxTransferRequestCents = maxTransferRequestCents,
  allowancePaused = allowancePaused,
  updatedAtMillis = updatedAtMillis
)

fun FinanceGovernanceRulesEntity.toDomain() = FinanceGovernanceRules(
  id = id,
  householdDailySpendLimitCents = householdDailySpendLimitCents,
  singleTransactionAlertCents = singleTransactionAlertCents,
  parentApprovalAboveCents = parentApprovalAboveCents,
  lockHomeBankInterest = lockHomeBankInterest,
  homeBankInterestMonthlyCapCents = homeBankInterestMonthlyCapCents,
  homeBankTreasuryFloorCents = homeBankTreasuryFloorCents,
  allowAiAdvisor = allowAiAdvisor,
  allowPushNotifications = allowPushNotifications,
  merchantRules = FinanceJsonCodec.decodeMerchantRules(merchantRulesJson).ifEmpty {
    FinanceGovernanceRules.defaultMerchantRules()
  },
  updatedAtMillis = updatedAtMillis
)

fun FinanceGovernanceRules.toEntity() = FinanceGovernanceRulesEntity(
  id = id,
  householdDailySpendLimitCents = householdDailySpendLimitCents,
  singleTransactionAlertCents = singleTransactionAlertCents,
  parentApprovalAboveCents = parentApprovalAboveCents,
  lockHomeBankInterest = lockHomeBankInterest,
  homeBankInterestMonthlyCapCents = homeBankInterestMonthlyCapCents,
  homeBankTreasuryFloorCents = homeBankTreasuryFloorCents,
  allowAiAdvisor = allowAiAdvisor,
  allowPushNotifications = allowPushNotifications,
  merchantRulesJson = FinanceJsonCodec.encodeMerchantRules(merchantRules),
  updatedAtMillis = updatedAtMillis
)
