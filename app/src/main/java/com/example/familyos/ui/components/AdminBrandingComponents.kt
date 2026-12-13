package com.example.familyos.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Water
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.AppBrandingController
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AppLogoMode
import com.example.familyos.model.AppLogoPreset
import com.example.familyos.model.LauncherIconPreset
import com.example.familyos.model.LauncherIconSource
import com.example.familyos.model.LauncherPhotoFrameStyle
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroAccentSoft
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroOnAccent
import com.example.ui.theme.moodHeroSoftSurface
import com.example.ui.theme.moodHeroSurface
import kotlinx.coroutines.launch

fun AppLogoPreset.vectorIcon(): ImageVector = when (this) {
  AppLogoPreset.BOTANICAL_SPA -> Icons.Default.Spa
  AppLogoPreset.SUNLIT_HEARTH -> Icons.Default.Home
  AppLogoPreset.KITCHEN_CULINARY -> Icons.Default.RestaurantMenu
  AppLogoPreset.SPARK_WISH -> Icons.Default.AutoAwesome
  AppLogoPreset.COASTAL_HORIZON -> Icons.Default.Water
  AppLogoPreset.SHIELD_CREST -> Icons.Default.Shield
}

fun LauncherIconPreset.vectorIcon(): ImageVector = when (this) {
  LauncherIconPreset.DEFAULT_BOTANICAL -> Icons.Default.Spa
  LauncherIconPreset.COASTAL_BREEZE -> Icons.Default.Water
  LauncherIconPreset.WARM_TERRACOTTA -> Icons.Default.Home
  LauncherIconPreset.SOFT_LAVENDER -> Icons.Default.AutoAwesome
  LauncherIconPreset.ESPRESSO_GOLD -> Icons.Default.Shield
  LauncherIconPreset.EMERALD_HEARTH -> Icons.Default.Home
  LauncherIconPreset.SUNRISE_CORAL -> Icons.Default.AutoAwesome
  LauncherIconPreset.MIDNIGHT_AURORA -> Icons.Default.Spa
}

/**
 * Renders the Admin-customized household brand emblem across headers, drawer, welcome cover,
 * auth gate, and settings previews. Falls back cleanly from uploaded photo -> monogram -> preset icon.
 */
@Composable
fun AppBrandLogo(
  branding: AppBrandingConfig,
  size: Dp = 40.dp,
  shape: Shape = CircleShape,
  containerColor: Color = moodHeroSoftSurface(),
  accentColor: Color = moodHeroAccent(),
  borderColor: Color = accentColor.copy(alpha = 0.55f),
  contentDescription: String? = branding.effectiveAppName,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val decodedBitmap = remember(context, branding.logoPhotoBase64, branding.logoMode) {
    if (branding.logoMode == AppLogoMode.CUSTOM_PHOTO && branding.logoPhotoBase64.isNotBlank()) {
      AppBrandingController.loadBestLogoBitmap(context, branding, preferHighRes = false)?.asImageBitmap()
    } else {
      null
    }
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(containerColor)
      .border(1.dp, borderColor, shape),
    contentAlignment = Alignment.Center
  ) {
    when {
      decodedBitmap != null -> {
        Image(
          bitmap = decodedBitmap,
          contentDescription = contentDescription,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .testTag("app_brand_logo_image")
        )
      }

      branding.logoMode == AppLogoMode.MONOGRAM_BADGE -> {
        val fontSizeSp = (size.value * 0.36f).coerceIn(10f, 24f).sp
        Text(
          text = branding.monogramInitials,
          style = MaterialTheme.typography.titleSmall.copy(
            color = accentColor,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSizeSp,
            letterSpacing = 0.5.sp
          ),
          maxLines = 1
        )
      }

      else -> {
        Icon(
          imageVector = branding.logoPreset.vectorIcon(),
          contentDescription = contentDescription,
          tint = accentColor,
          modifier = Modifier.size(size * 0.54f)
        )
      }
    }
  }
}

/**
 * Renders an accurate adaptive-mask preview of the custom uploaded Home screen launcher icon
 * (matching Android's 72% inner safe-zone framing) or falls back cleanly to the selected preset.
 */
