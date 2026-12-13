package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.familyos.model.AppMoodTheme
import com.example.familyos.model.UiDesignEdition

val LocalUiDesignEdition = compositionLocalOf { UiDesignEdition.PREMIUM_EDITORIAL }
val LocalIsDarkTheme = compositionLocalOf { false }
val LocalAppMoodTheme = compositionLocalOf { AppMoodTheme.ROYAL_INDIGO_GLASS }

@Immutable
data class MoodPaletteSpec(
  val heroSurface: Color,
  val heroDeepSurface: Color,
  val heroSoftSurface: Color,
  val heroInk: Color,
  val heroAccent: Color,
  val heroAccentSoft: Color,
  val heroOnAccent: Color,
  val badgeContainer: Color,
  val badgeContent: Color,
  val kitchenAccent: Color,
  val sageAccent: Color,
  val choresAccent: Color,
  val wardrobeAccent: Color,
  val bodyCareAccent: Color,
  val alertAccent: Color,
  val coverScrimTop: Color,
  val coverScrimMid: Color,
  val coverScrimBottom: Color,
  val coverTopInk: Color,
  val coverTopSubtleInk: Color,
  val coverPillBg: Color,
  val coverPillBorder: Color,
  val coverPortalBg: Color,
  val coverGlowTint: Color
)

