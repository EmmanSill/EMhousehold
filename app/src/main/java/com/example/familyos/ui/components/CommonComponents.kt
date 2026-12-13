package com.example.familyos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import android.view.WindowManager
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LaptopWindows
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.ThemeModePreference
import com.example.familyos.model.UiDesignEdition
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSlateAccent
import com.example.ui.theme.moodBadgeContainer
import com.example.ui.theme.moodBadgeContent
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroAccentSoft
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroOnAccent
import com.example.ui.theme.moodHeroSurface

/**
 * Vertical height classification used to scale hero banners, canvases, media previews,
 * and form spacing smoothly across landscape phones, compact phones, standard phones, and tablets.
 */
enum class ScreenHeightTier {
  COMPACT_SHORT,   // < 560dp (landscape phones, compact split-screen)
  COMPACT_MEDIUM,  // 560..739dp (compact/classic portrait phones)
  STANDARD,        // 740..899dp (standard portrait phones)
  TALL             // >= 900dp (tall phones, foldables, tablets)
}

/**
 * Adaptive layout metrics calculated dynamically from available screen/window dimensions.
 * Scales margins, paddings, item spacing, proportional media/stage heights, and container bounds across:
 * - Compact Narrow (< 360dp)
 * - Compact Standard (360..599dp)
 * - Medium Foldable / Landscape (600..839dp)
 * - Expanded Tablet / Desktop (840dp+)
 */
@Immutable
data class ResponsiveLayoutMetrics(
  val screenWidthDp: Int = 392,
  val screenHeightDp: Int = 800,
  val heightTier: ScreenHeightTier = ScreenHeightTier.STANDARD,
  val isCompactNarrow: Boolean = false,
  val isCompact: Boolean = true,
  val isMedium: Boolean = false,
  val isExpanded: Boolean = false,
  val isDesktopWide: Boolean = false,
  val isDesktopCompactDensity: Boolean = false,
  val isShortHeight: Boolean = false,
  val isLandscape: Boolean = false,
  val useNavigationRail: Boolean = false,
  val gridColumns: Int = 1,
  val twoPaneThreshold: Boolean = false,
  val splitPaneThreshold: Boolean = false,
  val horizontalPadding: Dp = 16.dp,
  val verticalPadding: Dp = 10.dp,
  val sectionSpacing: Dp = 14.dp,
  val itemSpacing: Dp = 10.dp,
  val cardInnerPadding: Dp = 14.dp,
  val cardVerticalPadding: Dp = 12.dp,
  val topBarHorizontalPadding: Dp = 14.dp,
  val topBarVerticalPadding: Dp = 6.dp,
  val dialogOuterMargin: Dp = 10.dp,
  val dialogInnerPadding: Dp = 16.dp,
  val bottomFabSafePadding: Dp = 84.dp,
  val bottomStandardSafePadding: Dp = 28.dp,
  val maxScreenContentWidth: Dp = 920.dp,
  val maxDialogWidth: Dp = 620.dp,
  val maxDialogHeight: Dp = 720.dp,
  val heroBannerHeight: Dp = 200.dp,
  val cardMediaHeight: Dp = 148.dp,
  val compactMediaBannerHeight: Dp = 128.dp,
  val outfitStageHeight: Dp = 432.dp,
  val compactOutfitStageHeight: Dp = 336.dp,
  val outfitPreviewHeight: Dp = 204.dp,
  val savedOutfitPreviewHeight: Dp = 188.dp,
  val formPreviewHeight: Dp = 112.dp
)

fun computeResponsiveMetrics(
  widthDp: Int,
  heightDp: Int,
  compactDesktopDensity: Boolean = false
): ResponsiveLayoutMetrics {
  val safeWidth = widthDp.coerceAtLeast(240)
  val safeHeight = heightDp.coerceAtLeast(240)
  val isNarrow = safeWidth < 360
  val isCompact = safeWidth < 600
  val isMedium = safeWidth in 600..839
  val isExpanded = safeWidth >= 840
  val isDesktopWide = safeWidth >= 900
  val effectiveCompactDesktop = isDesktopWide && compactDesktopDensity
  val heightTier = when {
    safeHeight < 560 -> ScreenHeightTier.COMPACT_SHORT
    safeHeight < 740 -> ScreenHeightTier.COMPACT_MEDIUM
    safeHeight < 900 -> ScreenHeightTier.STANDARD
    else -> ScreenHeightTier.TALL
  }
  val isShortHeight = heightTier == ScreenHeightTier.COMPACT_SHORT
  val isLandscape = safeWidth > safeHeight && safeWidth >= 540
  val useNavigationRail = safeWidth >= 600 || (isLandscape && safeHeight < 520)
  val gridColumns = when {
    safeWidth >= 1200 -> 4
    safeWidth >= 960 -> 3
    safeWidth >= 600 -> 2
    else -> 1
  }
  val twoPaneThreshold = safeWidth >= 720
  val splitPaneThreshold = safeWidth >= 900 && safeHeight >= 480
  val maxDialogHeightDp = (safeHeight * 0.90f).coerceIn(240f, 860f).dp
  val heroBannerHeightDp = (safeHeight * 0.25f).coerceIn(132f, 260f).dp
  val cardMediaHeightDp = (safeHeight * 0.19f).coerceIn(112f, 184f).dp
  val compactMediaBannerHeightDp = (safeHeight * 0.16f).coerceIn(96f, 168f).dp
  val outfitStageHeightDp = (safeHeight * 0.54f).coerceIn(268f, 520f).dp
  val compactOutfitStageHeightDp = (safeHeight * 0.42f).coerceIn(228f, 408f).dp
  val outfitPreviewHeightDp = (safeHeight * 0.26f).coerceIn(156f, 240f).dp
  val savedOutfitPreviewHeightDp = (safeHeight * 0.235f).coerceIn(146f, 224f).dp
  val formPreviewHeightDp = (safeHeight * 0.14f).coerceIn(84f, 148f).dp

  return ResponsiveLayoutMetrics(
    screenWidthDp = safeWidth,
    screenHeightDp = safeHeight,
    heightTier = heightTier,
    isCompactNarrow = isNarrow,
    isCompact = isCompact,
    isMedium = isMedium,
    isExpanded = isExpanded,
    isDesktopWide = isDesktopWide,
    isDesktopCompactDensity = effectiveCompactDesktop,
    isShortHeight = isShortHeight,
    isLandscape = isLandscape,
    useNavigationRail = useNavigationRail,
    gridColumns = gridColumns,
    twoPaneThreshold = twoPaneThreshold,
    splitPaneThreshold = splitPaneThreshold,
    horizontalPadding = when {
      isNarrow -> 12.dp
      isCompact -> 16.dp
      effectiveCompactDesktop -> 20.dp
      isMedium -> 24.dp
      else -> 28.dp
    },
    verticalPadding = when {
      isShortHeight || isNarrow -> 8.dp
      isCompact -> 12.dp
      else -> 16.dp
    },
    sectionSpacing = when {
      isShortHeight || isNarrow -> 12.dp
      isCompact -> 16.dp
      else -> 20.dp
    },
    itemSpacing = when {
      isShortHeight || isNarrow -> 8.dp
      isCompact -> 10.dp
      else -> 12.dp
    },
    cardInnerPadding = when {
      isNarrow -> 12.dp
      isCompact -> 16.dp
      else -> 20.dp
    },
    cardVerticalPadding = when {
      isShortHeight || isNarrow -> 10.dp
      isCompact -> 14.dp
      else -> 16.dp
    },
    topBarHorizontalPadding = when {
      isNarrow -> 12.dp
      isCompact -> 16.dp
      isMedium -> 24.dp
      else -> 32.dp
    },
    topBarVerticalPadding = if (isShortHeight || isNarrow) 6.dp else 8.dp,
    dialogOuterMargin = when {
      isShortHeight || isNarrow -> 8.dp
      isCompact -> 12.dp
      isMedium -> 16.dp
      else -> 24.dp
    },
    dialogInnerPadding = when {
      isShortHeight || isNarrow -> 14.dp
      isCompact -> 16.dp
      isMedium -> 20.dp
      else -> 24.dp
    },
    bottomFabSafePadding = if (isShortHeight) 80.dp else 96.dp,
    bottomStandardSafePadding = if (isShortHeight) 24.dp else 32.dp,
    maxScreenContentWidth = when {
      safeWidth >= 1200 -> 1360.dp
      safeWidth >= 960 -> 1180.dp
      isExpanded -> 1020.dp
      else -> 860.dp
    },
    maxDialogWidth = if (isDesktopWide) 720.dp else if (isExpanded) 680.dp else 600.dp,
    maxDialogHeight = maxDialogHeightDp,
    heroBannerHeight = heroBannerHeightDp,
    cardMediaHeight = cardMediaHeightDp,
    compactMediaBannerHeight = compactMediaBannerHeightDp,
    outfitStageHeight = outfitStageHeightDp,
    compactOutfitStageHeight = compactOutfitStageHeightDp,
    outfitPreviewHeight = outfitPreviewHeightDp,
    savedOutfitPreviewHeight = savedOutfitPreviewHeightDp,
    formPreviewHeight = formPreviewHeightDp
  )
}

