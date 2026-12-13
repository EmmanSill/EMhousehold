package com.example.familyos.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AppMoodTheme
import com.example.familyos.model.AppSettings
import com.example.familyos.model.CardBorderStyle
import com.example.familyos.model.CardFontStyle
import com.example.familyos.model.CardPatternStyle
import com.example.familyos.model.CardThemePreset
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.LauncherIconPreset
import com.example.familyos.model.LauncherPhotoFrameStyle
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.ThemeModePreference
import com.example.familyos.model.UiDesignEdition
import com.example.familyos.ui.components.AdminBrandingStudioCard
import com.example.familyos.ui.components.AppIconStudioCard
import com.example.familyos.ui.components.FilterChip
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSlateAccent
import com.example.ui.theme.resolveMoodColorScheme
import com.example.ui.theme.resolveMoodPaletteSpec
import java.util.Locale

@Composable
internal fun AdminBrandingSettingsPanel(
  appBranding: AppBrandingConfig,
  householdName: String,
  actorGovernance: ActorGovernanceContext,
  onUpdateAppBranding: (AppBrandingConfig) -> Unit,
  onResetAppBranding: () -> Unit,
  onProcessAppLogoUri: suspend (Uri) -> Result<String>,
  onProcessLauncherIconUri: suspend (Uri) -> Result<String>,
  onPinCustomHomeIcon: (AppBrandingConfig, Boolean) -> Unit,
  onShowBanner: (String) -> Unit
) {
  AdminBrandingStudioCard(
    currentBranding = appBranding,
    householdName = householdName,
    actorGovernance = actorGovernance,
    onSaveBranding = onUpdateAppBranding,
    onResetBranding = onResetAppBranding,
    onProcessLogoUri = onProcessAppLogoUri,
    onProcessLauncherIconUri = onProcessLauncherIconUri,
    onPinCustomHomeIcon = onPinCustomHomeIcon,
    onShowBanner = onShowBanner
  )
}