fun resolveMoodPaletteSpec(
  moodTheme: AppMoodTheme,
  darkTheme: Boolean
): MoodPaletteSpec = when (moodTheme) {
  AppMoodTheme.ROYAL_INDIGO_GLASS -> if (darkTheme) {
    MoodPaletteSpec(
      heroSurface = Color(0xFF28377A),
      heroDeepSurface = Color(0xFF1A2454),
      heroSoftSurface = Color(0xFF394EA3),
      heroInk = IndigoDarkInk,
      heroAccent = Color(0xFF9CB4FF),
      heroAccentSoft = Color(0xFFD5E0FF),
      heroOnAccent = Color(0xFF121A3D),
      badgeContainer = Color(0xFF4A66F5),
      badgeContent = Color(0xFFFFFFFF),
      kitchenAccent = Color(0xFF8EA8FF),
      sageAccent = Color(0xFF6CE0B3),
      choresAccent = Color(0xFFFFCA7A),
      wardrobeAccent = Color(0xFF8CD3FF),
      bodyCareAccent = Color(0xFFD2B4FF),
      alertAccent = Color(0xFFFF96A8),
      coverScrimTop = Color(0xCC0D1226),
      coverScrimMid = Color(0x47161E3B),
      coverScrimBottom = Color(0xF50B0F20),
      coverTopInk = IndigoDarkInk,
      coverTopSubtleInk = IndigoDarkMutedInk,
      coverPillBg = Color(0x991E284C),
      coverPillBorder = Color(0x558EA8FF),
      coverPortalBg = Color(0xE6182040),
      coverGlowTint = Color(0xFF9FB4FF)
    )
  } else {
    MoodPaletteSpec(
      heroSurface = IndigoSidebarTop,
      heroDeepSurface = IndigoPrimaryDeep,
      heroSoftSurface = IndigoSidebarBottom,
      heroInk = Color(0xFFFFFFFF),
      heroAccent = Color(0xFFB5C7FF),
      heroAccentSoft = Color(0xFFE6ECFF),
      heroOnAccent = IndigoInkDark,
      badgeContainer = IndigoPrimary,
      badgeContent = Color(0xFFFFFFFF),
      kitchenAccent = IndigoPrimary,
      sageAccent = Color(0xFF16A375),
      choresAccent = Color(0xFFD97706),
      wardrobeAccent = Color(0xFF2563EB),
      bodyCareAccent = Color(0xFF7C3AED),
      alertAccent = Color(0xFFDC354E),
      coverScrimTop = Color(0xCCF2F4FE),
      coverScrimMid = Color(0x1AE9EEFC),
      coverScrimBottom = Color(0xF02B3D9E),
      coverTopInk = IndigoInkDark,
      coverTopSubtleInk = IndigoInkMuted,
      coverPillBg = Color(0xE6FFFFFF),
      coverPillBorder = Color(0x884A66F5),
      coverPortalBg = Color(0xED2F43AB),
      coverGlowTint = Color(0xFFC7D4FF)
    )
  }

  AppMoodTheme.BOTANICAL_SANCTUARY -> if (darkTheme) {
    MoodPaletteSpec(
      heroSurface = SanctuaryForest,
      heroDeepSurface = SanctuaryForestDeep,
      heroSoftSurface = SanctuaryForestSoft,
      heroInk = SanctuaryCreamInk,
      heroAccent = SanctuaryGold,
      heroAccentSoft = SanctuaryGoldSoft,
      heroOnAccent = SanctuaryForestDeep,
      badgeContainer = SanctuaryHoney,
      badgeContent = SanctuaryCreamInk,
      kitchenAccent = Color(0xFF82D9C2),
      sageAccent = Color(0xFF96E4CF),
      choresAccent = SanctuaryGold,
      wardrobeAccent = Color(0xFF8CD5E3),
      bodyCareAccent = Color(0xFFD4BCEB),
      alertAccent = Color(0xFFFFA096),
      coverScrimTop = Color(0xCC11191E),
      coverScrimMid = Color(0x47152024),
      coverScrimBottom = Color(0xF50D1518),
      coverTopInk = Color(0xFFF6F1E7),
      coverTopSubtleInk = Color(0xFFD5D2C8),
      coverPillBg = Color(0x991C2A2E),
      coverPillBorder = Color(0x44E7D7B7),
      coverPortalBg = Color(0xE6142023),
      coverGlowTint = Color(0xFFFFE4B5)
    )
  } else {
    MoodPaletteSpec(
      heroSurface = SanctuaryForest,
      heroDeepSurface = SanctuaryForestDeep,
      heroSoftSurface = SanctuaryForestSoft,
      heroInk = SanctuaryCreamInk,
      heroAccent = SanctuaryGold,
      heroAccentSoft = SanctuaryGoldSoft,
      heroOnAccent = SanctuaryForestDeep,
      badgeContainer = SanctuaryHoney,
      badgeContent = SanctuaryCreamInk,
      kitchenAccent = SanctuaryForest,
      sageAccent = SanctuarySage,
      choresAccent = Color(0xFF8F580A),
      wardrobeAccent = SanctuarySlateBlue,
      bodyCareAccent = SanctuaryPlum,
      alertAccent = SanctuaryTerracotta,
      coverScrimTop = Color(0xC9F9F5EC),
      coverScrimMid = Color(0x14FBF8F1),
      coverScrimBottom = Color(0xF21A2F2B),
      coverTopInk = Color(0xFF1E3734),
      coverTopSubtleInk = Color(0xFF425C57),
      coverPillBg = Color(0xCCFFFFFF),
      coverPillBorder = Color(0x661F4649),
      coverPortalBg = Color(0xED1C3531),
      coverGlowTint = Color(0xFFFFE4B5)
    )
  }

  AppMoodTheme.COASTAL_TIDE -> if (darkTheme) {
    MoodPaletteSpec(
      heroSurface = Color(0xFF1B3A4B),
      heroDeepSurface = Color(0xFF112633),
      heroSoftSurface = Color(0xFF264E63),
      heroInk = Color(0xFFF2F7F8),
      heroAccent = Color(0xFFE4C390),
      heroAccentSoft = Color(0xFFF3E2C7),
      heroOnAccent = Color(0xFF112633),
      badgeContainer = Color(0xFF2E6F7E),
      badgeContent = Color(0xFFF2F7F8),
      kitchenAccent = Color(0xFF84C7D0),
      sageAccent = Color(0xFF9EDAD3),
      choresAccent = Color(0xFFE4C390),
      wardrobeAccent = Color(0xFFA2C9F0),
      bodyCareAccent = Color(0xFFD0BCEB),
      alertAccent = Color(0xFFFFA599),
      coverScrimTop = Color(0xCC0D181E),
      coverScrimMid = Color(0x4712222A),
      coverScrimBottom = Color(0xF50A1419),
      coverTopInk = Color(0xFFF1F7F9),
      coverTopSubtleInk = Color(0xFFC2D4DB),
      coverPillBg = Color(0x99162B35),
      coverPillBorder = Color(0x44B4DDE4),
      coverPortalBg = Color(0xE612242D),
      coverGlowTint = Color(0xFFBCE8F0)
    )
  } else {
    MoodPaletteSpec(
      heroSurface = Color(0xFF1B3A4B),
      heroDeepSurface = Color(0xFF122835),
      heroSoftSurface = Color(0xFF284F64),
      heroInk = Color(0xFFF5F9FA),
      heroAccent = Color(0xFFE4C390),
      heroAccentSoft = Color(0xFFF5E6CD),
      heroOnAccent = Color(0xFF122835),
      badgeContainer = Color(0xFF1E5668),
      badgeContent = Color(0xFFF5F9FA),
      kitchenAccent = Color(0xFF1B3A4B),
      sageAccent = Color(0xFF2B6770),
      choresAccent = Color(0xFF8B622D),
      wardrobeAccent = Color(0xFF29567B),
      bodyCareAccent = Color(0xFF5A4A73),
      alertAccent = Color(0xFFB84336),
      coverScrimTop = Color(0xCCF2F6F7),
      coverScrimMid = Color(0x18F2F6F7),
      coverScrimBottom = Color(0xF215303F),
      coverTopInk = Color(0xFF14313F),
      coverTopSubtleInk = Color(0xFF3E5D6B),
      coverPillBg = Color(0xCCFFFFFF),
      coverPillBorder = Color(0x661B3A4B),
      coverPortalBg = Color(0xED183444),
      coverGlowTint = Color(0xFFD5EFF5)
    )
  }

  AppMoodTheme.WARM_TERRACOTTA -> if (darkTheme) {
    MoodPaletteSpec(
      heroSurface = Color(0xFF6B2F24),
      heroDeepSurface = Color(0xFF471E17),
      heroSoftSurface = Color(0xFF833D2F),
      heroInk = Color(0xFFFBF4EC),
      heroAccent = Color(0xFFF1B97A),
      heroAccentSoft = Color(0xFFF7DFC0),
      heroOnAccent = Color(0xFF381610),
      badgeContainer = Color(0xFFA85432),
      badgeContent = Color(0xFFFBF4EC),
      kitchenAccent = Color(0xFFF0A88E),
      sageAccent = Color(0xFFA7D3B4),
      choresAccent = Color(0xFFF1B97A),
      wardrobeAccent = Color(0xFF9AC5CE),
      bodyCareAccent = Color(0xFFE2BAE0),
      alertAccent = Color(0xFFFF9B8F),
      coverScrimTop = Color(0xCC1E1412),
      coverScrimMid = Color(0x47281A17),
      coverScrimBottom = Color(0xF5150E0D),
      coverTopInk = Color(0xFFFBF3EB),
      coverTopSubtleInk = Color(0xFFDCC8BD),
      coverPillBg = Color(0x992D1D1A),
      coverPillBorder = Color(0x44F1B97A),
      coverPortalBg = Color(0xE6261916),
      coverGlowTint = Color(0xFFFFD4A8)
    )
  } else {
    MoodPaletteSpec(
      heroSurface = Color(0xFF7D3428),
      heroDeepSurface = Color(0xFF5B2219),
      heroSoftSurface = Color(0xFF964638),
      heroInk = Color(0xFFFFFBF7),
      heroAccent = Color(0xFFF6C688),
      heroAccentSoft = Color(0xFFFBE7CD),
      heroOnAccent = Color(0xFF461912),
      badgeContainer = Color(0xFF9D4B28),
      badgeContent = Color(0xFFFFFBF7),
      kitchenAccent = Color(0xFF8E3B2E),
      sageAccent = Color(0xFF456D58),
      choresAccent = Color(0xFFA06319),
      wardrobeAccent = Color(0xFF355C6E),
      bodyCareAccent = Color(0xFF6B4861),
      alertAccent = Color(0xFFB33224),
      coverScrimTop = Color(0xCCFAF3EC),
      coverScrimMid = Color(0x18FAF3EC),
      coverScrimBottom = Color(0xF24A221B),
      coverTopInk = Color(0xFF4B211A),
      coverTopSubtleInk = Color(0xFF6F473E),
      coverPillBg = Color(0xCCFFFFFF),
      coverPillBorder = Color(0x668E3B2E),
      coverPortalBg = Color(0xED5C271E),
      coverGlowTint = Color(0xFFFFDAB0)
    )
  }

  AppMoodTheme.SOFT_LAVENDER -> if (darkTheme) {
    MoodPaletteSpec(
      heroSurface = Color(0xFF3E3059),
      heroDeepSurface = Color(0xFF281E3D),
      heroSoftSurface = Color(0xFF524273),
      heroInk = Color(0xFFF5F2FA),
      heroAccent = Color(0xFFDFC29D),
      heroAccentSoft = Color(0xFFF3E4D1),
      heroOnAccent = Color(0xFF251B38),
      badgeContainer = Color(0xFF6A5394),
      badgeContent = Color(0xFFF5F2FA),
      kitchenAccent = Color(0xFFCBB6EE),
      sageAccent = Color(0xFF98D4C2),
      choresAccent = Color(0xFFDFC29D),
      wardrobeAccent = Color(0xFF99C2EA),
      bodyCareAccent = Color(0xFFE7B8DF),
      alertAccent = Color(0xFFFFA3A3),
      coverScrimTop = Color(0xCC161321),
      coverScrimMid = Color(0x471E192D),
      coverScrimBottom = Color(0xF5110E19),
      coverTopInk = Color(0xFFF4F1FA),
      coverTopSubtleInk = Color(0xFFCBC3DE),
      coverPillBg = Color(0x99241E35),
      coverPillBorder = Color(0x44DFC29D),
      coverPortalBg = Color(0xE6211B30),
      coverGlowTint = Color(0xFFE6D6FF)
    )
  } else {
    MoodPaletteSpec(
      heroSurface = Color(0xFF4B3B6B),
      heroDeepSurface = Color(0xFF34284D),
      heroSoftSurface = Color(0xFF615085),
      heroInk = Color(0xFFFCFBFE),
      heroAccent = Color(0xFFE6CBA8),
      heroAccentSoft = Color(0xFFF6E9D8),
      heroOnAccent = Color(0xFF2D2145),
      badgeContainer = Color(0xFF66518E),
      badgeContent = Color(0xFFFCFBFE),
      kitchenAccent = Color(0xFF4B3B6B),
      sageAccent = Color(0xFF396B5D),
      choresAccent = Color(0xFF8C6239),
      wardrobeAccent = Color(0xFF37597C),
      bodyCareAccent = Color(0xFF6E436E),
      alertAccent = Color(0xFFB33E4A),
      coverScrimTop = Color(0xCCF5F3F9),
      coverScrimMid = Color(0x18F5F3F9),
      coverScrimBottom = Color(0xF233274B),
      coverTopInk = Color(0xFF312548),
      coverTopSubtleInk = Color(0xFF5B4E73),
      coverPillBg = Color(0xCCFFFFFF),
      coverPillBorder = Color(0x664B3B6B),
      coverPortalBg = Color(0xED3D2F5A),
      coverGlowTint = Color(0xFFE4D8FF)
    )
  }

  AppMoodTheme.ROAST_ESPRESSO -> if (darkTheme) {
    MoodPaletteSpec(
      heroSurface = Color(0xFF36261F),
      heroDeepSurface = Color(0xFF231813),
      heroSoftSurface = Color(0xFF4A362D),
      heroInk = Color(0xFFF7F1E8),
      heroAccent = Color(0xFFE6C08A),
      heroAccentSoft = Color(0xFFF4E2C6),
      heroOnAccent = Color(0xFF241812),
      badgeContainer = Color(0xFF8A5D2E),
      badgeContent = Color(0xFFF7F1E8),
      kitchenAccent = Color(0xFFE6C08A),
      sageAccent = Color(0xFF9AC9AF),
      choresAccent = Color(0xFFD4A373),
      wardrobeAccent = Color(0xFF9BBCCF),
      bodyCareAccent = Color(0xFFD8B8CF),
      alertAccent = Color(0xFFFF9F91),
      coverScrimTop = Color(0xCC171210),
      coverScrimMid = Color(0x47211915),
      coverScrimBottom = Color(0xF5120D0B),
      coverTopInk = Color(0xFFF7F1E8),
      coverTopSubtleInk = Color(0xFFD4C6B8),
      coverPillBg = Color(0x99261D18),
      coverPillBorder = Color(0x44E6C08A),
      coverPortalBg = Color(0xE6221915),
      coverGlowTint = Color(0xFFFFDFB8)
    )
  } else {
    MoodPaletteSpec(
      heroSurface = Color(0xFF3A2922),
      heroDeepSurface = Color(0xFF271B16),
      heroSoftSurface = Color(0xFF513B32),
      heroInk = Color(0xFFFFFCF8),
      heroAccent = Color(0xFFE8C48E),
      heroAccentSoft = Color(0xFFF7E7CF),
      heroOnAccent = Color(0xFF261A14),
      badgeContainer = Color(0xFF8E5B24),
      badgeContent = Color(0xFFFFFCF8),
      kitchenAccent = Color(0xFF3A2922),
      sageAccent = Color(0xFF3B6353),
      choresAccent = Color(0xFF936024),
      wardrobeAccent = Color(0xFF3B5A6B),
      bodyCareAccent = Color(0xFF6A495A),
      alertAccent = Color(0xFFB53B2E),
      coverScrimTop = Color(0xCCF7F3ED),
      coverScrimMid = Color(0x18F7F3ED),
      coverScrimBottom = Color(0xF22B1E18),
      coverTopInk = Color(0xFF2E2019),
      coverTopSubtleInk = Color(0xFF5E4A3E),
      coverPillBg = Color(0xCCFFFFFF),
      coverPillBorder = Color(0x663A2922),
      coverPortalBg = Color(0xED37261F),
      coverGlowTint = Color(0xFFFFE1BA)
    )
  }
}