val LocalResponsiveMetrics = staticCompositionLocalOf {
  ResponsiveLayoutMetrics()
}

/**
 * Returns the container-driven responsive metrics provided from the root BoxWithConstraints.
 * Automatically reacts to split-screen multi-window, foldables, rotation, and tablet sizes.
 */
@Composable
fun rememberResponsiveMetrics(): ResponsiveLayoutMetrics = LocalResponsiveMetrics.current

/**
 * Applies adaptive horizontal screen margins and constrains max width on large tablets/landscape screens.
 */
fun Modifier.responsiveScreenContainer(): Modifier = composed {
  val metrics = rememberResponsiveMetrics()
  this
    .widthIn(max = metrics.maxScreenContentWidth)
    .fillMaxWidth()
    .padding(horizontal = metrics.horizontalPadding)
}

/**
 * Applies safe system bar clearance, live IME clearance, responsive outer margin,
 * and adaptive width/height constraints for modal dialogs.
 */
fun Modifier.responsiveDialogSurface(): Modifier = composed {
  val metrics = rememberResponsiveMetrics()
  this
    .windowInsetsPadding(WindowInsets.safeDrawing)
    .imePadding()
    .padding(metrics.dialogOuterMargin)
    .widthIn(max = metrics.maxDialogWidth)
    .heightIn(max = metrics.maxDialogHeight)
    .fillMaxWidth()
}

fun responsiveScreenContainerModifier(): Modifier = Modifier.responsiveScreenContainer()

fun responsiveDialogSurfaceModifier(): Modifier = Modifier.responsiveDialogSurface()

/**
 * Unified adaptive modal form dialog shell that dynamically sizes to the live available
 * viewport height across compact phones, landscape rotations, split-screen windows, and tablets.
 *
 * - Pinned Header stays anchored at the top with a subtle hairline divider.
 * - Middle Content area uses weight(1f, fill = false) + verticalScroll so short dialogs wrap
 *   snugly while tall dialogs smoothly compress and scroll whenever the keyboard opens.
 * - Pinned Footer stays anchored directly above the keyboard with 48dp-accessible action buttons.
 */
private data class DialogSafeInsetsPx(
  val left: Int = 0,
  val top: Int = 0,
  val right: Int = 0,
  val bottom: Int = 0
)

/**
 * Unified, edge-to-edge safe dialog window host that works reliably across Android API 24-36,
 * 3-button and gesture navigation bars, display cutouts, split-screen, and open keyboards.
 *
 * Solves the Jetpack Compose Dialog inset propagation gap on API 30-36 by:
 * 1. Capturing the host Activity's live system-bar & cutout insets before opening the Dialog.
 * 2. Configuring the Dialog's Android Window to MATCH_PARENT + SOFT_INPUT_ADJUST_RESIZE with
 *    edge-to-edge decor handling and attaching a live WindowInsetsCompat listener.
 * 3. Taking the exact pixel max of the Dialog's live insets and the host fallback insets so
 *    controls never hide behind the navigation bar or keyboard and never suffer double padding.
 */
