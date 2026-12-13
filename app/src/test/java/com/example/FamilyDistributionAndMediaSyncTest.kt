package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.remote.SupabaseMediaSyncManager
import com.example.familyos.domain.FamilyApkShareManager
import com.example.familyos.domain.FamilyOSLocalWebServer
import com.example.familyos.domain.IsoQrCodeEncoder
import com.example.familyos.domain.LocalWebServerBridge
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FamilyDistributionAndMediaSyncTest {

  @Test
  fun isoQrEncoder_generatesValidFinderTimingAndQuietZoneForInviteAndWifiUrls() {
    val shortMatrix = IsoQrCodeEncoder.encode(
      payload = "familyos://join?code=FAM789",
      includeQuietZone = true
    )
    // Version 2 (25x25) + 4-module quiet zone on each side = 33x33 (or higher)
    assertTrue("Expected matrix size >= 29, got ${shortMatrix.size}", shortMatrix.size >= 29)
    assertEquals(0, (shortMatrix.size - 8 - 17) % 4)

    // Quiet zone border must be completely light
    for (i in 0 until shortMatrix.size) {
      assertFalse(shortMatrix[0][i])
      assertFalse(shortMatrix[i][0])
      assertFalse(shortMatrix[shortMatrix.size - 1][i])
      assertFalse(shortMatrix[i][shortMatrix.size - 1])
    }

    // Top-left 7x7 finder pattern sits at (4, 4) inside quiet zone: outer border dark, 3x3 center dark
    val q = 4
    assertTrue(shortMatrix[q][q])
    assertTrue(shortMatrix[q][q + 6])
    assertTrue(shortMatrix[q + 6][q])
    assertFalse(shortMatrix[q + 1][q + 1])
    assertTrue(shortMatrix[q + 3][q + 3])

    // Longer Wi-Fi installer URL with PIN must also encode cleanly
    val wifiMatrix = IsoQrCodeEncoder.encode(
      payload = "http://192.168.1.42:8765/install?pin=482910",
      includeQuietZone = true
    )
    val wifiVersion = (wifiMatrix.size - 8 - 17) / 4
    assertTrue(wifiVersion in 2..10)
    var darkCount = 0
    for (y in 0 until wifiMatrix.size) {
      for (x in 0 until wifiMatrix.size) {
        if (wifiMatrix[y][x]) darkCount++
      }
    }
    assertTrue("QR code should have meaningful dark module density", darkCount > 100)
  }

  @Test
  fun familyApkShareManager_formatsJoinDeepLinkAndInviteInstructions() {
    assertEquals("familyos://join?code=HOME42", FamilyApkShareManager.buildJoinDeepLink(" home-42 "))
    assertEquals("familyos://join", FamilyApkShareManager.buildJoinDeepLink("   "))

    val instructions = FamilyApkShareManager.buildFamilyInviteInstructions(
      householdName = "The Rivera Home",
      inviteCode = "ab12cd",
      wifiInstallUrl = "http://192.168.1.10:8765/install"
    )
    assertTrue(instructions.contains("The Rivera Home"))
    assertTrue(instructions.contains("AB12CD"))
    assertTrue(instructions.contains("familyos://join?code=AB12CD"))
    assertTrue(instructions.contains("http://192.168.1.10:8765/install"))
  }

  @Test
  fun localWebServer_installPageAndPinProtectedApkDownload() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val fakeApkBytes = "PK\u0003\u0004FAMILYOS_TEST_APK_PAYLOAD_1234567890".toByteArray(Charsets.UTF_8)
    val tempApk = File(context.cacheDir, "test_familyos_dist.apk").apply {
      writeBytes(fakeApkBytes)
    }

    val bridge = object : LocalWebServerBridge {
      override fun householdTitle(): String = "O'Connor <Home> & Co"
      override fun buildLiveSnapshotJson(): JSONObject = JSONObject()
      override fun buildCsvExport(datasetName: String): String = "id\n1\n"
      override fun addGroceryItem(name: String, quantity: Double, unit: String) {}
      override fun toggleGroceryItem(id: String) {}
      override fun addChore(title: String, assignee: String, points: Int) {}
      override fun completeChore(id: String) {}
      override fun toggleBillPaid(id: String) {}
      override fun logHealthDose(scheduleId: String, status: String) {}
      override fun adjustMedicineCabinet(id: String, delta: Int) {}
      override fun togglePreBirthItem(id: String) {}
      override fun activeInviteCode(): String = "K9M4P2"
      override fun installedApkFile(): File? = tempApk
      override fun appVersionLabel(): String = "2.4.0"
    }

    val server = FamilyOSLocalWebServer(bridge = bridge)
    server.start()
    try {
      val state = server.state.value
      assertTrue("Server should be running", state.isRunning)
      val port = state.port
      val validPin = state.accessPin
      assertEquals(6, validPin.length)

      // 1) GET /install renders HTML-escaped household name & invite code
      val installConn = (URL("http://127.0.0.1:$port/install?pin=$validPin").openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 4000
        readTimeout = 4000
      }
      assertEquals(200, installConn.responseCode)
      val html = installConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
      installConn.disconnect()
      assertTrue(html.contains("O&#39;Connor &lt;Home&gt; &amp; Co"))
      assertFalse(html.contains("<Home>"))
      assertTrue(html.contains("K9M4P2"))
      assertTrue(html.contains("/download/familyos.apk?pin=$validPin"))

      // 2) GET /download/familyos.apk with wrong PIN must be rejected (401)
      val wrongPinConn = (URL("http://127.0.0.1:$port/download/familyos.apk?pin=000000").openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 4000
        readTimeout = 4000
      }
      val wrongCode = wrongPinConn.responseCode
      wrongPinConn.disconnect()
      assertEquals(401, wrongCode)

      // 3) GET /download/familyos.apk with valid PIN streams exact APK bytes & MIME type
      val apkConn = (URL("http://127.0.0.1:$port/download/familyos.apk?pin=$validPin").openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 4000
        readTimeout = 4000
      }
      assertEquals(200, apkConn.responseCode)
      assertTrue(apkConn.contentType.orEmpty().startsWith("application/vnd.android.package-archive"))
      val downloaded = apkConn.inputStream.use { it.readBytes() }
      apkConn.disconnect()
      assertArrayEquals(fakeApkBytes, downloaded)
    } finally {
      server.stop()
      tempApk.delete()
    }
  }

  @Test
  fun mediaSyncManager_validatesSupabaseMediaPathsAndConfinement() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // Valid portable cloud photo paths
    val valid = SupabaseMediaSyncManager.parseSupabaseMediaPath(
      "supabase://household-media/hh-123/recipes/img_abcdef0123456789.jpg"
    )
    assertEquals("hh-123/recipes/img_abcdef0123456789.jpg", valid)
    assertTrue(SupabaseMediaSyncManager.isSupabaseMediaUri("supabase://household-media/hh-123/recipes/a.jpg"))

    // Reject path traversal, backslashes, control characters, and non-matching schemes
    assertNull(SupabaseMediaSyncManager.parseSupabaseMediaPath("supabase://household-media/../etc/passwd"))
    assertNull(SupabaseMediaSyncManager.parseSupabaseMediaPath("supabase://household-media/hh-123\\evil.jpg"))
    assertNull(SupabaseMediaSyncManager.parseSupabaseMediaPath("supabase://household-media/single_segment"))
    assertNull(SupabaseMediaSyncManager.parseSupabaseMediaPath("https://example.com/photo.jpg"))

    // Cached local file stays strictly inside filesDir/synced_media
    val cachedFile = SupabaseMediaSyncManager.cachedLocalFileForStoragePath(
      context,
      "hh-123/recipes/img_abcdef0123456789.jpg"
    )
    assertNotNull(cachedFile)
    val expectedDir = File(context.filesDir, "synced_media").canonicalPath
    assertTrue(cachedFile!!.canonicalPath.startsWith(expectedDir + File.separator))
  }
}