fun resolveMoodColorScheme(
  moodTheme: AppMoodTheme,
  darkTheme: Boolean,
  designEdition: UiDesignEdition
): ColorScheme {
  val isMinimalist = designEdition == UiDesignEdition.MINIMALIST
  return when (moodTheme) {
    AppMoodTheme.ROYAL_INDIGO_GLASS -> if (darkTheme) {
      darkColorScheme(
        primary = Color(0xFF849DFF),
        onPrimary = Color(0xFF10193F),
        primaryContainer = Color(0xFF253470),
        onPrimaryContainer = Color(0xFFE8EEFF),
        secondary = Color(0xFF66D9B2),
        onSecondary = Color(0xFF0A2A20),
        secondaryContainer = Color(0xFF1B3A37),
        onSecondaryContainer = Color(0xFFD2F7EA),
        tertiary = Color(0xFFFFC978),
        onTertiary = Color(0xFF2E1B04),
        tertiaryContainer = Color(0xFF3E2D1A),
        onTertiaryContainer = Color(0xFFFFECC9),
        background = IndigoDarkCanvasTop,
        onBackground = IndigoDarkInk,
        surface = IndigoDarkCard,
        onSurface = IndigoDarkInk,
        surfaceVariant = IndigoDarkElevated,
        onSurfaceVariant = IndigoDarkMutedInk,
        outline = Color(0xFF47578F),
        outlineVariant = IndigoDarkBorder,
        error = Color(0xFFFF96A8),
        onError = Color(0xFF4B0F1E),
        errorContainer = Color(0xFF5D1F2E),
        onErrorContainer = Color(0xFFFFD9E0)
      )
    } else {
      lightColorScheme(
        primary = IndigoPrimary,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = IndigoContainerLight,
        onPrimaryContainer = IndigoInkDark,
        secondary = Color(0xFF149E72),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = PillEmeraldBg,
        onSecondaryContainer = PillEmeraldInk,
        tertiary = Color(0xFF7C3AED),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = PillVioletBg,
        onTertiaryContainer = PillVioletInk,
        background = if (isMinimalist) Color(0xFFF6F8FE) else IndigoCanvasTop,
        onBackground = IndigoInkDark,
        surface = IndigoSurfaceWhite,
        onSurface = IndigoInkDark,
        surfaceVariant = IndigoSurfaceSoftLight,
        onSurfaceVariant = IndigoInkMuted,
        outline = Color(0xFFB7C3EC),
        outlineVariant = IndigoGlassBorderLight,
        error = PillRoseInk,
        onError = Color(0xFFFFFFFF),
        errorContainer = PillRoseBg,
        onErrorContainer = Color(0xFF7D182B)
      )
    }

    AppMoodTheme.BOTANICAL_SANCTUARY -> if (darkTheme) {
      if (isMinimalist) MinimalistDarkColorScheme else PremiumDarkColorScheme
    } else {
      if (isMinimalist) MinimalistLightColorScheme else PremiumLightColorScheme
    }

    AppMoodTheme.COASTAL_TIDE -> if (darkTheme) {
      darkColorScheme(
        primary = if (isMinimalist) Color(0xFFF1F7F9) else Color(0xFF88CED9),
        onPrimary = Color(0xFF0E232C),
        primaryContainer = if (isMinimalist) Color(0xFF1D313B) else Color(0xFF1F4252),
        onPrimaryContainer = Color(0xFFF1F7F9),
        secondary = Color(0xFFE4C390),
        onSecondary = Color(0xFF1E160A),
        secondaryContainer = Color(0xFF283A44),
        onSecondaryContainer = Color(0xFFF5E6CD),
        tertiary = Color(0xFF9EDAD3),
        onTertiary = Color(0xFF0D2421),
        tertiaryContainer = Color(0xFF1B3A3D),
        onTertiaryContainer = Color(0xFFD8F3EF),
        background = Color(0xFF0D161B),
        onBackground = Color(0xFFF2F6F7),
        surface = Color(0xFF142229),
        onSurface = Color(0xFFF2F6F7),
        surfaceVariant = Color(0xFF1D313B),
        onSurfaceVariant = Color(0xFFBFD1D7),
        outline = Color(0xFF3E5B68),
        outlineVariant = Color(0xFF2D4854),
        error = Color(0xFFE98A80),
        onError = Color(0xFF4A130F),
        errorContainer = Color(0xFF5C211C),
        onErrorContainer = Color(0xFFFCD9D5)
      )
    } else {
      lightColorScheme(
        primary = Color(0xFF1B3A4B),
        onPrimary = Color(0xFFFAFCFD),
        primaryContainer = if (isMinimalist) Color(0xFFE5EFF2) else Color(0xFFD5E9EE),
        onPrimaryContainer = Color(0xFF112633),
        secondary = Color(0xFF8B622D),
        onSecondary = Color(0xFFFAFCFD),
        secondaryContainer = Color(0xFFF3E2C7),
        onSecondaryContainer = Color(0xFF4F3512),
        tertiary = Color(0xFF2B6770),
        onTertiary = Color(0xFFFAFCFD),
        tertiaryContainer = Color(0xFFD7EEEF),
        onTertiaryContainer = Color(0xFF15373C),
        background = if (isMinimalist) Color(0xFFFAFCFD) else Color(0xFFF2F6F7),
        onBackground = Color(0xFF112633),
        surface = Color(0xFFFAFCFD),
        onSurface = Color(0xFF112633),
        surfaceVariant = if (isMinimalist) Color(0xFFF2F6F7) else Color(0xFFE5EFF2),
        onSurfaceVariant = Color(0xFF45606C),
        outline = Color(0xFFB3C8D0),
        outlineVariant = Color(0xFFCBDCE1),
        error = SanctuaryTerracotta,
        onError = SanctuaryIvory,
        errorContainer = SanctuaryTerracottaSoft,
        onErrorContainer = Color(0xFF7B211A)
      )
    }

    AppMoodTheme.WARM_TERRACOTTA -> if (darkTheme) {
      darkColorScheme(
        primary = if (isMinimalist) Color(0xFFFAF2EA) else Color(0xFFF0A88E),
        onPrimary = Color(0xFF3B150E),
        primaryContainer = if (isMinimalist) Color(0xFF322420) else Color(0xFF5A271E),
        onPrimaryContainer = Color(0xFFFAF2EA),
        secondary = Color(0xFFF1B97A),
        onSecondary = Color(0xFF2A1806),
        secondaryContainer = Color(0xFF422C1D),
        onSecondaryContainer = Color(0xFFFBE5C9),
        tertiary = Color(0xFFA7D3B4),
        onTertiary = Color(0xFF122619),
        tertiaryContainer = Color(0xFF253B2D),
        onTertiaryContainer = Color(0xFFDAF0E0),
        background = Color(0xFF171110),
        onBackground = Color(0xFFFAF2EA),
        surface = Color(0xFF231A17),
        onSurface = Color(0xFFFAF2EA),
        surfaceVariant = Color(0xFF322420),
        onSurfaceVariant = Color(0xFFDCC9BE),
        outline = Color(0xFF634B42),
        outlineVariant = Color(0xFF4A3731),
        error = Color(0xFFFFA096),
        onError = Color(0xFF4A130F),
        errorContainer = Color(0xFF66221C),
        onErrorContainer = Color(0xFFFCD9D5)
      )
    } else {
      lightColorScheme(
        primary = Color(0xFF8E3B2E),
        onPrimary = Color(0xFFFFFBF7),
        primaryContainer = if (isMinimalist) Color(0xFFF2E3D5) else Color(0xFFF7DCD2),
        onPrimaryContainer = Color(0xFF531D14),
        secondary = Color(0xFFA06319),
        onSecondary = Color(0xFFFFFBF7),
        secondaryContainer = Color(0xFFF6E3C4),
        onSecondaryContainer = Color(0xFF573409),
        tertiary = Color(0xFF456D58),
        onTertiary = Color(0xFFFFFBF7),
        tertiaryContainer = Color(0xFFDDECE3),
        onTertiaryContainer = Color(0xFF1E3A2B),
        background = if (isMinimalist) Color(0xFFFFFBF7) else Color(0xFFFAF3EC),
        onBackground = Color(0xFF3E1C16),
        surface = Color(0xFFFFFBF7),
        onSurface = Color(0xFF3E1C16),
        surfaceVariant = if (isMinimalist) Color(0xFFFAF3EC) else Color(0xFFF2E3D5),
        onSurfaceVariant = Color(0xFF6D4F45),
        outline = Color(0xFFD7B9A4),
        outlineVariant = Color(0xFFE4CDBB),
        error = Color(0xFFB33224),
        onError = Color(0xFFFFFBF7),
        errorContainer = Color(0xFFFDE5E2),
        onErrorContainer = Color(0xFF7B211A)
      )
    }

    AppMoodTheme.SOFT_LAVENDER -> if (darkTheme) {
      darkColorScheme(
        primary = if (isMinimalist) Color(0xFFF4F1FA) else Color(0xFFCBB6EE),
        onPrimary = Color(0xFF24183B),
        primaryContainer = if (isMinimalist) Color(0xFF272236) else Color(0xFF3B2D59),
        onPrimaryContainer = Color(0xFFF4F1FA),
        secondary = Color(0xFFDFC29D),
        onSecondary = Color(0xFF291D0F),
        secondaryContainer = Color(0xFF382F3E),
        onSecondaryContainer = Color(0xFFF4E6D4),
        tertiary = Color(0xFF98D4C2),
        onTertiary = Color(0xFF0E261F),
        tertiaryContainer = Color(0xFF203835),
        onTertiaryContainer = Color(0xFFD9F3EB),
        background = Color(0xFF121018),
        onBackground = Color(0xFFF4F1FA),
        surface = Color(0xFF1B1825),
        onSurface = Color(0xFFF4F1FA),
        surfaceVariant = Color(0xFF272236),
        onSurfaceVariant = Color(0xFFCDC5DF),
        outline = Color(0xFF52486B),
        outlineVariant = Color(0xFF3C3550),
        error = Color(0xFFFFA3A3),
        onError = Color(0xFF4A1318),
        errorContainer = Color(0xFF5E2027),
        onErrorContainer = Color(0xFFFCD9DD)
      )
    } else {
      lightColorScheme(
        primary = Color(0xFF4B3B6B),
        onPrimary = Color(0xFFFCFBFE),
        primaryContainer = if (isMinimalist) Color(0xFFEAE5F3) else Color(0xFFE4DCF4),
        onPrimaryContainer = Color(0xFF2A1E40),
        secondary = Color(0xFF8C6239),
        onSecondary = Color(0xFFFCFBFE),
        secondaryContainer = Color(0xFFF3E5D5),
        onSecondaryContainer = Color(0xFF4C331A),
        tertiary = Color(0xFF396B5D),
        onTertiary = Color(0xFFFCFBFE),
        tertiaryContainer = Color(0xFFD9EDE6),
        onTertiaryContainer = Color(0xFF183B31),
        background = if (isMinimalist) Color(0xFFFCFBFE) else Color(0xFFF5F3F9),
        onBackground = Color(0xFF2A1E40),
        surface = Color(0xFFFCFBFE),
        onSurface = Color(0xFF2A1E40),
        surfaceVariant = if (isMinimalist) Color(0xFFF5F3F9) else Color(0xFFEAE5F3),
        onSurfaceVariant = Color(0xFF5C5174),
        outline = Color(0xFFC5BBD8),
        outlineVariant = Color(0xFFD8CFE6),
        error = Color(0xFFB33E4A),
        onError = Color(0xFFFCFBFE),
        errorContainer = Color(0xFFFBE6E8),
        onErrorContainer = Color(0xFF7B212A)
      )
    }

    AppMoodTheme.ROAST_ESPRESSO -> if (darkTheme) {
      darkColorScheme(
        primary = if (isMinimalist) Color(0xFFF7F1E8) else Color(0xFFE6C08A),
        onPrimary = Color(0xFF281B14),
        primaryContainer = if (isMinimalist) Color(0xFF2E241F) else Color(0xFF443128),
        onPrimaryContainer = Color(0xFFF7F1E8),
        secondary = Color(0xFFD4A373),
        onSecondary = Color(0xFF281B0F),
        secondaryContainer = Color(0xFF3A2B21),
        onSecondaryContainer = Color(0xFFF5E3CF),
        tertiary = Color(0xFF9AC9AF),
        onTertiary = Color(0xFF102419),
        tertiaryContainer = Color(0xFF22362B),
        onTertiaryContainer = Color(0xFFD8EFE2),
        background = Color(0xFF14100E),
        onBackground = Color(0xFFF7F1E8),
        surface = Color(0xFF1F1815),
        onSurface = Color(0xFFF7F1E8),
        surfaceVariant = Color(0xFF2E241F),
        onSurfaceVariant = Color(0xFFD7C9BD),
        outline = Color(0xFF5D4C42),
        outlineVariant = Color(0xFF473931),
        error = Color(0xFFFF9F91),
        onError = Color(0xFF4A130F),
        errorContainer = Color(0xFF5E211C),
        onErrorContainer = Color(0xFFFCD9D5)
      )
    } else {
      lightColorScheme(
        primary = Color(0xFF3A2922),
        onPrimary = Color(0xFFFFFCF8),
        primaryContainer = if (isMinimalist) Color(0xFFEDE4D8) else Color(0xFFE6D9CC),
        onPrimaryContainer = Color(0xFF231712),
        secondary = Color(0xFF936024),
        onSecondary = Color(0xFFFFFCF8),
        secondaryContainer = Color(0xFFF2DFC4),
        onSecondaryContainer = Color(0xFF4E310D),
        tertiary = Color(0xFF3B6353),
        onTertiary = Color(0xFFFFFCF8),
        tertiaryContainer = Color(0xFFDCEBE4),
        onTertiaryContainer = Color(0xFF1B382D),
        background = if (isMinimalist) Color(0xFFFFFCF8) else Color(0xFFF7F3ED),
        onBackground = Color(0xFF261A14),
        surface = Color(0xFFFFFCF8),
        onSurface = Color(0xFF261A14),
        surfaceVariant = if (isMinimalist) Color(0xFFF7F3ED) else Color(0xFFEDE4D8),
        onSurfaceVariant = Color(0xFF635247),
        outline = Color(0xFFCEBEAC),
        outlineVariant = Color(0xFFDFD2C2),
        error = Color(0xFFB53B2E),
        onError = Color(0xFFFFFCF8),
        errorContainer = Color(0xFFFBE6E3),
        onErrorContainer = Color(0xFF7B211A)
      )
    }
  }
}

