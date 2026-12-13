package com.example.familyos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
  // Profiles
  @Query("SELECT * FROM finance_profiles")
  fun observeProfiles(): Flow<List<FinancialProfileEntity>>

  @Query("SELECT * FROM finance_profiles")
  suspend fun getProfilesOnce(): List<FinancialProfileEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProfile(item: FinancialProfileEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProfiles(items: List<FinancialProfileEntity>)

  @Query("DELETE FROM finance_profiles WHERE id = :id")
  suspend fun deleteProfileById(id: String)

  @Query("DELETE FROM finance_profiles")
  suspend fun clearProfiles()

  // Money Locations
  @Query("SELECT * FROM money_locations ORDER BY name ASC")
  fun observeMoneyLocations(): Flow<List<MoneyLocationEntity>>

  @Query("SELECT * FROM money_locations")
  suspend fun getMoneyLocationsOnce(): List<MoneyLocationEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMoneyLocation(item: MoneyLocationEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMoneyLocations(items: List<MoneyLocationEntity>)

  @Query("DELETE FROM money_locations WHERE id = :id")
  suspend fun deleteMoneyLocationById(id: String)

  @Query("DELETE FROM money_locations")
  suspend fun clearMoneyLocations()

  // Recurring Deposits
  @Query("SELECT * FROM recurring_deposits ORDER BY nextPayDayOfMonth ASC")
  fun observeRecurringDeposits(): Flow<List<RecurringDepositEntity>>

  @Query("SELECT * FROM recurring_deposits")
  suspend fun getRecurringDepositsOnce(): List<RecurringDepositEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecurringDeposit(item: RecurringDepositEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecurringDeposits(items: List<RecurringDepositEntity>)

  @Query("DELETE FROM recurring_deposits WHERE id = :id")
  suspend fun deleteRecurringDepositById(id: String)

  @Query("DELETE FROM recurring_deposits")
  suspend fun clearRecurringDeposits()

  // Account Transactions
  @Query("SELECT * FROM account_transactions ORDER BY timestampMillis DESC")
  fun observeAccountTransactions(): Flow<List<AccountTransactionEntity>>

  @Query("SELECT * FROM account_transactions")
  suspend fun getAccountTransactionsOnce(): List<AccountTransactionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAccountTransaction(item: AccountTransactionEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAccountTransactions(items: List<AccountTransactionEntity>)

  @Query("DELETE FROM account_transactions WHERE id = :id")
  suspend fun deleteAccountTransactionById(id: String)

  @Query("DELETE FROM account_transactions")
  suspend fun clearAccountTransactions()

  // Recurring Expenses (Bills & Subscriptions)
  @Query("SELECT * FROM recurring_expenses ORDER BY dueDayOfMonth ASC, name ASC")
  fun observeRecurringExpenses(): Flow<List<RecurringExpenseEntity>>

  @Query("SELECT * FROM recurring_expenses")
  suspend fun getRecurringExpensesOnce(): List<RecurringExpenseEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecurringExpense(item: RecurringExpenseEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecurringExpenses(items: List<RecurringExpenseEntity>)

  @Query("DELETE FROM recurring_expenses WHERE id = :id")
  suspend fun deleteRecurringExpenseById(id: String)

  @Query("DELETE FROM recurring_expenses")
  suspend fun clearRecurringExpenses()

  // Credit Cards
  @Query("SELECT * FROM credit_cards ORDER BY statementBalanceCents DESC, nickname ASC")
  fun observeCreditCards(): Flow<List<CreditCardEntity>>

  @Query("SELECT * FROM credit_cards")
  suspend fun getCreditCardsOnce(): List<CreditCardEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCreditCard(item: CreditCardEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCreditCards(items: List<CreditCardEntity>)

  @Query("DELETE FROM credit_cards WHERE id = :id")
  suspend fun deleteCreditCardById(id: String)

  @Query("DELETE FROM credit_cards")
  suspend fun clearCreditCards()

  // Milestones
  @Query("SELECT * FROM finance_milestones ORDER BY priorityRank ASC, title ASC")
  fun observeMilestones(): Flow<List<CoupleMilestoneEntity>>

  @Query("SELECT * FROM finance_milestones")
  suspend fun getMilestonesOnce(): List<CoupleMilestoneEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMilestone(item: CoupleMilestoneEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMilestones(items: List<CoupleMilestoneEntity>)

  @Query("DELETE FROM finance_milestones WHERE id = :id")
  suspend fun deleteMilestoneById(id: String)

  @Query("DELETE FROM finance_milestones")
  suspend fun clearMilestones()

  // Finance Wishlist (Buy vs Save)
  @Query("SELECT * FROM finance_wishlist_items ORDER BY purchased ASC, priorityRank ASC")
  fun observeFinanceWishlist(): Flow<List<FinanceWishlistItemEntity>>

  @Query("SELECT * FROM finance_wishlist_items")
  suspend fun getFinanceWishlistOnce(): List<FinanceWishlistItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFinanceWishlistItem(item: FinanceWishlistItemEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFinanceWishlistItems(items: List<FinanceWishlistItemEntity>)

  @Query("DELETE FROM finance_wishlist_items WHERE id = :id")
  suspend fun deleteFinanceWishlistItemById(id: String)

  @Query("DELETE FROM finance_wishlist_items")
  suspend fun clearFinanceWishlist()

  // Goal Installments
  @Query("SELECT * FROM goal_installments ORDER BY monthNumber ASC")
  fun observeGoalInstallments(): Flow<List<GoalInstallmentEntity>>

  @Query("SELECT * FROM goal_installments")
  suspend fun getGoalInstallmentsOnce(): List<GoalInstallmentEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGoalInstallment(item: GoalInstallmentEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGoalInstallments(items: List<GoalInstallmentEntity>)

  @Query("DELETE FROM goal_installments WHERE id = :id")
  suspend fun deleteGoalInstallmentById(id: String)

  @Query("DELETE FROM goal_installments")
  suspend fun clearGoalInstallments()

  // Scheduled Reminders
  @Query("SELECT * FROM finance_reminders ORDER BY dueDateEpochMillis ASC")
  fun observeReminders(): Flow<List<ScheduledFinanceReminderEntity>>

  @Query("SELECT * FROM finance_reminders")
  suspend fun getRemindersOnce(): List<ScheduledFinanceReminderEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertReminder(item: ScheduledFinanceReminderEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertReminders(items: List<ScheduledFinanceReminderEntity>)

  @Query("DELETE FROM finance_reminders WHERE id = :id")
  suspend fun deleteReminderById(id: String)

  @Query("DELETE FROM finance_reminders")
  suspend fun clearReminders()

  // Monthly Check-Ins
  @Query("SELECT * FROM monthly_check_ins ORDER BY timestampMillis DESC")
  fun observeMonthlyCheckIns(): Flow<List<MonthlyCheckInEntity>>

  @Query("SELECT * FROM monthly_check_ins")
  suspend fun getMonthlyCheckInsOnce(): List<MonthlyCheckInEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMonthlyCheckIn(item: MonthlyCheckInEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMonthlyCheckIns(items: List<MonthlyCheckInEntity>)

  @Query("DELETE FROM monthly_check_ins WHERE id = :id")
  suspend fun deleteMonthlyCheckInById(id: String)

  @Query("DELETE FROM monthly_check_ins")
  suspend fun clearMonthlyCheckIns()

  // Home Bank Accounts
  @Query("SELECT * FROM home_bank_accounts ORDER BY ownerName ASC, title ASC")
  fun observeHomeBankAccounts(): Flow<List<HomeBankAccountEntity>>

  @Query("SELECT * FROM home_bank_accounts")
  suspend fun getHomeBankAccountsOnce(): List<HomeBankAccountEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHomeBankAccount(item: HomeBankAccountEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHomeBankAccounts(items: List<HomeBankAccountEntity>)

  @Query("DELETE FROM home_bank_accounts WHERE id = :id")
  suspend fun deleteHomeBankAccountById(id: String)

  @Query("DELETE FROM home_bank_accounts")
  suspend fun clearHomeBankAccounts()

  // Home Bank Transfer Requests
  @Query("SELECT * FROM home_bank_transfer_requests ORDER BY updatedAtMillis DESC")
  fun observeHomeBankTransferRequests(): Flow<List<HomeBankTransferRequestEntity>>

  @Query("SELECT * FROM home_bank_transfer_requests")
  suspend fun getHomeBankTransferRequestsOnce(): List<HomeBankTransferRequestEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHomeBankTransferRequest(item: HomeBankTransferRequestEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHomeBankTransferRequests(items: List<HomeBankTransferRequestEntity>)

  @Query("DELETE FROM home_bank_transfer_requests WHERE id = :id")
  suspend fun deleteHomeBankTransferRequestById(id: String)

  @Query("DELETE FROM home_bank_transfer_requests")
  suspend fun clearHomeBankTransferRequests()

  // Home Bank Transactions
  @Query("SELECT * FROM home_bank_transactions ORDER BY createdAtMillis DESC")
  fun observeHomeBankTransactions(): Flow<List<HomeBankTransactionEntity>>

  @Query("SELECT * FROM home_bank_transactions")
  suspend fun getHomeBankTransactionsOnce(): List<HomeBankTransactionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHomeBankTransaction(item: HomeBankTransactionEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHomeBankTransactions(items: List<HomeBankTransactionEntity>)

  @Query("DELETE FROM home_bank_transactions WHERE id = :id")
  suspend fun deleteHomeBankTransactionById(id: String)

  @Query("DELETE FROM home_bank_transactions")
  suspend fun clearHomeBankTransactions()

  // Home Bank Rules
  @Query("SELECT * FROM home_bank_rules ORDER BY title ASC")
  fun observeHomeBankRules(): Flow<List<HomeBankRuleEntity>>

  @Query("SELECT * FROM home_bank_rules")
  suspend fun getHomeBankRulesOnce(): List<HomeBankRuleEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHomeBankRule(item: HomeBankRuleEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHomeBankRules(items: List<HomeBankRuleEntity>)

  @Query("DELETE FROM home_bank_rules WHERE id = :id")
  suspend fun deleteHomeBankRuleById(id: String)

  @Query("DELETE FROM home_bank_rules")
  suspend fun clearHomeBankRules()

  // Finance Access Members
  @Query("SELECT * FROM finance_access_members ORDER BY displayName ASC")
  fun observeFinanceAccessMembers(): Flow<List<FinanceAccessMemberEntity>>

  @Query("SELECT * FROM finance_access_members")
  suspend fun getFinanceAccessMembersOnce(): List<FinanceAccessMemberEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFinanceAccessMember(item: FinanceAccessMemberEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFinanceAccessMembers(items: List<FinanceAccessMemberEntity>)

  @Query("DELETE FROM finance_access_members WHERE id = :id")
  suspend fun deleteFinanceAccessMemberById(id: String)

  @Query("DELETE FROM finance_access_members")
  suspend fun clearFinanceAccessMembers()

  // Governance Rules
  @Query("SELECT * FROM finance_governance_rules")
  fun observeGovernanceRules(): Flow<List<FinanceGovernanceRulesEntity>>

  @Query("SELECT * FROM finance_governance_rules")
  suspend fun getGovernanceRulesOnce(): List<FinanceGovernanceRulesEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGovernanceRules(item: FinanceGovernanceRulesEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGovernanceRulesList(items: List<FinanceGovernanceRulesEntity>)

  @Query("DELETE FROM finance_governance_rules")
  suspend fun clearGovernanceRules()
}
