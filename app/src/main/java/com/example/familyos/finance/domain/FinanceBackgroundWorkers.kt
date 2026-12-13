package com.example.familyos.finance.domain

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.data.repository.FinanceRepository
import com.example.familyos.data.sync.SupabaseSyncEngine
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.QuietHoursEvaluator
import com.example.familyos.model.FinanceScope
import com.example.familyos.widget.FinanceWidgetUpdater
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Play-policy-compliant background WorkManager worker that evaluates upcoming Finance bills,
 * credit card due dates, and custom scheduled Finance reminders without foreground services.
 * Respects FamilyOS Quiet Hours, budget/finance alert preferences, and refreshes all 4 Finance widgets.
 */
class FinanceBillReminderWorker(
  appContext: Context,
  params: WorkerParameters
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    return runCatching {
      val context = applicationContext
      FamilyNotificationHelper.ensureNotificationChannels(context)
      FinanceWidgetUpdater.refreshAll(context)

      val settingsStorage = SettingsStorageManager(context)
      val bundle = settingsStorage.getCurrentBundle()
      val reminderSettings = bundle.reminderSettings
      val devicePrefs = bundle.deviceNotificationPrefs

      if (!FamilyNotificationHelper.hasNotificationPermission(context)) {
        return@runCatching Result.success()
      }

      val nowMillis = System.currentTimeMillis()
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
      val snoozedUntil = prefs.getLong(KEY_SNOOZED_UNTIL_MILLIS, 0L)
      if (nowMillis < snoozedUntil || prefs.getString(KEY_LAST_ALERT_DATE, "") == todayIso) {
        return@runCatching Result.success()
      }

      val db = AppDatabase.getDatabase(context)
      val repo = FinanceRepository(db)
      val profiles = repo.getProfilesSnapshot().filter { it.scope == FinanceScope.FAMILY_SHARED }
      val profile = profiles.firstOrNull()
      val currencyCode = profile?.currencyCode?.ifBlank { "USD" } ?: "USD"
      val locations = repo.getMoneyLocationsSnapshot().filter { it.scope == FinanceScope.FAMILY_SHARED }
      val deposits = repo.getRecurringDepositsSnapshot().filter { it.scope == FinanceScope.FAMILY_SHARED }
      val expenses = repo.getRecurringExpensesSnapshot().filter { it.scope == FinanceScope.FAMILY_SHARED }
      val cards = repo.getCreditCardsSnapshot().filter { it.scope == FinanceScope.FAMILY_SHARED }
      val milestones = repo.getMilestonesSnapshot().filter { it.scope == FinanceScope.FAMILY_SHARED }
      val homeBankAccounts = repo.getHomeBankAccountsSnapshot()
      val pendingTransfers = repo.getHomeBankTransferRequestsSnapshot()
        .filter { it.status == com.example.familyos.model.TransferRequestStatus.PENDING_REAL_ACTION }
      val govRules = repo.getGovernanceRulesSnapshot()

      var postedAny = false
      val todayDom = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
      val leadDays = devicePrefs.billDueLeadDays.coerceIn(1, 14)

      // 1. Finance Bills & Credit Cards (respects billDueLeadDays + quiet hours)
      if (reminderSettings.budgetAlertsEnabled && devicePrefs.financeBillsAlertsEnabled) {
        val billDecision = QuietHoursEvaluator.evaluateDeliveryForSpace(
          nowMillis = nowMillis,
          prefs = devicePrefs,
          spaceKey = com.example.familyos.model.NotificationSpaceKey.FINANCE,
          isUrgent = false
        )
        if (billDecision is com.example.familyos.domain.DeliveryDecision.DeliverNow) {
          val dueSoonBills = expenses.filter { exp ->
            !exp.paidThisMonth && (exp.dueDayOfMonth - todayDom) in 0..leadDays
          }
          val dueSoonCards = cards.filter { card ->
            card.statementBalanceCents > 0L && (card.dueDayOfMonth - todayDom) in 0..leadDays
          }
          if (dueSoonBills.isNotEmpty() || dueSoonCards.isNotEmpty()) {
            val totalCents = dueSoonBills.sumOf { it.amountCents } +
              dueSoonCards.sumOf { maxOf(it.plannedMonthlyPaymentCents, it.minimumPaymentCents) }
            val totalFormatted = FinanceCalculationEngine.formatCurrencyCents(totalCents, currencyCode)
            val count = dueSoonBills.size + dueSoonCards.size
            val firstBill = dueSoonBills.firstOrNull()
            val firstTitle = firstBill?.name ?: dueSoonCards.firstOrNull()?.nickname ?: "Scheduled bill"
            val posted = FamilyNotificationHelper.postFinanceBillNotification(
              context = context,
              title = "$count Finance Bill${if (count == 1) "" else "s"} Due Within ${leadDays}d ($totalFormatted)",
              body = "Next up: $firstTitle. Tap Mark Paid from the shade or review Bills & Cards.",
              billId = if (dueSoonBills.size == 1 && dueSoonCards.isEmpty()) firstBill?.id.orEmpty() else "",
              deepLinkUri = "familyos://finance_bills",
              snoozeMinutes = devicePrefs.defaultSnoozeMinutes
            )
            if (posted) postedAny = true
          }
        }
      }

      // 2. Pending Home Bank Approvals
      if (devicePrefs.homeBankAlertsEnabled && pendingTransfers.isNotEmpty()) {
        val hbDecision = QuietHoursEvaluator.evaluateDeliveryForSpace(
          nowMillis = nowMillis,
          prefs = devicePrefs,
          spaceKey = com.example.familyos.model.NotificationSpaceKey.HOME_BANK,
          isUrgent = false
        )
        if (hbDecision is com.example.familyos.domain.DeliveryDecision.DeliverNow) {
          val firstReq = pendingTransfers.first()
          val amt = FinanceCalculationEngine.formatCurrencyCents(firstReq.amountCents, currencyCode)
          val posted = FamilyNotificationHelper.postHomeBankTransferApprovalNotification(
            context = context,
            transferRequestId = if (pendingTransfers.size == 1) firstReq.id else "",
            title = if (pendingTransfers.size == 1) {
              "Approve ${firstReq.requesterName}'s Transfer ($amt)"
            } else {
              "${pendingTransfers.size} Home Bank Transfers Awaiting Approval"
            },
            body = firstReq.title.ifBlank { "Pocket-money transfer request awaiting parent approval." },
            snoozeMinutes = devicePrefs.defaultSnoozeMinutes
          )
          if (posted) postedAny = true
        }
      }

      // 3. Proactive Finance Foresight Early Warnings (Cash Crunch, Bill Spikes, Runway)
      if (devicePrefs.financeForesightAlertsEnabled) {
        val summary = FinanceCalculationEngine.computeCashFlowSummary(
          profile = profile,
          locations = locations,
          deposits = deposits,
          expenses = expenses,
          creditCards = cards,
          milestones = milestones,
          foodBudget = bundle.foodBudget,
          purchasedGroceriesThisMonthCents = 0L,
          annualGiftBudgetCents = bundle.foodBudget.annualGiftBudgetCents.toLong()
        )
        val backingAudit = FinanceCalculationEngine.auditHomeBankBacking(locations, homeBankAccounts, govRules)
        val (_, warnings) = FinanceForesightEngine.compute90DayCashRadar(
          summary = summary,
          deposits = deposits,
          expenses = expenses,
          creditCards = cards,
          backingAudit = backingAudit,
          prefs = devicePrefs,
          currencyCode = currencyCode,
          nowMillis = nowMillis
        )
        val topWarning = warnings.firstOrNull()
        if (topWarning != null) {
          val isCritical = topWarning.severity == FinanceAlertSeverity.CRITICAL
          val decision = QuietHoursEvaluator.evaluateDeliveryForSpace(
            nowMillis = nowMillis,
            prefs = devicePrefs,
            spaceKey = com.example.familyos.model.NotificationSpaceKey.FINANCE_FORESIGHT,
            isUrgent = isCritical
          )
          if (decision is com.example.familyos.domain.DeliveryDecision.DeliverNow) {
            val posted = FamilyNotificationHelper.postFinanceForesightWarningNotification(
              context = context,
              warningId = topWarning.id,
              title = "Foresight: ${topWarning.title}",
              body = topWarning.detail,
              isCritical = isCritical,
              snoozeMinutes = devicePrefs.defaultSnoozeMinutes
            )
            if (posted) postedAny = true
          }
        }
      }

      if (postedAny) {
        prefs.edit().putString(KEY_LAST_ALERT_DATE, todayIso).apply()
      }

      Result.success()
    }.getOrElse {
      Result.retry()
    }
  }

  companion object {
    const val UNIQUE_PERIODIC_WORK_NAME = "familyos_finance_bill_reminders_periodic"
    const val PREFS_NAME = "familyos_finance_worker_prefs"
    const val KEY_LAST_ALERT_DATE = "last_finance_alert_date"
    const val KEY_SNOOZED_UNTIL_MILLIS = "finance_reminders_snoozed_until"
  }
}