// Peaceful Sanctuary — Rich Botanical Light Theme (Matches PeacefulCoverScreen)
private val PremiumLightColorScheme = lightColorScheme(
  primary = SanctuaryForest,
  onPrimary = SanctuaryCreamInk,
  primaryContainer = SanctuarySageMist,
  onPrimaryContainer = SanctuaryForestDeep,
  secondary = SanctuaryHoney,
  onSecondary = SanctuaryIvory,
  secondaryContainer = SanctuaryGoldSoft,
  onSecondaryContainer = Color(0xFF5D3A08),
  tertiary = SanctuarySlateBlue,
  onTertiary = SanctuaryIvory,
  tertiaryContainer = Color(0xFFDCEAEB),
  onTertiaryContainer = Color(0xFF17363B),
  background = SanctuaryLinen,
  onBackground = SanctuaryForestDeep,
  surface = SanctuaryIvory,
  onSurface = SanctuaryForestDeep,
  surfaceVariant = SanctuarySand,
  onSurfaceVariant = SanctuarySageMuted,
  outline = Color(0xFFCBBBA0),
  outlineVariant = SanctuaryBorder,
  error = SanctuaryTerracotta,
  onError = SanctuaryIvory,
  errorContainer = SanctuaryTerracottaSoft,
  onErrorContainer = Color(0xFF7B211A)
)

