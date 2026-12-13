package com.example.familyos.domain

import android.util.Log
import com.example.familyos.model.LocalWebServerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Callbacks connecting the local Wi-Fi browser web app to live FamilyOS ViewModel state.
 */
interface LocalWebServerBridge {
  fun householdTitle(): String
  fun buildLiveSnapshotJson(): JSONObject
  fun buildCsvExport(datasetName: String): String
  fun addGroceryItem(name: String, quantity: Double, unit: String)
  fun toggleGroceryItem(id: String)
  fun addChore(title: String, assignee: String, points: Int)
  fun completeChore(id: String)
  fun toggleBillPaid(id: String)
  fun logHealthDose(scheduleId: String, status: String)
  fun adjustMedicineCabinet(id: String, delta: Int)
  fun togglePreBirthItem(id: String)
  fun activeInviteCode(): String = ""
  fun installedApkFile(): java.io.File? = null
  fun appVersionLabel(): String = "1.0"
}

/**
 * Built-in local Wi-Fi HTTP server (`java.net.ServerSocket` + Kotlin Coroutines) giving the user
 * an instant desktop browser URL (`http://<phone-ip>:8765`) for all 6 FamilyOS hubs.
 *
 * Security safeguards:
 * - Random 6-digit PIN generated via [SecureRandom], compared in constant time.
 * - Random 32-byte hex Bearer token minted per PIN authentication, held only in memory.
 * - Strict 64 KB request body limit and zero wildcard CORS on authenticated API routes.
 */