@Composable
fun CustomLauncherIconPreviewTile(
  branding: AppBrandingConfig,
  size: Dp = 48.dp,
  shape: Shape = RoundedCornerShape(14.dp),
  contentDescription: String? = "Home screen icon preview",
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val moodBg = moodHeroDeepSurface()
  val moodAccent = moodHeroAccent()
  val moodBgArgb = moodBg.toArgb()
  val moodAccentArgb = moodAccent.toArgb()

  val adaptivePreviewBitmap = remember(
    context,
    branding.effectiveLauncherPhotoBase64,
    branding.launcherPhotoFrameStyle,
    branding.hasCustomLauncherPhoto,
    moodBgArgb,
    moodAccentArgb
  ) {
    if (branding.hasCustomLauncherPhoto) {
      val decoded = AppBrandingController.loadBestLogoBitmap(context, branding, preferHighRes = true)
        ?: AppBrandingController.decodeLogoBitmap(branding.effectiveLauncherPhotoBase64)
      decoded?.let { src ->
        val composed = AppBrandingController.buildAdaptiveLauncherBitmap(
          source = src,
          frameStyle = branding.launcherPhotoFrameStyle,
          moodBgArgb = moodBgArgb,
          moodAccentArgb = moodAccentArgb
        )
        if (!src.isRecycled) src.recycle()
        composed.asImageBitmap()
      }
    } else {
      null
    }
  }

  if (adaptivePreviewBitmap != null) {
    Box(
      modifier = modifier
        .size(size)
        .clip(shape)
        .border(1.dp, moodAccent.copy(alpha = 0.45f), shape),
      contentAlignment = Alignment.Center
    ) {
      Image(
        bitmap = adaptivePreviewBitmap,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
    }
  } else {
    val launcherBg = Color(branding.launcherIconPreset.previewBgArgb)
    val launcherFg = Color(branding.launcherIconPreset.previewFgArgb)
    Box(
      modifier = modifier
        .size(size)
        .clip(shape)
        .background(launcherBg)
        .border(1.dp, launcherFg.copy(alpha = 0.55f), shape),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = branding.launcherIconPreset.vectorIcon(),
        contentDescription = contentDescription,
        tint = launcherFg,
        modifier = Modifier.size(size * 0.52f)
      )
    }
  }
}

/**
 * Calm, mood-tinted 1-tap household sync banner displayed to family members whenever an Admin
 * publishes a new uploaded Home screen launcher photo icon that hasn't been pinned on this device.
 */
@Composable
fun SyncedHomeIconPinBanner(
  branding: AppBrandingConfig,
  onPinNow: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  val heroDeep = moodHeroDeepSurface()
  val heroSurface = moodHeroSurface()
  val heroInk = moodHeroInk()
  val heroAccent = moodHeroAccent()
  val heroAccentSoft = moodHeroAccentSoft()
  val heroOnAccent = moodHeroOnAccent()

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .testTag("synced_home_icon_pin_banner"),
    shape = RoundedCornerShape(16.dp),
    shadowElevation = 2.dp,
    border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.45f))
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(Brush.horizontalGradient(listOf(heroDeep, heroSurface)))
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      CustomLauncherIconPreviewTile(
        branding = branding,
        size = 44.dp,
        shape = CircleShape,
        contentDescription = "${branding.effectiveAppName} Home screen icon"
      )

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "New Home Icon: ${branding.effectiveAppName}",
          style = MaterialTheme.typography.labelLarge.copy(
            color = heroInk,
            fontWeight = FontWeight.ExtraBold
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "Shared by ${branding.updatedByName.ifBlank { "Household Admin" }} • Tap to pin to Home",
          style = MaterialTheme.typography.labelSmall.copy(
            color = heroAccentSoft.copy(alpha = 0.92f),
            fontSize = 10.5.sp
          ),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }

      Button(
        onClick = onPinNow,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = heroAccent,
          contentColor = heroOnAccent
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("btn_banner_pin_home_icon")
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
          contentDescription = null,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text("Pin", fontWeight = FontWeight.ExtraBold, maxLines = 1)
      }

      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .size(48.dp)
          .testTag("btn_banner_dismiss_home_icon")
      ) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Dismiss Home screen icon prompt",
          tint = heroInk.copy(alpha = 0.72f),
          modifier = Modifier.size(18.dp)
        )
      }
    }
  }
}