// Peaceful Sanctuary — Cozy Evening Dark Theme (Matches PeacefulCoverScreen Dark Mode)
private val PremiumDarkColorScheme = darkColorScheme(
  primary = SanctuaryGold,
  onPrimary = SanctuaryForestDeep,
  primaryContainer = SanctuaryForestSoft,
  onPrimaryContainer = SanctuaryCreamInk,
  secondary = Color(0xFF7FB8A8),
  onSecondary = SanctuaryDarkCanvas,
  secondaryContainer = Color(0xFF1F3834),
  onSecondaryContainer = Color(0xFFD5EDE6),
  tertiary = Color(0xFF9AC5CE),
  onTertiary = SanctuaryDarkCanvas,
  tertiaryContainer = Color(0xFF1D3338),
  onTertiaryContainer = Color(0xFFD6EEF2),
  background = SanctuaryDarkCanvas,
  onBackground = SanctuaryCreamInk,
  surface = SanctuaryDarkCard,
  onSurface = SanctuaryCreamInk,
  surfaceVariant = SanctuaryDarkElevated,
  onSurfaceVariant = SanctuaryMutedSand,
  outline = Color(0xFF42595F),
  outlineVariant = SanctuaryDarkBorder,
  error = Color(0xFFE98A80),
  onError = Color(0xFF4A130F),
  errorContainer = Color(0xFF5C211C),
  onErrorContainer = Color(0xFFFCD9D5)
)