@Composable
fun SafeAreaDialogHost(
  onDismissRequest: () -> Unit,
  dismissOnBackPress: Boolean = true,
  dismissOnClickOutside: Boolean = true,
  backdropColor: Color = Color.Transparent,
  contentAlignment: Alignment = Alignment.Center,
  modifier: Modifier = Modifier,
  content: @Composable BoxWithConstraintsScope.() -> Unit
) {
  val density = LocalDensity.current
  val layoutDirection = LocalLayoutDirection.current
  val hostView = LocalView.current
  val hostRootHeightPx = hostView.rootView?.height ?: 0

  val hostSystemBars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
  val hostSafeDrawing = WindowInsets.safeDrawing
  val hostInsetsPx = DialogSafeInsetsPx(
    left = maxOf(
      hostSystemBars.getLeft(density, layoutDirection),
      hostSafeDrawing.getLeft(density, layoutDirection)
    ),
    top = maxOf(
      hostSystemBars.getTop(density),
      hostSafeDrawing.getTop(density)
    ),
    right = maxOf(
      hostSystemBars.getRight(density, layoutDirection),
      hostSafeDrawing.getRight(density, layoutDirection)
    ),
    bottom = maxOf(
      hostSystemBars.getBottom(density),
      hostSafeDrawing.getBottom(density)
    )
  )
  val hostNavOnlyBottomPx = hostSystemBars.getBottom(density)

  Dialog(
    onDismissRequest = onDismissRequest,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
      dismissOnBackPress = dismissOnBackPress,
      dismissOnClickOutside = dismissOnClickOutside
    )
  ) {
    val dialogView = LocalView.current
    val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window

    SideEffect {
      if (dialogWindow != null) {
        WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
        dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        dialogWindow.setLayout(
          WindowManager.LayoutParams.MATCH_PARENT,
          WindowManager.LayoutParams.MATCH_PARENT
        )
        @Suppress("DEPRECATION")
        dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        ViewCompat.requestApplyInsets(dialogView)
      }
    }

    var listenerInsetsPx by remember(dialogView) { mutableStateOf(DialogSafeInsetsPx()) }

    DisposableEffect(dialogView) {
      fun extractInsets(insetsCompat: WindowInsetsCompat?): DialogSafeInsetsPx {
        if (insetsCompat == null) return DialogSafeInsetsPx()
        val combined = insetsCompat.getInsets(
          WindowInsetsCompat.Type.systemBars() or
            WindowInsetsCompat.Type.displayCutout() or
            WindowInsetsCompat.Type.ime()
        )
        return DialogSafeInsetsPx(
          left = combined.left,
          top = combined.top,
          right = combined.right,
          bottom = combined.bottom
        )
      }

      listenerInsetsPx = extractInsets(ViewCompat.getRootWindowInsets(dialogView))

      ViewCompat.setOnApplyWindowInsetsListener(dialogView) { view, insets ->
        listenerInsetsPx = extractInsets(insets)
        ViewCompat.onApplyWindowInsets(view, insets)
      }
      ViewCompat.requestApplyInsets(dialogView)

      onDispose {
        ViewCompat.setOnApplyWindowInsetsListener(dialogView, null)
      }
    }

    val dialogSafeDrawing = WindowInsets.safeDrawing
    val dialogIme = WindowInsets.ime
    val dialogSystemBars = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    val composeLeftPx = maxOf(
      dialogSafeDrawing.getLeft(density, layoutDirection),
      dialogSystemBars.getLeft(density, layoutDirection)
    )
    val composeTopPx = maxOf(
      dialogSafeDrawing.getTop(density),
      dialogSystemBars.getTop(density)
    )
    val composeRightPx = maxOf(
      dialogSafeDrawing.getRight(density, layoutDirection),
      dialogSystemBars.getRight(density, layoutDirection)
    )
    val composeBottomPx = maxOf(
      dialogSafeDrawing.getBottom(density),
      dialogSystemBars.getBottom(density),
      dialogIme.getBottom(density)
    )

    val dialogHeightPx = dialogView.height
    val windowAlreadyShrunkByOs = hostRootHeightPx > 0 && dialogHeightPx > 0 && dialogHeightPx < (hostRootHeightPx - 48)

    val effectiveLeftPx = maxOf(listenerInsetsPx.left, composeLeftPx, hostInsetsPx.left)
    val effectiveTopPx = maxOf(listenerInsetsPx.top, composeTopPx, hostInsetsPx.top)
    val effectiveRightPx = maxOf(listenerInsetsPx.right, composeRightPx, hostInsetsPx.right)
    val effectiveBottomPx = if (windowAlreadyShrunkByOs) {
      maxOf(listenerInsetsPx.bottom, composeBottomPx, hostNavOnlyBottomPx)
    } else {
      maxOf(listenerInsetsPx.bottom, composeBottomPx, hostInsetsPx.bottom)
    }

    val safeStartDp = with(density) { effectiveLeftPx.toDp() }
    val safeTopDp = with(density) { effectiveTopPx.toDp() }
    val safeEndDp = with(density) { effectiveRightPx.toDp() }
    val safeBottomDp = with(density) { effectiveBottomPx.toDp() }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(backdropColor)
        .then(
          if (dismissOnClickOutside) {
            Modifier.clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = onDismissRequest
            )
          } else {
            Modifier
          }
        )
    ) {
      BoxWithConstraints(
        modifier = modifier
          .fillMaxSize()
          .padding(
            start = safeStartDp,
            top = safeTopDp,
            end = safeEndDp,
            bottom = safeBottomDp
          ),
        contentAlignment = contentAlignment,
        content = content
      )
    }
  }
}

/**
 * Standardized pinned side-by-side Cancel / Save action footer for Add & Edit form dialogs.
 * Guarantees 48.dp+ touch targets, balanced side-by-side proportions across narrow phones and tablets,
 * and crisp single-line labels with ellipsis protection so buttons never clip or overflow.
 */
