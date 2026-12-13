package com.example.familyos.data.remote

import com.example.BuildConfig
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.SupabaseDeploymentVerification
import com.example.familyos.model.SupabaseHouseholdRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class SupabaseAuthSession(
  val accessToken: String,
  val refreshToken: String,
  val userId: String,
  val email: String,
  val provider: String = "email"
)

/**
 * Primary Supabase HTTPS client for:
 * - Supabase Auth (Email/Password, Google ID Token via Credential Manager, Refresh Token)
 * - PostgREST normalized table upserts/queries & SECURITY DEFINER RPCs
 * - Private `household-media` Supabase Storage uploads & signed URLs
 *
 * Credentials are read strictly from BuildConfig (configured in AI Studio Secrets).
 */
class SupabaseCloudClient {

  companion object {
    const val MEDIA_BUCKET = "household-media"
    private const val MAX_UPLOAD_BYTES = 5 * 1024 * 1024
    private val ALLOWED_IMAGE_MIME = setOf("image/jpeg", "image/png", "image/webp", "image/heic")
  }

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  private val httpClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(25, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()

  val baseUrl: String
    get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

  val anonKey: String
    get() = BuildConfig.SUPABASE_ANON_KEY.trim()

  fun isConfigured(): Boolean {
    val u = baseUrl
    val k = anonKey
    if (u.isBlank() || k.isBlank()) return false
    if (u.contains("YOUR_PROJECT_REF", ignoreCase = true)) return false
    if (k.contains("YOUR_SUPABASE_ANON_KEY", ignoreCase = true)) return false
    if (k.startsWith("sb_secret_", ignoreCase = true) || k.contains("service_role", ignoreCase = true)) return false
    val parsed = u.toHttpUrlOrNull() ?: return false
    return parsed.scheme.equals("https", ignoreCase = true)
  }

  private fun requireConfigured() {
    require(isConfigured()) {
      "Supabase is not configured yet. Add SUPABASE_URL and SUPABASE_ANON_KEY in the AI Studio Secrets panel."
    }
  }

  // ---------------------------------------------------------------------------
  // Authentication (Email/Password, Google Sign-In ID Token, Session Refresh)
  // ---------------------------------------------------------------------------

  suspend fun signInWithPassword(email: String, password: String): Result<SupabaseAuthSession> =
    withContext(Dispatchers.IO) {
      suspendRunCatching {
        requireConfigured()
        val url = "$baseUrl/auth/v1/token?grant_type=password".toHttpUrlOrNull()
          ?: error("Invalid Supabase URL")
        val payload = JSONObject()
          .put("email", email.trim())
          .put("password", password)
        val req = Request.Builder()
          .url(url)
          .addHeader("apikey", anonKey)
          .addHeader("Content-Type", "application/json")
          .post(payload.toString().toRequestBody(jsonMediaType))
          .build()
        executeJsonObject(req).toAuthSession(fallbackEmail = email.trim(), provider = "email")
      }
    }

  suspend fun signUp(email: String, password: String): Result<SupabaseAuthSession> =
    withContext(Dispatchers.IO) {
      suspendRunCatching {
        requireConfigured()
        val url = "$baseUrl/auth/v1/signup".toHttpUrlOrNull()
          ?: error("Invalid Supabase URL")
        val payload = JSONObject()
          .put("email", email.trim())
          .put("password", password)
        val req = Request.Builder()
          .url(url)
          .addHeader("apikey", anonKey)
          .addHeader("Content-Type", "application/json")
          .post(payload.toString().toRequestBody(jsonMediaType))
          .build()
        val json = executeJsonObject(req)
        val token = json.optString("access_token")
        if (token.isBlank()) {
          error("Account created! Confirm your email if verification is enabled, then tap Sign In.")
        }
        json.toAuthSession(fallbackEmail = email.trim(), provider = "email")
      }
    }

  /**
   * Exchanges a Google Sign-In ID token obtained via Jetpack Credential Manager directly
   * with Supabase Auth (`/auth/v1/token?grant_type=id_token`).
   */
  suspend fun signInWithGoogleIdToken(idToken: String): Result<SupabaseAuthSession> =
    withContext(Dispatchers.IO) {
      suspendRunCatching {
        requireConfigured()
        require(idToken.isNotBlank()) { "Missing Google ID token." }
        val url = "$baseUrl/auth/v1/token?grant_type=id_token".toHttpUrlOrNull()
          ?: error("Invalid Supabase URL")
        val payload = JSONObject()
          .put("provider", "google")
          .put("id_token", idToken)
        val req = Request.Builder()
          .url(url)
          .addHeader("apikey", anonKey)
          .addHeader("Content-Type", "application/json")
          .post(payload.toString().toRequestBody(jsonMediaType))
          .build()
        executeJsonObject(req).toAuthSession(fallbackEmail = "", provider = "google")
      }
    }

  suspend fun refreshSession(refreshToken: String): Result<SupabaseAuthSession> =
    withContext(Dispatchers.IO) {
      suspendRunCatching {
        requireConfigured()
        val url = "$baseUrl/auth/v1/token?grant_type=refresh_token".toHttpUrlOrNull()
          ?: error("Invalid Supabase URL")
        val payload = JSONObject().put("refresh_token", refreshToken)
        val req = Request.Builder()
          .url(url)
          .addHeader("apikey", anonKey)
          .addHeader("Content-Type", "application/json")
          .post(payload.toString().toRequestBody(jsonMediaType))
          .build()
        executeJsonObject(req).toAuthSession(fallbackEmail = "", provider = "session")
      }
    }

  // ---------------------------------------------------------------------------
  // Households & Deployment Verifier RPCs
  // ---------------------------------------------------------------------------

  suspend fun fetchMyHouseholds(accessToken: String): Result<List<SupabaseHouseholdRecord>> =
    withContext(Dispatchers.IO) {
      suspendRunCatching {
        requireConfigured()
        val parsedBase = baseUrl.toHttpUrlOrNull() ?: error("Invalid Supabase URL")
        val url = parsedBase.newBuilder()
          .addPathSegments("rest/v1/household_members")
          .addQueryParameter("select", "household_id,is_admin,households(id,name,invite_code)")
          .build()
        val req = Request.Builder()
          .url(url)
          .addHeader("apikey", anonKey)
          .addHeader("Authorization", "Bearer $accessToken")
          .get()
          .build()
        val arr = executeJsonArray(req)
        buildList {
          for (i in 0 until arr.length()) {
            val row = arr.optJSONObject(i) ?: continue
            val h = row.optJSONObject("households") ?: continue
            val id = h.optString("id")
            if (id.isNotBlank()) {
              add(
                SupabaseHouseholdRecord(
                  id = id,
                  name = h.optString("name", "FamilyOS Home"),
                  inviteCode = h.optString("invite_code", ""),
                  isAdmin = row.optBoolean("is_admin", false)
                )
              )
            }
          }
        }
      }
    }

  suspend fun createHousehold(
    accessToken: String,
    name: String,
    displayName: String
  ): Result<SupabaseHouseholdRecord> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      requireConfigured()
      val parsedBase = baseUrl.toHttpUrlOrNull() ?: error("Invalid Supabase URL")
      val url = parsedBase.newBuilder()
        .addPathSegments("rest/v1/rpc/create_household_with_owner")
        .build()
      val payload = JSONObject()
        .put("p_name", name.ifBlank { "FamilyOS Home" })
        .put("p_display_name", displayName.ifBlank { "Household Admin" })
      val req = Request.Builder()
        .url(url)
        .addHeader("apikey", anonKey)
        .addHeader("Authorization", "Bearer $accessToken")
        .addHeader("Content-Type", "application/json")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .build()
      val json = executeJsonObject(req)
      SupabaseHouseholdRecord(
        id = json.getString("id"),
        name = json.optString("name", name),
        inviteCode = json.optString("invite_code", ""),
        isAdmin = true
      )
    }
  }

  suspend fun joinHouseholdByCode(
    accessToken: String,
    inviteCode: String,
    displayName: String,
    role: String = "Member"
  ): Result<SupabaseHouseholdRecord> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      requireConfigured()
      val parsedBase = baseUrl.toHttpUrlOrNull() ?: error("Invalid Supabase URL")
      val url = parsedBase.newBuilder()
        .addPathSegments("rest/v1/rpc/join_household_by_code")
        .build()
      val payload = JSONObject()
        .put("p_invite_code", inviteCode.trim().uppercase(Locale.US))
        .put("p_display_name", displayName.ifBlank { "Family Member" })
        .put("p_role", role)
      val req = Request.Builder()
        .url(url)
        .addHeader("apikey", anonKey)
        .addHeader("Authorization", "Bearer $accessToken")
        .addHeader("Content-Type", "application/json")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .build()
      val json = executeJsonObject(req)
      SupabaseHouseholdRecord(
        id = json.getString("id"),
        name = json.optString("name", "FamilyOS Home"),
        inviteCode = json.optString("invite_code", inviteCode.trim().uppercase(Locale.US)),
        isAdmin = false
      )
    }
  }

  /**
   * Calls `public.verify_familyos_deployment()` to confirm all 34 normalized tables,
   * RLS policies, private Storage bucket (`household-media`), and Realtime publications are live.
   */
  suspend fun verifyDeployment(accessToken: String): Result<SupabaseDeploymentVerification> =
    withContext(Dispatchers.IO) {
      suspendRunCatching {
        requireConfigured()
        val started = System.currentTimeMillis()
        val parsedBase = baseUrl.toHttpUrlOrNull() ?: error("Invalid Supabase URL")
        val url = parsedBase.newBuilder()
          .addPathSegments("rest/v1/rpc/verify_familyos_deployment")
          .build()
        val req = Request.Builder()
          .url(url)
          .addHeader("apikey", anonKey)
          .addHeader("Authorization", "Bearer $accessToken")
          .addHeader("Content-Type", "application/json")
          .post("{}".toRequestBody(jsonMediaType))
          .build()
        val json = executeJsonObject(req)
        val latency = (System.currentTimeMillis() - started).coerceAtLeast(1L)
        val missingArr = json.optJSONArray("missing_tables")
        val missingList = buildList {
          if (missingArr != null) {
            for (i in 0 until missingArr.length()) {
              val t = missingArr.optString(i)
              if (t.isNotBlank()) add(t)
            }
          }
        }
        SupabaseDeploymentVerification(
          schemaVersion = json.optString("schema_version", "202612110004"),
          expectedTables = json.optInt("expected_tables", 34),
          presentTables = json.optInt("present_tables", 0),
          rlsEnabledTables = json.optInt("rls_enabled_tables", 0),
          missingTables = missingList,
          storageBucketReady = json.optBoolean("storage_bucket_ready", false),
          realtimeTablesCount = json.optInt("realtime_tables_count", 0),
          latencyMs = latency,
          verifiedAtLabel = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date()),
          errorMessage = null
        )
      }
    }

  // ---------------------------------------------------------------------------
  // PostgREST Table Operations (Parameterized, Conflict-Safe Upserts & Fetches)
  // ---------------------------------------------------------------------------

  suspend fun upsertRows(
    accessToken: String,
    table: String,
    onConflict: String,
    rows: JSONArray
  ): Result<Int> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      requireConfigured()
      if (rows.length() == 0) return@suspendRunCatching 0
      val safeTable = table.filter { it.isLetterOrDigit() || it == '_' }
      require(safeTable.isNotBlank()) { "Invalid Supabase table name." }
      val parsedBase = baseUrl.toHttpUrlOrNull() ?: error("Invalid Supabase URL")
      val url = parsedBase.newBuilder()
        .addPathSegments("rest/v1/$safeTable")
        .addQueryParameter("on_conflict", onConflict)
        .build()
      val req = Request.Builder()
        .url(url)
        .addHeader("apikey", anonKey)
        .addHeader("Authorization", "Bearer $accessToken")
        .addHeader("Content-Type", "application/json")
        .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
        .post(rows.toString().toRequestBody(jsonMediaType))
        .build()
      httpClient.newCall(req).execute().use { res ->
        if (!res.isSuccessful) {
          val errBody = res.body?.string().orEmpty()
          error(parseSupabaseError(res.code, errBody))
        }
      }
      rows.length()
    }
  }

  suspend fun upsertWorkspaceDomain(
    accessToken: String,
    householdId: String,
    domainKey: String,
    payload: JSONObject,
    userId: String
  ): Result<Unit> = withContext(Dispatchers.IO) {
    val row = JSONObject()
      .put("household_id", householdId)
      .put("domain_key", domainKey)
      .put("payload", payload)
      .apply {
        if (userId.isNotBlank()) put("updated_by", userId)
      }
    upsertRows(
      accessToken = accessToken,
      table = "household_workspaces",
      onConflict = "household_id,domain_key",
      rows = JSONArray().put(row)
    ).map { Unit }
  }

  suspend fun fetchTableRows(
    accessToken: String,
    table: String,
    householdId: String
  ): Result<JSONArray> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      requireConfigured()
      val safeTable = sanitizeIdentifier(table)
      require(safeTable.isNotBlank()) { "Invalid Supabase table name." }
      val parsedBase = baseUrl.toHttpUrlOrNull() ?: error("Invalid Supabase URL")
      val url = parsedBase.newBuilder()
        .addPathSegments("rest/v1/$safeTable")
        .addQueryParameter("household_id", "eq.$householdId")
        .addQueryParameter("select", "*")
        .build()
      val req = Request.Builder()
        .url(url)
        .addHeader("apikey", anonKey)
        .addHeader("Authorization", "Bearer $accessToken")
        .get()
        .build()
      executeJsonArray(req)
    }
  }

  suspend fun deleteRow(
    accessToken: String,
    table: String,
    householdId: String,
    id: String
  ): Result<Unit> = deleteRowByColumn(
    accessToken = accessToken,
    table = table,
    householdId = householdId,
    columnName = "id",
    columnValue = id
  )

  suspend fun deleteRowByColumn(
    accessToken: String,
    table: String,
    householdId: String,
    columnName: String,
    columnValue: String
  ): Result<Unit> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      requireConfigured()
      val safeTable = sanitizeIdentifier(table)
      val safeCol = sanitizeIdentifier(columnName)
      require(safeTable.isNotBlank() && safeCol.isNotBlank() && columnValue.isNotBlank()) {
        "Invalid Supabase delete target."
      }
      val parsedBase = baseUrl.toHttpUrlOrNull() ?: error("Invalid Supabase URL")
      val url = parsedBase.newBuilder()
        .addPathSegments("rest/v1/$safeTable")
        .addQueryParameter("household_id", "eq.$householdId")
        .addQueryParameter(safeCol, "eq.$columnValue")
        .build()
      val req = Request.Builder()
        .url(url)
        .addHeader("apikey", anonKey)
        .addHeader("Authorization", "Bearer $accessToken")
        .addHeader("Prefer", "return=minimal")
        .delete()
        .build()
      httpClient.newCall(req).execute().use { res ->
        if (!res.isSuccessful && res.code != 404) {
          val errBody = res.body?.string().orEmpty()
          error(parseSupabaseError(res.code, errBody))
        }
      }
    }
  }

  suspend fun fetchWorkspaceDomain(
    accessToken: String,
    householdId: String,
    domainKey: String
  ): Result<JSONObject?> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      requireConfigured()
      val parsedBase = baseUrl.toHttpUrlOrNull() ?: error("Invalid Supabase URL")
      val url = parsedBase.newBuilder()
        .addPathSegments("rest/v1/household_workspaces")
        .addQueryParameter("household_id", "eq.$householdId")
        .addQueryParameter("domain_key", "eq.$domainKey")
        .addQueryParameter("select", "domain_key,payload,updated_at")
        .addQueryParameter("limit", "1")
        .build()
      val req = Request.Builder()
        .url(url)
        .addHeader("apikey", anonKey)
        .addHeader("Authorization", "Bearer $accessToken")
        .get()
        .build()
      val arr = executeJsonArray(req)
      if (arr.length() == 0) null else arr.optJSONObject(0)?.optJSONObject("payload")
    }
  }

  suspend fun fetchAllWorkspaceDomains(
    accessToken: String,
    householdId: String
  ): Result<Map<String, JSONObject>> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      requireConfigured()
      val arr = fetchTableRows(accessToken, "household_workspaces", householdId).getOrThrow()
      buildMap {
        for (i in 0 until arr.length()) {
          val row = arr.optJSONObject(i) ?: continue
          val key = row.optString("domain_key")
          val payload = row.optJSONObject("payload")
          if (key.isNotBlank() && payload != null) {
            put(key, payload)
          }
        }
      }
    }
  }

  suspend fun publishActivityEvent(
    accessToken: String,
    householdId: String,
    eventId: String,
    category: String,
    action: String,
    actorName: String,
    summary: String,
    deepLink: String = ""
  ): Result<Unit> {
    val row = JSONObject()
      .put("id", eventId)
      .put("household_id", householdId)
      .put("category", category)
      .put("action", action)
      .put("actor_name", actorName)
      .put("summary", summary)
      .put("deep_link", deepLink)
    return upsertRows(
      accessToken = accessToken,
      table = "household_activity_events",
      onConflict = "household_id,id",
      rows = JSONArray().put(row)
    ).map { Unit }
  }

  fun buildRealtimeWebSocketUrl(): String? {
    if (!isConfigured()) return null
    val parsed = baseUrl.toHttpUrlOrNull() ?: return null
    val wsScheme = if (parsed.scheme.equals("https", ignoreCase = true)) "wss" else "ws"
    val portSuffix = if ((wsScheme == "wss" && parsed.port == 443) || (wsScheme == "ws" && parsed.port == 80)) {
      ""
    } else {
      ":${parsed.port}"
    }
    val encodedKey = java.net.URLEncoder.encode(anonKey, "UTF-8")
    return "$wsScheme://${parsed.host}$portSuffix/realtime/v1/websocket?apikey=$encodedKey&vsn=1.0.0"
  }

  internal fun okHttpClient(): OkHttpClient = httpClient

  private fun sanitizeIdentifier(raw: String): String =
    raw.filter { it.isLetterOrDigit() || it == '_' }

  // ---------------------------------------------------------------------------
  // Private Household Photo Storage (`household-media`)
  // ---------------------------------------------------------------------------

  suspend fun uploadHouseholdMedia(
    accessToken: String,
    householdId: String,
    spaceTag: String,
    fileName: String,
    mimeType: String,
    bytes: ByteArray
  ): Result<String> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      requireConfigured()
      require(bytes.isNotEmpty() && bytes.size <= MAX_UPLOAD_BYTES) {
        "Image must be between 1 byte and 5 MB."
      }
      val normalizedMime = mimeType.lowercase(Locale.US).ifBlank { "image/jpeg" }
      require(normalizedMime in ALLOWED_IMAGE_MIME) {
        "Unsupported image format ($normalizedMime). Allowed: JPEG, PNG, WebP, HEIC."
      }
      val safeSpace = spaceTag.lowercase(Locale.US).filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "general" }
      val safeName = fileName.filter { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }.ifBlank { "photo.jpg" }
      val objectPath = "$householdId/$safeSpace/$safeName"

      val parsedBase = baseUrl.toHttpUrlOrNull() ?: error("Invalid Supabase URL")
      val url = parsedBase.newBuilder()
        .addPathSegments("storage/v1/object/$MEDIA_BUCKET/$objectPath")
        .build()
      val req = Request.Builder()
        .url(url)
        .addHeader("apikey", anonKey)
        .addHeader("Authorization", "Bearer $accessToken")
        .addHeader("x-upsert", "true")
        .addHeader("Content-Type", normalizedMime)
        .post(bytes.toRequestBody(normalizedMime.toMediaType()))
        .build()
      httpClient.newCall(req).execute().use { res ->
        if (!res.isSuccessful) {
          val errBody = res.body?.string().orEmpty()
          error(parseSupabaseError(res.code, errBody))
        }
      }
      objectPath
    }
  }

  suspend fun createSignedMediaUrl(
    accessToken: String,
    storagePath: String,
    expiresInSeconds: Int = 3600
  ): Result<String> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      requireConfigured()
      val cleanPath = storagePath.trim().trimStart('/')
      require(cleanPath.isNotBlank() && !cleanPath.contains("..")) {
        "Invalid storage path."
      }
      val parsedBase = baseUrl.toHttpUrlOrNull() ?: error("Invalid Supabase URL")
      val url = parsedBase.newBuilder()
        .addPathSegments("storage/v1/object/sign/$MEDIA_BUCKET/$cleanPath")
        .build()
      val body = JSONObject().put("expiresIn", expiresInSeconds.coerceIn(60, 86400))
      val req = Request.Builder()
        .url(url)
        .addHeader("apikey", anonKey)
        .addHeader("Authorization", "Bearer $accessToken")
        .addHeader("Content-Type", "application/json")
        .post(body.toString().toRequestBody(jsonMediaType))
        .build()
      val json = executeJsonObject(req)
      val relative = json.optString("signedURL").ifBlank { json.optString("signedUrl") }
      require(relative.isNotBlank()) { "Supabase did not return a signed URL." }
      if (relative.startsWith("http")) relative else "$baseUrl/storage/v1$relative"
    }
  }

  // ---------------------------------------------------------------------------
  // Internal HTTP Helpers
  // ---------------------------------------------------------------------------

  private fun executeJsonObject(request: Request): JSONObject {
    httpClient.newCall(request).execute().use { res ->
      val body = res.body?.string().orEmpty()
      if (!res.isSuccessful) {
        error(parseSupabaseError(res.code, body))
      }
      if (body.isBlank()) return JSONObject()
      return if (body.trimStart().startsWith("[")) {
        JSONArray(body).optJSONObject(0) ?: JSONObject()
      } else {
        JSONObject(body)
      }
    }
  }

  private fun executeJsonArray(request: Request): JSONArray {
    httpClient.newCall(request).execute().use { res ->
      val body = res.body?.string().orEmpty()
      if (!res.isSuccessful) {
        error(parseSupabaseError(res.code, body))
      }
      if (body.isBlank()) return JSONArray()
      return JSONArray(body)
    }
  }

  private fun JSONObject.toAuthSession(fallbackEmail: String, provider: String): SupabaseAuthSession {
    val access = optString("access_token")
    val refresh = optString("refresh_token")
    val userObj = optJSONObject("user")
    val uid = userObj?.optString("id").orEmpty()
    val mail = userObj?.optString("email").orEmpty().ifBlank { fallbackEmail }
    require(access.isNotBlank()) { "Supabase did not return an access token." }
    return SupabaseAuthSession(
      accessToken = access,
      refreshToken = refresh,
      userId = uid,
      email = mail,
      provider = provider
    )
  }

  private fun parseSupabaseError(code: Int, body: String): String {
    val parsed = runCatching {
      val obj = JSONObject(body)
      obj.optString("msg")
        .ifBlank { obj.optString("error_description") }
        .ifBlank { obj.optString("message") }
        .ifBlank { obj.optString("hint") }
    }.getOrNull().orEmpty()
    return if (parsed.isNotBlank()) "Supabase ($code): $parsed" else "Supabase request failed (HTTP $code)"
  }
}