// Serene Minimalist Light Theme — Airy Warm Ivory & Calm Forest Accents
private val MinimalistLightColorScheme = lightColorScheme(
  primary = SanctuaryForest,
  onPrimary = SanctuaryIvory,
  primaryContainer = SanctuarySand,
  onPrimaryContainer = SanctuaryForestDeep,
  secondary = SanctuarySage,
  onSecondary = SanctuaryIvory,
  secondaryContainer = SanctuarySageMist,
  onSecondaryContainer = SanctuaryForestDeep,
  tertiary = SanctuaryHoney,
  onTertiary = SanctuaryIvory,
  tertiaryContainer = SanctuaryGoldSoft,
  onTertiaryContainer = Color(0xFF5D3A08),
  background = SanctuaryIvory,
  onBackground = SanctuaryForestDeep,
  surface = SanctuaryIvory,
  onSurface = SanctuaryForestDeep,
  surfaceVariant = SanctuaryLinen,
  onSurfaceVariant = SanctuarySageMuted,
  outline = Color(0xFFD5C8B0),
  outlineVariant = SanctuaryBorder,
  error = SanctuaryTerracotta,
  onError = SanctuaryIvory,
  errorContainer = SanctuaryTerracottaSoft,
  onErrorContainer = Color(0xFF7B211A)
)

