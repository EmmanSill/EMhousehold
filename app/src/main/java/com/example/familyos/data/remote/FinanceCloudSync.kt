package com.example.familyos.data.remote

import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Dual-scope Cloud Firestore repository for EM Finance & Family Home Bank.
 * - [FinanceScope.FAMILY_SHARED] lives under `/households/{householdId}/{sub}`
 * - [FinanceScope.PERSONAL_PRIVATE] lives strictly under `/users/{uid}/{sub}`
 * Uses explicit key-aligned maps and atomic transactions for Home Bank two-phase transfers.
 */
class FinanceCloudRepository(
  private val firestore: FirebaseFirestore,
  private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
  companion object {
    const val SUB_PROFILES = "financeProfiles"
    const val SUB_LOCATIONS = "moneyLocations"
    const val SUB_DEPOSITS = "recurringDeposits"
    const val SUB_TRANSACTIONS = "accountTransactions"
    const val SUB_EXPENSES = "expenses"
    const val SUB_CREDIT_CARDS = "creditCards"
    const val SUB_MILESTONES = "milestones"
    const val SUB_WISHLIST = "financeWishlistItems"
    const val SUB_INSTALLMENTS = "installments"
    const val SUB_REMINDERS = "reminders"
    const val SUB_CHECKINS = "checkIns"
    const val SUB_HB_ACCOUNTS = "homeBankAccounts"
    const val SUB_HB_REQUESTS = "homeBankTransferRequests"
    const val SUB_HB_TXS = "homeBankTransactions"
    const val SUB_HB_RULES = "homeBankRules"
    const val SUB_ACCESS = "financeAccess"
    const val SUB_GOVERNANCE = "financeGovernance"
  }

  private val knownDocPaths = ConcurrentHashMap.newKeySet<String>()

  fun clearKnownDocumentCache() {
    knownDocPaths.clear()
  }

  private fun requireUid(): String =
    auth.currentUser?.uid?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Google Sign-In is required to sync Finance.")

  private fun sanitizeDocId(raw: String, fallback: String): String {
    val clean = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return (clean.ifBlank { fallback }).take(120)
  }

  private fun normalizedMembers(uid: String, coMemberUids: List<String>): List<String> =
    (listOf(uid) + coMemberUids).filter { it.isNotBlank() }.distinct().take(10)

  private fun scopedCollection(
    scope: FinanceScope,
    uid: String,
    householdId: String,
    sub: String
  ): CollectionReference = when (scope) {
    FinanceScope.PERSONAL_PRIVATE -> firestore.collection("users").document(uid).collection(sub)
    FinanceScope.FAMILY_SHARED -> firestore.collection("households").document(householdId).collection(sub)
  }

  private fun sharedCollection(householdId: String, sub: String): CollectionReference =
    firestore.collection("households").document(householdId).collection(sub)

  private suspend fun upsertDoc(
    docRef: DocumentReference,
    createPayload: Map<String, Any>,
    updatePayload: Map<String, Any>
  ) {
    val path = docRef.path
    val cached = suspendRunCatching { docRef.get(Source.CACHE).await() }.getOrNull()
    val likelyExists = knownDocPaths.contains(path) || (cached != null && cached.exists())
    if (likelyExists) {
      try {
        docRef.update(updatePayload).await()
        knownDocPaths.add(path)
        return
      } catch (e: CancellationException) {
        throw e
      } catch (e: FirebaseFirestoreException) {
        if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) {
          handleFirestoreError(e, OperationType.UPDATE, path)
          throw e
        }
        knownDocPaths.remove(path)
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        throw e
      }
    }
    try {
      docRef.set(createPayload).await()
      knownDocPaths.add(path)
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        try {
          docRef.update(updatePayload).await()
          knownDocPaths.add(path)
          return
        } catch (updateErr: CancellationException) {
          throw updateErr
        } catch (updateErr: Exception) {
          handleFirestoreError(updateErr, OperationType.UPDATE, path)
          throw updateErr
        }
      }
      handleFirestoreError(e, OperationType.CREATE, path)
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      throw e
    }
  }

  private suspend fun deleteDoc(docRef: DocumentReference) {
    try {
      docRef.delete().await()
      knownDocPaths.remove(docRef.path)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      throw e
    }
  }

  private fun scopeMetaCreate(
    uid: String,
    scope: FinanceScope,
    householdId: String,
    coMembers: List<String>
  ): Map<String, Any> = buildMap {
    put("userId", uid)
    put("scope", scope.name)
    put("ownerUid", uid)
    put("createdAt", FieldValue.serverTimestamp())
    put("updatedAt", FieldValue.serverTimestamp())
    if (scope == FinanceScope.FAMILY_SHARED) {
      put("householdId", householdId)
      put("memberUids", normalizedMembers(uid, coMembers))
    }
  }

  private fun scopeMetaUpdate(
    uid: String,
    scope: FinanceScope,
    coMembers: List<String>
  ): Map<String, Any> = buildMap {
    put("scope", scope.name)
    put("updatedAt", FieldValue.serverTimestamp())
    if (scope == FinanceScope.FAMILY_SHARED) {
      put("memberUids", normalizedMembers(uid, coMembers))
    }
  }

  private fun sharedMetaCreate(uid: String, householdId: String, coMembers: List<String>): Map<String, Any> = mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "memberUids" to normalizedMembers(uid, coMembers),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  private fun <T> observeScopedList(
    scope: FinanceScope,
    householdId: String,
    sub: String,
    mapper: (DocumentSnapshot) -> T?
  ): Flow<List<T>> {
    val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return flowOf(emptyList())
    if (scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return flowOf(emptyList())
    val col = scopedCollection(scope, uid, householdId, sub)
    val query = if (scope == FinanceScope.FAMILY_SHARED) col.whereArrayContains("memberUids", uid) else col
    return query.snapshots()
      .map { snap -> snap.documents.mapNotNull { doc -> runCatching { mapper(doc) }.getOrNull() } }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, col.path)
        emit(emptyList())
      }
  }

  private fun <T> observeSharedList(
    householdId: String,
    sub: String,
    mapper: (DocumentSnapshot) -> T?
  ): Flow<List<T>> {
    val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return flowOf(emptyList())
    if (householdId.isBlank()) return flowOf(emptyList())
    val col = sharedCollection(householdId, sub)
    return col.whereArrayContains("memberUids", uid)
      .snapshots()
      .map { snap -> snap.documents.mapNotNull { doc -> runCatching { mapper(doc) }.getOrNull() } }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, col.path)
        emit(emptyList())
      }
  }

  // ---- Observers ----
  fun observeProfiles(scope: FinanceScope, householdId: String) =
    observeScopedList(scope, householdId, SUB_PROFILES) { d ->
      FinancialProfile(
        id = d.id,
        userId = d.getString("userId").orEmpty(),
        scope = scope,
        ownerUid = d.getString("ownerUid").orEmpty(),
        displayName = d.getString("displayName") ?: "Finances",
        householdType = HouseholdStructureType.fromNameOrDefault(d.getString("householdType")),
        accountMode = FinanceAccountMode.fromNameOrDefault(d.getString("accountMode")),
        monthlyIncomeCents = d.getLong("monthlyIncomeCents") ?: 0L,
        incomeIncludesPartner = d.getBoolean("incomeIncludesPartner") ?: true,
        partnerName = d.getString("partnerName").orEmpty(),
        partnerMonthlyIncomeCents = d.getLong("partnerMonthlyIncomeCents") ?: 0L,
        cashReserveCents = d.getLong("cashReserveCents") ?: 0L,
        savingsReserveCents = d.getLong("savingsReserveCents") ?: 0L,
        emergencyTargetMonths = (d.getLong("emergencyTargetMonths") ?: 6L).toInt(),
        payDayOfMonth = (d.getLong("payDayOfMonth") ?: 1L).toInt(),
        checkInDayOfMonth = (d.getLong("checkInDayOfMonth") ?: 15L).toInt(),
        coupleCheckInNotes = d.getString("coupleCheckInNotes").orEmpty(),
        currencyCode = d.getString("currencyCode") ?: "USD",
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeMoneyLocations(scope: FinanceScope, householdId: String) =
    observeScopedList(scope, householdId, SUB_LOCATIONS) { d ->
      MoneyLocation(
        id = d.id,
        userId = d.getString("userId").orEmpty(),
        scope = scope,
        ownerUid = d.getString("ownerUid").orEmpty(),
        createdByUid = d.getString("createdByUid").orEmpty(),
        createdByName = d.getString("createdByName").orEmpty(),
        name = d.getString("name").orEmpty(),
        type = MoneyLocationType.fromNameOrDefault(d.getString("type")),
        institutionName = d.getString("institutionName").orEmpty(),
        last4Digits = d.getString("last4Digits").orEmpty(),
        balanceCents = d.getLong("balanceCents") ?: 0L,
        linkedAccountId = d.getString("linkedAccountId").orEmpty(),
        annualYieldPercent = d.getDouble("annualYieldPercent") ?: 0.0,
        storageLocationNote = d.getString("storageLocationNote").orEmpty(),
        ownerMemberId = d.getString("ownerMemberId").orEmpty(),
        ownerLabel = d.getString("ownerLabel") ?: "Household",
        countsTowardHomeBankBacking = d.getBoolean("countsTowardHomeBankBacking") ?: false,
        lastVerifiedAtMillis = d.getLong("lastVerifiedAtMillis") ?: System.currentTimeMillis(),
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeRecurringDeposits(scope: FinanceScope, householdId: String) =
    observeScopedList(scope, householdId, SUB_DEPOSITS) { d ->
      RecurringDeposit(
        id = d.id,
        userId = d.getString("userId").orEmpty(),
        scope = scope,
        ownerUid = d.getString("ownerUid").orEmpty(),
        createdByUid = d.getString("createdByUid").orEmpty(),
        createdByName = d.getString("createdByName").orEmpty(),
        title = d.getString("title").orEmpty(),
        targetAccountId = d.getString("targetAccountId").orEmpty(),
        amountCents = d.getLong("amountCents") ?: 0L,
        frequency = DepositFrequency.fromNameOrDefault(d.getString("frequency")),
        nextPayDayOfMonth = (d.getLong("nextPayDayOfMonth") ?: 1L).toInt(),
        nextPayDateMillis = d.getLong("nextPayDateMillis"),
        ownerLabel = d.getString("ownerLabel") ?: "Household",
        isVariable = d.getBoolean("isVariable") ?: false,
        expectedAmountCents = d.getLong("expectedAmountCents") ?: 0L,
        isEnabled = d.getBoolean("isEnabled") ?: true,
        lastPostedAtMillis = d.getLong("lastPostedAtMillis"),
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeAccountTransactions(scope: FinanceScope, householdId: String) =
    observeScopedList(scope, householdId, SUB_TRANSACTIONS) { d ->
      AccountTransaction(
        id = d.id,
        userId = d.getString("userId").orEmpty(),
        scope = scope,
        ownerUid = d.getString("ownerUid").orEmpty(),
        createdByUid = d.getString("createdByUid").orEmpty(),
        createdByName = d.getString("createdByName").orEmpty(),
        accountId = d.getString("accountId").orEmpty(),
        counterpartyAccountId = d.getString("counterpartyAccountId"),
        creditCardId = d.getString("creditCardId"),
        direction = AccountTxDirection.fromNameOrDefault(d.getString("direction")),
        category = AccountTxCategory.fromNameOrDefault(d.getString("category")),
        amountCents = d.getLong("amountCents") ?: 0L,
        note = d.getString("note").orEmpty(),
        linkedEntityId = d.getString("linkedEntityId"),
        receiptImageUri = d.getString("receiptImageUri").orEmpty(),
        timestampMillis = d.getLong("timestampMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeRecurringExpenses(scope: FinanceScope, householdId: String) =
    observeScopedList(scope, householdId, SUB_EXPENSES) { d ->
      RecurringExpense(
        id = d.id,
        userId = d.getString("userId").orEmpty(),
        scope = scope,
        ownerUid = d.getString("ownerUid").orEmpty(),
        createdByUid = d.getString("createdByUid").orEmpty(),
        createdByName = d.getString("createdByName").orEmpty(),
        name = d.getString("name").orEmpty(),
        category = ExpenseCategory.fromNameOrDefault(d.getString("category")),
        ownershipScope = ExpenseOwnershipScope.fromNameOrDefault(d.getString("ownershipScope")),
        amountCents = d.getLong("amountCents") ?: 0L,
        dueDayOfMonth = (d.getLong("dueDayOfMonth") ?: 1L).toInt(),
        isAutoPay = d.getBoolean("isAutoPay") ?: true,
        isSubscription = d.getBoolean("isSubscription") ?: false,
        paidThisMonth = d.getBoolean("paidThisMonth") ?: false,
        lastPaidDateIso = d.getString("lastPaidDateIso").orEmpty(),
        notes = d.getString("notes").orEmpty(),
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeCreditCards(scope: FinanceScope, householdId: String) =
    observeScopedList(scope, householdId, SUB_CREDIT_CARDS) { d ->
      CreditCardAccount(
        id = d.id,
        userId = d.getString("userId").orEmpty(),
        scope = scope,
        ownerUid = d.getString("ownerUid").orEmpty(),
        createdByUid = d.getString("createdByUid").orEmpty(),
        createdByName = d.getString("createdByName").orEmpty(),
        nickname = d.getString("nickname").orEmpty(),
        issuer = d.getString("issuer").orEmpty(),
        statementBalanceCents = d.getLong("statementBalanceCents") ?: 0L,
        creditLimitCents = d.getLong("creditLimitCents") ?: 0L,
        aprPercent = d.getDouble("aprPercent") ?: 0.0,
        minimumPaymentCents = d.getLong("minimumPaymentCents") ?: 0L,
        plannedMonthlyPaymentCents = d.getLong("plannedMonthlyPaymentCents") ?: 0L,
        dueDayOfMonth = (d.getLong("dueDayOfMonth") ?: 15L).toInt(),
        autopayEnabled = d.getBoolean("autopayEnabled") ?: false,
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeMilestones(scope: FinanceScope, householdId: String) =
    observeScopedList(scope, householdId, SUB_MILESTONES) { d ->
      CoupleMilestone(
        id = d.id,
        userId = d.getString("userId").orEmpty(),
        scope = scope,
        ownerUid = d.getString("ownerUid").orEmpty(),
        createdByUid = d.getString("createdByUid").orEmpty(),
        createdByName = d.getString("createdByName").orEmpty(),
        type = FinanceMilestoneType.fromNameOrDefault(d.getString("type")),
        title = d.getString("title").orEmpty(),
        targetAmountCents = d.getLong("targetAmountCents") ?: 0L,
        savedSoFarCents = d.getLong("savedSoFarCents") ?: 0L,
        monthlyContributionCents = d.getLong("monthlyContributionCents") ?: 0L,
        expectedAnnualReturnPercent = d.getDouble("expectedAnnualReturnPercent") ?: 4.0,
        targetDateEpochMillis = d.getLong("targetDateEpochMillis"),
        priorityRank = (d.getLong("priorityRank") ?: 1L).toInt(),
        visionImageUri = d.getString("visionImageUri").orEmpty(),
        notes = d.getString("notes").orEmpty(),
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeFinanceWishlist(scope: FinanceScope, householdId: String) =
    observeScopedList(scope, householdId, SUB_WISHLIST) { d ->
      FinanceWishlistItem(
        id = d.id,
        userId = d.getString("userId").orEmpty(),
        scope = scope,
        ownerUid = d.getString("ownerUid").orEmpty(),
        createdByUid = d.getString("createdByUid").orEmpty(),
        createdByName = d.getString("createdByName").orEmpty(),
        title = d.getString("title").orEmpty(),
        category = d.getString("category") ?: "Family",
        priceCents = d.getLong("priceCents") ?: 0L,
        savedForGoalCents = d.getLong("savedForGoalCents") ?: 0L,
        durationType = GoalDurationType.fromNameOrDefault(d.getString("durationType")),
        monthlyInstallmentCents = d.getLong("monthlyInstallmentCents") ?: 0L,
        priority = FinancePriority.fromNameOrDefault(d.getString("priority")),
        priorityRank = (d.getLong("priorityRank") ?: 1L).toInt(),
        isSavingsGoal = d.getBoolean("isSavingsGoal") ?: true,
        purchased = d.getBoolean("purchased") ?: false,
        targetDateIso = d.getString("targetDateIso").orEmpty(),
        coolingOffDays = (d.getLong("coolingOffDays") ?: 3L).toInt(),
        linkedFamilyWishlistId = d.getString("linkedFamilyWishlistId").orEmpty(),
        visionImageUri = d.getString("visionImageUri").orEmpty(),
        notes = d.getString("notes").orEmpty(),
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeGoalInstallments(scope: FinanceScope, householdId: String) =
    observeScopedList(scope, householdId, SUB_INSTALLMENTS) { d ->
      GoalInstallment(
        id = d.id,
        userId = d.getString("userId").orEmpty(),
        scope = scope,
        ownerUid = d.getString("ownerUid").orEmpty(),
        createdByUid = d.getString("createdByUid").orEmpty(),
        createdByName = d.getString("createdByName").orEmpty(),
        parentGoalId = d.getString("parentGoalId").orEmpty(),
        parentGoalType = d.getString("parentGoalType") ?: "WISHLIST",
        monthNumber = (d.getLong("monthNumber") ?: 1L).toInt(),
        amountCents = d.getLong("amountCents") ?: 0L,
        paid = d.getBoolean("paid") ?: false,
        dueDateEpochMillis = d.getLong("dueDateEpochMillis"),
        paidDateIso = d.getString("paidDateIso").orEmpty(),
        note = d.getString("note").orEmpty(),
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeReminders(scope: FinanceScope, householdId: String) =
    observeScopedList(scope, householdId, SUB_REMINDERS) { d ->
      ScheduledFinanceReminder(
        id = d.id,
        userId = d.getString("userId").orEmpty(),
        scope = scope,
        ownerUid = d.getString("ownerUid").orEmpty(),
        createdByUid = d.getString("createdByUid").orEmpty(),
        createdByName = d.getString("createdByName").orEmpty(),
        title = d.getString("title").orEmpty(),
        reminderType = ReminderType.fromNameOrDefault(d.getString("reminderType")),
        dueDateEpochMillis = d.getLong("dueDateEpochMillis") ?: System.currentTimeMillis(),
        repeatMonthly = d.getBoolean("repeatMonthly") ?: true,
        amountCents = d.getLong("amountCents"),
        linkedEntityId = d.getString("linkedEntityId"),
        completedThisMonth = d.getBoolean("completedThisMonth") ?: false,
        isEnabled = d.getBoolean("isEnabled") ?: true,
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeMonthlyCheckIns(scope: FinanceScope, householdId: String) =
    observeScopedList(scope, householdId, SUB_CHECKINS) { d ->
      MonthlyCheckIn(
        id = d.id,
        userId = d.getString("userId").orEmpty(),
        scope = scope,
        ownerUid = d.getString("ownerUid").orEmpty(),
        createdByUid = d.getString("createdByUid").orEmpty(),
        createdByName = d.getString("createdByName").orEmpty(),
        monthKey = d.getString("monthKey").orEmpty(),
        cashSnapshotCents = d.getLong("cashSnapshotCents") ?: 0L,
        totalBillsPaidCents = d.getLong("totalBillsPaidCents") ?: 0L,
        totalDebtBalanceCents = d.getLong("totalDebtBalanceCents") ?: 0L,
        totalSavingsCents = d.getLong("totalSavingsCents") ?: 0L,
        grocerySpendSnapshotCents = d.getLong("grocerySpendSnapshotCents") ?: 0L,
        incomeWasConsistent = d.getBoolean("incomeWasConsistent") ?: true,
        stressScore = (d.getLong("stressScore") ?: 2L).toInt(),
        highlights = d.getString("highlights").orEmpty(),
        nextMonthFocus = d.getString("nextMonthFocus").orEmpty(),
        timestampMillis = d.getLong("timestampMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeHomeBankAccounts(householdId: String) =
    observeSharedList(householdId, SUB_HB_ACCOUNTS) { d ->
      HomeBankAccount(
        id = d.id,
        ownerMemberId = d.getString("ownerMemberId").orEmpty(),
        ownerUid = d.getString("ownerUid").orEmpty(),
        ownerName = d.getString("ownerName").orEmpty(),
        accountType = HomeBankAccountType.fromNameOrDefault(d.getString("accountType")),
        title = d.getString("title").orEmpty(),
        balanceCents = d.getLong("balanceCents") ?: 0L,
        pendingHoldCents = d.getLong("pendingHoldCents") ?: 0L,
        targetCents = d.getLong("targetCents"),
        interestApyPercent = d.getDouble("interestApyPercent") ?: 0.0,
        isLocked = d.getBoolean("locked") ?: false,
        colorHex = d.getString("colorHex") ?: "#4F46E5",
        notes = d.getString("notes").orEmpty(),
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeHomeBankTransferRequests(householdId: String) =
    observeSharedList(householdId, SUB_HB_REQUESTS) { d ->
      HomeBankTransferRequest(
        id = d.id,
        requesterMemberId = d.getString("requesterMemberId").orEmpty(),
        requesterUid = d.getString("requesterUid").orEmpty(),
        requesterName = d.getString("requesterName").orEmpty(),
        sourceAccountId = d.getString("sourceAccountId").orEmpty(),
        destinationAccountId = d.getString("destinationAccountId"),
        requestType = TransferRequestType.fromNameOrDefault(d.getString("requestType")),
        amountCents = d.getLong("amountCents") ?: 0L,
        title = d.getString("title").orEmpty(),
        note = d.getString("note").orEmpty(),
        status = TransferRequestStatus.fromNameOrDefault(d.getString("status")),
        payoutMethod = PayoutMethod.fromNameOrDefault(d.getString("payoutMethod")),
        reviewedByUid = d.getString("reviewedByUid"),
        reviewedByName = d.getString("reviewedByName"),
        reviewedAtMillis = d.getLong("reviewedAtMillis"),
        settledAtMillis = d.getLong("settledAtMillis"),
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeHomeBankTransactions(householdId: String) =
    observeSharedList(householdId, SUB_HB_TXS) { d ->
      HomeBankTransaction(
        id = d.id,
        accountId = d.getString("accountId").orEmpty(),
        memberUid = d.getString("memberUid").orEmpty(),
        memberName = d.getString("memberName").orEmpty(),
        direction = HomeBankTxDirection.fromNameOrDefault(d.getString("direction")),
        category = HomeBankTxCategory.fromNameOrDefault(d.getString("category")),
        amountCents = d.getLong("amountCents") ?: 0L,
        runningBalanceCents = d.getLong("runningBalanceCents") ?: 0L,
        counterpartyAccountId = d.getString("counterpartyAccountId"),
        relatedTransferRequestId = d.getString("relatedTransferRequestId"),
        note = d.getString("note").orEmpty(),
        createdByUid = d.getString("createdByUid").orEmpty(),
        createdByName = d.getString("createdByName").orEmpty(),
        createdAtMillis = d.getLong("createdAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeHomeBankRules(householdId: String) =
    observeSharedList(householdId, SUB_HB_RULES) { d ->
      HomeBankRule(
        id = d.id,
        targetMemberId = d.getString("targetMemberId").orEmpty(),
        targetMemberName = d.getString("targetMemberName").orEmpty(),
        ruleType = HomeBankRuleType.fromNameOrDefault(d.getString("ruleType")),
        title = d.getString("title").orEmpty(),
        frequency = AllowanceFrequency.fromNameOrDefault(d.getString("frequency")),
        amountCents = d.getLong("amountCents") ?: 0L,
        spendPercent = (d.getLong("spendPercent") ?: 50L).toInt(),
        savePercent = (d.getLong("savePercent") ?: 35L).toInt(),
        givePercent = (d.getLong("givePercent") ?: 15L).toInt(),
        apyPercent = d.getDouble("apyPercent") ?: 3.0,
        monthlyInterestCapCents = d.getLong("monthlyInterestCapCents") ?: 2_500L,
        autoApproveUnderCents = d.getLong("autoApproveUnderCents") ?: 0L,
        centsPerChorePoint = (d.getLong("centsPerChorePoint") ?: 5L).toInt(),
        lastRunMonthKey = d.getString("lastRunMonthKey").orEmpty(),
        isEnabled = d.getBoolean("enabled") ?: true,
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeFinanceAccessMembers(householdId: String) =
    observeSharedList(householdId, SUB_ACCESS) { d ->
      FinanceAccessMember(
        id = d.id,
        memberUid = d.getString("memberUid") ?: d.id,
        familyMemberId = d.getString("familyMemberId").orEmpty(),
        displayName = d.getString("displayName").orEmpty(),
        email = d.getString("email").orEmpty(),
        role = FinanceAccessRole.fromNameOrDefault(d.getString("role")),
        categoryLabel = d.getString("categoryLabel") ?: "Adult",
        status = d.getString("status") ?: "ACTIVE",
        isHouseholdCreator = d.getBoolean("householdCreator") ?: false,
        customOverrides = d.getBoolean("customOverrides") ?: false,
        canViewHouseholdOverview = d.getBoolean("canViewHouseholdOverview") ?: true,
        canViewBudgetAndBills = d.getBoolean("canViewBudgetAndBills") ?: true,
        canEditBudgetAndBills = d.getBoolean("canEditBudgetAndBills") ?: true,
        canViewMilestonesAndWishlist = d.getBoolean("canViewMilestonesAndWishlist") ?: true,
        canEditMilestonesAndWishlist = d.getBoolean("canEditMilestonesAndWishlist") ?: true,
        canViewAccountsAndCashFlow = d.getBoolean("canViewAccountsAndCashFlow") ?: true,
        canEditAccountsAndCashFlow = d.getBoolean("canEditAccountsAndCashFlow") ?: false,
        canManageHomeBank = d.getBoolean("canManageHomeBank") ?: false,
        canApproveTransfers = d.getBoolean("canApproveTransfers") ?: false,
        canManageFamilyAndRoles = d.getBoolean("canManageFamilyAndRoles") ?: false,
        canUseAiAdvisor = d.getBoolean("canUseAiAdvisor") ?: true,
        hideHouseholdBankBalances = d.getBoolean("hideHouseholdBankBalances") ?: false,
        lockSaveAndGiveJars = d.getBoolean("lockSaveAndGiveJars") ?: false,
        maxTransferRequestCents = d.getLong("maxTransferRequestCents") ?: 5_000L,
        allowancePaused = d.getBoolean("allowancePaused") ?: false,
        updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
      )
    }

  fun observeGovernanceRules(householdId: String): Flow<FinanceGovernanceRules?> {
    val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return flowOf(null)
    if (householdId.isBlank()) return flowOf(null)
    val docRef = sharedCollection(householdId, SUB_GOVERNANCE).document("rules")
    return docRef.snapshots()
      .map { d ->
        if (!d.exists()) return@map null
        FinanceGovernanceRules(
          id = "rules",
          householdDailySpendLimitCents = d.getLong("householdDailySpendLimitCents") ?: 0L,
          singleTransactionAlertCents = d.getLong("singleTransactionAlertCents") ?: 25_000L,
          parentApprovalAboveCents = d.getLong("parentApprovalAboveCents") ?: 2_500L,
          lockHomeBankInterest = d.getBoolean("lockHomeBankInterest") ?: false,
          homeBankInterestMonthlyCapCents = d.getLong("homeBankInterestMonthlyCapCents") ?: 2_500L,
          homeBankTreasuryFloorCents = d.getLong("homeBankTreasuryFloorCents") ?: 10_000L,
          allowAiAdvisor = d.getBoolean("allowAiAdvisor") ?: true,
          allowPushNotifications = d.getBoolean("allowPushNotifications") ?: true,
          merchantRules = FinanceJsonCodec.decodeMerchantRules(d.getString("merchantRulesJson"))
            .ifEmpty { FinanceGovernanceRules.defaultMerchantRules() },
          updatedAtMillis = d.getLong("updatedAtMillis") ?: System.currentTimeMillis()
        )
      }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.GET, docRef.path)
        emit(null)
      }
  }

  // ---- Upserts & Deletes ----
  suspend fun upsertProfile(householdId: String, item: FinancialProfile, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val docId = sanitizeDocId(item.id, "main")
    val ref = scopedCollection(item.scope, uid, householdId, SUB_PROFILES).document(docId)
    val body = mapOf(
      "displayName" to item.displayName.ifBlank { "Family Finances" }.take(100),
      "householdType" to item.householdType.name,
      "accountMode" to item.accountMode.name,
      "monthlyIncomeCents" to item.monthlyIncomeCents.coerceAtLeast(0L),
      "incomeIncludesPartner" to item.incomeIncludesPartner,
      "partnerName" to item.partnerName.take(80),
      "partnerMonthlyIncomeCents" to item.partnerMonthlyIncomeCents.coerceAtLeast(0L),
      "cashReserveCents" to item.cashReserveCents.coerceAtLeast(0L),
      "savingsReserveCents" to item.savingsReserveCents.coerceAtLeast(0L),
      "emergencyTargetMonths" to item.emergencyTargetMonths.coerceIn(1, 60),
      "payDayOfMonth" to item.payDayOfMonth.coerceIn(1, 31),
      "checkInDayOfMonth" to item.checkInDayOfMonth.coerceIn(1, 31),
      "coupleCheckInNotes" to item.coupleCheckInNotes.take(1000),
      "currencyCode" to item.currencyCode.ifBlank { "USD" }.take(6),
      "updatedAtMillis" to item.updatedAtMillis
    )
    upsertDoc(ref, scopeMetaCreate(uid, item.scope, householdId, coMembers) + body, scopeMetaUpdate(uid, item.scope, coMembers) + body)
  }

  suspend fun upsertMoneyLocation(householdId: String, item: MoneyLocation, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = scopedCollection(item.scope, uid, householdId, SUB_LOCATIONS).document(sanitizeDocId(item.id, "loc_${System.currentTimeMillis()}"))
    val body = mapOf(
      "createdByUid" to item.createdByUid.ifBlank { uid }.take(128),
      "createdByName" to item.createdByName.take(80),
      "name" to item.name.ifBlank { "Account" }.take(80),
      "type" to item.type.name,
      "institutionName" to item.institutionName.take(80),
      "last4Digits" to item.last4Digits.take(8),
      "balanceCents" to item.balanceCents,
      "linkedAccountId" to item.linkedAccountId.take(128),
      "annualYieldPercent" to item.annualYieldPercent.coerceIn(0.0, 100.0),
      "storageLocationNote" to item.storageLocationNote.take(160),
      "ownerMemberId" to item.ownerMemberId.take(128),
      "ownerLabel" to item.ownerLabel.ifBlank { "Household" }.take(80),
      "countsTowardHomeBankBacking" to item.countsTowardHomeBankBacking,
      "lastVerifiedAtMillis" to item.lastVerifiedAtMillis,
      "updatedAtMillis" to item.updatedAtMillis
    )
    upsertDoc(ref, scopeMetaCreate(uid, item.scope, householdId, coMembers) + body, scopeMetaUpdate(uid, item.scope, coMembers) + body)
  }

  suspend fun deleteMoneyLocation(scope: FinanceScope, householdId: String, id: String): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    deleteDoc(scopedCollection(scope, uid, householdId, SUB_LOCATIONS).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertRecurringDeposit(householdId: String, item: RecurringDeposit, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = scopedCollection(item.scope, uid, householdId, SUB_DEPOSITS).document(sanitizeDocId(item.id, "dep_${System.currentTimeMillis()}"))
    val body = buildMap<String, Any> {
      put("createdByUid", item.createdByUid.ifBlank { uid }.take(128))
      put("createdByName", item.createdByName.take(80))
      put("title", item.title.ifBlank { "Income Deposit" }.take(100))
      put("targetAccountId", item.targetAccountId.take(128))
      put("amountCents", item.amountCents.coerceAtLeast(0L))
      put("frequency", item.frequency.name)
      put("nextPayDayOfMonth", item.nextPayDayOfMonth.coerceIn(1, 31))
      item.nextPayDateMillis?.let { put("nextPayDateMillis", it) }
      item.lastPostedAtMillis?.let { put("lastPostedAtMillis", it) }
      put("ownerLabel", item.ownerLabel.take(80))
      put("isVariable", item.isVariable)
      put("expectedAmountCents", item.expectedAmountCents.coerceAtLeast(0L))
      put("isEnabled", item.isEnabled)
      put("updatedAtMillis", item.updatedAtMillis)
    }
    upsertDoc(ref, scopeMetaCreate(uid, item.scope, householdId, coMembers) + body, scopeMetaUpdate(uid, item.scope, coMembers) + body)
  }

  suspend fun deleteRecurringDeposit(scope: FinanceScope, householdId: String, id: String): Result<Unit> = suspendRunCatching {
    deleteDoc(scopedCollection(scope, requireUid(), householdId, SUB_DEPOSITS).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertAccountTransaction(householdId: String, item: AccountTransaction, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = scopedCollection(item.scope, uid, householdId, SUB_TRANSACTIONS).document(sanitizeDocId(item.id, "tx_${System.currentTimeMillis()}"))
    val body = buildMap<String, Any> {
      put("createdByUid", item.createdByUid.ifBlank { uid }.take(128))
      put("createdByName", item.createdByName.take(80))
      put("accountId", item.accountId.ifBlank { "general" }.take(128))
      item.counterpartyAccountId?.takeIf { it.isNotBlank() }?.let { put("counterpartyAccountId", it.take(128)) }
      item.creditCardId?.takeIf { it.isNotBlank() }?.let { put("creditCardId", it.take(128)) }
      put("direction", item.direction.name)
      put("category", item.category.name)
      put("amountCents", item.amountCents.coerceAtLeast(1L))
      put("note", item.note.take(500))
      item.linkedEntityId?.takeIf { it.isNotBlank() }?.let { put("linkedEntityId", it.take(128)) }
      put("receiptImageUri", item.receiptImageUri.take(400))
      put("timestampMillis", item.timestampMillis.coerceAtLeast(0L))
    }
    upsertDoc(ref, scopeMetaCreate(uid, item.scope, householdId, coMembers) + body, scopeMetaUpdate(uid, item.scope, coMembers) + body)
  }

  suspend fun deleteAccountTransaction(scope: FinanceScope, householdId: String, id: String): Result<Unit> = suspendRunCatching {
    deleteDoc(scopedCollection(scope, requireUid(), householdId, SUB_TRANSACTIONS).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertRecurringExpense(householdId: String, item: RecurringExpense, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = scopedCollection(item.scope, uid, householdId, SUB_EXPENSES).document(sanitizeDocId(item.id, "exp_${System.currentTimeMillis()}"))
    val body = mapOf(
      "createdByUid" to item.createdByUid.ifBlank { uid }.take(128),
      "createdByName" to item.createdByName.take(80),
      "name" to item.name.ifBlank { "Bill" }.take(100),
      "category" to item.category.name,
      "ownershipScope" to item.ownershipScope.name,
      "amountCents" to item.amountCents.coerceAtLeast(0L),
      "dueDayOfMonth" to item.dueDayOfMonth.coerceIn(1, 31),
      "isAutoPay" to item.isAutoPay,
      "isSubscription" to item.isSubscription,
      "paidThisMonth" to item.paidThisMonth,
      "lastPaidDateIso" to item.lastPaidDateIso.take(32),
      "notes" to item.notes.take(500),
      "updatedAtMillis" to item.updatedAtMillis
    )
    upsertDoc(ref, scopeMetaCreate(uid, item.scope, householdId, coMembers) + body, scopeMetaUpdate(uid, item.scope, coMembers) + body)
  }

  suspend fun deleteRecurringExpense(scope: FinanceScope, householdId: String, id: String): Result<Unit> = suspendRunCatching {
    deleteDoc(scopedCollection(scope, requireUid(), householdId, SUB_EXPENSES).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertCreditCard(householdId: String, item: CreditCardAccount, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = scopedCollection(item.scope, uid, householdId, SUB_CREDIT_CARDS).document(sanitizeDocId(item.id, "cc_${System.currentTimeMillis()}"))
    val body = mapOf(
      "createdByUid" to item.createdByUid.ifBlank { uid }.take(128),
      "createdByName" to item.createdByName.take(80),
      "nickname" to item.nickname.ifBlank { "Card" }.take(80),
      "issuer" to item.issuer.take(80),
      "statementBalanceCents" to item.statementBalanceCents.coerceAtLeast(0L),
      "creditLimitCents" to item.creditLimitCents.coerceAtLeast(0L),
      "aprPercent" to item.aprPercent.coerceIn(0.0, 100.0),
      "minimumPaymentCents" to item.minimumPaymentCents.coerceAtLeast(0L),
      "plannedMonthlyPaymentCents" to item.plannedMonthlyPaymentCents.coerceAtLeast(0L),
      "dueDayOfMonth" to item.dueDayOfMonth.coerceIn(1, 31),
      "autopayEnabled" to item.autopayEnabled,
      "updatedAtMillis" to item.updatedAtMillis
    )
    upsertDoc(ref, scopeMetaCreate(uid, item.scope, householdId, coMembers) + body, scopeMetaUpdate(uid, item.scope, coMembers) + body)
  }

  suspend fun deleteCreditCard(scope: FinanceScope, householdId: String, id: String): Result<Unit> = suspendRunCatching {
    deleteDoc(scopedCollection(scope, requireUid(), householdId, SUB_CREDIT_CARDS).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertMilestone(householdId: String, item: CoupleMilestone, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = scopedCollection(item.scope, uid, householdId, SUB_MILESTONES).document(sanitizeDocId(item.id, "ms_${System.currentTimeMillis()}"))
    val body = buildMap<String, Any> {
      put("createdByUid", item.createdByUid.ifBlank { uid }.take(128))
      put("createdByName", item.createdByName.take(80))
      put("type", item.type.name)
      put("title", item.title.ifBlank { "Milestone" }.take(100))
      put("targetAmountCents", item.targetAmountCents.coerceAtLeast(0L))
      put("savedSoFarCents", item.savedSoFarCents.coerceAtLeast(0L))
      put("monthlyContributionCents", item.monthlyContributionCents.coerceAtLeast(0L))
      put("expectedAnnualReturnPercent", item.expectedAnnualReturnPercent.coerceIn(0.0, 100.0))
      item.targetDateEpochMillis?.let { put("targetDateEpochMillis", it) }
      put("priorityRank", item.priorityRank.coerceIn(1, 500))
      put("visionImageUri", item.visionImageUri.take(400))
      put("notes", item.notes.take(600))
      put("updatedAtMillis", item.updatedAtMillis)
    }
    upsertDoc(ref, scopeMetaCreate(uid, item.scope, householdId, coMembers) + body, scopeMetaUpdate(uid, item.scope, coMembers) + body)
  }

  suspend fun deleteMilestone(scope: FinanceScope, householdId: String, id: String): Result<Unit> = suspendRunCatching {
    deleteDoc(scopedCollection(scope, requireUid(), householdId, SUB_MILESTONES).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertFinanceWishlistItem(householdId: String, item: FinanceWishlistItem, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = scopedCollection(item.scope, uid, householdId, SUB_WISHLIST).document(sanitizeDocId(item.id, "fgoal_${System.currentTimeMillis()}"))
    val body = mapOf(
      "createdByUid" to item.createdByUid.ifBlank { uid }.take(128),
      "createdByName" to item.createdByName.take(80),
      "title" to item.title.ifBlank { "Goal" }.take(120),
      "category" to item.category.take(60),
      "priceCents" to item.priceCents.coerceAtLeast(0L),
      "savedForGoalCents" to item.savedForGoalCents.coerceAtLeast(0L),
      "durationType" to item.durationType.name,
      "monthlyInstallmentCents" to item.monthlyInstallmentCents.coerceAtLeast(0L),
      "priority" to item.priority.name,
      "priorityRank" to item.priorityRank.coerceIn(1, 500),
      "isSavingsGoal" to item.isSavingsGoal,
      "purchased" to item.purchased,
      "targetDateIso" to item.targetDateIso.take(32),
      "coolingOffDays" to item.coolingOffDays.coerceIn(0, 365),
      "linkedFamilyWishlistId" to item.linkedFamilyWishlistId.take(128),
      "visionImageUri" to item.visionImageUri.take(400),
      "notes" to item.notes.take(600),
      "updatedAtMillis" to item.updatedAtMillis
    )
    upsertDoc(ref, scopeMetaCreate(uid, item.scope, householdId, coMembers) + body, scopeMetaUpdate(uid, item.scope, coMembers) + body)
  }

  suspend fun deleteFinanceWishlistItem(scope: FinanceScope, householdId: String, id: String): Result<Unit> = suspendRunCatching {
    deleteDoc(scopedCollection(scope, requireUid(), householdId, SUB_WISHLIST).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertGoalInstallment(householdId: String, item: GoalInstallment, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = scopedCollection(item.scope, uid, householdId, SUB_INSTALLMENTS).document(sanitizeDocId(item.id, "inst_${System.currentTimeMillis()}"))
    val body = buildMap<String, Any> {
      put("createdByUid", item.createdByUid.ifBlank { uid }.take(128))
      put("createdByName", item.createdByName.take(80))
      put("parentGoalId", item.parentGoalId.ifBlank { "goal" }.take(128))
      put("parentGoalType", item.parentGoalType.ifBlank { "WISHLIST" })
      put("monthNumber", item.monthNumber.coerceIn(1, 600))
      put("amountCents", item.amountCents.coerceAtLeast(0L))
      put("paid", item.paid)
      item.dueDateEpochMillis?.let { put("dueDateEpochMillis", it) }
      put("paidDateIso", item.paidDateIso.take(32))
      put("note", item.note.take(300))
      put("updatedAtMillis", item.updatedAtMillis)
    }
    upsertDoc(ref, scopeMetaCreate(uid, item.scope, householdId, coMembers) + body, scopeMetaUpdate(uid, item.scope, coMembers) + body)
  }

  suspend fun deleteGoalInstallment(scope: FinanceScope, householdId: String, id: String): Result<Unit> = suspendRunCatching {
    deleteDoc(scopedCollection(scope, requireUid(), householdId, SUB_INSTALLMENTS).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertReminder(householdId: String, item: ScheduledFinanceReminder, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = scopedCollection(item.scope, uid, householdId, SUB_REMINDERS).document(sanitizeDocId(item.id, "frem_${System.currentTimeMillis()}"))
    val body = buildMap<String, Any> {
      put("createdByUid", item.createdByUid.ifBlank { uid }.take(128))
      put("createdByName", item.createdByName.take(80))
      put("title", item.title.ifBlank { "Reminder" }.take(120))
      put("reminderType", item.reminderType.name)
      put("dueDateEpochMillis", item.dueDateEpochMillis.coerceAtLeast(0L))
      put("repeatMonthly", item.repeatMonthly)
      item.amountCents?.let { put("amountCents", it) }
      item.linkedEntityId?.takeIf { it.isNotBlank() }?.let { put("linkedEntityId", it.take(128)) }
      put("completedThisMonth", item.completedThisMonth)
      put("isEnabled", item.isEnabled)
      put("updatedAtMillis", item.updatedAtMillis)
    }
    upsertDoc(ref, scopeMetaCreate(uid, item.scope, householdId, coMembers) + body, scopeMetaUpdate(uid, item.scope, coMembers) + body)
  }

  suspend fun deleteReminder(scope: FinanceScope, householdId: String, id: String): Result<Unit> = suspendRunCatching {
    deleteDoc(scopedCollection(scope, requireUid(), householdId, SUB_REMINDERS).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertMonthlyCheckIn(householdId: String, item: MonthlyCheckIn, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = scopedCollection(item.scope, uid, householdId, SUB_CHECKINS).document(sanitizeDocId(item.id, "fchk_${System.currentTimeMillis()}"))
    val body = mapOf(
      "createdByUid" to item.createdByUid.ifBlank { uid }.take(128),
      "createdByName" to item.createdByName.take(80),
      "monthKey" to item.monthKey.ifBlank { "2026-12" }.take(12),
      "cashSnapshotCents" to item.cashSnapshotCents,
      "totalBillsPaidCents" to item.totalBillsPaidCents,
      "totalDebtBalanceCents" to item.totalDebtBalanceCents,
      "totalSavingsCents" to item.totalSavingsCents,
      "grocerySpendSnapshotCents" to item.grocerySpendSnapshotCents,
      "incomeWasConsistent" to item.incomeWasConsistent,
      "stressScore" to item.stressScore.coerceIn(1, 5),
      "highlights" to item.highlights.take(1000),
      "nextMonthFocus" to item.nextMonthFocus.take(1000),
      "timestampMillis" to item.timestampMillis.coerceAtLeast(0L)
    )
    upsertDoc(ref, scopeMetaCreate(uid, item.scope, householdId, coMembers) + body, scopeMetaUpdate(uid, item.scope, coMembers) + body)
  }

  suspend fun deleteMonthlyCheckIn(scope: FinanceScope, householdId: String, id: String): Result<Unit> = suspendRunCatching {
    deleteDoc(scopedCollection(scope, requireUid(), householdId, SUB_CHECKINS).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertHomeBankAccount(householdId: String, item: HomeBankAccount, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = sharedCollection(householdId, SUB_HB_ACCOUNTS).document(sanitizeDocId(item.id, "hba_${System.currentTimeMillis()}"))
    val body = buildMap<String, Any> {
      put("ownerMemberId", item.ownerMemberId.ifBlank { "household" }.take(128))
      put("ownerUid", item.ownerUid.take(128))
      put("ownerName", item.ownerName.ifBlank { "Family Member" }.take(80))
      put("accountType", item.accountType.name)
      put("title", item.title.ifBlank { "Jar" }.take(80))
      put("balanceCents", item.balanceCents)
      put("pendingHoldCents", item.pendingHoldCents.coerceAtLeast(0L))
      item.targetCents?.let { put("targetCents", it) }
      put("interestApyPercent", item.interestApyPercent.coerceIn(0.0, 25.0))
      put("locked", item.isLocked)
      put("colorHex", item.colorHex.ifBlank { "#4F46E5" }.take(16))
      put("notes", item.notes.take(400))
      put("updatedAtMillis", item.updatedAtMillis)
    }
    upsertDoc(ref, sharedMetaCreate(uid, householdId, coMembers) + body, mapOf("memberUids" to normalizedMembers(uid, coMembers), "updatedAt" to FieldValue.serverTimestamp()) + body)
  }

  suspend fun deleteHomeBankAccount(householdId: String, id: String): Result<Unit> = suspendRunCatching {
    requireUid()
    deleteDoc(sharedCollection(householdId, SUB_HB_ACCOUNTS).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertHomeBankTransferRequest(householdId: String, item: HomeBankTransferRequest, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = sharedCollection(householdId, SUB_HB_REQUESTS).document(sanitizeDocId(item.id, "hbreq_${System.currentTimeMillis()}"))
    val body = buildMap<String, Any> {
      put("requesterMemberId", item.requesterMemberId.ifBlank { "mem_1" }.take(128))
      put("requesterUid", item.requesterUid.ifBlank { uid }.take(128))
      put("requesterName", item.requesterName.ifBlank { "Member" }.take(80))
      put("sourceAccountId", item.sourceAccountId.ifBlank { "hb_spend" }.take(128))
      item.destinationAccountId?.takeIf { it.isNotBlank() }?.let { put("destinationAccountId", it.take(128)) }
      put("requestType", item.requestType.name)
      put("amountCents", item.amountCents.coerceAtLeast(1L))
      put("title", item.title.ifBlank { "Transfer Request" }.take(120))
      put("note", item.note.take(500))
      put("status", item.status.name)
      put("payoutMethod", item.payoutMethod.name)
      item.reviewedByUid?.takeIf { it.isNotBlank() }?.let { put("reviewedByUid", it.take(128)) }
      item.reviewedByName?.takeIf { it.isNotBlank() }?.let { put("reviewedByName", it.take(80)) }
      item.reviewedAtMillis?.let { put("reviewedAtMillis", it) }
      item.settledAtMillis?.let { put("settledAtMillis", it) }
      put("updatedAtMillis", item.updatedAtMillis)
    }
    upsertDoc(ref, sharedMetaCreate(uid, householdId, coMembers) + body, mapOf("memberUids" to normalizedMembers(uid, coMembers), "updatedAt" to FieldValue.serverTimestamp()) + body)
  }

  suspend fun upsertHomeBankTransaction(householdId: String, item: HomeBankTransaction, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = sharedCollection(householdId, SUB_HB_TXS).document(sanitizeDocId(item.id, "hbtx_${System.currentTimeMillis()}"))
    val cached = suspendRunCatching { ref.get(Source.CACHE).await() }.getOrNull()
    if (knownDocPaths.contains(ref.path) || (cached != null && cached.exists())) {
      return@suspendRunCatching // Strictly immutable ledger
    }
    val payload = buildMap<String, Any> {
      put("userId", uid)
      put("householdId", householdId)
      put("memberUids", normalizedMembers(uid, coMembers))
      put("createdAt", FieldValue.serverTimestamp())
      put("accountId", item.accountId.ifBlank { "hb" }.take(128))
      put("memberUid", item.memberUid.take(128))
      put("memberName", item.memberName.take(80))
      put("direction", item.direction.name)
      put("category", item.category.name)
      put("amountCents", item.amountCents.coerceAtLeast(1L))
      put("runningBalanceCents", item.runningBalanceCents)
      item.counterpartyAccountId?.takeIf { it.isNotBlank() }?.let { put("counterpartyAccountId", it.take(128)) }
      item.relatedTransferRequestId?.takeIf { it.isNotBlank() }?.let { put("relatedTransferRequestId", it.take(128)) }
      put("note", item.note.take(500))
      put("createdByUid", item.createdByUid.ifBlank { uid }.take(128))
      put("createdByName", item.createdByName.ifBlank { "Member" }.take(80))
      put("createdAtMillis", item.createdAtMillis.coerceAtLeast(0L))
    }
    try {
      ref.set(payload).await()
      knownDocPaths.add(ref.path)
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        handleFirestoreError(e, OperationType.CREATE, ref.path)
        throw e
      }
      knownDocPaths.add(ref.path)
    }
  }

  suspend fun upsertHomeBankRule(householdId: String, item: HomeBankRule, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = sharedCollection(householdId, SUB_HB_RULES).document(sanitizeDocId(item.id, "hbr_${System.currentTimeMillis()}"))
    val body = mapOf(
      "targetMemberId" to item.targetMemberId.ifBlank { "mem_1" }.take(128),
      "targetMemberName" to item.targetMemberName.ifBlank { "Member" }.take(80),
      "ruleType" to item.ruleType.name,
      "title" to item.title.ifBlank { "Home Bank Rule" }.take(100),
      "frequency" to item.frequency.name,
      "amountCents" to item.amountCents.coerceAtLeast(0L),
      "spendPercent" to item.spendPercent.coerceIn(0, 100),
      "savePercent" to item.savePercent.coerceIn(0, 100),
      "givePercent" to item.givePercent.coerceIn(0, 100),
      "apyPercent" to item.apyPercent.coerceIn(0.0, 25.0),
      "monthlyInterestCapCents" to item.monthlyInterestCapCents.coerceAtLeast(0L),
      "autoApproveUnderCents" to item.autoApproveUnderCents.coerceAtLeast(0L),
      "centsPerChorePoint" to item.centsPerChorePoint.coerceIn(0, 10_000),
      "lastRunMonthKey" to item.lastRunMonthKey.take(12),
      "enabled" to item.isEnabled,
      "updatedAtMillis" to item.updatedAtMillis
    )
    upsertDoc(ref, sharedMetaCreate(uid, householdId, coMembers) + body, mapOf("memberUids" to normalizedMembers(uid, coMembers), "updatedAt" to FieldValue.serverTimestamp()) + body)
  }

  suspend fun deleteHomeBankRule(householdId: String, id: String): Result<Unit> = suspendRunCatching {
    requireUid()
    deleteDoc(sharedCollection(householdId, SUB_HB_RULES).document(sanitizeDocId(id, id)))
  }

  suspend fun upsertFinanceAccessMember(householdId: String, item: FinanceAccessMember, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val docUid = sanitizeDocId(item.memberUid.ifBlank { item.id }, uid)
    val ref = sharedCollection(householdId, SUB_ACCESS).document(docUid)
    val body = mapOf(
      "memberUid" to docUid,
      "familyMemberId" to item.familyMemberId.take(128),
      "displayName" to item.displayName.ifBlank { "Member" }.take(80),
      "email" to item.email.take(160),
      "role" to item.role.name,
      "categoryLabel" to item.categoryLabel.take(40),
      "status" to item.status,
      "householdCreator" to item.isHouseholdCreator,
      "customOverrides" to item.customOverrides,
      "canViewHouseholdOverview" to item.canViewHouseholdOverview,
      "canViewBudgetAndBills" to item.canViewBudgetAndBills,
      "canEditBudgetAndBills" to item.canEditBudgetAndBills,
      "canViewMilestonesAndWishlist" to item.canViewMilestonesAndWishlist,
      "canEditMilestonesAndWishlist" to item.canEditMilestonesAndWishlist,
      "canViewAccountsAndCashFlow" to item.canViewAccountsAndCashFlow,
      "canEditAccountsAndCashFlow" to item.canEditAccountsAndCashFlow,
      "canManageHomeBank" to item.canManageHomeBank,
      "canApproveTransfers" to item.canApproveTransfers,
      "canManageFamilyAndRoles" to item.canManageFamilyAndRoles,
      "canUseAiAdvisor" to item.canUseAiAdvisor,
      "hideHouseholdBankBalances" to item.hideHouseholdBankBalances,
      "lockSaveAndGiveJars" to item.lockSaveAndGiveJars,
      "maxTransferRequestCents" to item.maxTransferRequestCents.coerceAtLeast(0L),
      "allowancePaused" to item.allowancePaused,
      "updatedAtMillis" to item.updatedAtMillis
    )
    upsertDoc(ref, sharedMetaCreate(uid, householdId, coMembers) + body, mapOf("memberUids" to normalizedMembers(uid, coMembers), "updatedAt" to FieldValue.serverTimestamp()) + body)
  }

  suspend fun upsertGovernanceRules(householdId: String, rules: FinanceGovernanceRules, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = sharedCollection(householdId, SUB_GOVERNANCE).document("rules")
    val body = mapOf(
      "householdDailySpendLimitCents" to rules.householdDailySpendLimitCents.coerceAtLeast(0L),
      "singleTransactionAlertCents" to rules.singleTransactionAlertCents.coerceAtLeast(0L),
      "parentApprovalAboveCents" to rules.parentApprovalAboveCents.coerceAtLeast(0L),
      "lockHomeBankInterest" to rules.lockHomeBankInterest,
      "homeBankInterestMonthlyCapCents" to rules.homeBankInterestMonthlyCapCents.coerceAtLeast(0L),
      "homeBankTreasuryFloorCents" to rules.homeBankTreasuryFloorCents.coerceAtLeast(0L),
      "allowAiAdvisor" to rules.allowAiAdvisor,
      "allowPushNotifications" to rules.allowPushNotifications,
      "merchantRulesJson" to FinanceJsonCodec.encodeMerchantRules(rules.merchantRules).take(4000),
      "updatedAtMillis" to rules.updatedAtMillis
    )
    upsertDoc(ref, sharedMetaCreate(uid, householdId, coMembers) + body, mapOf("memberUids" to normalizedMembers(uid, coMembers), "updatedAt" to FieldValue.serverTimestamp()) + body)
  }

  suspend fun upsertGovernanceSecurity(householdId: String, sec: FinanceGovernanceSecurity, coMembers: List<String>): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val ref = sharedCollection(householdId, SUB_GOVERNANCE).document("security")
    val body = mapOf(
      "blockedMemberUids" to sec.blockedMemberUids.distinct().take(20),
      "requireAdminConfirmationForLargeTransfer" to sec.requireAdminConfirmationForLargeTransfer,
      "auditExportEnabled" to sec.auditExportEnabled,
      "updatedAtMillis" to sec.updatedAtMillis
    )
    upsertDoc(ref, sharedMetaCreate(uid, householdId, coMembers) + body, mapOf("memberUids" to normalizedMembers(uid, coMembers), "updatedAt" to FieldValue.serverTimestamp()) + body)
  }

  /**
   * Atomic Firestore transaction settling/declining a two-phase Home Bank transfer request and
   * appending double-entry ledger entries when moved to [TransferRequestStatus.SETTLED].
   */
  suspend fun settleTransferRequestAtomically(
    householdId: String,
    request: HomeBankTransferRequest,
    newStatus: TransferRequestStatus,
    reviewerName: String,
    coMembers: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUid()
    val now = System.currentTimeMillis()
    val members = normalizedMembers(uid, coMembers)
    val reqRef = sharedCollection(householdId, SUB_HB_REQUESTS).document(sanitizeDocId(request.id, request.id))
    val srcRef = sharedCollection(householdId, SUB_HB_ACCOUNTS).document(sanitizeDocId(request.sourceAccountId, request.sourceAccountId))
    val dstRef = request.destinationAccountId?.takeIf { it.isNotBlank() }?.let {
      sharedCollection(householdId, SUB_HB_ACCOUNTS).document(sanitizeDocId(it, it))
    }

    firestore.runTransaction { tx ->
      val srcSnap = tx.get(srcRef)
      val dstSnap = dstRef?.let { tx.get(it) }
      val currentHold = srcSnap.getLong("pendingHoldCents") ?: 0L
      val currentBal = srcSnap.getLong("balanceCents") ?: 0L
      val amt = request.amountCents.coerceAtLeast(1L)

      val reqUpdate = buildMap<String, Any> {
        put("status", newStatus.name)
        put("reviewedByUid", uid)
        put("reviewedByName", reviewerName.take(80))
        put("reviewedAtMillis", request.reviewedAtMillis ?: now)
        if (newStatus == TransferRequestStatus.SETTLED) put("settledAtMillis", now)
        put("updatedAtMillis", now)
        put("updatedAt", FieldValue.serverTimestamp())
      }
      tx.update(reqRef, reqUpdate)

      when (newStatus) {
        TransferRequestStatus.DECLINED, TransferRequestStatus.CANCELLED -> {
          if (srcSnap.exists()) {
            tx.update(
              srcRef,
              mapOf(
                "pendingHoldCents" to (currentHold - amt).coerceAtLeast(0L),
                "updatedAtMillis" to now,
                "updatedAt" to FieldValue.serverTimestamp()
              )
            )
          }
        }
        TransferRequestStatus.SETTLED -> {
          if (srcSnap.exists()) {
            val nextBal = currentBal - amt
            val nextHold = (currentHold - amt).coerceAtLeast(0L)
            tx.update(
              srcRef,
              mapOf(
                "balanceCents" to nextBal,
                "pendingHoldCents" to nextHold,
                "updatedAtMillis" to now,
                "updatedAt" to FieldValue.serverTimestamp()
              )
            )
            val debitTxRef = sharedCollection(householdId, SUB_HB_TXS).document("hbtx_d_${UUID.randomUUID().toString().take(8)}")
            tx.set(
              debitTxRef,
              buildMap<String, Any> {
                put("userId", uid)
                put("householdId", householdId)
                put("memberUids", members)
                put("createdAt", FieldValue.serverTimestamp())
                put("accountId", srcRef.id)
                put("memberUid", request.requesterUid)
                put("memberName", request.requesterName)
                put("direction", HomeBankTxDirection.DEBIT.name)
                put("category", when (request.requestType) {
                  TransferRequestType.INTERNAL_TRANSFER -> HomeBankTxCategory.JAR_TRANSFER.name
                  TransferRequestType.GOAL_CONTRIBUTION -> HomeBankTxCategory.GOAL_CONTRIBUTION.name
                  TransferRequestType.LOAN_REPAYMENT -> HomeBankTxCategory.LOAN_REPAYMENT.name
                  else -> HomeBankTxCategory.SPEND_PAYOUT.name
                })
                put("amountCents", amt)
                put("runningBalanceCents", nextBal)
                if (dstRef != null) put("counterpartyAccountId", dstRef.id)
                put("relatedTransferRequestId", reqRef.id)
                put("note", "${request.title} • ${request.payoutMethod.label}".take(500))
                put("createdByUid", uid)
                put("createdByName", reviewerName.ifBlank { "Parent" }.take(80))
                put("createdAtMillis", now)
              }
            )
          }
          if (dstRef != null && dstSnap != null && dstSnap.exists()) {
            val dstBal = (dstSnap.getLong("balanceCents") ?: 0L) + amt
            tx.update(
              dstRef,
              mapOf(
                "balanceCents" to dstBal,
                "updatedAtMillis" to now,
                "updatedAt" to FieldValue.serverTimestamp()
              )
            )
            val creditTxRef = sharedCollection(householdId, SUB_HB_TXS).document("hbtx_c_${UUID.randomUUID().toString().take(8)}")
            tx.set(
              creditTxRef,
              mapOf(
                "userId" to uid,
                "householdId" to householdId,
                "memberUids" to members,
                "createdAt" to FieldValue.serverTimestamp(),
                "accountId" to dstRef.id,
                "memberUid" to (dstSnap.getString("ownerUid") ?: request.requesterUid),
                "memberName" to (dstSnap.getString("ownerName") ?: request.requesterName),
                "direction" to HomeBankTxDirection.CREDIT.name,
                "category" to HomeBankTxCategory.JAR_TRANSFER.name,
                "amountCents" to amt,
                "runningBalanceCents" to dstBal,
                "counterpartyAccountId" to srcRef.id,
                "relatedTransferRequestId" to reqRef.id,
                "note" to "Transfer from ${srcSnap.getString("title").orEmpty()}: ${request.title}".take(500),
                "createdByUid" to uid,
                "createdByName" to reviewerName.ifBlank { "Parent" }.take(80),
                "createdAtMillis" to now
              )
            )
          }
        }
        else -> Unit
      }
    }.await()
  }
}