@Composable
internal fun AppearanceAndCardSettingsPanel(
  appSettings: AppSettings,
  appBranding: AppBrandingConfig = AppBrandingConfig(),
  householdName: String = "Family Kitchen",
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  onUpdateAppSettings: (AppSettings) -> Unit,
  onUpdateAppBranding: (AppBrandingConfig) -> Unit = {},
  onResetAppBranding: () -> Unit = {},
  onProcessAppLogoUri: suspend (Uri) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
  onProcessLauncherIconUri: suspend (Uri) -> Result<String> = onProcessAppLogoUri,
  onPinCustomHomeIcon: (AppBrandingConfig, Boolean) -> Unit = { _, _ -> },
  activeLauncherIcon: LauncherIconPreset = appBranding.launcherIconPreset,
  onSwitchLauncherIcon: (LauncherIconPreset) -> Unit = {},
  onPinPersonalPhotoIcon: (Uri, LauncherPhotoFrameStyle) -> Unit = { _, _ -> },
  onApplyDefaultCardStyleToAllRecipes: () -> Unit,
  onShowBanner: (String) -> Unit
) {
  var monogramInput by remember(appSettings.defaultCardStyle.monogram) {
    mutableStateOf(appSettings.defaultCardStyle.monogram)
  }

  val isDarkActive = LocalIsDarkTheme.current

  // 0. Dedicated Instant One-Tap App Icon Studio (open to every user!)
  AppIconStudioCard(
    activePreset = activeLauncherIcon,
    appName = appBranding.effectiveAppName,
    onSelectPreset = onSwitchLauncherIcon,
    onPinPersonalPhotoIcon = onPinPersonalPhotoIcon
  )

  // 1. Mood Theme Gallery, Brightness Mode, Design Edition & Typography Scale
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "1. Mood Theme Studio (Light & Dark Palettes)",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Give your eyes a soothing change anytime — every mood crafts calm Light & Dark palettes",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        items(AppMoodTheme.entries, key = { "settings_mood_${it.name}" }) { mood ->
          val selected = appSettings.moodTheme == mood
          val lightScheme = remember(mood, appSettings.designEdition) {
            resolveMoodColorScheme(mood, darkTheme = false, designEdition = appSettings.designEdition)
          }
          val darkScheme = remember(mood, appSettings.designEdition) {
            resolveMoodColorScheme(mood, darkTheme = true, designEdition = appSettings.designEdition)
          }
          val lightSpec = remember(mood) {
            resolveMoodPaletteSpec(mood, darkTheme = false)
          }

          Column(
            modifier = Modifier
              .width(196.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              )
              .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
              )
              .clickable {
                onUpdateAppSettings(appSettings.copy(moodTheme = mood))
                onShowBanner("Mood theme switched to ${mood.displayName}")
              }
              .padding(10.dp)
              .testTag("settings_mood_card_${mood.name.lowercase()}"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            // Dual Light/Dark split visual palette strip
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            ) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxSize()
                  .background(lightScheme.background)
                  .padding(6.dp),
                contentAlignment = Alignment.BottomStart
              ) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(lightScheme.primary)
                  )
                  Text(
                    text = "Light",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = lightScheme.onBackground,
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxSize()
                  .background(darkScheme.background)
                  .padding(6.dp),
                contentAlignment = Alignment.BottomStart
              ) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(lightSpec.heroAccent)
                  )
                  Text(
                    text = "Dark",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = darkScheme.onBackground,
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = mood.displayName,
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.ExtraBold,
                  color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              if (selected) {
                Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = "${mood.displayName} selected",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp)
                )
              }
            }

            Text(
              text = mood.tagline,
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
              ),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      // Live Mini-Sanctuary Preview Card
      val previewScheme = remember(appSettings.moodTheme, isDarkActive, appSettings.designEdition) {
        resolveMoodColorScheme(appSettings.moodTheme, darkTheme = isDarkActive, designEdition = appSettings.designEdition)
      }
      val previewSpec = remember(appSettings.moodTheme, isDarkActive) {
        resolveMoodPaletteSpec(appSettings.moodTheme, darkTheme = isDarkActive)
      }
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(previewScheme.background)
          .border(1.dp, previewScheme.outlineVariant, RoundedCornerShape(14.dp))
          .padding(12.dp)
          .testTag("settings_mood_live_preview"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(previewSpec.heroSurface)
            .padding(horizontal = 10.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "LIVE PREVIEW • ${appSettings.moodTheme.displayName.uppercase()}",
              style = MaterialTheme.typography.labelSmall.copy(
                color = previewSpec.heroAccent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${if (isDarkActive) "Evening Dark" else "Daylight"} • ${appSettings.designEdition.shortBadge}",
              style = MaterialTheme.typography.labelMedium.copy(
                color = previewSpec.heroInk,
                fontWeight = FontWeight.SemiBold
              )
            )
          }
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(previewSpec.heroAccent)
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Text(
              text = "Active Pill",
              style = MaterialTheme.typography.labelSmall.copy(
                color = previewSpec.heroOnAccent,
                fontWeight = FontWeight.Bold
              )
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(
            "Kitchen" to previewSpec.kitchenAccent,
            "Chores" to previewSpec.choresAccent,
            "Wardrobe" to previewSpec.wardrobeAccent,
            "Body Care" to previewSpec.bodyCareAccent
          ).forEach { (spaceName, tint) ->
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(previewScheme.surface)
                .border(1.dp, previewScheme.outlineVariant, RoundedCornerShape(8.dp))
                .padding(vertical = 6.dp, horizontal = 4.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = spaceName,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = tint,
                  fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      HorizontalDivider()

      Text(
        text = "2. Brightness Mode (Light • Dark • System)",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
      )
      Text(
        text = "Every mood adapts gently between crisp low-glare daylight and warm evening dark surfaces",
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        ThemeModePreference.entries.forEach { mode ->
          val selected = appSettings.themeMode == mode
          FilterChip(
            label = mode.displayName,
            selected = selected,
            onClick = {
              onUpdateAppSettings(appSettings.copy(themeMode = mode))
              onShowBanner("Theme mode set to ${mode.displayName}")
            },
            modifier = Modifier.testTag("theme_mode_${mode.name}")
          )
        }
      }

      HorizontalDivider()

      Text(
        text = "3. UI Design Edition (Minimalist vs. Premium)",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
      )
      Text(
        text = "Pairs with any mood theme to adjust visual density and editorial contrast",
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        UiDesignEdition.entries.forEach { edition ->
          val selected = appSettings.designEdition == edition
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(12.dp))
              .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
              )
              .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
              )
              .clickable {
                onUpdateAppSettings(appSettings.copy(designEdition = edition))
                onShowBanner("UI Design switched to ${edition.displayName}")
              }
              .padding(10.dp)
              .testTag("design_edition_${edition.name}")
          ) {
            Text(
              text = edition.displayName,
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
              )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = edition.subtitle,
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
          }
        }
      }

      HorizontalDivider()

      // Font Scale Selector
      Text(
        text = "4. UI Typography & Font Scale",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
      )
      val scales = listOf(
        0.9f to "Compact (90%)",
        1.0f to "Standard (100%)",
        1.1f to "Comfortable (110%)",
        1.2f to "Large Print (120%)"
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(scales, key = { it.first }) { (scaleVal, label) ->
          FilterChip(
            label = label,
            selected = kotlin.math.abs(appSettings.fontScaleMultiplier - scaleVal) < 0.02f,
            onClick = {
              onUpdateAppSettings(appSettings.copy(fontScaleMultiplier = scaleVal))
              onShowBanner("Typography scale set to $label")
            }
          )
        }
      }
    }
  }

  // 2. Default 47.6 mm Meal Board Card Style Card
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(
        text = "5. Default 47.6 mm Meal Board Card Style",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
      )
      Text(
        text = "Choose the default palette, pattern, border, font, and household monogram for recipe & calendar cards.",
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )

      Text(
        text = "Default Card Color Preset:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(CardThemePreset.entries, key = { it.name }) { preset ->
          val isSelected = appSettings.defaultCardStyle.preset == preset
          val swatchColor = try {
            Color(android.graphics.Color.parseColor(preset.primaryBgHex))
          } catch (_: Exception) {
            Color(0xFF2B5B5E)
          }
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(14.dp))
              .background(if (isSelected) swatchColor else MaterialTheme.colorScheme.surfaceVariant)
              .clickable {
                val nextStyle = appSettings.defaultCardStyle.copy(
                  preset = preset,
                  primaryBgHex = if (preset == CardThemePreset.AUTO_CATEGORY) "" else preset.primaryBgHex,
                  secondaryBgHex = if (preset == CardThemePreset.AUTO_CATEGORY) "" else preset.secondaryBgHex,
                  bannerBgHex = if (preset == CardThemePreset.AUTO_CATEGORY) "" else preset.bannerBgHex
                )
                onUpdateAppSettings(appSettings.copy(defaultCardStyle = nextStyle))
              }
              .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(1.dp, Color.White, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = preset.displayName,
              style = MaterialTheme.typography.labelSmall.copy(
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
              )
            )
          }
        }
      }

      Text(
        text = "Default Card Background Pattern:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(CardPatternStyle.entries, key = { it.name }) { pat ->
          FilterChip(
            label = pat.displayName,
            selected = appSettings.defaultCardStyle.patternStyle == pat,
            onClick = {
              onUpdateAppSettings(
                appSettings.copy(defaultCardStyle = appSettings.defaultCardStyle.copy(patternStyle = pat))
              )
            }
          )
        }
      }

      Text(
        text = "Default Frame Border & Typography:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(CardBorderStyle.entries, key = { it.name }) { bdr ->
          FilterChip(
            label = bdr.displayName,
            selected = appSettings.defaultCardStyle.borderStyle == bdr,
            onClick = {
              onUpdateAppSettings(
                appSettings.copy(defaultCardStyle = appSettings.defaultCardStyle.copy(borderStyle = bdr))
              )
            }
          )
        }
        items(CardFontStyle.entries, key = { it.name }) { fnt ->
          FilterChip(
            label = fnt.displayName,
            selected = appSettings.defaultCardStyle.fontStyle == fnt,
            onClick = {
              onUpdateAppSettings(
                appSettings.copy(defaultCardStyle = appSettings.defaultCardStyle.copy(fontStyle = fnt))
              )
            }
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedTextField(
          value = monogramInput,
          onValueChange = {
            val cleaned = it.take(5).uppercase(Locale.US)
            monogramInput = cleaned
            onUpdateAppSettings(
              appSettings.copy(defaultCardStyle = appSettings.defaultCardStyle.copy(monogram = cleaned))
            )
          },
          label = { Text("Household Monogram Crest") },
          modifier = Modifier.weight(1f),
          singleLine = true
        )

        Button(
          onClick = {
            onApplyDefaultCardStyleToAllRecipes()
            onShowBanner("Applied default card style (${appSettings.defaultCardStyle.preset.displayName}) to all recipes!")
          },
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("btn_apply_default_card_style_all")
        ) {
          Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Apply to All Recipes", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }
      }
    }
  }
}

