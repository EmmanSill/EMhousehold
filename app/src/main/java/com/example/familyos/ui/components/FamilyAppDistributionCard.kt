package com.example.familyos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.FamilyApkShareManager
import com.example.familyos.domain.IsoQrCodeEncoder
import com.example.familyos.model.LocalWebServerState
import com.example.familyos.model.SupabaseCloudState
import kotlin.math.ceil

/**
 * Renders a genuine camera-scannable ISO/IEC 18004 QR code on a crisp high-contrast white card
 * so Android & iPhone cameras scan reliably in both Light and Dark themes.
 */
@Composable
fun ScannableQrCodeView(
  payload: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  size: Dp = 200.dp
) {
  val matrix = remember(payload) {
    runCatching { IsoQrCodeEncoder.encode(payload, includeQuietZone = true) }.getOrNull()
  }

  Surface(
    modifier = modifier
      .size(size)
      .semantics { this.contentDescription = contentDescription },
    shape = RoundedCornerShape(16.dp),
    color = Color.White,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    if (matrix != null) {
      Canvas(
        modifier = Modifier
          .size(size)
          .padding(10.dp)
      ) {
        val count = matrix.size
        if (count <= 0) return@Canvas
        val cell = minOf(this.size.width, this.size.height) / count.toFloat()
        val offsetX = (this.size.width - cell * count) / 2f
        val offsetY = (this.size.height - cell * count) / 2f
        val drawCell = ceil(cell.toDouble()).toFloat().coerceAtLeast(1f)
        val darkInk = Color(0xFF0F172A)

        drawRect(color = Color.White)
        for (y in 0 until count) {
          for (x in 0 until count) {
            if (matrix[y][x]) {
              drawRect(
                color = darkInk,
                topLeft = Offset(offsetX + x * cell, offsetY + y * cell),
                size = Size(drawCell, drawCell)
              )
            }
          }
        }
      }
    } else {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = "QR unavailable",
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFF475569)
        )
      }
    }
  }
}