@Composable
fun AdaptiveDialogActionFooter(
  cancelLabel: String = "Cancel",
  confirmLabel: String = "Save",
  onCancel: () -> Unit,
  onConfirm: () -> Unit,
  confirmEnabled: Boolean = true,
  isDestructive: Boolean = false,
  confirmContainerColor: Color? = null,
  confirmContentColor: Color? = null,
  cancelTestTag: String? = null,
  confirmTestTag: String? = null,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    OutlinedButton(
      onClick = onCancel,
      modifier = Modifier
        .weight(1f)
        .heightIn(min = 48.dp)
        .then(if (!cancelTestTag.isNullOrBlank()) Modifier.testTag(cancelTestTag) else Modifier),
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
      Text(
        text = cancelLabel,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }

    Button(
      onClick = onConfirm,
      enabled = confirmEnabled,
      modifier = Modifier
        .weight(1.2f)
        .heightIn(min = 48.dp)
        .then(if (!confirmTestTag.isNullOrBlank()) Modifier.testTag(confirmTestTag) else Modifier),
      shape = RoundedCornerShape(12.dp),
      colors = when {
        isDestructive -> ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.error,
          contentColor = MaterialTheme.colorScheme.onError
        )
        confirmContainerColor != null && confirmContentColor != null -> ButtonDefaults.buttonColors(
          containerColor = confirmContainerColor,
          contentColor = confirmContentColor
        )
        confirmContainerColor != null -> ButtonDefaults.buttonColors(
          containerColor = confirmContainerColor
        )
        else -> ButtonDefaults.buttonColors()
      },
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
      Text(
        text = confirmLabel,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun AdaptiveFormDialog(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  title: String? = null,
  subtitle: String? = null,
  showCloseButton: Boolean = true,
  headerTrailing: (@Composable RowScope.() -> Unit)? = null,
  header: (@Composable () -> Unit)? = null,
  footer: (@Composable () -> Unit)? = null,
  scrollableBody: Boolean = true,
  contentSpacing: Dp? = null,
  maxWidth: Dp? = null,
  shape: Shape = RoundedCornerShape(22.dp),
  containerColor: Color = MaterialTheme.colorScheme.surface,
  border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  dismissOnClickOutside: Boolean = true,
  content: @Composable ColumnScope.() -> Unit
) {
  val metrics = rememberResponsiveMetrics()
  val resolvedSpacing = contentSpacing ?: metrics.itemSpacing
  val outerVerticalMargin = if (metrics.isShortHeight) 6.dp else metrics.dialogOuterMargin
  val innerHorizontalPad = metrics.dialogInnerPadding
  val innerVerticalPad = if (metrics.isShortHeight) 10.dp else 14.dp
  val headerVerticalPad = if (metrics.isShortHeight) 10.dp else 14.dp
  val footerVerticalPad = if (metrics.isShortHeight) 8.dp else 12.dp
  val scrollState = rememberScrollState()

  SafeAreaDialogHost(
    onDismissRequest = onDismissRequest,
    dismissOnClickOutside = dismissOnClickOutside,
    contentAlignment = Alignment.Center,
    modifier = Modifier.padding(horizontal = metrics.dialogOuterMargin, vertical = outerVerticalMargin)
  ) {
    val liveMaxHeight = (this.maxHeight * 0.98f).coerceAtLeast(180.dp)
    val liveMaxWidth = this.maxWidth.coerceAtMost(maxWidth ?: metrics.maxDialogWidth)

    Surface(
      modifier = modifier
        .widthIn(max = liveMaxWidth)
        .heightIn(max = liveMaxHeight)
        .fillMaxWidth()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {}
        ),
      shape = shape,
      color = containerColor,
      border = border,
      tonalElevation = 3.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        if (header != null) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = innerHorizontalPad, vertical = headerVerticalPad)
          ) {
            header()
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        } else if (!title.isNullOrBlank()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(
                start = innerHorizontalPad,
                end = if (showCloseButton || headerTrailing != null) 8.dp else innerHorizontalPad,
                top = headerVerticalPad,
                bottom = headerVerticalPad
              ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              if (!subtitle.isNullOrBlank()) {
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            if (headerTrailing != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                content = headerTrailing
              )
            }
            if (showCloseButton) {
              IconButton(
                onClick = onDismissRequest,
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Close dialog"
                )
              }
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        }

        val bodyModifier = if (scrollableBody) {
          Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(scrollState)
            .padding(horizontal = innerHorizontalPad, vertical = innerVerticalPad)
        } else {
          Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .padding(horizontal = innerHorizontalPad, vertical = innerVerticalPad)
        }

        Column(
          modifier = bodyModifier,
          verticalArrangement = Arrangement.spacedBy(resolvedSpacing),
          content = content
        )

        if (footer != null) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
          Surface(
            modifier = Modifier.fillMaxWidth(),
            color = containerColor,
            tonalElevation = 2.dp
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = innerHorizontalPad, vertical = footerVerticalPad)
            ) {
              footer()
            }
          }
        }
      }
    }
  }
}

/**
 * Reusable Sanctuary editorial section header matching the peaceful aesthetic of the cover page.
 */
@Composable
fun SanctuarySectionHeader(
  title: String,
  subtitle: String? = null,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Bottom
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(
          color = MaterialTheme.colorScheme.onBackground,
          fontWeight = FontWeight.SemiBold
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
    if (!actionLabel.isNullOrBlank() && onAction != null) {
      Text(
        text = actionLabel,
        style = MaterialTheme.typography.labelLarge.copy(
          color = MaterialTheme.colorScheme.secondary,
          fontWeight = FontWeight.SemiBold
        ),
        modifier = Modifier
          .clip(RoundedCornerShape(10.dp))
          .clickable { onAction() }
          .padding(horizontal = 8.dp, vertical = 4.dp)
      )
    }
  }
}

/**
 * Unified frosted glass top bar for all secondary sub-screens.
 */
@Composable
fun SanctuarySubScreenTopBar(
  title: String,
  subtitle: String? = null,
  onBack: () -> Unit,
  backTestTag: String = "subscreen_back_button",
  trailingContent: @Composable RowScope.() -> Unit = {}
) {
  val metrics = rememberResponsiveMetrics()
  val glassBrush = Brush.verticalGradient(
    listOf(
      MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
      MaterialTheme.colorScheme.surface.copy(alpha = 0.80f)
    )
  )
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .background(glassBrush)
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(horizontal = metrics.topBarHorizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(40.dp)
              .clip(RoundedCornerShape(13.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f))
              .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                RoundedCornerShape(13.dp)
              )
              .clickable { onBack() }
              .testTag(backTestTag),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Navigate back",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(20.dp)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
              Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          content = trailingContent
        )
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    }
  }
}

/**
 * Rebuilt frosted glass Family OS Top Bar:
 * Clean, uncluttered single-row command header with:
 * - Adaptive Menu button (automatically hidden when the permanent tablet sidebar is docked)
 * - Generous screen title + subtle live-sync household subtitle
 * - Clean action trio: Search (icon on phones, frosted search pill on medium/tablets),
 *   Alerts Bell with unread badge, and Account Avatar with live status / join-request dot.
 */
