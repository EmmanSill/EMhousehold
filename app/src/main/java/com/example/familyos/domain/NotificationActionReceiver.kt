package com.example.familyos.domain

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.data.sync.SyncWorker
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.NotificationActionStatus
import com.example.familyos.model.NotificationEntityType
import com.example.familyos.model.NotificationSpaceKey
import com.example.familyos.model.PrepStatus
import com.example.familyos.widget.WidgetUpdateDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles interactive notification shade actions (`Mark Done`, `Snooze`, `Dismiss`)
 * in the background without forcing the user to open the full app.
 */
class NotificationActionReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val pendingResult = goAsync()

    CoroutineScope(Dispatchers.IO).launch {
      try {
        val appContext = context.applicationContext
        val notifId = intent.getIntExtra(FamilyNotificationHelper.EXTRA_NOTIFICATION_ID, 0)
        val recordId = intent.getStringExtra(FamilyNotificationHelper.EXTRA_RECORD_ID).orEmpty()
        val entityType = intent.getStringExtra(FamilyNotificationHelper.EXTRA_ENTITY_TYPE)?.let { raw ->
          runCatching { NotificationEntityType.valueOf(raw) }.getOrNull()
        } ?: NotificationEntityType.ACTIVITY
        val entityId = intent.getStringExtra(FamilyNotificationHelper.EXTRA_ENTITY_ID).orEmpty()

        val repo = MealPlanningRepository(AppDatabase.getDatabase(appContext))
        val resolvedRecordId = recordId.ifBlank {
          repo.getLatestNotificationByAndroidId(notifId)?.id.orEmpty()
        }

        if (notifId != 0) {
          runCatching { NotificationManagerCompat.from(appContext).cancel(notifId) }
        }

        when (action) {
          ACTION_MARK_DONE -> {
            val settingsStorage = SettingsStorageManager(appContext)
            val devicePrefs = settingsStorage.getCurrentBundle().deviceNotificationPrefs
            val members = repo.getCurrentMembersSnapshot()
            val actorMember = members.firstOrNull {
              devicePrefs.activeFilterMemberId.isNotBlank() && it.id == devicePrefs.activeFilterMemberId
            } ?: members.firstOrNull {
              devicePrefs.activeFilterMemberName.isNotBlank() &&
                it.name.equals(devicePrefs.activeFilterMemberName, ignoreCase = true)
            } ?: members.firstOrNull()

            when (entityType) {
              NotificationEntityType.CHORE -> {
                if (entityId.isNotBlank()) {
                  val chore = repo.getChoreById(entityId)
                  if (chore != null && !chore.isDeleted && chore.status == ChoreStatus.PENDING) {
                    val isParent = actorMember == null || ChoreEngine.isParentOrCreatorRole(actorMember.role)
                    val transition = ChoreEngine.completeChoreTransition(
                      chore = chore,
                      actorMember = actorMember,
                      isActorParentOrCreator = isParent,
                      members = members
                    )
                    repo.saveChore(transition.updatedChore)
                    if (transition.activityLogs.isNotEmpty()) {
                      repo.addChoreLogs(transition.activityLogs)
                    }
                    FamilyNotificationHelper.cancelChoreAlarm(appContext, chore.id)
                    SyncWorker.enqueueUniqueSyncWork(appContext)
                  }
                }
              }

              NotificationEntityType.MEAL -> {
                if (entityId.isNotBlank()) {
                  val meal = repo.getPlannedMealById(entityId)
                  if (meal != null) {
                    val nextStatus = when (meal.prepStatus) {
                      PrepStatus.NOT_STARTED -> PrepStatus.PREPARING
                      PrepStatus.PREPARING -> PrepStatus.COOKING
                      PrepStatus.COOKING -> PrepStatus.READY
                      PrepStatus.READY, PrepStatus.SERVED -> PrepStatus.SERVED
                    }
                    repo.savePlannedMeal(
                      meal.copy(
                        prepStatus = nextStatus,
                        cookedByMemberName = actorMember?.name ?: meal.cookedByMemberName
                      )
                    )
                    FamilyNotificationHelper.cancelMealAlarm(appContext, meal.id)
                    SyncWorker.enqueueUniqueSyncWork(appContext)
                  }
                }
              }

              NotificationEntityType.BODY_ROUTINE -> {
                if (entityId.isNotBlank()) {
                  val routine = repo.getCurrentBodyCareRoutinesSnapshot().firstOrNull { it.id == entityId }
                  if (routine != null) {
                    val transition = WardrobeBodyCareEngine.completeRoutineTransition(
                      routine = routine,
                      actorMemberId = actorMember?.id ?: routine.memberId,
                      actorMemberName = actorMember?.name ?: routine.memberName,
                      ownerUid = routine.ownerUid
                    )
                    repo.saveBodyCareRoutine(transition.updatedRoutine)
                    repo.addBodyCareLog(transition.log)
                    SyncWorker.enqueueUniqueSyncWork(appContext)
                  }
                }
              }

              NotificationEntityType.MAINTENANCE_TASK -> {
                if (entityId.isNotBlank()) {
                  val task = repo.getCurrentMaintenanceTasksSnapshot().firstOrNull { it.id == entityId }
                  if (task != null && task.status != com.example.familyos.model.MaintenanceTaskStatus.COMPLETED) {
                    repo.saveMaintenanceTask(
                      task.copy(
                        status = com.example.familyos.model.MaintenanceTaskStatus.COMPLETED,
                        completedAtMillis = System.currentTimeMillis()
                      )
                    )
                    FamilyNotificationHelper.cancelMaintenanceAlarm(appContext, task.id)
                    SyncWorker.enqueueUniqueSyncWork(appContext)
                  }
                }
              }

              NotificationEntityType.FINANCE_BILL -> {
                if (entityId.isNotBlank()) {
                  val financeRepo = com.example.familyos.data.repository.FinanceRepository(
                    AppDatabase.getDatabase(appContext)
                  )
                  val bill = financeRepo.getRecurringExpensesSnapshot().firstOrNull { it.id == entityId }
                  if (bill != null && !bill.paidThisMonth) {
                    val now = System.currentTimeMillis()
                    val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(now))
                    financeRepo.saveRecurringExpense(
                      bill.copy(
                        paidThisMonth = true,
                        lastPaidDateIso = todayIso,
                        updatedAtMillis = now
                      )
                    )
                    com.example.familyos.finance.domain.FinanceWorkScheduler.enqueueFinanceCloudSync(appContext)
                    com.example.familyos.widget.FinanceWidgetUpdater.refreshAll(appContext)
                  }
                }
              }

              NotificationEntityType.HOME_BANK_TRANSFER -> {
                if (entityId.isNotBlank()) {
                  val isParent = actorMember == null || ChoreEngine.isParentOrCreatorRole(actorMember.role)
                  if (isParent) {
                    val financeRepo = com.example.familyos.data.repository.FinanceRepository(
                      AppDatabase.getDatabase(appContext)
                    )
                    val req = financeRepo.getHomeBankTransferRequestsSnapshot().firstOrNull { it.id == entityId }
                    if (req != null && req.status == com.example.familyos.model.TransferRequestStatus.PENDING_REAL_ACTION) {
                      val now = System.currentTimeMillis()
                      val accounts = financeRepo.getHomeBankAccountsSnapshot()
                      val source = accounts.firstOrNull { it.id == req.sourceAccountId }
                      if (source != null) {
                        val nextHold = (source.pendingHoldCents - req.amountCents).coerceAtLeast(0L)
                        val nextBalance = (source.balanceCents - req.amountCents).coerceAtLeast(0L)
                        financeRepo.saveHomeBankAccount(
                          source.copy(balanceCents = nextBalance, pendingHoldCents = nextHold, updatedAtMillis = now)
                        )
                        financeRepo.saveHomeBankTransaction(
                          com.example.familyos.model.HomeBankTransaction(
                            id = "hbtx_shade_${java.util.UUID.randomUUID()}",
                            accountId = source.id,
                            memberUid = req.requesterUid,
                            memberName = req.requesterName,
                            direction = com.example.familyos.model.HomeBankTxDirection.DEBIT,
                            category = com.example.familyos.model.HomeBankTxCategory.JAR_TRANSFER,
                            amountCents = req.amountCents,
                            runningBalanceCents = nextBalance,
                            relatedTransferRequestId = req.id,
                            note = "${req.title.ifBlank { "Approved Transfer" }} • Approved from shade by ${actorMember?.name ?: "Parent"}",
                            createdByName = actorMember?.name ?: "Parent",
                            createdAtMillis = now
                          )
                        )
                      }
                      financeRepo.saveHomeBankTransferRequest(
                        req.copy(
                          status = com.example.familyos.model.TransferRequestStatus.SETTLED,
                          reviewedByName = actorMember?.name ?: "Parent",
                          reviewedAtMillis = now,
                          settledAtMillis = now,
                          updatedAtMillis = now
                        )
                      )
                      com.example.familyos.finance.domain.FinanceWorkScheduler.enqueueFinanceCloudSync(appContext)
                      com.example.familyos.widget.FinanceWidgetUpdater.refreshAll(appContext)
                    }
                  }
                }
              }

              else -> Unit
            }

            if (resolvedRecordId.isNotBlank()) {
              repo.updateNotificationActionStatus(
                id = resolvedRecordId,
                status = NotificationActionStatus.COMPLETED_FROM_SHADE,
                snoozedUntilMillis = 0L,
                markRead = true
              )
            }
            WidgetUpdateDispatcher.refreshAll(appContext)
          }

          ACTION_SNOOZE -> {
            val settingsStorage = SettingsStorageManager(appContext)
            val devicePrefs = settingsStorage.getCurrentBundle().deviceNotificationPrefs
            val snoozeMinutes = intent.getIntExtra(
              FamilyNotificationHelper.EXTRA_SNOOZE_MINUTES,
              devicePrefs.defaultSnoozeMinutes
            ).coerceIn(5, 180)
            val channel = intent.getStringExtra(FamilyNotificationHelper.EXTRA_NOTIFICATION_CHANNEL)
              ?: FamilyNotificationHelper.CHANNEL_MEAL_PREP
            val title = intent.getStringExtra(FamilyNotificationHelper.EXTRA_NOTIFICATION_TITLE)
              ?: "Snoozed Reminder"
            val body = intent.getStringExtra(FamilyNotificationHelper.EXTRA_NOTIFICATION_BODY)
              ?: "Reminder snoozed from notification shade."
            val deepLink = intent.getStringExtra(FamilyNotificationHelper.EXTRA_DEEP_LINK_URI)
              ?: "familyos://reminders"
            val spaceKey = intent.getStringExtra(FamilyNotificationHelper.EXTRA_SPACE_KEY)?.let { raw ->
              runCatching { NotificationSpaceKey.valueOf(raw) }.getOrNull()
            } ?: NotificationEngine.spaceKeyForChannel(channel)
            val isUrgent = intent.getBooleanExtra(FamilyNotificationHelper.EXTRA_IS_URGENT, false)
            val supportsMarkDone = intent.getBooleanExtra(
              FamilyNotificationHelper.EXTRA_SUPPORTS_MARK_DONE,
              false
            )

            val rawTarget = System.currentTimeMillis() + snoozeMinutes * 60_000L
            val decision = QuietHoursEvaluator.evaluateDelivery(rawTarget, devicePrefs, isUrgent)
            val finalTarget = when (decision) {
              is DeliveryDecision.DeferUntil -> decision.targetEpochMillis
              DeliveryDecision.DeliverNow -> rawTarget
            }

            FamilyNotificationHelper.scheduleSnoozeAlarm(
              context = appContext,
              triggerAtMillis = finalTarget,
              notificationId = if (notifId != 0) notifId else ("snooze_$entityId").hashCode(),
              channelId = channel,
              title = title,
              body = body,
              deepLinkUri = deepLink,
              entityType = entityType,
              entityId = entityId,
              spaceKey = spaceKey,
              isUrgent = isUrgent,
              supportsMarkDone = supportsMarkDone,
              snoozeMinutes = snoozeMinutes,
              recordId = resolvedRecordId
            )
            if (resolvedRecordId.isNotBlank()) {
              repo.updateNotificationActionStatus(
                id = resolvedRecordId,
                status = NotificationActionStatus.SNOOZED,
                snoozedUntilMillis = finalTarget,
                markRead = true
              )
            }
          }

          ACTION_DISMISS -> {
            if (resolvedRecordId.isNotBlank()) {
              repo.updateNotificationActionStatus(
                id = resolvedRecordId,
                status = NotificationActionStatus.DISMISSED,
                snoozedUntilMillis = 0L,
                markRead = true
              )
            }
          }
        }
      } catch (_: Exception) {
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_MARK_DONE = "com.example.familyos.notification.ACTION_MARK_DONE"
    const val ACTION_SNOOZE = "com.example.familyos.notification.ACTION_SNOOZE"
    const val ACTION_DISMISS = "com.example.familyos.notification.ACTION_DISMISS"
  }
}