/**
 * Complete private family distribution & onboarding card:
 * 1) Direct phone-to-phone APK sharing (Quick Share / Nearby Share, WhatsApp, Bluetooth, Email)
 * 2) Same Wi-Fi scannable QR installer (`/install?pin=...` -> `/download/familyos.apk`)
 * 3) Scannable Household Invite QR (`familyos://join?code=XXXXXX`) + automatic Supabase photo sync
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyAppDistributionCard(
  householdName: String,
  supabaseState: SupabaseCloudState,
  localWebServerState: LocalWebServerState,
  onShareApk: () -> Unit,
  onStartWifiServer: () -> Unit,
  onStopWifiServer: () -> Unit,
  onRegenerateWifiPin: () -> Unit,
  onSyncPhotosNow: () -> Unit,
  onCopyText: (label: String, text: String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val apkInfo = remember(context) { FamilyApkShareManager.inspectInstalledApk(context) }
  var selectedMode by rememberSaveable { mutableIntStateOf(0) } // 0 = APK Share, 1 = Wi-Fi QR
  var showJoinQr by rememberSaveable { mutableStateOf(false) }

  val effectiveHomeName = supabaseState.householdName.ifBlank { householdName.ifBlank { "Our Family" } }
  val activeInviteCode = supabaseState.inviteCode.trim().uppercase()
  val wifiInstallBaseUrl = if (localWebServerState.url.isNotBlank()) {
    "${localWebServerState.url.trimEnd('/')}/install"
  } else {
    ""
  }
  val wifiInstallQrUrl = if (wifiInstallBaseUrl.isNotBlank() && localWebServerState.accessPin.isNotBlank()) {
    "$wifiInstallBaseUrl?pin=${localWebServerState.accessPin}"
  } else {
    wifiInstallBaseUrl
  }
  val joinDeepLink = FamilyApkShareManager.buildJoinDeepLink(activeInviteCode)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("card_family_app_distribution"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(46.dp)
            .background(
              brush = Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.primary,
                  MaterialTheme.colorScheme.tertiary
                )
              ),
              shape = RoundedCornerShape(14.dp)
            ),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.InstallMobile,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(24.dp)
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Share App & Invite Family",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Send FamilyOS phone-to-phone without Google Play — every phone syncs live with photos",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      // Mode Switcher Chips (48dp+ interactive height)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = selectedMode == 0,
          onClick = { selectedMode = 0 },
          label = { Text("Phone-to-Phone APK") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.Share,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("chip_distribution_mode_apk")
        )
        FilterChip(
          selected = selectedMode == 1,
          onClick = { selectedMode = 1 },
          label = { Text("Same Wi-Fi QR") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.QrCode2,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("chip_distribution_mode_wifi_qr")
        )
      }

      if (selectedMode == 0) {
        // MODE 1: Direct APK Share via Quick Share / Nearby Share / WhatsApp / Bluetooth
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Installed FamilyOS Package",
                  style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                  )
                )
                Text(
                  text = if (apkInfo.isAvailable) {
                    "Version ${apkInfo.versionName} • ${apkInfo.sizeMbLabel} • Ready to send"
                  } else {
                    "Package info unavailable on this runtime"
                  },
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                )
              }
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
              ) {
                Text(
                  text = "Private APK",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                  ),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
              }
            }

            if (apkInfo.isSplitApkInstall) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
              ) {
                Text(
                  text = "Note: This device uses a split install. If a family phone cannot open the shared APK, build and share a universal APK or use the Same Wi-Fi QR tab.",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                  ),
                  modifier = Modifier.padding(10.dp)
                )
              }
            }

            Button(
              onClick = onShareApk,
              enabled = !supabaseState.isPreparingApkShare && apkInfo.isAvailable,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("btn_share_family_apk"),
              shape = RoundedCornerShape(14.dp)
            ) {
              if (supabaseState.isPreparingApkShare) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Preparing FamilyOS APK...")
              } else {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share FamilyOS APK (Quick Share / WhatsApp)")
              }
            }

            OutlinedButton(
              onClick = {
                val instructions = FamilyApkShareManager.buildFamilyInviteInstructions(
                  householdName = effectiveHomeName,
                  inviteCode = activeInviteCode,
                  wifiInstallUrl = wifiInstallBaseUrl
                )
                onCopyText("Family install instructions", instructions)
              },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_copy_family_invite_guide"),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Copy Install & Invite Message")
            }
          }
        }
      } else {
        // MODE 2: Same Wi-Fi Browser QR Installer
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.36f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            if (!localWebServerState.isRunning) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Wifi,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary
                )
                Text(
                  text = "Start the local Wi-Fi installer so any family member on your home Wi-Fi can scan a QR code with their phone camera and download FamilyOS directly.",
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                )
              }
              Button(
                onClick = onStartWifiServer,
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 50.dp)
                  .testTag("btn_start_wifi_installer"),
                shape = RoundedCornerShape(14.dp)
              ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start Wi-Fi QR Installer Server")
              }
            } else {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                ScannableQrCodeView(
                  payload = wifiInstallQrUrl,
                  contentDescription = "Scannable Wi-Fi installer QR code for $wifiInstallBaseUrl",
                  size = 204.dp,
                  modifier = Modifier.testTag("qr_wifi_apk_installer")
                )
                Text(
                  text = "Scan with another family phone's camera on the same Wi-Fi",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Text(
                      text = wifiInstallBaseUrl,
                      style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                      ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                      )
                      Text(
                        text = "Download PIN: ${localWebServerState.accessPin} (included in QR)",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontFamily = FontFamily.Monospace,
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      )
                    }
                  }
                }
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  FilledTonalButton(
                    onClick = { onCopyText("Wi-Fi installer link", wifiInstallQrUrl) },
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("btn_copy_wifi_install_url")
                  ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Link")
                  }
                  OutlinedButton(
                    onClick = onRegenerateWifiPin,
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("btn_refresh_wifi_install_pin")
                  ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New PIN")
                  }
                  OutlinedButton(
                    onClick = onStopWifiServer,
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("btn_stop_wifi_installer")
                  ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Stop")
                  }
                }
              }
            }
          }
        }
      }

      // Concise 3-step install guide
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = "3-Step Family Phone Setup",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "1. Tap the FamilyOS APK file and allow 'Install unknown apps' for that app.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
          Text(
            text = "2. Open FamilyOS -> Web App & Supabase -> Sign up with their own email & password.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
          Text(
            text = "3. Enter the Household Invite Code below (or scan the Join QR) to sync all data & photos.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      // Household Invite Pass + Join QR
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Household Invite Code",
              style = MaterialTheme.typography.labelMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
              )
            )
            Text(
              text = if (activeInviteCode.isNotBlank()) {
                "$effectiveHomeName • $activeInviteCode"
              } else {
                "Sign in & create a household below to generate your Invite Code"
              },
              style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = if (activeInviteCode.isNotBlank()) FontFamily.Monospace else FontFamily.Default,
                fontWeight = FontWeight.ExtraBold,
                color = if (activeInviteCode.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
          }
          if (activeInviteCode.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              FilledTonalButton(
                onClick = { onCopyText("Household invite code", activeInviteCode) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("btn_copy_household_invite_code")
              ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy invite code", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy")
              }
              OutlinedButton(
                onClick = { showJoinQr = !showJoinQr },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("btn_toggle_join_household_qr")
              ) {
                Icon(Icons.Default.QrCode2, contentDescription = "Toggle join household QR", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (showJoinQr) "Hide QR" else "Join QR")
              }
            }
          }
        }

        AnimatedVisibility(
          visible = showJoinQr && activeInviteCode.isNotBlank(),
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            ScannableQrCodeView(
              payload = joinDeepLink,
              contentDescription = "Join household QR code for invite code $activeInviteCode",
              size = 184.dp,
              modifier = Modifier.testTag("qr_join_household")
            )
            Text(
              text = "Scan inside FamilyOS (or phone camera) to pre-fill invite code $activeInviteCode",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
          }
        }
      }

      // Automatic Multi-Device Photo Sync Bar
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.PhotoLibrary,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp)
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Automatic Photo Sync",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = "Recipes, portraits, chores, wardrobe & journal • ${supabaseState.photosUploadedCount} uploaded · ${supabaseState.photosCachedCount} cached",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
          }
          FilledTonalButton(
            onClick = onSyncPhotosNow,
            enabled = supabaseState.isSignedIn && supabaseState.householdId.isNotBlank() && !supabaseState.isSyncingPhotos,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_sync_family_photos_now")
          ) {
            if (supabaseState.isSyncingPhotos) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Sync Now")
            }
          }
        }
      }
    }
  }
}

/**
 * Compact 1-tap entry card placed in Sync Center & Settings so family admins can immediately
 * launch phone-to-phone APK sharing, Wi-Fi QR installation, and household invite codes.
 */
@Composable
fun FamilyShareEntryCard(
  householdName: String,
  inviteCode: String,
  onOpenShareHub: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    onClick = onOpenShareHub,
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 72.dp)
      .testTag("card_open_family_app_share"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.InstallMobile,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.size(22.dp)
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Share App with Family",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
          text = if (inviteCode.isNotBlank()) {
            "Send APK via Quick Share / Wi-Fi QR • Invite $inviteCode"
          } else {
            "Send FamilyOS phone-to-phone & sync ${householdName.ifBlank { "your household" }}"
          },
          style = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant
          ),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = "Open Share App and Invite Family",
        tint = MaterialTheme.colorScheme.primary
      )
    }
  }
}