@Composable
fun FamilyOSTopBar(
  title: String,
  syncStatus: String,
  familyMembers: List<FamilyMember>,
  selectedMemberId: String?,
  onSelectMember: (String?) -> Unit,
  onTriggerSync: () -> Unit,
  householdName: String = "",
  showMemberFilterBar: Boolean = true,
  activePersonName: String = "Household Member",
  onOpenCollaborationHub: () -> Unit = onTriggerSync,
  onOpenDrawer: () -> Unit = {},
  onOpenSettings: () -> Unit = {},
  onOpenFamilyAccess: () -> Unit = {},
  pendingJoinRequestCount: Int = 0,
  isSignedIn: Boolean = false,
  accountEmail: String? = null,
  accountDisplayName: String? = null,
  accountPhotoUri: String? = null,
  onOpenAccountMenu: () -> Unit = onOpenCollaborationHub,
  showPrintShoppingButton: Boolean = false,
  onPrintShoppingList: () -> Unit = {},
  designEdition: UiDesignEdition = UiDesignEdition.PREMIUM_EDITORIAL,
  themeMode: ThemeModePreference = ThemeModePreference.SYSTEM,
  onToggleDesignEdition: () -> Unit = {},
  onCycleThemeMode: () -> Unit = {},
  activeSpace: SpaceWorkspace = SpaceWorkspace.KITCHEN,
  appBranding: AppBrandingConfig = AppBrandingConfig(),
  onSelectSpace: (SpaceWorkspace) -> Unit = {},
  onReturnToCover: () -> Unit = {},
  onOpenUniversalSearch: (() -> Unit)? = null,
  onOpenCommandPalette: (() -> Unit)? = null,
  onOpenKeyboardShortcuts: (() -> Unit)? = null,
  onOpenLaptopHub: (() -> Unit)? = null,
  showKeyboardShortcutHints: Boolean = true,
  unreadNotificationCount: Int = 0,
  onOpenNotifications: (() -> Unit)? = null,
  showMenuButton: Boolean = true,
  modifier: Modifier = Modifier
) {
  val metrics = rememberResponsiveMetrics()
  val accountInitial = remember(accountDisplayName, accountEmail, activePersonName) {
    val raw = (accountDisplayName?.takeIf { it.isNotBlank() }
      ?: accountEmail?.takeIf { it.isNotBlank() }
      ?: activePersonName).trim()
    raw.firstOrNull()?.uppercaseChar()?.toString() ?: "F"
  }
  val isOffline = syncStatus.contains("offline", ignoreCase = true) ||
    syncStatus.contains("error", ignoreCase = true)
  val isSyncing = syncStatus.contains("syncing", ignoreCase = true)
  val statusDotColor = when {
    isOffline -> Color(0xFFEF4444)
    isSyncing -> Color(0xFFF59E0B)
    else -> Color(0xFF10B981)
  }

  val glassBrush = Brush.verticalGradient(
    listOf(
      MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
      MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
    )
  )
  val glassButtonBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
  val glassButtonBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .background(glassBrush)
      .testTag("family_os_top_bar")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.captionBar))
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(
            horizontal = metrics.topBarHorizontalPadding,
            vertical = 9.dp
          ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Left: Adaptive Menu Trigger (hidden when permanent tablet sidebar is docked) + Breathing-room Title
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          if (showMenuButton) {
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(glassButtonBg)
                .border(1.dp, glassButtonBorder, RoundedCornerShape(13.dp))
                .clickable { onOpenDrawer() }
                .testTag("btn_open_side_drawer"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Open navigation sidebar",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
              )
            }
            Spacer(modifier = Modifier.width(11.dp))
          }

          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .clickable { onOpenCollaborationHub() }
              .padding(vertical = 1.dp)
          ) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = if (metrics.isCompactNarrow) 18.sp else 20.sp
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            val subtitleText = householdName.ifBlank { appBranding.effectiveAppName }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(statusDotColor)
              )
              Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  fontSize = 11.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        // Right: Clean 3-Action Cluster — Search, Alerts Bell, Account Avatar
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          val primarySearchAction = onOpenCommandPalette ?: onOpenUniversalSearch
          if (primarySearchAction != null) {
            if (!metrics.isCompact) {
              // Medium & Desktop: Sleek frosted "Search or Jump... Ctrl+K" pill
              Row(
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .widthIn(min = 200.dp, max = 290.dp)
                  .height(40.dp)
                  .clip(RoundedCornerShape(20.dp))
                  .background(glassButtonBg)
                  .border(1.dp, glassButtonBorder, RoundedCornerShape(20.dp))
                  .desktopHoverSurface(
                    shape = RoundedCornerShape(20.dp),
                    onClick = { primarySearchAction() }
                  )
                  .padding(horizontal = 13.dp)
                  .testTag("btn_top_bar_universal_search"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Search,
                  contentDescription = "Search or jump",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Text(
                  text = if (onOpenCommandPalette != null) "Search or jump..." else "Search ${appBranding.effectiveAppName}...",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
                if (showKeyboardShortcutHints && onOpenCommandPalette != null) {
                  DesktopKeycapBadge("Ctrl+K")
                }
              }
            } else {
              // Compact Phone: Clean frosted glass icon button
              Box(
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .size(40.dp)
                  .clip(RoundedCornerShape(13.dp))
                  .background(glassButtonBg)
                  .border(1.dp, glassButtonBorder, RoundedCornerShape(13.dp))
                  .clickable { primarySearchAction() }
                  .testTag("btn_top_bar_universal_search"),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.Search,
                  contentDescription = "Search Family OS",
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(19.dp)
                )
              }
            }
          }

          if (metrics.isExpanded && onOpenKeyboardShortcuts != null) {
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(glassButtonBg)
                .border(1.dp, glassButtonBorder, RoundedCornerShape(13.dp))
                .desktopHoverSurface(
                  shape = RoundedCornerShape(13.dp),
                  onClick = { onOpenKeyboardShortcuts() }
                )
                .testTag("btn_top_bar_keyboard_shortcuts"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Keyboard,
                contentDescription = "Keyboard shortcuts cheat sheet",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp)
              )
            }
          }

          if (metrics.isExpanded && onOpenLaptopHub != null) {
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(glassButtonBg)
                .border(1.dp, glassButtonBorder, RoundedCornerShape(13.dp))
                .desktopHoverSurface(
                  shape = RoundedCornerShape(13.dp),
                  onClick = { onOpenLaptopHub() }
                )
                .testTag("btn_top_bar_laptop_hub"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.LaptopWindows,
                contentDescription = "Laptop and Desktop Hub",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
              )
            }
          }

          if (onOpenNotifications != null) {
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(glassButtonBg)
                .border(1.dp, glassButtonBorder, RoundedCornerShape(13.dp))
                .clickable { onOpenNotifications() }
                .testTag("btn_top_bar_notifications"),
              contentAlignment = Alignment.Center
            ) {
              BadgedBox(
                badge = {
                  if (unreadNotificationCount > 0) {
                    Badge(
                      containerColor = Color(0xFFEF4444),
                      contentColor = Color.White
                    ) {
                      Text(
                        text = if (unreadNotificationCount > 99) "99+" else "$unreadNotificationCount",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                      )
                    }
                  }
                }
              ) {
                Icon(
                  imageVector = if (unreadNotificationCount > 0) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                  contentDescription = "Calendar and Notifications",
                  tint = if (unreadNotificationCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(19.dp)
                )
              }
            }
          }

          // Account Avatar with live signed-in dot + admin pending join-request alert dot
          Box(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(40.dp)
              .clickable { onOpenAccountMenu() }
              .testTag("btn_top_bar_account_avatar"),
            contentAlignment = Alignment.Center
          ) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                  if (isSignedIn) {
                    Brush.linearGradient(
                      listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                      )
                    )
                  } else {
                    Brush.linearGradient(listOf(glassButtonBg, glassButtonBg))
                  }
                )
                .border(
                  width = 1.5.dp,
                  color = if (pendingJoinRequestCount > 0) Color(0xFFEF4444)
                  else if (isSignedIn) MaterialTheme.colorScheme.primaryContainer
                  else glassButtonBorder,
                  shape = CircleShape
                ),
              contentAlignment = Alignment.Center
            ) {
              if (isSignedIn) {
                Text(
                  text = accountInitial,
                  style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                  )
                )
              } else {
                Icon(
                  imageVector = Icons.Default.AccountCircle,
                  contentDescription = "Account and Household Sync",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(22.dp)
                )
              }
              if (!accountPhotoUri.isNullOrBlank()) {
                AsyncImage(
                  model = accountPhotoUri,
                  contentDescription = "Account profile picture",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                )
              }
            }

            if (isSignedIn) {
              Box(
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.surface)
                  .padding(1.5.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF10B981))
              )
            }

            if (pendingJoinRequestCount > 0) {
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .size(11.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.surface)
                  .padding(1.5.dp)
                  .clip(CircleShape)
                  .background(Color(0xFFEF4444))
              )
            }
          }
        }
      }

      // Member Dietary Filter Strip — shown ONLY on meal & recipe screens where member filtering applies
      if (showMemberFilterBar && familyMembers.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(
              start = metrics.topBarHorizontalPadding,
              end = metrics.topBarHorizontalPadding,
              bottom = 10.dp
            ),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          FilterChip(
            label = "Everyone",
            selected = selectedMemberId == null,
            onClick = { onSelectMember(null) },
            modifier = Modifier.testTag("filter_all_family")
          )
          familyMembers.forEach { member ->
            FilterChip(
              label = member.name,
              selected = selectedMemberId == member.id,
              onClick = { onSelectMember(member.id) },
              modifier = Modifier.testTag("filter_member_${member.id}")
            )
          }
        }
      }

      HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
      )
    }
  }
}

