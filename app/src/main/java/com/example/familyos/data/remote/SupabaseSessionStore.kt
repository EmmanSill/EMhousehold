package com.example.familyos.data.remote

import android.content.Context
import android.util.Base64
import com.example.familyos.model.SupabaseHouseholdRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

data class SupabaseSessionSnapshot(
  val accessToken: String = "",
  val refreshToken: String = "",
  val userId: String = "",
  val userEmail: String = "",
  val authProviderLabel: String = "",
  val householdId: String = "",
  val householdName: String = "",
  val inviteCode: String = "",
  val isAdmin: Boolean = false,
  val lastSyncedAtMillis: Long = 0L
) {
  val isSignedIn: Boolean get() = accessToken.isNotBlank()
  val hasActiveHousehold: Boolean get() = isSignedIn && householdId.isNotBlank()
}

/**
 * Process-wide Supabase authentication & active household store shared by:
 * - Foreground ViewModels & Delegates
 * - [com.example.familyos.data.sync.SupabaseSyncEngine] & WorkManager workers
 * - [SupabaseRealtimeManager] WebSocket subscriptions
 * - Specialized domain repositories (Health, Roles, Emergency, Wealth, Compass, Communication)
 *
 * Persists to private app SharedPreferences (`familyos_supabase_cloud_prefs`) and performs
 * mutex-serialized automatic JWT refresh before token expiry.
 */
class SupabaseSessionStore private constructor(context: Context) {

  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val refreshMutex = Mutex()

  private val _session = MutableStateFlow(readFromPrefs())
  val session: StateFlow<SupabaseSessionSnapshot> = _session.asStateFlow()

  fun currentSnapshot(): SupabaseSessionSnapshot = _session.value

  fun isReadyForSync(client: SupabaseCloudClient = SupabaseCloudClient()): Boolean {
    val s = _session.value
    return client.isConfigured() && s.accessToken.isNotBlank() && s.householdId.isNotBlank()
  }

  fun saveAuthSession(auth: SupabaseAuthSession, providerLabel: String) {
    val label = providerLabel.ifBlank { _session.value.authProviderLabel.ifBlank { "Email" } }
    prefs.edit()
      .putString(KEY_ACCESS_TOKEN, auth.accessToken)
      .putString(KEY_REFRESH_TOKEN, auth.refreshToken)
      .putString(KEY_USER_ID, auth.userId)
      .putString(KEY_USER_EMAIL, auth.email)
      .putString(KEY_AUTH_PROVIDER, label)
      .apply()
    _session.value = _session.value.copy(
      accessToken = auth.accessToken,
      refreshToken = auth.refreshToken,
      userId = auth.userId,
      userEmail = auth.email,
      authProviderLabel = label
    )
  }

  fun saveActiveHousehold(record: SupabaseHouseholdRecord) {
    prefs.edit()
      .putString(KEY_HOUSEHOLD_ID, record.id)
      .putString(KEY_HOUSEHOLD_NAME, record.name)
      .putString(KEY_INVITE_CODE, record.inviteCode)
      .putBoolean(KEY_IS_ADMIN, record.isAdmin)
      .apply()
    _session.value = _session.value.copy(
      householdId = record.id,
      householdName = record.name,
      inviteCode = record.inviteCode,
      isAdmin = record.isAdmin
    )
  }

  fun recordLastSyncedNow(): Long {
    val now = System.currentTimeMillis()
    prefs.edit().putLong(KEY_LAST_SYNCED_AT, now).apply()
    _session.value = _session.value.copy(lastSyncedAtMillis = now)
    return now
  }

  fun clearSession() {
    prefs.edit().clear().apply()
    _session.value = SupabaseSessionSnapshot()
  }

  /**
   * Returns a valid Supabase JWT access token, automatically refreshing via the stored
   * refresh token if the JWT expires within 60 seconds.
   */
  suspend fun ensureValidAccessToken(client: SupabaseCloudClient = SupabaseCloudClient()): String? {
    val current = _session.value
    if (current.accessToken.isNotBlank() && !isJwtExpiringSoon(current.accessToken)) {
      return current.accessToken
    }
    return refreshMutex.withLock {
      val latest = _session.value
      if (latest.accessToken.isNotBlank() && !isJwtExpiringSoon(latest.accessToken)) {
        return@withLock latest.accessToken
      }
      if (latest.refreshToken.isNotBlank() && client.isConfigured()) {
        val refreshed = client.refreshSession(latest.refreshToken).getOrNull()
        if (refreshed != null) {
          saveAuthSession(
            auth = refreshed,
            providerLabel = latest.authProviderLabel.ifBlank { "Session" }
          )
          return@withLock refreshed.accessToken
        }
      }
      latest.accessToken.takeIf { it.isNotBlank() }
    }
  }

  private fun readFromPrefs(): SupabaseSessionSnapshot = SupabaseSessionSnapshot(
    accessToken = prefs.getString(KEY_ACCESS_TOKEN, "").orEmpty(),
    refreshToken = prefs.getString(KEY_REFRESH_TOKEN, "").orEmpty(),
    userId = prefs.getString(KEY_USER_ID, "").orEmpty(),
    userEmail = prefs.getString(KEY_USER_EMAIL, "").orEmpty(),
    authProviderLabel = prefs.getString(KEY_AUTH_PROVIDER, "").orEmpty(),
    householdId = prefs.getString(KEY_HOUSEHOLD_ID, "").orEmpty(),
    householdName = prefs.getString(KEY_HOUSEHOLD_NAME, "").orEmpty(),
    inviteCode = prefs.getString(KEY_INVITE_CODE, "").orEmpty(),
    isAdmin = prefs.getBoolean(KEY_IS_ADMIN, false),
    lastSyncedAtMillis = prefs.getLong(KEY_LAST_SYNCED_AT, 0L)
  )

  companion object {
    private const val PREFS_NAME = "familyos_supabase_cloud_prefs"
    private const val KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_REFRESH_TOKEN = "refresh_token"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USER_EMAIL = "user_email"
    private const val KEY_AUTH_PROVIDER = "auth_provider"
    private const val KEY_HOUSEHOLD_ID = "household_id"
    private const val KEY_HOUSEHOLD_NAME = "household_name"
    private const val KEY_INVITE_CODE = "invite_code"
    private const val KEY_IS_ADMIN = "is_admin"
    private const val KEY_LAST_SYNCED_AT = "last_synced_at_millis"

    @Volatile
    private var INSTANCE: SupabaseSessionStore? = null

    fun getInstance(context: Context): SupabaseSessionStore {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: SupabaseSessionStore(context.applicationContext).also { INSTANCE = it }
      }
    }

    internal fun isJwtExpiringSoon(jwt: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
      return runCatching {
        val parts = jwt.split('.')
        if (parts.size < 2) return false
        val decoded = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
        val expSeconds = JSONObject(decoded).optLong("exp", 0L)
        if (expSeconds <= 0L) false
        else (expSeconds * 1000L) <= (nowMillis + 60_000L)
      }.getOrDefault(false)
    }
  }
}