// Serene Minimalist Dark Theme — Quiet Charcoal-Moss & Soft Cream
private val MinimalistDarkColorScheme = darkColorScheme(
  primary = SanctuaryCreamInk,
  onPrimary = SanctuaryDarkCanvas,
  primaryContainer = SanctuaryDarkElevated,
  onPrimaryContainer = SanctuaryCreamInk,
  secondary = SanctuaryGold,
  onSecondary = SanctuaryForestDeep,
  secondaryContainer = SanctuaryForestSoft,
  onSecondaryContainer = SanctuaryCreamInk,
  tertiary = Color(0xFF8BB7AB),
  onTertiary = SanctuaryDarkCanvas,
  tertiaryContainer = Color(0xFF1C302D),
  onTertiaryContainer = Color(0xFFDCEEE9),
  background = SanctuaryDarkCanvas,
  onBackground = SanctuaryCreamInk,
  surface = SanctuaryDarkCard,
  onSurface = SanctuaryCreamInk,
  surfaceVariant = SanctuaryDarkElevated,
  onSurfaceVariant = SanctuaryMutedSand,
  outline = Color(0xFF3A4E53),
  outlineVariant = SanctuaryDarkBorder,
  error = Color(0xFFE98A80),
  onError = Color(0xFF4A130F),
  errorContainer = Color(0xFF5C211C),
  onErrorContainer = Color(0xFFFCD9D5)
)