@Composable
internal fun UnitsCurrencyAndBudgetSettingsPanel(
  appSettings: AppSettings,
  foodBudget: FoodBudget,
  canManageSharedRules: Boolean = true,
  onUpdateAppSettings: (AppSettings) -> Unit,
  onUpdateFoodBudget: (FoodBudget) -> Unit,
  onShowBanner: (String) -> Unit
) {
  if (!canManageSharedRules) {
    GovernanceActionBanner(
      message = "Shared household budgets, currency & unit defaults are locked for your role. Ask an Admin to enable 'Manage Budgets & Household Rules'.",
      isWarning = true
    )
  }
  var weeklyDollars by remember(foodBudget.weeklyBudgetCents) {
    mutableStateOf((foodBudget.weeklyBudgetCents / 100).toString())
  }
  var monthlyDollars by remember(foodBudget.monthlyBudgetCents) {
    mutableStateOf((foodBudget.monthlyBudgetCents / 100).toString())
  }
  var annualGiftDollars by remember(foodBudget.annualGiftBudgetCents) {
    mutableStateOf((foodBudget.annualGiftBudgetCents / 100).toString())
  }
  var defaultMinStockStr by remember(appSettings.defaultMinStockLevel) {
    mutableStateOf(appSettings.defaultMinStockLevel.toString())
  }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.AttachMoney, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "1. Measurement Units & Automatic Conversion",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Used across Recipe scaling, Kitchen Inventory & Shopping List consolidation",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      var showSettingsUnitConverter by remember { mutableStateOf(false) }
      if (showSettingsUnitConverter) {
        com.example.familyos.ui.components.QuickMeasurementConverterDialog(
          activeSystem = appSettings.measurementSystem,
          onSelectActiveSystem = { sys ->
            if (canManageSharedRules) {
              onUpdateAppSettings(appSettings.copy(measurementSystem = sys))
              onShowBanner("Measurement system set to ${sys.displayName}")
            } else {
              onShowBanner("Only Adults or Admins can change shared household measurement units.")
            }
          },
          onDismiss = { showSettingsUnitConverter = false }
        )
      }

      com.example.familyos.ui.components.MeasurementSystemSwitcherBar(
        activeSystem = appSettings.measurementSystem,
        onSelectSystem = { sys ->
          if (canManageSharedRules) {
            onUpdateAppSettings(appSettings.copy(measurementSystem = sys))
            onShowBanner("Measurement system set to ${sys.displayName} (${sys.subtitle})")
          } else {
            onShowBanner("Only Adults or Admins can change shared household measurement units.")
          }
        },
        onOpenConverter = { showSettingsUnitConverter = true }
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Auto-Convert Compatible Units in Shopping List",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Consolidate tablespoons/cups and ounces/pounds when subtracting pantry stock",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = appSettings.autoConvertUnits,
          enabled = canManageSharedRules,
          onCheckedChange = { onUpdateAppSettings(appSettings.copy(autoConvertUnits = it)) }
        )
      }

      HorizontalDivider()

      // Currency Symbol
      Text(
        text = "2. Household Currency Symbol",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
      )
      val currencies = listOf("$", "€", "£", "C$", "A$", "¥")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(currencies, key = { it }) { sym ->
          FilterChip(
            label = "Currency: $sym",
            selected = appSettings.currencySymbol == sym,
            onClick = {
              if (canManageSharedRules) {
                onUpdateAppSettings(appSettings.copy(currencySymbol = sym))
                onUpdateFoodBudget(foodBudget.copy(currencySymbol = sym))
                onShowBanner("Household currency updated to $sym")
              } else {
                onShowBanner("Only Adults or Admins can update the shared household currency.")
              }
            }
          )
        }
      }

      HorizontalDivider()

      // Weekly & Monthly Food + Annual Gift Budget Thresholds + Default Min Stock Level
      Text(
        text = "3. Food & Relationship Gift Caps & Low-Stock Threshold",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = weeklyDollars,
          onValueChange = { weeklyDollars = it },
          enabled = canManageSharedRules,
          label = { Text("Weekly Food (${appSettings.currencySymbol})") },
          modifier = Modifier.weight(1f),
          singleLine = true
        )
        OutlinedTextField(
          value = monthlyDollars,
          onValueChange = { monthlyDollars = it },
          enabled = canManageSharedRules,
          label = { Text("Monthly Food (${appSettings.currencySymbol})") },
          modifier = Modifier.weight(1f),
          singleLine = true
        )
      }

      OutlinedTextField(
        value = annualGiftDollars,
        onValueChange = { annualGiftDollars = it },
        enabled = canManageSharedRules,
        label = { Text("Annual Relationship Gift Cap (${appSettings.currencySymbol})") },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("settings_annual_gift_cap_input"),
        singleLine = true
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedTextField(
          value = defaultMinStockStr,
          onValueChange = { defaultMinStockStr = it },
          enabled = canManageSharedRules,
          label = { Text("Default Min Stock Alert Level") },
          modifier = Modifier.weight(1f),
          singleLine = true
        )

        Button(
          onClick = {
            val wCents = ((weeklyDollars.toDoubleOrNull() ?: 175.0) * 100).toInt().coerceAtLeast(1000)
            val mCents = ((monthlyDollars.toDoubleOrNull() ?: 750.0) * 100).toInt().coerceAtLeast(4000)
            val gCents = ((annualGiftDollars.toDoubleOrNull() ?: (foodBudget.annualGiftBudgetCents / 100.0)) * 100).toInt().coerceAtLeast(0)
            val minStock = (defaultMinStockStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
            onUpdateFoodBudget(
              foodBudget.copy(
                weeklyBudgetCents = wCents,
                monthlyBudgetCents = mCents,
                annualGiftBudgetCents = gCents,
                currencySymbol = appSettings.currencySymbol
              )
            )
            onUpdateAppSettings(appSettings.copy(defaultMinStockLevel = minStock))
            onShowBanner("Saved Food (${UnitConverter.formatPrice(wCents)}/wk) & Gift (${UnitConverter.formatPrice(gCents)}/yr) Caps!")
          },
          enabled = canManageSharedRules,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("btn_save_budget_and_units")
        ) {
          Text("Save Caps", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
internal fun SpacesAndRulesSettingsPanel(
  appSettings: AppSettings,
  reminderSettings: ReminderSettings,
  canManageSharedRules: Boolean = true,
  onUpdateAppSettings: (AppSettings) -> Unit,
  onUpdateReminderSettings: (ReminderSettings) -> Unit,
  onShowBanner: (String) -> Unit
) {
  if (!canManageSharedRules) {
    GovernanceActionBanner(
      message = "Shared household space rules are locked for your role. Your personal privacy defaults at the bottom of Wardrobe & Body Care remain adjustable.",
      isWarning = true
    )
  }
  // 1. Kitchen Rules (Synced)
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_rules_kitchen_card"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.RestaurantMenu, contentDescription = null, tint = adaptiveForestAccent())
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "1. Kitchen & Pantry Rules (Synced)",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Inventory restock alerts & unit consolidation rules",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      Text(
        text = "Default Low-Stock Pantry Threshold:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      val stockLevels = listOf(0.5, 1.0, 2.0, 3.0)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(stockLevels, key = { it.toString() }) { level ->
          FilterChip(
            label = "Min ${if (level % 1.0 == 0.0) level.toInt() else level}",
            selected = kotlin.math.abs(appSettings.defaultMinStockLevel - level) < 0.05,
            onClick = {
              if (canManageSharedRules) {
                onUpdateAppSettings(appSettings.copy(defaultMinStockLevel = level))
                onShowBanner("Kitchen default min stock alert set to $level")
              } else {
                onShowBanner("Only Adults or Admins can edit shared Kitchen rules.")
              }
            }
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Auto-Convert Ingredient Units in Cart",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Subtract pantry quantities across cups, tbsp & weights",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = appSettings.autoConvertUnits,
          enabled = canManageSharedRules,
          onCheckedChange = { onUpdateAppSettings(appSettings.copy(autoConvertUnits = it)) },
          modifier = Modifier.testTag("switch_rules_auto_convert_units")
        )
      }
    }
  }

  // 2. Household Chores Rules (Synced)
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_rules_chores_card"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.TaskAlt, contentDescription = null, tint = adaptiveHoneyAccent())
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "2. Household Chores Rules (Synced)",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Approval workflow, meal duties & family streak rewards",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Require Parent Approval by Default",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Pre-enable parent sign-off when creating new chores",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = appSettings.defaultChoresRequireApproval,
          enabled = canManageSharedRules,
          onCheckedChange = {
            onUpdateAppSettings(appSettings.copy(defaultChoresRequireApproval = it))
          },
          modifier = Modifier.testTag("switch_rules_chores_approval")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Auto-Generate Meal Cleanup Chores",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Create Set Table, Dishes & Wipe Down duties from planned meals",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = appSettings.autoGenerateMealChores,
          enabled = canManageSharedRules,
          onCheckedChange = {
            onUpdateAppSettings(appSettings.copy(autoGenerateMealChores = it))
          },
          modifier = Modifier.testTag("switch_rules_auto_meal_chores")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Streak Bonus Points & Celebrations",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Track consecutive chore completion streaks on leaderboard",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = appSettings.choreStreakBonusEnabled,
          enabled = canManageSharedRules,
          onCheckedChange = {
            onUpdateAppSettings(appSettings.copy(choreStreakBonusEnabled = it))
          },
          modifier = Modifier.testTag("switch_rules_chore_streaks")
        )
      }
    }
  }

  // 3. Wardrobe & Laundry Rules (Synced + Privacy Default)
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_rules_wardrobe_card"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Checkroom, contentDescription = null, tint = adaptiveSlateAccent())
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "3. Wardrobe & Laundry Rules",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Wear threshold, automatic Laundry Chores & closet privacy default",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      Text(
        text = "Default Max Wears Before Wash (Synced):",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      val wearOptions = listOf(1, 2, 3, 4, 5)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(wearOptions, key = { it }) { wears ->
          FilterChip(
            label = if (wears == 1) "1 wear" else "$wears wears",
            selected = appSettings.defaultMaxWearsBeforeWash == wears,
            onClick = {
              if (canManageSharedRules) {
                onUpdateAppSettings(appSettings.copy(defaultMaxWearsBeforeWash = wears))
                onShowBanner("New wardrobe items default to $wears wear(s) before wash.")
              } else {
                onShowBanner("Only Adults or Admins can edit shared Wardrobe defaults.")
              }
            }
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Auto-Create Laundry Chore from Wash Queue",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Add a household Laundry Chore whenever worn outfits enter Wash",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = appSettings.autoCreateLaundryChoreFromWashQueue,
          enabled = canManageSharedRules,
          onCheckedChange = {
            onUpdateAppSettings(appSettings.copy(autoCreateLaundryChoreFromWashQueue = it))
          },
          modifier = Modifier.testTag("switch_rules_auto_laundry_chore")
        )
      }

      HorizontalDivider()

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Keep New Wardrobe Items Private by Default",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Only visible to your account unless toggled shared (this device)",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = appSettings.wardrobeDefaultPrivate,
          onCheckedChange = {
            onUpdateAppSettings(appSettings.copy(wardrobeDefaultPrivate = it))
          },
          modifier = Modifier.testTag("switch_rules_wardrobe_default_private")
        )
      }
    }
  }

  // 4. Body Care & PAO Expiry Rules (Synced + Privacy Default)
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_rules_body_care_card"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Spa, contentDescription = null, tint = adaptivePlumAccent())
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "4. Body Care & PAO Expiry Rules",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "PAO shelf warning window, AM/PM defaults, refill sync & privacy",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      Text(
        text = "PAO Product Expiry Alert Window (Synced):",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      val expiryDays = listOf(14, 30, 45, 60)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(expiryDays, key = { it }) { days ->
          FilterChip(
            label = "$days days before PAO",
            selected = appSettings.bodyCareExpiryWarningDays == days,
            onClick = {
              if (canManageSharedRules) {
                onUpdateAppSettings(appSettings.copy(bodyCareExpiryWarningDays = days))
                onShowBanner("Body Care PAO expiry alert window set to $days days.")
              } else {
                onShowBanner("Only Adults or Admins can edit shared Body Care rules.")
              }
            }
          )
        }
      }

      Text(
        text = "Default AM / PM Routine Alarm Times:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      val amTimes = listOf("06:30", "07:30", "08:30")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(amTimes, key = { "am_$it" }) { t ->
          FilterChip(
            label = "AM $t",
            selected = reminderSettings.bodyCareDefaultMorningTime == t,
            onClick = {
              if (canManageSharedRules) {
                onUpdateReminderSettings(reminderSettings.copy(bodyCareDefaultMorningTime = t))
                onShowBanner("Default AM routine time set to $t")
              } else {
                onShowBanner("Only Adults or Admins can edit shared Body Care alarm times.")
              }
            }
          )
        }
      }
      val pmTimes = listOf("20:30", "21:15", "22:00")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(pmTimes, key = { "pm_$it" }) { t ->
          FilterChip(
            label = "PM $t",
            selected = reminderSettings.bodyCareDefaultEveningTime == t,
            onClick = {
              if (canManageSharedRules) {
                onUpdateReminderSettings(reminderSettings.copy(bodyCareDefaultEveningTime = t))
                onShowBanner("Default PM routine time set to $t")
              } else {
                onShowBanner("Only Adults or Admins can edit shared Body Care alarm times.")
              }
            }
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Highlight Refill Prompts for Low/Expiring Shelf",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Suggest quick one-tap pushes into the Shared Shopping List",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = appSettings.autoSuggestBodyCareRefills,
          enabled = canManageSharedRules,
          onCheckedChange = {
            onUpdateAppSettings(appSettings.copy(autoSuggestBodyCareRefills = it))
          },
          modifier = Modifier.testTag("switch_rules_body_refills")
        )
      }

      HorizontalDivider()

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Keep New Body Care Items Private by Default",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Pre-enable Private lock on new routines & bathroom items (this device)",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = appSettings.bodyCareDefaultPrivate,
          onCheckedChange = {
            onUpdateAppSettings(appSettings.copy(bodyCareDefaultPrivate = it))
          },
          modifier = Modifier.testTag("switch_rules_body_default_private")
        )
      }
    }
  }
}