@Composable
fun AdminBrandingStudioCard(
  currentBranding: AppBrandingConfig,
  householdName: String,
  actorGovernance: ActorGovernanceContext,
  onSaveBranding: (AppBrandingConfig) -> Unit,
  onResetBranding: () -> Unit,
  onProcessLogoUri: suspend (Uri) -> Result<String>,
  onProcessLauncherIconUri: suspend (Uri) -> Result<String> = onProcessLogoUri,
  onPinCustomHomeIcon: (AppBrandingConfig, Boolean) -> Unit = { _, _ -> },
  onShowBanner: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val canEdit = actorGovernance.canManageMemberPermissions()
  val scope = rememberCoroutineScope()

  var draftName by remember(currentBranding) { mutableStateOf(currentBranding.effectiveAppName) }
  var draftTagline by remember(currentBranding) { mutableStateOf(currentBranding.effectiveTagline) }
  var draftMode by remember(currentBranding) { mutableStateOf(currentBranding.logoMode) }
  var draftPreset by remember(currentBranding) { mutableStateOf(currentBranding.logoPreset) }
  var draftPhotoBase64 by remember(currentBranding) { mutableStateOf(currentBranding.logoPhotoBase64) }
  var draftLauncherPreset by remember(currentBranding) { mutableStateOf(currentBranding.launcherIconPreset) }
  var draftLauncherFrameStyle by remember(currentBranding) { mutableStateOf(currentBranding.launcherPhotoFrameStyle) }
  var isProcessingLogoPhoto by remember { mutableStateOf(false) }

  val isPinSupported = remember(context) {
    AppBrandingController.isCustomHomeIconPinSupported(context)
  }
  val isAlreadyPinned = remember(context, currentBranding.launcherIconRevision) {
    AppBrandingController.isCustomHomeIconPinned(context)
  }

  LaunchedEffect(currentBranding) {
    draftName = currentBranding.effectiveAppName
    draftTagline = currentBranding.effectiveTagline
    draftMode = currentBranding.logoMode
    draftPreset = currentBranding.logoPreset
    draftPhotoBase64 = currentBranding.logoPhotoBase64
    draftLauncherPreset = currentBranding.launcherIconPreset
    draftLauncherFrameStyle = currentBranding.launcherPhotoFrameStyle
  }

  val previewBranding = remember(
    draftName,
    draftTagline,
    draftMode,
    draftPreset,
    draftPhotoBase64,
    draftLauncherPreset,
    draftLauncherFrameStyle
  ) {
    val unifiedLauncherSource = if (draftMode == AppLogoMode.CUSTOM_PHOTO && draftPhotoBase64.isNotBlank()) {
      LauncherIconSource.SHARED_LOGO_PHOTO
    } else {
      LauncherIconSource.BUILT_IN_PRESET
    }
    AppBrandingConfig(
      appName = draftName,
      appTagline = draftTagline,
      logoMode = draftMode,
      logoPreset = draftPreset,
      logoPhotoBase64 = draftPhotoBase64,
      launcherIconPreset = draftLauncherPreset,
      launcherIconSource = unifiedLauncherSource,
      launcherPhotoBase64 = "",
      launcherPhotoFrameStyle = draftLauncherFrameStyle
    ).sanitized()
  }

  val hasUnsavedChanges = previewBranding.appName != currentBranding.effectiveAppName ||
    previewBranding.appTagline != currentBranding.effectiveTagline ||
    previewBranding.logoMode != currentBranding.logoMode ||
    previewBranding.logoPreset != currentBranding.logoPreset ||
    previewBranding.logoPhotoBase64 != currentBranding.logoPhotoBase64 ||
    previewBranding.launcherIconPreset != currentBranding.launcherIconPreset ||
    previewBranding.launcherIconSource != currentBranding.launcherIconSource ||
    previewBranding.launcherPhotoFrameStyle != currentBranding.launcherPhotoFrameStyle

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      isProcessingLogoPhoto = true
      scope.launch {
        val result = onProcessLogoUri(uri)
        isProcessingLogoPhoto = false
        result.onSuccess { encoded ->
          draftPhotoBase64 = encoded
          draftMode = AppLogoMode.CUSTOM_PHOTO
          onShowBanner("Logo & Home icon ready! Tap 'Save & Pin to Home' to apply everywhere.")
        }.onFailure { err ->
          onShowBanner(err.localizedMessage ?: "Could not process selected photo.")
        }
      }
    }
  }

  val heroDeep = moodHeroDeepSurface()
  val heroSurface = moodHeroSurface()
  val heroInk = moodHeroInk()
  val heroAccent = moodHeroAccent()
  val heroAccentSoft = moodHeroAccentSoft()
  val heroOnAccent = moodHeroOnAccent()

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("admin_branding_studio_card"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      1.dp,
      if (canEdit) MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
      else MaterialTheme.colorScheme.outlineVariant
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Default.Palette,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "App Identity & Logo Studio",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "One unified logo drives headers, drawer & Home screen icon",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (canEdit) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        ) {
          Text(
            text = if (canEdit) actorGovernance.roleBadgeLabel else "READ ONLY",
            style = MaterialTheme.typography.labelSmall.copy(
              color = if (canEdit) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 9.5.sp
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      if (!canEdit) {
        GovernanceActionBanner(
          message = "Locked: Only the Founding Creator or a Co-Admin can edit the app name or logo. You can still pin your household's Home screen icon below.",
          isWarning = true
        )
      }

      // Live Identity Preview Card (In-App Header Logo + Home Screen Launcher Icon Swatch)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(Brush.horizontalGradient(listOf(heroDeep, heroSurface)))
          .border(1.dp, heroAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
          .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          AppBrandLogo(
            branding = previewBranding,
            size = 46.dp,
            contentDescription = "Preview of ${previewBranding.effectiveAppName}"
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = previewBranding.effectiveAppName,
              style = MaterialTheme.typography.titleMedium.copy(
                color = heroInk,
                fontWeight = FontWeight.Bold
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${previewBranding.effectiveTagline} • $householdName",
              style = MaterialTheme.typography.labelSmall.copy(
                color = heroAccentSoft.copy(alpha = 0.9f),
                fontSize = 10.5.sp
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (currentBranding.updatedByName.isNotBlank()) {
              Text(
                text = "Synced by ${currentBranding.updatedByName}",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = heroInk.copy(alpha = 0.68f),
                  fontSize = 9.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Live Home Screen Launcher Icon Swatch (automatically matches uploaded App Logo photo)
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
          CustomLauncherIconPreviewTile(
            branding = previewBranding,
            size = 42.dp,
            shape = RoundedCornerShape(12.dp),
            contentDescription = "Home screen launcher icon preview"
          )
          Text(
            text = if (previewBranding.hasCustomLauncherPhoto) "Home Icon" else "Preset",
            style = MaterialTheme.typography.labelSmall.copy(
              color = heroAccentSoft,
              fontSize = 9.sp,
              fontWeight = FontWeight.SemiBold
            )
          )
        }
      }

      // Live Printout Header Preview (Portrait A4 PDF Banner — schedules, lists & recipe cards)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0xFFFAF8F5))
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
          .testTag("branding_printout_header_preview")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1F4649))
            .padding(horizontal = 12.dp, vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          AppBrandLogo(
            branding = previewBranding,
            size = 32.dp,
            shape = CircleShape,
            containerColor = Color.White.copy(alpha = 0.14f),
            accentColor = Color(0xFFF5A623),
            borderColor = Color.White.copy(alpha = 0.85f),
            contentDescription = "Printout header emblem preview"
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${previewBranding.effectiveAppName.uppercase()} — WEEKLY SCHEDULE",
              style = MaterialTheme.typography.labelMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
                fontSize = 10.5.sp
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Printout Header Preview • Portrait A4 PDF, Recipe Cards & Widget",
              style = MaterialTheme.typography.labelSmall.copy(
                color = Color(0xFFD5E1E2),
                fontSize = 9.sp
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 3.dp)
            .background(Color(0xFFF5A623))
        )
      }

      // App Name & Tagline Fields
      OutlinedTextField(
        value = draftName,
        onValueChange = { next ->
          if (next.length <= AppBrandingConfig.MAX_APP_NAME_CHARS) {
            draftName = next
          }
        },
        enabled = canEdit,
        label = { Text("App Name (${draftName.trim().length}/${AppBrandingConfig.MAX_APP_NAME_CHARS} chars)") },
        placeholder = { Text(AppBrandingConfig.DEFAULT_APP_NAME) },
        supportingText = {
          Text(
            text = "Max ${AppBrandingConfig.MAX_APP_NAME_CHARS} chars for clean Home screen, Recents & PDF headers.",
            style = MaterialTheme.typography.labelSmall
          )
        },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_app_branding_name")
      )

      OutlinedTextField(
        value = draftTagline,
        onValueChange = { next ->
          if (next.length <= AppBrandingConfig.MAX_TAGLINE_CHARS) {
            draftTagline = next
          }
        },
        enabled = canEdit,
        label = { Text("Brand Tagline (${draftTagline.trim().length}/${AppBrandingConfig.MAX_TAGLINE_CHARS} chars)") },
        placeholder = { Text(AppBrandingConfig.DEFAULT_APP_TAGLINE) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_app_branding_tagline")
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      // Unified App Logo & Home Screen Icon Mode Selector
      Text(
        text = "App Logo & Home Screen Icon",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
      )
      Text(
        text = "Upload any PNG/JPG/WebP photo: auto center-cropped to 512×512 PNG (Home icon & Recents) + 192×192 thumbnail (widgets & printouts) and synced to your household.",
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        AppLogoMode.entries.forEach { mode ->
          val selected = draftMode == mode
          Box(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
              )
              .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
              )
              .clickable(enabled = canEdit) {
                if (mode == AppLogoMode.CUSTOM_PHOTO && draftPhotoBase64.isBlank()) {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                } else {
                  draftMode = mode
                }
              }
              .padding(horizontal = 8.dp, vertical = 8.dp)
              .testTag("btn_logo_mode_${mode.name.lowercase()}"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = mode.shortLabel,
              style = MaterialTheme.typography.labelMedium.copy(
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      // Unified Photo Upload + Adaptive Home Screen Framing Studio OR Built-In Emblem / Monogram
      when (draftMode) {
        AppLogoMode.CUSTOM_PHOTO -> {
          if (canEdit) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                enabled = !isProcessingLogoPhoto,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("btn_pick_custom_app_logo")
              ) {
                if (isProcessingLogoPhoto) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (draftPhotoBase64.isBlank()) "Upload Logo & Home Icon" else "Change Logo & Home Icon",
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              if (draftPhotoBase64.isNotBlank()) {
                TextButton(
                  onClick = {
                    draftPhotoBase64 = ""
                    draftMode = AppLogoMode.PRESET_ICON
                  },
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_remove_custom_app_logo")
                ) {
                  Icon(Icons.Default.Close, contentDescription = "Remove logo photo", modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Remove")
                }
              }
            }
          }

          // Adaptive Home Screen Framing + Multi-Shape Live Preview (automatically shown with Photo Logo)
          AnimatedVisibility(
            visible = previewBranding.hasCustomLauncherPhoto,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = "Home Screen Icon Framing",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
              )
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                items(LauncherPhotoFrameStyle.entries, key = { "frame_${it.name}" }) { frameStyle ->
                  val selected = draftLauncherFrameStyle == frameStyle
                  Row(
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface
                      )
                      .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(12.dp)
                      )
                      .clickable(enabled = canEdit) { draftLauncherFrameStyle = frameStyle }
                      .padding(horizontal = 12.dp, vertical = 8.dp)
                      .testTag("btn_launcher_frame_${frameStyle.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                  ) {
                    if (selected) {
                      Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected framing",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                      )
                    }
                    Text(
                      text = frameStyle.shortLabel,
                      style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                      ),
                      maxLines = 1
                    )
                  }
                }
              }

              // Live Multi-Shape Android Launcher Mask Preview Strip
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(Brush.horizontalGradient(listOf(heroDeep.copy(alpha = 0.92f), heroSurface.copy(alpha = 0.92f))))
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text(
                  text = "Live Home Screen Shape Preview",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = heroAccentSoft,
                    fontWeight = FontWeight.Bold
                  )
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  val shapePreviews = listOf(
                    "Circle" to CircleShape,
                    "Squircle" to RoundedCornerShape(percent = 30),
                    "Rounded" to RoundedCornerShape(12.dp)
                  )
                  shapePreviews.forEach { (label, shape) ->
                    Column(
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                      modifier = Modifier.width(86.dp)
                    ) {
                      CustomLauncherIconPreviewTile(
                        branding = previewBranding,
                        size = 52.dp,
                        shape = shape,
                        contentDescription = "$label launcher preview"
                      )
                      Text(
                        text = previewBranding.effectiveAppName,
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
                        ),
                        maxLines = 1
                      )
                    }
                  }
                }
              }

              if (!isPinSupported) {
                Text(
                  text = "Note: Your current Android launcher does not allow app-pinned icons. Your built-in adaptive preset below remains active for the app drawer.",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              } else {
                OutlinedButton(
                  onClick = {
                    if (canEdit && hasUnsavedChanges) {
                      onSaveBranding(previewBranding)
                    } else {
                      onPinCustomHomeIcon(previewBranding, true)
                    }
                  },
                  enabled = !isProcessingLogoPhoto,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_pin_custom_home_icon")
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = when {
                      canEdit && hasUnsavedChanges -> "Save & Pin Logo to Home Screen"
                      isAlreadyPinned -> "Add Another Copy to Home Screen"
                      else -> "Pin Logo to Home Screen"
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

        AppLogoMode.PRESET_ICON -> {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            items(AppLogoPreset.entries, key = { "logo_preset_${it.name}" }) { preset ->
              val selected = draftPreset == preset
              Row(
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                  )
                  .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(12.dp)
                  )
                  .clickable(enabled = canEdit) { draftPreset = preset }
                  .padding(horizontal = 12.dp, vertical = 8.dp)
                  .testTag("btn_logo_preset_${preset.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = preset.vectorIcon(),
                  contentDescription = preset.displayName,
                  tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp)
                )
                Text(
                  text = preset.shortLabel,
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                  ),
                  maxLines = 1
                )
              }
            }
          }
        }

        AppLogoMode.MONOGRAM_BADGE -> {
          Text(
            text = "Uses '${previewBranding.monogramInitials}' crisp initials derived from your custom app name across headers and the welcome cover.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      // Built-In Adaptive Launcher Icon Presets (always preserved for the app drawer & fallback)
      Text(
        text = if (previewBranding.hasCustomLauncherPhoto) {
          "App Drawer Built-In Preset (Kept Active Alongside Pinned Logo)"
        } else {
          "Built-In Adaptive Launcher Icon Presets"
        },
        style = MaterialTheme.typography.labelMedium.copy(
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      )

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        items(LauncherIconPreset.entries, key = { "launcher_preset_${it.name}" }) { preset ->
          val selected = draftLauncherPreset == preset
          val bg = Color(preset.previewBgArgb)
          val fg = Color(preset.previewFgArgb)
          Column(
            modifier = Modifier
              .width(104.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
              )
              .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
              )
              .clickable(enabled = canEdit) { draftLauncherPreset = preset }
              .padding(10.dp)
              .testTag("btn_launcher_preset_${preset.name.lowercase()}"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            LauncherIconArtworkSwatch(
              preset = preset,
              size = 44.dp,
              shape = RoundedCornerShape(12.dp)
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = "Selected",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(13.dp)
                )
              }
              Text(
                text = preset.shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                  color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      if (canEdit) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedButton(
            onClick = { onResetBranding() },
            enabled = currentBranding != AppBrandingConfig() || hasUnsavedChanges,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_reset_app_branding")
          ) {
            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset Default", fontWeight = FontWeight.SemiBold)
          }

          Button(
            onClick = { onSaveBranding(previewBranding) },
            enabled = hasUnsavedChanges && !isProcessingLogoPhoto,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = heroAccent,
              contentColor = heroOnAccent
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_save_app_branding")
          ) {
            Icon(
              imageVector = if (previewBranding.hasCustomLauncherPhoto) Icons.AutoMirrored.Filled.AddToHomeScreen else Icons.Default.Check,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = when {
                previewBranding.hasCustomLauncherPhoto && !isAlreadyPinned -> "Save & Pin to Home"
                previewBranding.hasCustomLauncherPhoto -> "Save & Update Home Icon"
                else -> "Save & Sync Branding"
              },
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}

@Composable
fun AdminBrandingStudioDialog(
  currentBranding: AppBrandingConfig,
  householdName: String,
  actorGovernance: ActorGovernanceContext,
  onSaveBranding: (AppBrandingConfig) -> Unit,
  onResetBranding: () -> Unit,
  onProcessLogoUri: suspend (Uri) -> Result<String>,
  onProcessLauncherIconUri: suspend (Uri) -> Result<String> = onProcessLogoUri,
  onPinCustomHomeIcon: (AppBrandingConfig, Boolean) -> Unit = { _, _ -> },
  onShowBanner: (String) -> Unit,
  onDismiss: () -> Unit
) {
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "App Name & Logo Branding",
    subtitle = "Synced across all members of $householdName",
    modifier = Modifier.testTag("admin_branding_dialog")
  ) {
    AdminBrandingStudioCard(
      currentBranding = currentBranding,
      householdName = householdName,
      actorGovernance = actorGovernance,
      onSaveBranding = { next ->
        onSaveBranding(next)
        onDismiss()
      },
      onResetBranding = {
        onResetBranding()
        onDismiss()
      },
      onProcessLogoUri = onProcessLogoUri,
      onProcessLauncherIconUri = onProcessLauncherIconUri,
      onPinCustomHomeIcon = onPinCustomHomeIcon,
      onShowBanner = onShowBanner
    )
  }
}