@Composable
private fun animateThemeColor(targetColor: Color): Color {
  val animated by animateColorAsState(
    targetValue = targetColor,
    animationSpec = tween(durationMillis = 260),
    label = "mood_color_transition"
  )
  return animated
}

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  designEdition: UiDesignEdition = UiDesignEdition.PREMIUM_EDITORIAL,
  moodTheme: AppMoodTheme = AppMoodTheme.ROYAL_INDIGO_GLASS,
  content: @Composable () -> Unit
) {
  val targetColorScheme = resolveMoodColorScheme(
    moodTheme = moodTheme,
    darkTheme = darkTheme,
    designEdition = designEdition
  )
  val animatedColorScheme = targetColorScheme.copy(
    primary = animateThemeColor(targetColorScheme.primary),
    onPrimary = animateThemeColor(targetColorScheme.onPrimary),
    primaryContainer = animateThemeColor(targetColorScheme.primaryContainer),
    onPrimaryContainer = animateThemeColor(targetColorScheme.onPrimaryContainer),
    secondary = animateThemeColor(targetColorScheme.secondary),
    onSecondary = animateThemeColor(targetColorScheme.onSecondary),
    secondaryContainer = animateThemeColor(targetColorScheme.secondaryContainer),
    onSecondaryContainer = animateThemeColor(targetColorScheme.onSecondaryContainer),
    tertiary = animateThemeColor(targetColorScheme.tertiary),
    onTertiary = animateThemeColor(targetColorScheme.onTertiary),
    tertiaryContainer = animateThemeColor(targetColorScheme.tertiaryContainer),
    onTertiaryContainer = animateThemeColor(targetColorScheme.onTertiaryContainer),
    background = animateThemeColor(targetColorScheme.background),
    onBackground = animateThemeColor(targetColorScheme.onBackground),
    surface = animateThemeColor(targetColorScheme.surface),
    onSurface = animateThemeColor(targetColorScheme.onSurface),
    surfaceVariant = animateThemeColor(targetColorScheme.surfaceVariant),
    onSurfaceVariant = animateThemeColor(targetColorScheme.onSurfaceVariant),
    surfaceTint = animateThemeColor(targetColorScheme.primary),
    surfaceBright = animateThemeColor(targetColorScheme.surfaceVariant),
    surfaceDim = animateThemeColor(targetColorScheme.background),
    surfaceContainerLowest = animateThemeColor(targetColorScheme.background),
    surfaceContainerLow = animateThemeColor(targetColorScheme.surface),
    surfaceContainer = animateThemeColor(targetColorScheme.surface),
    surfaceContainerHigh = animateThemeColor(targetColorScheme.surfaceVariant),
    surfaceContainerHighest = animateThemeColor(targetColorScheme.surfaceVariant),
    outline = animateThemeColor(targetColorScheme.outline),
    outlineVariant = animateThemeColor(targetColorScheme.outlineVariant)
  )

  val targetSpec = resolveMoodPaletteSpec(moodTheme = moodTheme, darkTheme = darkTheme)
  val animatedSpec = targetSpec.copy(
    heroSurface = animateThemeColor(targetSpec.heroSurface),
    heroDeepSurface = animateThemeColor(targetSpec.heroDeepSurface),
    heroSoftSurface = animateThemeColor(targetSpec.heroSoftSurface),
    heroInk = animateThemeColor(targetSpec.heroInk),
    heroAccent = animateThemeColor(targetSpec.heroAccent),
    heroAccentSoft = animateThemeColor(targetSpec.heroAccentSoft),
    heroOnAccent = animateThemeColor(targetSpec.heroOnAccent),
    badgeContainer = animateThemeColor(targetSpec.badgeContainer),
    badgeContent = animateThemeColor(targetSpec.badgeContent),
    kitchenAccent = animateThemeColor(targetSpec.kitchenAccent),
    sageAccent = animateThemeColor(targetSpec.sageAccent),
    choresAccent = animateThemeColor(targetSpec.choresAccent),
    wardrobeAccent = animateThemeColor(targetSpec.wardrobeAccent),
    bodyCareAccent = animateThemeColor(targetSpec.bodyCareAccent),
    alertAccent = animateThemeColor(targetSpec.alertAccent),
    coverScrimTop = animateThemeColor(targetSpec.coverScrimTop),
    coverScrimMid = animateThemeColor(targetSpec.coverScrimMid),
    coverScrimBottom = animateThemeColor(targetSpec.coverScrimBottom),
    coverTopInk = animateThemeColor(targetSpec.coverTopInk),
    coverTopSubtleInk = animateThemeColor(targetSpec.coverTopSubtleInk),
    coverPillBg = animateThemeColor(targetSpec.coverPillBg),
    coverPillBorder = animateThemeColor(targetSpec.coverPillBorder),
    coverPortalBg = animateThemeColor(targetSpec.coverPortalBg),
    coverGlowTint = animateThemeColor(targetSpec.coverGlowTint)
  )

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
      }
    }
  }

  CompositionLocalProvider(
    LocalUiDesignEdition provides designEdition,
    LocalIsDarkTheme provides darkTheme,
    LocalAppMoodTheme provides moodTheme,
    LocalMoodPaletteSpec provides animatedSpec,
    androidx.compose.material3.LocalContentColor provides animatedColorScheme.onSurface
  ) {
    MaterialTheme(
      colorScheme = animatedColorScheme,
      typography = Typography
    ) {
      CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides animatedColorScheme.onSurface
      ) {
        content()
      }
    }
  }
}

val LocalMoodPaletteSpec = compositionLocalOf {
  resolveMoodPaletteSpec(AppMoodTheme.ROYAL_INDIGO_GLASS, darkTheme = false)
}

/**
 * Mood-aware extended tokens for Hero Banners, Side Drawer, Toast Notifications, and Cover Portal.
 */
@Composable
fun moodHeroSurface(): Color = LocalMoodPaletteSpec.current.heroSurface

@Composable
fun moodHeroDeepSurface(): Color = LocalMoodPaletteSpec.current.heroDeepSurface

@Composable
fun moodHeroSoftSurface(): Color = LocalMoodPaletteSpec.current.heroSoftSurface

@Composable
fun moodHeroInk(): Color = LocalMoodPaletteSpec.current.heroInk

@Composable
fun moodHeroAccent(): Color = LocalMoodPaletteSpec.current.heroAccent

@Composable
fun moodHeroAccentSoft(): Color = LocalMoodPaletteSpec.current.heroAccentSoft

@Composable
fun moodHeroOnAccent(): Color = LocalMoodPaletteSpec.current.heroOnAccent

@Composable
fun moodBadgeContainer(): Color = LocalMoodPaletteSpec.current.badgeContainer

@Composable
fun moodBadgeContent(): Color = LocalMoodPaletteSpec.current.badgeContent

/**
 * High-contrast mood- and brightness-aware accent helpers so icons, badges, active tabs,
 * and space accents harmonize across all 5 mood themes in both Light and Dark mode.
 */
@Composable
fun adaptiveForestAccent(): Color = LocalMoodPaletteSpec.current.kitchenAccent

@Composable
fun adaptiveSageAccent(): Color = LocalMoodPaletteSpec.current.sageAccent

@Composable
fun adaptiveHoneyAccent(): Color = LocalMoodPaletteSpec.current.choresAccent

@Composable
fun adaptiveSlateAccent(): Color = LocalMoodPaletteSpec.current.wardrobeAccent

@Composable
fun adaptivePlumAccent(): Color = LocalMoodPaletteSpec.current.bodyCareAccent

@Composable
fun adaptiveTerracottaAccent(): Color = LocalMoodPaletteSpec.current.alertAccent
