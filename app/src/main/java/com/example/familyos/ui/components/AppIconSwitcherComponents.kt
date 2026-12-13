package com.example.familyos.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.familyos.domain.AppBrandingController
import com.example.familyos.model.LauncherIconPreset
import com.example.familyos.model.LauncherPhotoFrameStyle
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroAccentSoft
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroSurface

@DrawableRes
private fun LauncherIconPreset.rasterArtworkRes(): Int? = when (this) {
  LauncherIconPreset.DEFAULT_BOTANICAL -> R.drawable.royal_indigo_sanctuary_icon_1795903993901
  LauncherIconPreset.EMERALD_HEARTH -> R.drawable.icon_emerald_clean
  LauncherIconPreset.SUNRISE_CORAL -> R.drawable.icon_sunrise_clean
  LauncherIconPreset.MIDNIGHT_AURORA -> R.drawable.icon_midnight_clean
  else -> null
}

private fun LauncherIconPreset.vectorLayerPair(): Pair<Int, Int>? = when (this) {
  LauncherIconPreset.COASTAL_BREEZE -> R.drawable.ic_launcher_bg_coastal to R.drawable.ic_launcher_fg_coastal
  LauncherIconPreset.WARM_TERRACOTTA -> R.drawable.ic_launcher_bg_terracotta to R.drawable.ic_launcher_fg_terracotta
  LauncherIconPreset.SOFT_LAVENDER -> R.drawable.ic_launcher_bg_lavender to R.drawable.ic_launcher_fg_lavender
  LauncherIconPreset.ESPRESSO_GOLD -> R.drawable.ic_launcher_bg_espresso to R.drawable.ic_launcher_fg_espresso
  else -> null
}

/**
 * Renders the authentic adaptive launcher icon artwork for any [LauncherIconPreset] inside
 * any Android launcher mask shape (Circle, Squircle, Rounded Square).
 */
@Composable
fun LauncherIconArtworkSwatch(
  preset: LauncherIconPreset,
  size: Dp = 56.dp,
  shape: Shape = RoundedCornerShape(16.dp),
  showBorder: Boolean = true,
  modifier: Modifier = Modifier
) {
  val rasterRes = preset.rasterArtworkRes()
  val vectorPair = preset.vectorLayerPair()
  val bg = Color(preset.previewBgArgb)
  val fg = Color(preset.previewFgArgb)

  Box(
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(bg)
      .then(
        if (showBorder) {
          Modifier.border(1.dp, fg.copy(alpha = 0.45f), shape)
        } else {
          Modifier
        }
      ),
    contentAlignment = Alignment.Center
  ) {
    when {
      rasterRes != null -> {
        Image(
          painter = painterResource(id = rasterRes),
          contentDescription = "${preset.displayName} app icon",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
      }
      vectorPair != null -> {
        Image(
          painter = painterResource(id = vectorPair.first),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
        Image(
          painter = painterResource(id = vectorPair.second),
          contentDescription = "${preset.displayName} app icon",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize()
        )
      }
    }
  }
}

/**
 * Compact quick-access banner shown near the top of Settings so any user can see their active
 * App Icon and tap once to open the full App Icon Studio.
 */
@Composable
fun QuickAppIconAccessCard(
  activePreset: LauncherIconPreset,
  appName: String,
  onOpenIconStudio: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("settings_quick_app_icon_card"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onOpenIconStudio)
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      LauncherIconArtworkSwatch(
        preset = activePreset,
        size = 52.dp,
        shape = RoundedCornerShape(14.dp)
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp)
      ) {
        Text(
          text = "App Icon",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
          text = "${activePreset.displayName} • ${LauncherIconPreset.entries.size} adaptive styles + custom photo",
          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }
      FilledTonalButton(
        onClick = onOpenIconStudio,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("btn_open_app_icon_studio")
      ) {
        Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text("Change", fontWeight = FontWeight.Bold)
      }
    }
  }
}