private data class SpaceNavTabSpec(
  val index: Int,
  val label: String,
  val icon: ImageVector,
  val testTag: String,
  val badgeCount: Int = 0
)

private fun buildSpaceNavTabs(
  activeSpace: SpaceWorkspace,
  groceryCount: Int,
  choreBadgeCount: Int,
  wardrobeWashCount: Int,
  bodyCareRefillCount: Int,
  wishlistBadgeCount: Int,
  showWishlistTab: Boolean = true,
  selectedSystemCategories: Set<com.example.familyos.model.SystemCategoryId> = emptySet(),
  financeBillsBadgeCount: Int = 0,
  financeForesightBadgeCount: Int = 0,
  financeHomeBankBadgeCount: Int = 0,
  financeIsPrivateScope: Boolean = false
): List<SpaceNavTabSpec> {
  val allTabs = when (activeSpace) {
    SpaceWorkspace.KITCHEN -> listOf(
      SpaceNavTabSpec(0, "Home", Icons.Default.Home, "nav_overview"),
      SpaceNavTabSpec(1, "Calendar", Icons.Default.CalendarMonth, "nav_calendar"),
      SpaceNavTabSpec(2, "Cookbook", Icons.Default.RestaurantMenu, "nav_recipes"),
      SpaceNavTabSpec(3, "Kitchen", Icons.Default.Kitchen, "nav_kitchen", groceryCount),
      SpaceNavTabSpec(4, "Wishlist", Icons.Default.AutoAwesome, "nav_kitchen_wishlist", wishlistBadgeCount)
    )
    SpaceWorkspace.CHORES -> listOf(
      SpaceNavTabSpec(0, "Today", Icons.Default.TaskAlt, "nav_chores_board", choreBadgeCount),
      SpaceNavTabSpec(1, "Schedule", Icons.Default.Autorenew, "nav_chores_rotations"),
      SpaceNavTabSpec(2, "Supplies", Icons.Default.Inventory2, "nav_chores_rewards"),
      SpaceNavTabSpec(3, "Rewards", Icons.AutoMirrored.Filled.FactCheck, "nav_chores_review"),
      SpaceNavTabSpec(4, "Wishlist", Icons.Default.AutoAwesome, "nav_chores_wishlist", wishlistBadgeCount)
    )
    SpaceWorkspace.WARDROBE -> listOf(
      SpaceNavTabSpec(0, "Closet", Icons.Default.Checkroom, "nav_wardrobe_closet"),
      SpaceNavTabSpec(1, "Outfits", Icons.Default.Style, "nav_wardrobe_outfits"),
      SpaceNavTabSpec(2, "Capsules", Icons.Default.Luggage, "nav_wardrobe_capsules"),
      SpaceNavTabSpec(3, "Wash", Icons.Default.LocalLaundryService, "nav_wardrobe_wash", wardrobeWashCount),
      SpaceNavTabSpec(4, "Wishlist", Icons.Default.AutoAwesome, "nav_wardrobe_wishlist", wishlistBadgeCount)
    )
    SpaceWorkspace.BODY_CARE -> listOf(
      SpaceNavTabSpec(0, "Routines", Icons.Default.Spa, "nav_body_routines"),
      SpaceNavTabSpec(1, "Shelf", Icons.Default.Inventory2, "nav_body_shelf"),
      SpaceNavTabSpec(2, "Refills", Icons.Default.ShoppingCart, "nav_body_refills", bodyCareRefillCount),
      SpaceNavTabSpec(3, "Schedule", Icons.Default.Schedule, "nav_body_schedule"),
      SpaceNavTabSpec(4, "Wishlist", Icons.Default.AutoAwesome, "nav_body_wishlist", wishlistBadgeCount)
    )
    SpaceWorkspace.LIBRARY_GROWTH -> listOf(
      SpaceNavTabSpec(0, "Library", Icons.AutoMirrored.Filled.MenuBook, "nav_library_books"),
      SpaceNavTabSpec(1, "Study", Icons.Default.Schedule, "nav_library_study"),
      SpaceNavTabSpec(2, "Goals", Icons.Default.TaskAlt, "nav_library_goals"),
      SpaceNavTabSpec(3, "Notes & AI", Icons.Default.AutoAwesome, "nav_library_notes"),
      SpaceNavTabSpec(4, "Wishlist", Icons.Default.AutoAwesome, "nav_library_wishlist", wishlistBadgeCount)
    )
    SpaceWorkspace.FINANCE -> listOf(
      SpaceNavTabSpec(0, "Overview", Icons.Default.AccountBalanceWallet, "nav_finance_overview"),
      SpaceNavTabSpec(1, "Cash & Bills", Icons.AutoMirrored.Filled.ReceiptLong, "nav_finance_cash_bills", financeBillsBadgeCount),
      SpaceNavTabSpec(2, "Plan", Icons.Default.Insights, "nav_finance_plan", financeForesightBadgeCount),
      SpaceNavTabSpec(
        3,
        if (financeIsPrivateScope) "Goals" else "Home Bank",
        if (financeIsPrivateScope) Icons.Default.Flag else Icons.Default.Savings,
        "nav_finance_home_bank",
        if (financeIsPrivateScope) 0 else financeHomeBankBadgeCount
      ),
      SpaceNavTabSpec(4, "Wealth & AI", Icons.Default.AutoAwesome, "nav_finance_wealth_ai")
    )
  }

  val isFilterActive = selectedSystemCategories.isNotEmpty() &&
    selectedSystemCategories.size < com.example.familyos.model.SystemCategoryId.entries.size
  val effectiveShowWishlist = showWishlistTab &&
    (!isFilterActive || com.example.familyos.model.SystemCategoryId.TOOLS_INSIGHTS in selectedSystemCategories)

  val filtered = allTabs.filter { tab ->
    if (activeSpace != SpaceWorkspace.FINANCE && tab.index == 4 && !effectiveShowWishlist) return@filter false
    if (isFilterActive && activeSpace == SpaceWorkspace.KITCHEN) {
      val hasDashboard = com.example.familyos.model.SystemCategoryId.COMMAND_DASHBOARD in selectedSystemCategories
      val hasKitchen = com.example.familyos.model.SystemCategoryId.KITCHEN in selectedSystemCategories
      if (tab.index == 0 && !hasDashboard && hasKitchen) return@filter false
      if (tab.index in 1..3 && !hasKitchen && hasDashboard) return@filter false
    }
    true
  }
  return filtered.ifEmpty { allTabs.take(1) }
}