/**
 * Connected-network WorkManager worker that drains pending Finance & Home Bank outbox sync
 * items directly to Supabase PostgreSQL via [SupabaseSyncEngine] and refreshes all 4 Finance widgets.
 */
class FinanceCloudSyncWorker(
  appContext: Context,
  params: WorkerParameters
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    return runCatching {
      val syncEngine = SupabaseSyncEngine(applicationContext)
      syncEngine.drainQueueToSupabase()
      FinanceWidgetUpdater.refreshAll(applicationContext)
      Result.success()
    }.getOrElse {
      Result.retry()
    }
  }

  companion object {
    const val UNIQUE_SYNC_WORK_NAME = "familyos_finance_cloud_sync_once"
  }
}

/**
 * BroadcastReceiver allowing users to snooze Finance bill alerts for 24 hours directly
 * from notification actions without opening the app.
 */
class FinanceReminderSnoozeReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action == ACTION_SNOOZE_FINANCE_REMINDER) {
      val snoozeHours = intent.getIntExtra(EXTRA_SNOOZE_HOURS, 24).coerceIn(1, 72)
      val untilMillis = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(snoozeHours.toLong())
      context.applicationContext
        .getSharedPreferences(FinanceBillReminderWorker.PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putLong(FinanceBillReminderWorker.KEY_SNOOZED_UNTIL_MILLIS, untilMillis)
        .apply()
    }
  }

  companion object {
    const val ACTION_SNOOZE_FINANCE_REMINDER = "com.example.familyos.finance.ACTION_SNOOZE_REMINDER"
    const val EXTRA_SNOOZE_HOURS = "extra_snooze_hours"
  }
}

object FinanceWorkScheduler {
  fun enqueuePeriodic(context: Context) {
    val request = PeriodicWorkRequestBuilder<FinanceBillReminderWorker>(
      repeatInterval = 12,
      repeatIntervalTimeUnit = TimeUnit.HOURS
    ).build()

    runCatching {
      WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
        FinanceBillReminderWorker.UNIQUE_PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request
      )
    }
  }

  fun enqueueFinanceCloudSync(context: Context) {
    val constraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .build()
    val request = OneTimeWorkRequestBuilder<FinanceCloudSyncWorker>()
      .setConstraints(constraints)
      .setBackoffCriteria(
        BackoffPolicy.EXPONENTIAL,
        WorkRequest.MIN_BACKOFF_MILLIS,
        TimeUnit.MILLISECONDS
      )
      .build()

    runCatching {
      WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
        FinanceCloudSyncWorker.UNIQUE_SYNC_WORK_NAME,
        ExistingWorkPolicy.KEEP,
        request
      )
    }
  }
}
