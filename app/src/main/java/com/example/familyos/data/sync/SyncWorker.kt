package com.example.familyos.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * WorkManager [CoroutineWorker] that drains the local Room `sync_queue` table directly
 * into Firebase Firestore via [FirestoreSyncEngine] (or uses [syncRunnerOverrideForTesting]
 * during isolated unit tests).
 *
 * Runs both immediately when network connectivity returns and periodically every 15 minutes
 * while connected.
 */
class SyncWorker(
  appContext: Context,
  workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    return try {
      val overrideRunner = syncRunnerOverrideForTesting
      val summary = if (overrideRunner != null) {
        overrideRunner()
      } else {
        FirestoreSyncEngine(applicationContext).drainQueueToFirestore()
      }
      if (summary.queueCleared && !summary.shouldRetry) {
        Result.success()
      } else {
        Result.retry()
      }
    } catch (_: Exception) {
      Result.retry()
    }
  }

  companion object {
    const val UNIQUE_WORK_NAME = "familyos_sync_queue_push_worker"
    const val PERIODIC_WORK_NAME = "familyos_periodic_firestore_sync_worker"
    const val WORK_TAG = "familyos_sync_worker_tag"

    /**
     * Optional override hook for testing [SyncWorker] without live Firestore network access.
     */
    @Volatile
    var syncRunnerOverrideForTesting: (suspend () -> SyncResultSummary)? = null

    fun buildWorkRequest(): OneTimeWorkRequest {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      return OneTimeWorkRequestBuilder<SyncWorker>()
        .setConstraints(constraints)
        .setBackoffCriteria(
          BackoffPolicy.EXPONENTIAL,
          WorkRequest.MIN_BACKOFF_MILLIS,
          TimeUnit.MILLISECONDS
        )
        .addTag(WORK_TAG)
        .build()
    }

    fun buildPeriodicWorkRequest(): PeriodicWorkRequest {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      return PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .setBackoffCriteria(
          BackoffPolicy.EXPONENTIAL,
          WorkRequest.MIN_BACKOFF_MILLIS,
          TimeUnit.MILLISECONDS
        )
        .addTag(WORK_TAG)
        .build()
    }

    fun enqueueUniqueSyncWork(
      context: Context,
      existingWorkPolicy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) {
      WorkManager.getInstance(context).enqueueUniqueWork(
        UNIQUE_WORK_NAME,
        existingWorkPolicy,
        buildWorkRequest()
      )
    }

    fun enqueuePeriodicSyncWork(context: Context) {
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        buildPeriodicWorkRequest()
      )
    }
  }
}