@Composable
fun FamilyOSBottomNav(
  currentTab: Int,
  groceryCount: Int,
  choreBadgeCount: Int = 0,
  wardrobeWashCount: Int = 0,
  bodyCareRefillCount: Int = 0,
  wishlistBadgeCount: Int = 0,
  activeSpace: SpaceWorkspace = SpaceWorkspace.KITCHEN,
  showWishlistTab: Boolean = true,
  selectedSystemCategories: Set<com.example.familyos.model.SystemCategoryId> = emptySet(),
  financeBillsBadgeCount: Int = 0,
  financeForesightBadgeCount: Int = 0,
  financeHomeBankBadgeCount: Int = 0,
  financeIsPrivateScope: Boolean = false,
  onSelectTab: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val metrics = rememberResponsiveMetrics()
  val labelSize = if (metrics.isCompactNarrow) 10.sp else 11.sp
  val tabs = remember(
    activeSpace,
    groceryCount,
    choreBadgeCount,
    wardrobeWashCount,
    bodyCareRefillCount,
    wishlistBadgeCount,
    showWishlistTab,
    selectedSystemCategories,
    financeBillsBadgeCount,
    financeForesightBadgeCount,
    financeHomeBankBadgeCount,
    financeIsPrivateScope
  ) {
    buildSpaceNavTabs(
      activeSpace,
      groceryCount,
      choreBadgeCount,
      wardrobeWashCount,
      bodyCareRefillCount,
      wishlistBadgeCount,
      showWishlistTab,
      selectedSystemCategories,
      financeBillsBadgeCount,
      financeForesightBadgeCount,
      financeHomeBankBadgeCount,
      financeIsPrivateScope
    )
  }
  val itemColors = NavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTextColor = MaterialTheme.colorScheme.onSurface,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    indicatorColor = MaterialTheme.colorScheme.primaryContainer
  )

  Column(modifier = modifier.fillMaxWidth()) {
    HorizontalDivider(
      thickness = 1.dp,
      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
    NavigationBar(
      containerColor = MaterialTheme.colorScheme.surface,
      tonalElevation = 0.dp,
      windowInsets = WindowInsets.navigationBars
    ) {
      tabs.forEach { tab ->
        NavigationBarItem(
          selected = currentTab == tab.index,
          onClick = { onSelectTab(tab.index) },
          icon = {
            if (tab.badgeCount > 0) {
              BadgedBox(
                badge = {
                  Badge(
                    containerColor = moodBadgeContainer(),
                    contentColor = moodBadgeContent()
                  ) {
                    Text(tab.badgeCount.toString(), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                  }
                }
              ) {
                Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(21.dp))
              }
            } else {
              Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(21.dp))
            }
          },
          label = { Text(tab.label, fontSize = labelSize, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.testTag(tab.testTag),
          colors = itemColors
        )
      }
    }
  }
}

/**
 * Adaptive Material 3 NavigationRail shown on Medium (foldables), Expanded (tablets/desktop),
 * and compact-height landscape windows so vertical space stays generous and navigation sits
 * ergonomically at the thumb edge.
 */
@Composable
fun FamilyOSNavigationRail(
  currentTab: Int,
  groceryCount: Int,
  choreBadgeCount: Int = 0,
  wardrobeWashCount: Int = 0,
  bodyCareRefillCount: Int = 0,
  wishlistBadgeCount: Int = 0,
  activeSpace: SpaceWorkspace = SpaceWorkspace.KITCHEN,
  appBranding: AppBrandingConfig = AppBrandingConfig(),
  showWishlistTab: Boolean = true,
  selectedSystemCategories: Set<com.example.familyos.model.SystemCategoryId> = emptySet(),
  financeBillsBadgeCount: Int = 0,
  financeForesightBadgeCount: Int = 0,
  financeHomeBankBadgeCount: Int = 0,
  financeIsPrivateScope: Boolean = false,
  onSelectTab: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val metrics = rememberResponsiveMetrics()
  val tabs = remember(
    activeSpace,
    groceryCount,
    choreBadgeCount,
    wardrobeWashCount,
    bodyCareRefillCount,
    wishlistBadgeCount,
    showWishlistTab,
    selectedSystemCategories,
    financeBillsBadgeCount,
    financeForesightBadgeCount,
    financeHomeBankBadgeCount,
    financeIsPrivateScope
  ) {
    buildSpaceNavTabs(
      activeSpace,
      groceryCount,
      choreBadgeCount,
      wardrobeWashCount,
      bodyCareRefillCount,
      wishlistBadgeCount,
      showWishlistTab,
      selectedSystemCategories,
      financeBillsBadgeCount,
      financeForesightBadgeCount,
      financeHomeBankBadgeCount,
      financeIsPrivateScope
    )
  }
  val itemColors = NavigationRailItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTextColor = MaterialTheme.colorScheme.onSurface,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    indicatorColor = MaterialTheme.colorScheme.primaryContainer
  )
  val showLabels = !metrics.isShortHeight || metrics.screenHeightDp >= 440

  Row(modifier = modifier.fillMaxHeight()) {
    NavigationRail(
      containerColor = MaterialTheme.colorScheme.surface,
      windowInsets = WindowInsets.safeDrawing,
      modifier = Modifier
        .fillMaxHeight()
        .testTag("familyos_navigation_rail")
    ) {
      Column(
        modifier = Modifier
          .fillMaxHeight()
          .verticalScroll(rememberScrollState())
          .padding(vertical = if (metrics.isShortHeight) 4.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (metrics.isShortHeight) 2.dp else 6.dp)
      ) {
        AppBrandLogo(
          branding = appBranding,
          size = 36.dp,
          shape = RoundedCornerShape(12.dp),
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
          accentColor = MaterialTheme.colorScheme.primary,
          borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
          contentDescription = appBranding.effectiveAppName,
          modifier = Modifier
            .padding(bottom = if (metrics.isShortHeight) 2.dp else 6.dp)
            .testTag("nav_rail_brand_logo")
        )
        tabs.forEach { tab ->
          NavigationRailItem(
            selected = currentTab == tab.index,
            onClick = { onSelectTab(tab.index) },
            icon = {
              if (tab.badgeCount > 0) {
                BadgedBox(
                  badge = {
                    Badge(
                      containerColor = moodBadgeContainer(),
                      contentColor = moodBadgeContent()
                    ) {
                      Text(tab.badgeCount.toString(), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                  }
                ) {
                  Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(22.dp))
                }
              } else {
                Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(22.dp))
              }
            },
            label = if (showLabels) ({ Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }) else null,
            alwaysShowLabel = showLabels,
            modifier = Modifier.testTag(tab.testTag),
            colors = itemColors
          )
        }
      }
    }
    VerticalDivider(
      thickness = 1.dp,
      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
  }
}

/**
 * Adaptive multi-column row helper for LazyColumn items so Medium/Expanded screens
 * automatically display cards in balanced 2- or 3-column rows without nested scrolling.
 */
@Composable
fun <T> AdaptiveGridChunkRow(
  itemsInRow: List<T>,
  columns: Int,
  horizontalSpacing: Dp = 12.dp,
  modifier: Modifier = Modifier,
  itemContent: @Composable (T) -> Unit
) {
  val safeColumns = columns.coerceAtLeast(1)
  if (safeColumns == 1) {
    Column(
      modifier = modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(horizontalSpacing)
    ) {
      itemsInRow.forEach { item -> itemContent(item) }
    }
  } else {
    Row(
      modifier = modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
      verticalAlignment = Alignment.Top
    ) {
      itemsInRow.forEach { item ->
        Box(modifier = Modifier.weight(1f)) {
          itemContent(item)
        }
      }
      repeat((safeColumns - itemsInRow.size).coerceAtLeast(0)) {
        Spacer(modifier = Modifier.weight(1f))
      }
    }
  }
}

@Composable
fun AllergyAlertBanner(
  message: String,
  modifier: Modifier = Modifier
) {
  val metrics = rememberResponsiveMetrics()
  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(MaterialTheme.colorScheme.errorContainer)
      .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
      .padding(horizontal = metrics.cardInnerPadding, vertical = metrics.cardVerticalPadding)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = Icons.Default.Warning,
        contentDescription = "Allergy Alert",
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(20.dp)
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(
          text = "ALLERGY CARE",
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error,
            letterSpacing = 0.6.sp
          )
        )
        Text(
          text = message,
          style = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.onErrorContainer
          )
        )
      }
    }
  }
}