class FamilyOSLocalWebServer(
  private val bridge: LocalWebServerBridge
) {
  companion object {
    private const val TAG = "FamilyOSLocalWebServer"
    private const val DEFAULT_PORT = 8765
    private const val MAX_BODY_BYTES = 64 * 1024
    private const val MAX_FAILED_PIN_ATTEMPTS = 5
    private const val PIN_LOCKOUT_MILLIS = 30_000L
  }

  private val secureRandom = SecureRandom()
  private val _state = MutableStateFlow(LocalWebServerState())
  val state: StateFlow<LocalWebServerState> = _state.asStateFlow()

  private var serverSocket: ServerSocket? = null
  private var serverScope: CoroutineScope? = null
  private var acceptJob: Job? = null

  @Volatile
  private var currentPin: String = generateSixDigitPin()

  private val failedPinAttempts = java.util.concurrent.atomic.AtomicInteger(0)
  @Volatile
  private var pinLockoutUntilMillis: Long = 0L

  private val activeTokens = java.util.Collections.synchronizedSet(mutableSetOf<String>())

  fun start(preferredPort: Int = DEFAULT_PORT) {
    if (_state.value.isRunning) return
    stop()
    val pin = generateSixDigitPin()
    currentPin = pin
    failedPinAttempts.set(0)
    pinLockoutUntilMillis = 0L
    activeTokens.clear()

    val socket = runCatching { ServerSocket(preferredPort) }
      .recoverCatching { ServerSocket(0) }
      .getOrElse { err ->
        _state.update {
          it.copy(isRunning = false, errorMessage = "Could not start local web server: ${err.message}")
        }
        return
      }

    val boundPort = socket.localPort
    val hostIp = resolveLocalIpv4Address()
    val liveUrl = "http://$hostIp:$boundPort"
    serverSocket = socket

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    serverScope = scope
    _state.value = LocalWebServerState(
      isRunning = true,
      url = liveUrl,
      port = boundPort,
      accessPin = pin,
      activeSessionsCount = 0,
      lastActivityLabel = "Listening on $liveUrl",
      errorMessage = null
    )

    acceptJob = scope.launch {
      while (isActive && !socket.isClosed) {
        val client = runCatching { socket.accept() }.getOrNull() ?: break
        launch { handleClient(client) }
      }
    }
  }

  fun stop() {
    acceptJob?.cancel()
    acceptJob = null
    runCatching { serverSocket?.close() }
    serverSocket = null
    serverScope?.cancel()
    serverScope = null
    activeTokens.clear()
    _state.update {
      it.copy(
        isRunning = false,
        activeSessionsCount = 0,
        lastActivityLabel = "Stopped"
      )
    }
  }

  fun regeneratePin() {
    val nextPin = generateSixDigitPin()
    currentPin = nextPin
    failedPinAttempts.set(0)
    pinLockoutUntilMillis = 0L
    activeTokens.clear()
    _state.update {
      it.copy(
        accessPin = nextPin,
        activeSessionsCount = 0,
        lastActivityLabel = "PIN rotated at ${nowStamp()} — browsers must re-enter PIN"
      )
    }
  }

  private fun handleClient(socket: Socket) {
    socket.use { client ->
      runCatching {
        client.soTimeout = 10_000
        val input = BufferedInputStream(client.getInputStream())
        val output = client.getOutputStream()

        val requestLine = readAsciiLine(input) ?: return
        val parts = requestLine.split(" ")
        if (parts.size < 2) {
          writeResponse(output, 400, "application/json", """{"error":"Malformed request"}""")
          return
        }
        val method = parts[0].uppercase(Locale.US)
        val rawTarget = parts[1]
        val path = rawTarget.substringBefore("?")
        val queryString = rawTarget.substringAfter("?", "")

        val headers = mutableMapOf<String, String>()
        while (true) {
          val line = readAsciiLine(input) ?: break
          if (line.isEmpty()) break
          val idx = line.indexOf(':')
          if (idx > 0) {
            headers[line.substring(0, idx).trim().lowercase(Locale.US)] =
              line.substring(idx + 1).trim()
          }
        }

        val contentLength = headers["content-length"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        if (contentLength > MAX_BODY_BYTES) {
          writeResponse(output, 413, "application/json", """{"error":"Payload too large"}""")
          return
        }
        val bodyBytes = if (contentLength > 0) readExactBytes(input, contentLength) else ByteArray(0)
        val bodyText = bodyBytes.toString(Charsets.UTF_8)

        routeRequest(method, path, queryString, headers, bodyText, output)
      }.onFailure { err ->
        Log.d(TAG, "Client handling completed with note: ${err.message}")
      }
    }
  }

  private fun routeRequest(
    method: String,
    path: String,
    queryString: String,
    headers: Map<String, String>,
    bodyText: String,
    output: OutputStream
  ) {
    if (method == "GET" && (path == "/" || path == "/index.html")) {
      val html = LocalWebAppHtmlRenderer.renderWebAppHtml(bridge.householdTitle())
      writeResponse(output, 200, "text/html; charset=utf-8", html)
      return
    }

    if (method == "GET" && (path == "/install" || path == "/install/")) {
      val suppliedPin = parseQueryParam(queryString, "pin").orEmpty().trim()
      val pinPreAuthorized = suppliedPin.isNotBlank() && isValidPinConstantTime(suppliedPin)
      val apkFile = bridge.installedApkFile()?.takeIf { it.exists() && it.isFile && it.canRead() }
      val sizeMb = if (apkFile != null) String.format(Locale.US, "%.1f MB", apkFile.length() / (1024.0 * 1024.0)) else ""
      val html = renderMobileInstallerHtml(
        householdTitle = bridge.householdTitle(),
        inviteCode = bridge.activeInviteCode(),
        versionLabel = bridge.appVersionLabel(),
        apkSizeMb = sizeMb,
        apkAvailable = apkFile != null,
        authorizedPin = if (pinPreAuthorized) suppliedPin else ""
      )
      markActivity("Opened Wi-Fi Family Installer page")
      writeResponse(output, 200, "text/html; charset=utf-8", html)
      return
    }

    if (method == "GET" && path == "/download/familyos.apk") {
      val now = System.currentTimeMillis()
      if (now < pinLockoutUntilMillis) {
        val waitSec = ((pinLockoutUntilMillis - now) / 1000L).coerceAtLeast(1L)
        writeResponse(
          output,
          429,
          "text/plain; charset=utf-8",
          "Too many failed PIN attempts. Try again in ${waitSec}s."
        )
        return
      }
      val authHeader = headers["authorization"].orEmpty()
      val bearerToken = if (authHeader.startsWith("Bearer ", ignoreCase = true)) {
        authHeader.substring(7).trim()
      } else {
        ""
      }
      val suppliedPin = parseQueryParam(queryString, "pin").orEmpty().trim()
      val authorized = (bearerToken.isNotBlank() && activeTokens.contains(bearerToken)) ||
        (suppliedPin.isNotBlank() && isValidPinConstantTime(suppliedPin))

      if (!authorized) {
        val attempts = failedPinAttempts.incrementAndGet()
        if (attempts >= MAX_FAILED_PIN_ATTEMPTS) {
          pinLockoutUntilMillis = System.currentTimeMillis() + PIN_LOCKOUT_MILLIS
          failedPinAttempts.set(0)
        }
        writeResponse(output, 401, "text/plain; charset=utf-8", "Valid 6-digit Wi-Fi PIN required to download FamilyOS APK.")
        return
      }
      failedPinAttempts.set(0)
      pinLockoutUntilMillis = 0L

      val apkFile = bridge.installedApkFile()?.takeIf { it.exists() && it.isFile && it.canRead() }
      if (apkFile == null) {
        writeResponse(output, 404, "text/plain; charset=utf-8", "FamilyOS APK file is unavailable on this host device.")
        return
      }

      markActivity("Sending FamilyOS APK over Wi-Fi")
      writeFileResponse(
        output = output,
        file = apkFile,
        contentType = FamilyApkShareManager.APK_MIME_TYPE,
        downloadFileName = "FamilyOS.apk"
      )
      return
    }

    if (method == "POST" && path == "/api/auth") {
      val now = System.currentTimeMillis()
      if (now < pinLockoutUntilMillis) {
        val waitSec = ((pinLockoutUntilMillis - now) / 1000L).coerceAtLeast(1L)
        writeResponse(
          output,
          429,
          "application/json",
          """{"error":"Too many failed PIN attempts. Try again in ${waitSec}s."}"""
        )
        return
      }
      val json = parseJsonBody(bodyText, output) ?: return
      val submittedPin = json.optString("pin").trim()
      val pinOk = MessageDigest.isEqual(
        submittedPin.toByteArray(Charsets.UTF_8),
        currentPin.toByteArray(Charsets.UTF_8)
      )
      if (!pinOk) {
        val attempts = failedPinAttempts.incrementAndGet()
        if (attempts >= MAX_FAILED_PIN_ATTEMPTS) {
          pinLockoutUntilMillis = System.currentTimeMillis() + PIN_LOCKOUT_MILLIS
          failedPinAttempts.set(0)
        }
        writeResponse(output, 401, "application/json", """{"error":"Invalid 6-digit Access PIN"}""")
        return
      }
      failedPinAttempts.set(0)
      pinLockoutUntilMillis = 0L
      val token = generateSessionToken()
      activeTokens.add(token)
      _state.update {
        it.copy(
          activeSessionsCount = activeTokens.size,
          lastActivityLabel = "Browser authenticated at ${nowStamp()}"
        )
      }
      val resp = JSONObject().put("token", token).toString()
      writeResponse(output, 200, "application/json; charset=utf-8", resp)
      return
    }

    if (path.startsWith("/api/")) {
      val authHeader = headers["authorization"].orEmpty()
      val token = if (authHeader.startsWith("Bearer ", ignoreCase = true)) {
        authHeader.substring(7).trim()
      } else {
        ""
      }
      if (token.isBlank() || !activeTokens.contains(token)) {
        writeResponse(output, 401, "application/json", """{"error":"Unauthorized"}""")
        return
      }

      when {
        method == "GET" && path == "/api/snapshot" -> {
          val snap = bridge.buildLiveSnapshotJson().toString()
          markActivity("Synced snapshot to browser")
          writeResponse(output, 200, "application/json; charset=utf-8", snap)
        }

        method == "GET" && path == "/api/export/csv" -> {
          val rawDataset = parseQueryParam(queryString, "dataset") ?: "FULL_HOUSEHOLD_SUMMARY"
          val safeDataset = rawDataset
            .filter { it.isLetterOrDigit() || it == '_' }
            .take(64)
            .ifBlank { "FULL_HOUSEHOLD_SUMMARY" }
          val csv = bridge.buildCsvExport(safeDataset)
          markActivity("Exported CSV ($safeDataset)")
          writeResponse(
            output = output,
            statusCode = 200,
            contentType = "text/csv; charset=utf-8",
            body = csv,
            extraHeaders = mapOf("Content-Disposition" to """attachment; filename="FamilyOS_$safeDataset.csv"""")
          )
        }

        method == "POST" && path == "/api/groceries/add" -> {
          val obj = parseJsonBody(bodyText, output) ?: return
          val name = obj.optString("name").trim()
          if (name.isBlank()) {
            writeResponse(output, 400, "application/json", """{"error":"Name required"}""")
            return
          }
          bridge.addGroceryItem(
            name = name,
            quantity = obj.optDouble("quantity", 1.0).let { if (it.isFinite()) it else 1.0 }.coerceIn(0.1, 999.0),
            unit = obj.optString("unit", "pcs").ifBlank { "pcs" }
          )
          markActivity("Added grocery '$name' from browser")
          writeResponse(output, 200, "application/json", """{"ok":true}""")
        }

        method == "POST" && path == "/api/groceries/toggle" -> {
          val obj = parseJsonBody(bodyText, output) ?: return
          val id = obj.optString("id")
          if (id.isNotBlank()) bridge.toggleGroceryItem(id)
          markActivity("Updated shopping item from browser")
          writeResponse(output, 200, "application/json", """{"ok":true}""")
        }

        method == "POST" && path == "/api/chores/add" -> {
          val obj = parseJsonBody(bodyText, output) ?: return
          val title = obj.optString("title").trim()
          if (title.isBlank()) {
            writeResponse(output, 400, "application/json", """{"error":"Title required"}""")
            return
          }
          bridge.addChore(
            title = title,
            assignee = obj.optString("assignee").trim(),
            points = obj.optInt("points", 15).coerceIn(1, 500)
          )
          markActivity("Added chore '$title' from browser")
          writeResponse(output, 200, "application/json", """{"ok":true}""")
        }

        method == "POST" && path == "/api/chores/toggle" -> {
          val obj = parseJsonBody(bodyText, output) ?: return
          val id = obj.optString("id")
          if (id.isNotBlank()) bridge.completeChore(id)
          markActivity("Completed chore from browser")
          writeResponse(output, 200, "application/json", """{"ok":true}""")
        }

        method == "POST" && path == "/api/finance/bills/toggle" -> {
          val obj = parseJsonBody(bodyText, output) ?: return
          val id = obj.optString("id")
          if (id.isNotBlank()) bridge.toggleBillPaid(id)
          markActivity("Updated bill payment status from browser")
          writeResponse(output, 200, "application/json", """{"ok":true}""")
        }

        method == "POST" && path == "/api/health/dose/log" -> {
          val obj = parseJsonBody(bodyText, output) ?: return
          val scheduleId = obj.optString("scheduleId")
          val status = obj.optString("status", "TAKEN")
          if (scheduleId.isNotBlank()) bridge.logHealthDose(scheduleId, status)
          markActivity("Logged medication dose ($status) from browser")
          writeResponse(output, 200, "application/json", """{"ok":true}""")
        }

        method == "POST" && path == "/api/health/cabinet/adjust" -> {
          val obj = parseJsonBody(bodyText, output) ?: return
          val id = obj.optString("id")
          val delta = obj.optInt("delta", 0).coerceIn(-10, 10)
          if (id.isNotBlank() && delta != 0) bridge.adjustMedicineCabinet(id, delta)
          markActivity("Updated medicine cabinet stock from browser")
          writeResponse(output, 200, "application/json", """{"ok":true}""")
        }

        method == "POST" && path == "/api/roles/prebirth/toggle" -> {
          val obj = parseJsonBody(bodyText, output) ?: return
          val id = obj.optString("id")
          if (id.isNotBlank()) bridge.togglePreBirthItem(id)
          markActivity("Updated pre-birth checklist from browser")
          writeResponse(output, 200, "application/json", """{"ok":true}""")
        }

        else -> writeResponse(output, 404, "application/json", """{"error":"Not found"}""")
      }
      return
    }

    writeResponse(output, 404, "text/plain; charset=utf-8", "Not found")
  }

  private fun parseJsonBody(bodyText: String, output: OutputStream): JSONObject? {
    val parsed = runCatching { JSONObject(bodyText) }.getOrNull()
    if (parsed == null) {
      writeResponse(output, 400, "application/json", """{"error":"Invalid JSON request body"}""")
    }
    return parsed
  }

  private fun markActivity(message: String) {
    _state.update { it.copy(lastActivityLabel = "$message (${nowStamp()})") }
  }

  private fun writeResponse(
    output: OutputStream,
    statusCode: Int,
    contentType: String,
    body: String,
    extraHeaders: Map<String, String> = emptyMap()
  ) {
    val reason = when (statusCode) {
      200 -> "OK"
      400 -> "Bad Request"
      401 -> "Unauthorized"
      404 -> "Not Found"
      413 -> "Payload Too Large"
      429 -> "Too Many Requests"
      else -> "Error"
    }
    val payload = body.toByteArray(Charsets.UTF_8)
    val safeContentType = contentType.replace("\r", "").replace("\n", "")
    val headerText = buildString {
      append("HTTP/1.1 $statusCode $reason\r\n")
      append("Content-Type: $safeContentType\r\n")
      append("Content-Length: ${payload.size}\r\n")
      append("Cache-Control: no-store\r\n")
      append("X-Content-Type-Options: nosniff\r\n")
      append("X-Frame-Options: DENY\r\n")
      append("Referrer-Policy: no-referrer\r\n")
      append("Connection: close\r\n")
      extraHeaders.forEach { (k, v) ->
        val safeKey = k.replace("\r", "").replace("\n", "")
        val safeVal = v.replace("\r", "").replace("\n", "")
        append("$safeKey: $safeVal\r\n")
      }
      append("\r\n")
    }
    output.write(headerText.toByteArray(Charsets.US_ASCII))
    output.write(payload)
    output.flush()
  }

  private fun isValidPinConstantTime(submittedPin: String): Boolean {
    return MessageDigest.isEqual(
      submittedPin.toByteArray(Charsets.UTF_8),
      currentPin.toByteArray(Charsets.UTF_8)
    )
  }

  private fun writeFileResponse(
    output: OutputStream,
    file: java.io.File,
    contentType: String,
    downloadFileName: String
  ) {
    val safeName = downloadFileName.filter { it.isLetterOrDigit() || it == '.' || it == '-' || it == '_' }
      .ifBlank { "FamilyOS.apk" }
    val safeContentType = contentType.replace("\r", "").replace("\n", "")
    val headerText = buildString {
      append("HTTP/1.1 200 OK\r\n")
      append("Content-Type: $safeContentType\r\n")
      append("Content-Length: ${file.length()}\r\n")
      append("Content-Disposition: attachment; filename=\"$safeName\"\r\n")
      append("Cache-Control: no-store\r\n")
      append("X-Content-Type-Options: nosniff\r\n")
      append("X-Frame-Options: DENY\r\n")
      append("Referrer-Policy: no-referrer\r\n")
      append("Connection: close\r\n")
      append("\r\n")
    }
    output.write(headerText.toByteArray(Charsets.US_ASCII))
    file.inputStream().buffered(64 * 1024).use { input ->
      val buffer = ByteArray(64 * 1024)
      while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        output.write(buffer, 0, read)
      }
    }
    output.flush()
  }

  private fun escapeHtml(raw: String): String = raw
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&#39;")

  private fun renderMobileInstallerHtml(
    householdTitle: String,
    inviteCode: String,
    versionLabel: String,
    apkSizeMb: String,
    apkAvailable: Boolean,
    authorizedPin: String
  ): String {
    val safeHome = escapeHtml(householdTitle.ifBlank { "FamilyOS Home" })
    val safeVersion = escapeHtml(versionLabel.ifBlank { "1.0" })
    val safeSize = escapeHtml(apkSizeMb)
    val cleanCode = inviteCode.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }
    val safeCode = escapeHtml(cleanCode)
    val downloadSection = when {
      !apkAvailable -> """
        <div class="alert">APK file could not be read from the host phone. Use the Share App button on the host phone instead.</div>
      """.trimIndent()
      authorizedPin.isNotBlank() -> """
        <a class="btn-primary" href="/download/familyos.apk?pin=${escapeHtml(authorizedPin)}">Download FamilyOS (.apk)${if (safeSize.isNotBlank()) " &middot; $safeSize" else ""}</a>
      """.trimIndent()
      else -> """
        <form action="/download/familyos.apk" method="GET" class="pin-form">
          <label for="pin">Enter the 6-digit PIN shown on the host phone:</label>
          <input id="pin" name="pin" type="text" inputmode="numeric" pattern="[0-9]{6}" maxlength="6" placeholder="123456" required />
          <button type="submit" class="btn-primary">Download FamilyOS (.apk)${if (safeSize.isNotBlank()) " &middot; $safeSize" else ""}</button>
        </form>
      """.trimIndent()
    }
    val inviteSection = if (safeCode.isNotBlank()) {
      """
      <div class="card">
        <div class="eyebrow">STEP 3 &middot; JOIN YOUR HOUSEHOLD</div>
        <div class="code-box">$safeCode</div>
        <p class="muted">After installing FamilyOS, open the app, create your personal email &amp; password login, and enter this Household Invite Code—or tap below:</p>
        <a class="btn-secondary" href="familyos://join?code=$safeCode">Open FamilyOS &amp; Join Household</a>
      </div>
      """.trimIndent()
    } else ""

    return """
      <!doctype html>
      <html lang="en">
      <head>
        <meta charset="utf-8" />
        <meta name="viewport" content="width=device-width,initial-scale=1" />
        <title>Install FamilyOS &middot; $safeHome</title>
        <style>
          body{margin:0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;background:#0f172a;color:#f8fafc;padding:20px;}
          .wrap{max-width:480px;margin:0 auto;display:flex;flex-direction:column;gap:16px;}
          .hero{background:linear-gradient(135deg,#1e1b4b,#312e81,#0f766e);border-radius:20px;padding:22px;box-shadow:0 12px 30px rgba(0,0,0,.35);}
          .eyebrow{font-size:11px;font-weight:800;letter-spacing:.1em;color:#a5f3fc;text-transform:uppercase;margin-bottom:6px;}
          h1{margin:0 0 8px 0;font-size:24px;}
          .sub{margin:0;color:rgba(255,255,255,.88);font-size:14px;line-height:1.45;}
          .card{background:#1e293b;border:1px solid rgba(255,255,255,.1);border-radius:18px;padding:18px;}
          .btn-primary{display:block;text-align:center;background:#10b981;color:#052e16;font-weight:800;text-decoration:none;padding:15px 18px;border-radius:14px;border:none;width:100%;box-sizing:border-box;font-size:16px;cursor:pointer;margin-top:8px;}
          .btn-secondary{display:block;text-align:center;background:#312e81;color:#fff;font-weight:700;text-decoration:none;padding:13px 16px;border-radius:12px;font-size:15px;margin-top:10px;}
          .pin-form{display:flex;flex-direction:column;gap:10px;}
          .pin-form label{font-size:13px;color:#cbd5e1;}
          .pin-form input{padding:12px;border-radius:10px;border:1px solid #475569;background:#0f172a;color:#fff;font-size:18px;letter-spacing:.2em;text-align:center;}
          .steps{margin:0;padding-left:20px;color:#e2e8f0;font-size:14px;line-height:1.6;}
          .code-box{font-family:monospace;font-size:28px;font-weight:900;letter-spacing:.22em;text-align:center;background:#0f172a;border:1px dashed #38bdf8;border-radius:12px;padding:12px;margin:10px 0;color:#e0f2fe;}
          .muted{color:#94a3b8;font-size:13px;line-height:1.45;margin:8px 0 0 0;}
          .alert{background:#7f1d1d;color:#fecaca;padding:12px;border-radius:12px;font-size:13px;}
          .footer-link{text-align:center;font-size:13px;color:#94a3b8;}
          .footer-link a{color:#7dd3fc;}
        </style>
      </head>
      <body>
        <div class="wrap">
          <div class="hero">
            <div class="eyebrow">PRIVATE FAMILY INSTALLER &middot; v$safeVersion</div>
            <h1>$safeHome</h1>
            <p class="sub">Install FamilyOS directly over your home Wi-Fi—no Google Play Store needed. All recipes, schedules, finances, health records, and family photos stay automatically synced.</p>
          </div>
          <div class="card">
            <div class="eyebrow">STEP 1 &middot; DOWNLOAD ANDROID APP</div>
            $downloadSection
          </div>
          <div class="card">
            <div class="eyebrow">STEP 2 &middot; INSTALL ON ANDROID</div>
            <ol class="steps">
              <li>Open the downloaded <strong>FamilyOS.apk</strong> file from your browser notification.</li>
              <li>If Android asks, tap <strong>Settings &rarr; Allow from this source</strong>, then tap <strong>Install</strong>.</li>
              <li>Open FamilyOS and sign up with your own email &amp; password.</li>
            </ol>
          </div>
          $inviteSection
          <div class="footer-link">Want to browse on a laptop instead? <a href="/">Open Laptop Web Dashboard</a></div>
        </div>
      </body>
      </html>
    """.trimIndent()
  }

  private fun readAsciiLine(input: BufferedInputStream): String? {
    val out = ByteArrayOutputStream()
    var prev = -1
    var readAny = false
    while (true) {
      val b = input.read()
      if (b == -1) return if (readAny) out.toString(Charsets.UTF_8.name()).trimEnd('\r') else null
      readAny = true
      if (b == '\n'.code) {
        val str = out.toString(Charsets.UTF_8.name())
        return if (prev == '\r'.code && str.endsWith("\r")) str.dropLast(1) else str
      }
      if (out.size() < 8192) out.write(b)
      prev = b
    }
  }

  private fun readExactBytes(input: BufferedInputStream, length: Int): ByteArray {
    val buf = ByteArray(length)
    var offset = 0
    while (offset < length) {
      val n = input.read(buf, offset, length - offset)
      if (n <= 0) break
      offset += n
    }
    return if (offset == length) buf else buf.copyOf(offset)
  }

  private fun parseQueryParam(query: String, key: String): String? {
    if (query.isBlank()) return null
    return query.split("&").firstNotNullOfOrNull { pair ->
      val idx = pair.indexOf('=')
      if (idx <= 0) null
      else {
        val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
        if (k == key) URLDecoder.decode(pair.substring(idx + 1), "UTF-8") else null
      }
    }
  }

  private fun generateSixDigitPin(): String {
    val value = secureRandom.nextInt(900_000) + 100_000
    return value.toString()
  }

  private fun generateSessionToken(): String {
    val bytes = ByteArray(32)
    secureRandom.nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
  }

  private fun resolveLocalIpv4Address(): String {
    return runCatching {
      val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
      val candidate = interfaces
        .filter { it.isUp && !it.isLoopback }
        .flatMap { it.inetAddresses.toList() }
        .firstOrNull { addr ->
          addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress
        }
      candidate?.hostAddress ?: "127.0.0.1"
    }.getOrDefault("127.0.0.1")
  }

  private fun nowStamp(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
}
