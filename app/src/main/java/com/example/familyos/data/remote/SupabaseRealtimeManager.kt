package com.example.familyos.data.remote

import android.content.Context
import android.util.Log
import com.example.familyos.model.SupabaseRealtimeStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger

data class SupabaseRealtimeChange(
  val table: String,
  val eventType: String,
  val householdId: String,
  val recordId: String = "",
  val domainKey: String = "",
  val receivedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Live Supabase Realtime WebSocket manager (Phoenix Channels `vsn=1.0.0` over OkHttp).
 *
 * Subscribes to `postgres_changes` across all household-scoped FamilyOS tables filtered by
 * `household_id=eq.<householdId>`, maintains 30s heartbeats and JWT token rotation, and emits
 * [SupabaseRealtimeChange] events so Room and specialized domain repositories stay live-synced
 * across family devices without polling.
 */
class SupabaseRealtimeManager private constructor(context: Context) {

  private val appContext = context.applicationContext
  private val sessionStore = SupabaseSessionStore.getInstance(appContext)
  private val client = SupabaseCloudClient()
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val refCounter = AtomicInteger(1)

  private val _status = MutableStateFlow(SupabaseRealtimeStatus.DISCONNECTED)
  val status: StateFlow<SupabaseRealtimeStatus> = _status.asStateFlow()

  private val _eventCount = MutableStateFlow(0)
  val eventCount: StateFlow<Int> = _eventCount.asStateFlow()

  private val _changes = MutableSharedFlow<SupabaseRealtimeChange>(extraBufferCapacity = 64)
  val changes: SharedFlow<SupabaseRealtimeChange> = _changes.asSharedFlow()

  @Volatile
  private var activeWebSocket: WebSocket? = null

  @Volatile
  private var activeHouseholdId: String = ""

  @Volatile
  private var shouldStayConnected: Boolean = false

  private var heartbeatJob: Job? = null
  private var reconnectJob: Job? = null
  private var reconnectAttempt: Int = 0

  fun connectForHousehold(householdId: String) {
    val cleanHid = householdId.trim()
    if (cleanHid.isBlank() || !client.isConfigured()) {
      disconnect()
      return
    }
    if (shouldStayConnected && activeHouseholdId == cleanHid &&
      (_status.value == SupabaseRealtimeStatus.CONNECTED || _status.value == SupabaseRealtimeStatus.CONNECTING)
    ) {
      return
    }
    shouldStayConnected = true
    activeHouseholdId = cleanHid
    reconnectAttempt = 0
    reconnectJob?.cancel()
    openSocketInternal(cleanHid, isReconnect = false)
  }

  fun disconnect() {
    shouldStayConnected = false
    activeHouseholdId = ""
    reconnectAttempt = 0
    heartbeatJob?.cancel()
    heartbeatJob = null
    reconnectJob?.cancel()
    reconnectJob = null
    runCatching { activeWebSocket?.close(1000, "FamilyOS disconnect") }
    activeWebSocket = null
    _status.value = SupabaseRealtimeStatus.DISCONNECTED
  }

  private fun openSocketInternal(householdId: String, isReconnect: Boolean) {
    scope.launch {
      val wsUrl = client.buildRealtimeWebSocketUrl()
      val token = sessionStore.ensureValidAccessToken(client)
      if (wsUrl.isNullOrBlank() || token.isNullOrBlank()) {
        _status.value = SupabaseRealtimeStatus.DISCONNECTED
        return@launch
      }

      runCatching { activeWebSocket?.close(1000, "Reopening channel") }
      activeWebSocket = null
      heartbeatJob?.cancel()

      _status.value = if (isReconnect) SupabaseRealtimeStatus.RECONNECTING else SupabaseRealtimeStatus.CONNECTING
      val topic = channelTopic(householdId)
      val request = Request.Builder().url(wsUrl).build()

      activeWebSocket = client.okHttpClient().newWebSocket(
        request,
        object : WebSocketListener() {
          override fun onOpen(webSocket: WebSocket, response: Response) {
            if (!shouldStayConnected || activeHouseholdId != householdId) {
              webSocket.close(1000, "Stale channel")
              return
            }
            reconnectAttempt = 0
            val joinFrame = buildJoinMessage(
              topic = topic,
              householdId = householdId,
              accessToken = token,
              ref = nextRef()
            )
            webSocket.send(joinFrame)
            startHeartbeatLoop(webSocket, topic)
          }

          override fun onMessage(webSocket: WebSocket, text: String) {
            handleIncomingFrame(text, householdId)
          }

          override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(1000, null)
          }

          override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            heartbeatJob?.cancel()
            if (shouldStayConnected && activeHouseholdId == householdId) {
              scheduleReconnect(householdId)
            } else {
              _status.value = SupabaseRealtimeStatus.DISCONNECTED
            }
          }

          override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            Log.w(TAG, "Supabase Realtime WebSocket error: ${t.message}")
            heartbeatJob?.cancel()
            if (shouldStayConnected && activeHouseholdId == householdId) {
              scheduleReconnect(householdId)
            } else {
              _status.value = SupabaseRealtimeStatus.DISCONNECTED
            }
          }
        }
      )
    }
  }

  private fun handleIncomingFrame(rawText: String, householdId: String) {
    val parsed = parseRealtimeFrame(rawText, fallbackHouseholdId = householdId) ?: return
    when (parsed) {
      is ParsedRealtimeFrame.JoinAck -> {
        if (parsed.ok) {
          _status.value = SupabaseRealtimeStatus.CONNECTED
        } else {
          Log.w(TAG, "Supabase Realtime join rejected: ${parsed.reason}")
          if (shouldStayConnected && activeHouseholdId == householdId) {
            scheduleReconnect(householdId)
          }
        }
      }
      is ParsedRealtimeFrame.PostgresChange -> {
        _eventCount.value = _eventCount.value + 1
        _changes.tryEmit(parsed.change)
      }
      ParsedRealtimeFrame.HeartbeatAck -> {
        if (_status.value == SupabaseRealtimeStatus.CONNECTING || _status.value == SupabaseRealtimeStatus.RECONNECTING) {
          _status.value = SupabaseRealtimeStatus.CONNECTED
        }
      }
    }
  }

  private fun startHeartbeatLoop(webSocket: WebSocket, topic: String) {
    heartbeatJob?.cancel()
    heartbeatJob = scope.launch {
      while (isActive && shouldStayConnected && activeWebSocket === webSocket) {
        delay(HEARTBEAT_INTERVAL_MS)
        if (!shouldStayConnected || activeWebSocket !== webSocket) break
        webSocket.send(buildHeartbeatMessage(nextRef()))
        val freshToken = sessionStore.ensureValidAccessToken(client)
        if (!freshToken.isNullOrBlank()) {
          webSocket.send(buildAccessTokenMessage(topic, freshToken, nextRef()))
        }
      }
    }
  }

  private fun scheduleReconnect(householdId: String) {
    reconnectJob?.cancel()
    _status.value = SupabaseRealtimeStatus.RECONNECTING
    val attempt = (reconnectAttempt++).coerceAtMost(4)
    val backoffMs = (2_000L shl attempt).coerceAtMost(30_000L)
    reconnectJob = scope.launch {
      delay(backoffMs)
      if (shouldStayConnected && activeHouseholdId == householdId) {
        openSocketInternal(householdId, isReconnect = true)
      }
    }
  }

  private fun nextRef(): String = refCounter.getAndIncrement().toString()

  sealed class ParsedRealtimeFrame {
    data class JoinAck(val ok: Boolean, val reason: String = "") : ParsedRealtimeFrame()
    data object HeartbeatAck : ParsedRealtimeFrame()
    data class PostgresChange(val change: SupabaseRealtimeChange) : ParsedRealtimeFrame()
  }

  companion object {
    private const val TAG = "SupabaseRealtimeMgr"
    private const val HEARTBEAT_INTERVAL_MS = 28_000L

    val MONITORED_TABLES: List<String> = listOf(
      "household_workspaces",
      "household_members",
      "household_settings",
      "recipes",
      "planned_meals",
      "inventory_items",
      "groceries",
      "food_waste_records",
      "chores",
      "chore_rewards",
      "chore_supplies",
      "maintenance_tasks",
      "household_notes",
      "calendar_events",
      "finance_accounts",
      "finance_recurring_bills",
      "finance_credit_cards",
      "finance_transactions",
      "home_bank_accounts",
      "health_schedules",
      "health_dose_logs",
      "health_complaints",
      "medicine_cabinet",
      "role_charters",
      "pre_birth_checklist",
      "pre_birth_budget",
      "family_core_values",
      "child_training_milestones",
      "household_checklists",
      "household_routines",
      "household_goals",
      "wardrobe_items",
      "library_books",
      "relationship_people",
      "emergency_readiness",
      "space_wishlists"
    )

    @Volatile
    private var INSTANCE: SupabaseRealtimeManager? = null

    fun getInstance(context: Context): SupabaseRealtimeManager {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: SupabaseRealtimeManager(context.applicationContext).also { INSTANCE = it }
      }
    }

    fun channelTopic(householdId: String): String =
      "realtime:familyos_household_${householdId.filter { it.isLetterOrDigit() || it == '-' }}"

    fun buildJoinMessage(
      topic: String,
      householdId: String,
      accessToken: String,
      ref: String,
      tables: List<String> = MONITORED_TABLES
    ): String {
      val changesArray = JSONArray().apply {
        tables.forEach { table ->
          put(
            JSONObject()
              .put("event", "*")
              .put("schema", "public")
              .put("table", table)
              .put("filter", "household_id=eq.$householdId")
          )
        }
      }
      val config = JSONObject()
        .put("broadcast", JSONObject().put("self", false))
        .put("presence", JSONObject().put("key", ""))
        .put("postgres_changes", changesArray)
      val payload = JSONObject()
        .put("config", config)
        .put("access_token", accessToken)
      return JSONObject()
        .put("topic", topic)
        .put("event", "phx_join")
        .put("payload", payload)
        .put("ref", ref)
        .toString()
    }

    fun buildHeartbeatMessage(ref: String): String = JSONObject()
      .put("topic", "phoenix")
      .put("event", "heartbeat")
      .put("payload", JSONObject())
      .put("ref", ref)
      .toString()

    fun buildAccessTokenMessage(topic: String, accessToken: String, ref: String): String = JSONObject()
      .put("topic", topic)
      .put("event", "access_token")
      .put("payload", JSONObject().put("access_token", accessToken))
      .put("ref", ref)
      .toString()

    fun parseRealtimeFrame(rawText: String, fallbackHouseholdId: String = ""): ParsedRealtimeFrame? {
      val obj = runCatching { JSONObject(rawText) }.getOrNull() ?: return null
      val event = obj.optString("event")
      val topic = obj.optString("topic")
      val payload = obj.optJSONObject("payload") ?: JSONObject()

      return when (event) {
        "phx_reply" -> {
          val status = payload.optString("status")
          if (topic == "phoenix") {
            ParsedRealtimeFrame.HeartbeatAck
          } else {
            val reason = payload.optJSONObject("response")?.optString("reason").orEmpty()
            ParsedRealtimeFrame.JoinAck(ok = status == "ok", reason = reason)
          }
        }
        "postgres_changes" -> {
          val data = payload.optJSONObject("data") ?: payload
          val table = data.optString("table")
          if (table.isBlank()) return null
          val eventType = data.optString("type", data.optString("eventType", "UPDATE")).uppercase()
          val record = data.optJSONObject("record")
            ?: data.optJSONObject("new")
            ?: data.optJSONObject("old_record")
            ?: data.optJSONObject("old")
          val hid = record?.optString("household_id").orEmpty().ifBlank { fallbackHouseholdId }
          val recId = record?.optString("id").orEmpty()
          val domainKey = record?.optString("domain_key").orEmpty()
          ParsedRealtimeFrame.PostgresChange(
            SupabaseRealtimeChange(
              table = table,
              eventType = eventType,
              householdId = hid,
              recordId = recId,
              domainKey = domainKey
            )
          )
        }
        else -> null
      }
    }
  }
}
