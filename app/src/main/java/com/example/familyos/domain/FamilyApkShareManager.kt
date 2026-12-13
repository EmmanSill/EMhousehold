package com.example.familyos.domain

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class InstalledApkInfo(
  val sourceFile: File?,
  val versionName: String,
  val sizeBytes: Long,
  val isSplitApkInstall: Boolean
) {
  val sizeMbLabel: String
    get() = if (sizeBytes <= 0L) "Unknown size" else String.format(Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))

  val isAvailable: Boolean
    get() = sourceFile != null && sourceFile.exists() && sourceFile.canRead() && sizeBytes > 0L
}

/**
 * Zero-permission phone-to-phone FamilyOS APK distribution helper.
 *
 * Reads the app's own installed package file (`applicationInfo.sourceDir`), copies it into
 * private cache (`cacheDir/shared_apks/`), and shares it through Android's [FileProvider]
 * Share Sheet (Quick Share / Nearby Share, WhatsApp, Bluetooth, Telegram, Email).
 */
object FamilyApkShareManager {

  private const val SHARED_APK_DIR = "shared_apks"
  const val APK_MIME_TYPE = "application/vnd.android.package-archive"

  fun inspectInstalledApk(context: Context): InstalledApkInfo {
    val appInfo = context.applicationInfo
    val sourcePath = appInfo.sourceDir.orEmpty()
    val sourceFile = if (sourcePath.isNotBlank()) File(sourcePath) else null
    val pkgInfo = runCatching {
      context.packageManager.getPackageInfo(context.packageName, 0)
    }.getOrNull()
    val versionName = pkgInfo?.versionName?.ifBlank { "1.0" } ?: "1.0"
    val splitCount = appInfo.splitSourceDirs?.size ?: 0
    return InstalledApkInfo(
      sourceFile = sourceFile?.takeIf { it.exists() && it.canRead() },
      versionName = versionName,
      sizeBytes = sourceFile?.takeIf { it.exists() }?.length() ?: 0L,
      isSplitApkInstall = splitCount > 0
    )
  }

  /**
   * Copies the installed APK into `cacheDir/shared_apks/` with a clean family-friendly filename.
   */
  suspend fun prepareShareableApkFile(context: Context): Result<File> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      val info = inspectInstalledApk(context)
      val source = info.sourceFile
        ?: error("Installed FamilyOS APK could not be located on this device.")

      val dir = File(context.cacheDir, SHARED_APK_DIR).apply { mkdirs() }
      // Remove stale APK copies before writing the latest build
      dir.listFiles()?.forEach { existing ->
        if (existing.isFile && existing.name.endsWith(".apk", ignoreCase = true)) {
          existing.delete()
        }
      }

      val safeVersion = info.versionName.filter { it.isLetterOrDigit() || it == '.' || it == '-' }.ifBlank { "1.0" }
      val target = File(dir, "FamilyOS-v$safeVersion.apk")
      source.inputStream().use { input ->
        target.outputStream().use { output ->
          input.copyTo(output, bufferSize = 64 * 1024)
        }
      }
      require(target.exists() && target.length() > 0L) {
        "Failed to prepare FamilyOS APK for sharing."
      }
      target
    }
  }

  /**
   * Launches the Android Share Sheet to send the prepared APK file via Quick Share / Nearby Share,
   * WhatsApp, Bluetooth, Telegram, or Email using a zero-permission [FileProvider] URI.
   */
  fun launchApkShareSheet(
    context: Context,
    apkFile: File,
    householdName: String,
    inviteCode: String
  ): Result<Unit> = runCatching {
    val contentUri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      apkFile
    )
    val inviteText = buildFamilyInviteInstructions(
      householdName = householdName,
      inviteCode = inviteCode,
      wifiInstallUrl = ""
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = APK_MIME_TYPE
      putExtra(Intent.EXTRA_STREAM, contentUri)
      putExtra(Intent.EXTRA_SUBJECT, "Install FamilyOS (${householdName.ifBlank { "Our Family" }})")
      putExtra(Intent.EXTRA_TEXT, inviteText)
      clipData = ClipData.newUri(context.contentResolver, apkFile.name, contentUri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, "Send FamilyOS App to Family Member").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
  }

  /**
   * Builds a clear, friendly message with install steps and the 6-character household invite code.
   */
  fun buildFamilyInviteInstructions(
    householdName: String,
    inviteCode: String,
    wifiInstallUrl: String = ""
  ): String {
    val homeTitle = householdName.ifBlank { "Our Family" }
    val cleanCode = inviteCode.trim().uppercase(Locale.US)
    return buildString {
      appendLine("Join \"$homeTitle\" on FamilyOS!")
      appendLine()
      if (wifiInstallUrl.isNotBlank()) {
        appendLine("Download over home Wi-Fi: $wifiInstallUrl")
        appendLine()
      }
      appendLine("How to install on Android:")
      appendLine("1. Tap the FamilyOS APK file and tap 'Allow from this source' if prompted.")
      appendLine("2. Open FamilyOS and open Web App & Supabase Hub (or tap the join link below).")
      appendLine("3. Sign up with your own email & password, then enter our Household Invite Code:")
      if (cleanCode.isNotBlank()) {
        appendLine()
        appendLine("Household Invite Code: $cleanCode")
        appendLine("Quick Join Link: ${buildJoinDeepLink(cleanCode)}")
      }
    }.trim()
  }

  fun buildJoinDeepLink(inviteCode: String): String {
    val cleanCode = inviteCode.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }
    return if (cleanCode.isNotBlank()) "familyos://join?code=$cleanCode" else "familyos://join"
  }
}