/**
 * Dedicated, instant one-tap App Icon Studio accessible to EVERY user (no admin gate required).
 * Lets users switch among all 8 curated adaptive Android Home Screen & App Drawer icons with one
 * tap, preview them in Circle / Squircle / Rounded masks, or pin any personal photo from their
 * gallery directly to the Android Home Screen via zero-permission Photo Picker.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppIconStudioCard(
  activePreset: LauncherIconPreset,
  appName: String,
  onSelectPreset: (LauncherIconPreset) -> Unit,
  onPinPersonalPhotoIcon: (Uri, LauncherPhotoFrameStyle) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val isPinSupported = remember(context) {
    AppBrandingController.isCustomHomeIconPinSupported(context)
  }
  var selectedPhotoFrame by remember { mutableStateOf(LauncherPhotoFrameStyle.ADAPTIVE_FULL_BLEED) }

  val personalPhotoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      onPinPersonalPhotoIcon(uri, selectedPhotoFrame)
    }
  }

  val heroDeep = moodHeroDeepSurface()
  val heroSurface = moodHeroSurface()
  val heroInk = moodHeroInk()
  val heroAccent = moodHeroAccent()
  val heroAccentSoft = moodHeroAccentSoft()

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("app_icon_studio_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = Icons.Default.Apps,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
          )
          Column {
            Text(
              text = "App Icon Studio",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "Tap any icon below to change your Home Screen & App Drawer icon right away",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }
      }

      // Live Multi-Shape Home Screen Preview of Active Icon
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(Brush.horizontalGradient(listOf(heroDeep, heroSurface)))
          .border(1.dp, heroAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Active Home Icon: ${activePreset.displayName}",
              style = MaterialTheme.typography.labelLarge.copy(
                color = heroInk,
                fontWeight = FontWeight.ExtraBold
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = activePreset.tagline,
              style = MaterialTheme.typography.labelSmall.copy(
                color = heroAccentSoft.copy(alpha = 0.92f)
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically
        ) {
          val previewShapes = listOf(
            "Circle" to CircleShape,
            "Squircle" to RoundedCornerShape(percent = 28),
            "Rounded" to RoundedCornerShape(12.dp)
          )
          previewShapes.forEach { (label, shape) ->
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.width(86.dp)
            ) {
              LauncherIconArtworkSwatch(
                preset = activePreset,
                size = 54.dp,
                shape = shape
              )
              Text(
                text = appName,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = heroInk,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
              )
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = heroAccentSoft.copy(alpha = 0.85f),
                  fontSize = 9.sp
                )
              )
            }
          }
        }
      }

      // 8 Curated Adaptive Icons Grid (Instant One-Tap Switching!)
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 460.dp) 4 else 2
        val presets = LauncherIconPreset.entries
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          presets.chunked(columns).forEach { rowPresets ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              rowPresets.forEach { preset ->
                val isSelected = preset == activePreset
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                  } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                  },
                  border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                  ),
                  onClick = { onSelectPreset(preset) },
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("app_icon_tile_${preset.name.lowercase()}")
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                      LauncherIconArtworkSwatch(
                        preset = preset,
                        size = 58.dp,
                        shape = RoundedCornerShape(16.dp)
                      )
                      if (isSelected) {
                        Surface(
                          shape = CircleShape,
                          color = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(20.dp)
                        ) {
                          Box(contentAlignment = Alignment.Center) {
                            Icon(
                              imageVector = Icons.Default.CheckCircle,
                              contentDescription = "Active app icon",
                              tint = MaterialTheme.colorScheme.onPrimary,
                              modifier = Modifier.size(16.dp)
                            )
                          }
                        }
                      }
                    }
                    Text(
                      text = preset.shortLabel,
                      style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                      ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      textAlign = TextAlign.Center
                    )
                    Text(
                      text = if (isSelected) "Active" else "Tap to apply",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                      ),
                      maxLines = 1
                    )
                  }
                }
              }
              if (rowPresets.size < columns) {
                repeat(columns - rowPresets.size) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      // Custom Photo Home Screen Icon Section (zero-permission Android Photo Picker)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = Icons.Default.PhotoLibrary,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp)
          )
          Text(
            text = "Or Use Your Own Photo as a Home Icon",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
          )
        }
        Text(
          text = "Pick any photo from your gallery to pin a custom adaptive shortcut icon onto your Home Screen.",
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          LauncherPhotoFrameStyle.entries.forEach { frame ->
            FilterChip(
              selected = selectedPhotoFrame == frame,
              onClick = { selectedPhotoFrame = frame },
              label = { Text(frame.shortLabel) },
              modifier = Modifier.testTag("chip_personal_icon_frame_${frame.name.lowercase()}")
            )
          }
        }
        OutlinedButton(
          onClick = {
            personalPhotoPicker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          enabled = isPinSupported,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_pick_personal_photo_app_icon")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isPinSupported) {
              "Pick Photo & Add to Home Screen"
            } else {
              "Pinned Photo Icons Unsupported by Current Launcher"
            },
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}

@Composable
fun AppIconPickerDialog(
  activePreset: LauncherIconPreset,
  appName: String,
  onSelectPreset: (LauncherIconPreset) -> Unit,
  onPinPersonalPhotoIcon: (Uri, LauncherPhotoFrameStyle) -> Unit,
  onDismiss: () -> Unit
) {
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Change App Icon",
    subtitle = "Changes your Android Home Screen & App Drawer icon",
    modifier = Modifier.testTag("app_icon_picker_dialog"),
    footer = {
      FilledTonalButton(
        onClick = onDismiss,
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("btn_close_app_icon_dialog")
      ) {
        Text("Done", fontWeight = FontWeight.Bold)
      }
    }
  ) {
    AppIconStudioCard(
      activePreset = activePreset,
      appName = appName,
      onSelectPreset = onSelectPreset,
      onPinPersonalPhotoIcon = onPinPersonalPhotoIcon
    )
  }
}
