package com.example

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.data.sync.FirestoreSyncEngine
import com.example.familyos.data.sync.SupabaseSyncEngine
import com.example.familyos.data.sync.SyncWorker
import com.example.familyos.domain.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Application class initializing the local Room SQLite database ([AppDatabase]),
 * offline-first [MealPlanningRepository], and Firestore background synchronization pipeline
 * ([FirestoreSyncEngine], [SyncWorker]) on app startup.
 *
 * Registers a [ConnectivityManager.NetworkCallback] so [isDeviceOnline] reflects real-time
 * connectivity and [SyncWorker] is automatically queued via
 * `WorkManager.getInstance(context).enqueueUniqueWork(...)` whenever network connectivity returns.
 */
class FamilyOSApplication : Application() {

  private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val database: AppDatabase by lazy {
    AppDatabase.getDatabase(this)
  }

  val mealPlanningRepository: MealPlanningRepository by lazy {
    MealPlanningRepository(database)
  }

  val financeRepository: com.example.familyos.data.repository.FinanceRepository by lazy {
    com.example.familyos.data.repository.FinanceRepository(database)
  }

  val supabaseSyncEngine: SupabaseSyncEngine by lazy {
    SupabaseSyncEngine(this)
  }

  val firestoreSyncEngine: FirestoreSyncEngine by lazy {
    FirestoreSyncEngine(this)
  }

  private val _isDeviceOnline = MutableStateFlow(true)
  val isDeviceOnline: StateFlow<Boolean> = _isDeviceOnline.asStateFlow()

  private var connectivityManager: ConnectivityManager? = null
  private var isNetworkCallbackRegistered = false

  val networkCallback = object : ConnectivityManager.NetworkCallback() {
    override fun onAvailable(network: Network) {
      super.onAvailable(network)
      val wasOnline = _isDeviceOnline.value
      _isDeviceOnline.value = true
      if (!wasOnline) {
        onNetworkRestored(applicationContext)
      }
    }

    override fun onLost(network: Network) {
      super.onLost(network)
      _isDeviceOnline.value = checkActiveNetworkOnline()
    }

    override fun onCapabilitiesChanged(
      network: Network,
      networkCapabilities: NetworkCapabilities
    ) {
      super.onCapabilitiesChanged(network, networkCapabilities)
      val wasOnline = _isDeviceOnline.value
      val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      _isDeviceOnline.value = hasInternet
      if (hasInternet && !wasOnline) {
        onNetworkRestored(applicationContext)
      }
    }
  }

  override fun onCreate() {
    super.onCreate()
    // Eagerly initialize the local Room database on a background IO dispatcher
    // so local recipes and meal plan entries are immediately ready offline.
    applicationScope.launch {
      suspendRunCatching {
        database.openHelper.writableDatabase
        mealPlanningRepository.initializeSeedDataIfNeeded()
      }
    }
    _isDeviceOnline.value = checkActiveNetworkOnline()
    registerNetworkRestorationObserver()
    runCatching { com.example.familyos.domain.FamilyNotificationHelper.ensureNotificationChannels(this) }
    runCatching { com.example.familyos.domain.KitchenAlertWorker.enqueuePeriodic(this) }
    runCatching { com.example.familyos.finance.domain.FinanceWorkScheduler.enqueuePeriodic(this) }
    runCatching { SyncWorker.enqueuePeriodicSyncWork(this) }
  }

  private fun checkActiveNetworkOnline(): Boolean {
    return try {
      val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
      val activeNetwork = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Exception) {
      false
    }
  }

  fun registerNetworkRestorationObserver() {
    if (isNetworkCallbackRegistered) return
    try {
      val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
      connectivityManager = cm
      val request = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .build()
      cm.registerNetworkCallback(request, networkCallback)
      isNetworkCallbackRegistered = true
    } catch (_: Exception) {
      // Safe fallback in restricted test environments
    }
  }

  /**
   * Queues [SyncWorker] via `WorkManager.getInstance(context).enqueueUniqueWork()`
   * with [BackoffPolicy.EXPONENTIAL] whenever network connectivity is restored.
   */
  fun onNetworkRestored(context: Context = applicationContext) {
    runCatching { enqueueUniqueSyncWorker(context, ExistingWorkPolicy.KEEP) }
  }

  companion object {
    fun enqueueUniqueSyncWorker(
      context: Context,
      existingWorkPolicy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      val workRequest = OneTimeWorkRequestBuilder<SyncWorker>()
        .setConstraints(constraints)
        .setBackoffCriteria(
          BackoffPolicy.EXPONENTIAL,
          WorkRequest.MIN_BACKOFF_MILLIS,
          TimeUnit.MILLISECONDS
        )
        .addTag(SyncWorker.WORK_TAG)
        .build()

      WorkManager.getInstance(context).enqueueUniqueWork(
        SyncWorker.UNIQUE_WORK_NAME,
        existingWorkPolicy,
        workRequest
      )
    }
  }
}