@Composable
fun MessageBannerToast(
  message: String?,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  val metrics = rememberResponsiveMetrics()
  AnimatedVisibility(
    visible = message != null,
    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
    modifier = modifier
  ) {
    if (message != null) {
      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
      ) {
        Surface(
          modifier = Modifier
            .widthIn(max = metrics.maxDialogWidth)
            .fillMaxWidth()
            .padding(horizontal = metrics.horizontalPadding, vertical = 8.dp),
          shape = RoundedCornerShape(16.dp),
          color = moodHeroSurface(),
          shadowElevation = 6.dp
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, moodHeroAccent().copy(alpha = 0.35f), RoundedCornerShape(16.dp))
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = moodHeroAccent(),
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(color = moodHeroInk()),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
            Text(
              text = "DISMISS",
              style = MaterialTheme.typography.labelSmall.copy(
                color = moodHeroAccent(),
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
              ),
              modifier = Modifier
                .clickable { onDismiss() }
                .padding(start = 10.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
fun FilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val metrics = rememberResponsiveMetrics()
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(20.dp))
      .background(
        if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
      )
      .border(
        width = 1.dp,
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant,
        shape = RoundedCornerShape(20.dp)
      )
      .clickable { onClick() }
      .padding(
        horizontal = if (metrics.isCompactNarrow) 11.dp else 13.dp,
        vertical = if (metrics.isCompactNarrow) 5.dp else 6.dp
      )
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(
        fontSize = if (metrics.isCompactNarrow) 11.sp else 12.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
      ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

/**
 * Helper PaddingValues for LazyColumns across all screens that automatically adapts
 * horizontal and vertical margins to the device window size class.
 */
@Composable
fun rememberResponsiveListPadding(hasFabOrStickyBottom: Boolean = true): PaddingValues {
  val metrics = rememberResponsiveMetrics()
  return PaddingValues(
    top = metrics.verticalPadding,
    bottom = if (hasFabOrStickyBottom) metrics.bottomFabSafePadding else metrics.bottomStandardSafePadding
  )
}
