package com.example.familyos.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Adds desktop mouse/trackpad hover highlights, subtle animated border feedback,
 * and a Hand pointer cursor while remaining 100% touch-friendly on phones.
 */
fun Modifier.desktopHoverSurface(
  shape: Shape = RoundedCornerShape(14.dp),
  hoverTint: Color? = null,
  hoverBorder: Color? = null,
  onClick: (() -> Unit)? = null
): Modifier = composed {
  val interactionSource = remember { MutableInteractionSource() }
  val isHovered by interactionSource.collectIsHoveredAsState()
  val resolvedTint = hoverTint ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
  val resolvedBorder = hoverBorder ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)

  val bgColor by animateColorAsState(
    targetValue = if (isHovered) resolvedTint else Color.Transparent,
    animationSpec = tween(durationMillis = 140),
    label = "desktopHoverBg"
  )
  val borderColor by animateColorAsState(
    targetValue = if (isHovered) resolvedBorder else Color.Transparent,
    animationSpec = tween(durationMillis = 140),
    label = "desktopHoverBorder"
  )

  var m = this
    .clip(shape)
    .hoverable(interactionSource = interactionSource)
    .pointerHoverIcon(PointerIcon.Hand)
    .background(bgColor, shape)
    .border(if (isHovered) 1.dp else 0.dp, borderColor, shape)

  if (onClick != null) {
    m = m.clickable(
      interactionSource = interactionSource,
      indication = androidx.compose.material3.ripple(),
      onClick = onClick
    )
  }
  m
}

/**
 * Crisp desktop keyboard keycap badge (e.g. `Ctrl+K`, `Ctrl+P`, `Esc`).
 */
@Composable
fun DesktopKeycapBadge(
  label: String,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(6.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      ),
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
    )
  }
}

/**
 * Reusable adaptive split-pane container:
 * - On laptop/desktop widths (`splitPaneThreshold` >= 900dp), renders Master & Detail side-by-side
 *   separated by a crisp hairline divider.
 * - On phone/medium screens, renders a clean single-column layout.
 */
@Composable
fun AdaptiveSplitPaneLayout(
  masterWeight: Float = 0.42f,
  detailWeight: Float = 0.58f,
  modifier: Modifier = Modifier,
  singlePaneContent: @Composable () -> Unit,
  masterPane: @Composable () -> Unit,
  detailPane: @Composable () -> Unit
) {
  val metrics = rememberResponsiveMetrics()
  if (metrics.splitPaneThreshold) {
    Box(
      modifier = modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = metrics.maxScreenContentWidth)
          .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        Box(
          modifier = Modifier
            .weight(masterWeight)
            .fillMaxHeight()
        ) {
          masterPane()
        }
        VerticalDivider(
          modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 4.dp),
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
        Box(
          modifier = Modifier
            .weight(detailWeight)
            .fillMaxHeight()
        ) {
          detailPane()
        }
      }
    }
  } else {
    Box(modifier = modifier.fillMaxSize()) {
      singlePaneContent()
    }
  }
}

data class DesktopCommandItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val category: String,
  val shortcutHint: String = "",
  val icon: ImageVector,
  val keywords: String = "",
  val onExecute: () -> Unit
)

/**
 * Global Quick Jump & Command Palette (`Ctrl+K`) built on [SafeAreaDialogHost].
 * Supports live fuzzy filtering, Up/Down arrow navigation, Enter to run, and Escape to dismiss.
 */
@Composable
fun DesktopCommandPaletteDialog(
  commands: List<DesktopCommandItem>,
  onDismiss: () -> Unit
) {
  var query by remember { mutableStateOf("") }
  var highlightedIndex by remember { mutableIntStateOf(0) }
  val focusRequester = remember { FocusRequester() }

  val filtered = remember(commands, query) {
    val q = query.trim().lowercase()
    if (q.isBlank()) commands
    else commands.filter { cmd ->
      cmd.title.lowercase().contains(q) ||
        cmd.subtitle.lowercase().contains(q) ||
        cmd.category.lowercase().contains(q) ||
        cmd.keywords.lowercase().contains(q)
    }
  }

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }
  LaunchedEffect(filtered.size) {
    highlightedIndex = 0
  }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 620.dp)
        .padding(14.dp)
        .onPreviewKeyEvent { event ->
          if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
          when (event.key) {
            Key.Escape -> {
              onDismiss()
              true
            }
            Key.DirectionDown -> {
              if (filtered.isNotEmpty()) {
                highlightedIndex = (highlightedIndex + 1) % filtered.size
              }
              true
            }
            Key.DirectionUp -> {
              if (filtered.isNotEmpty()) {
                highlightedIndex = if (highlightedIndex <= 0) filtered.lastIndex else highlightedIndex - 1
              }
              true
            }
            Key.Enter -> {
              val target = filtered.getOrNull(highlightedIndex)
              if (target != null) {
                onDismiss()
                target.onExecute()
                true
              } else false
            }
            else -> false
          }
        }
        .testTag("desktop_command_palette_dialog"),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 8.dp,
      shadowElevation = 12.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Jump to a hub, recipe, bill, medication, or action...") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .focusRequester(focusRequester)
              .testTag("input_command_palette_query")
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close command palette")
          }
        }

        HorizontalDivider()

        if (filtered.isEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = "No matching commands or records",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = "Try searching for Finance, Health, Roles, Print, Laptop, or a recipe/bill name.",
              style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 380.dp),
            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            itemsIndexed(filtered.take(28), key = { _, item -> item.id }) { idx, cmd ->
              val isHighlighted = idx == highlightedIndex
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    if (isHighlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else Color.Transparent
                  )
                  .desktopHoverSurface(
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                      onDismiss()
                      cmd.onExecute()
                    }
                  )
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("command_palette_item_${cmd.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.size(36.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = cmd.icon,
                      contentDescription = null,
                      tint = if (isHighlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp)
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = cmd.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${cmd.category} • ${cmd.subtitle}",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                if (cmd.shortcutHint.isNotBlank()) {
                  DesktopKeycapBadge(cmd.shortcutHint)
                }
              }
            }
          }
        }

        HorizontalDivider()
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            DesktopKeycapBadge("↑↓")
            Text("Move", style = MaterialTheme.typography.labelSmall)
            DesktopKeycapBadge("Enter")
            Text("Open", style = MaterialTheme.typography.labelSmall)
            DesktopKeycapBadge("Esc")
            Text("Close", style = MaterialTheme.typography.labelSmall)
          }
          Text(
            text = "${filtered.size} result(s)",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }
    }
  }
}

data class KeyboardShortcutEntry(
  val keys: String,
  val label: String,
  val group: String
)

val FamilyOSKeyboardShortcutsCatalog: List<KeyboardShortcutEntry> = listOf(
  KeyboardShortcutEntry("Ctrl+K", "Open Quick Search & Command Palette", "General"),
  KeyboardShortcutEntry("Ctrl+F", "Search Spaces, Recipes, Bills & Meds", "General"),
  KeyboardShortcutEntry("Ctrl+P", "Open Print & CSV/PDF Export Center", "General"),
  KeyboardShortcutEntry("Ctrl+R", "Refresh Firebase Cloud Sync", "General"),
  KeyboardShortcutEntry("Ctrl+Shift+L", "Open Laptop & Web Companion Hub", "General"),
  KeyboardShortcutEntry("Ctrl+Shift+/", "Open Keyboard Shortcuts Cheat Sheet", "General"),
  KeyboardShortcutEntry("Esc", "Close active modal or return to home", "General"),
  KeyboardShortcutEntry("Ctrl+1", "Household Dashboard Overview", "Navigation"),
  KeyboardShortcutEntry("Ctrl+2", "Kitchen, Meals & Shopping", "Navigation"),
  KeyboardShortcutEntry("Ctrl+3", "Household Chores & Rewards", "Navigation"),
  KeyboardShortcutEntry("Ctrl+4", "Finance & Home Bank", "Navigation"),
  KeyboardShortcutEntry("Ctrl+5", "Family Calendar & Reminders", "Navigation"),
  KeyboardShortcutEntry("Ctrl+6", "Daily Routines Hub", "Navigation"),
  KeyboardShortcutEntry("Ctrl+7", "Health & Medicine Hub", "Navigation"),
  KeyboardShortcutEntry("Ctrl+8", "Roles & Parenting Hub", "Navigation"),
  KeyboardShortcutEntry("Ctrl+9", "Safety & Readiness Hub", "Navigation")
)

/**
 * Interactive Keyboard Shortcuts Cheat Sheet modal built on [SafeAreaDialogHost].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyboardShortcutsCheatSheetDialog(
  onDismiss: () -> Unit
) {
  val grouped = remember { FamilyOSKeyboardShortcutsCatalog.groupBy { it.group } }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 580.dp)
        .padding(14.dp)
        .testTag("keyboard_shortcuts_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(Icons.Default.Keyboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
              Text(
                text = "Laptop & Keyboard Shortcuts",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
              )
              Text(
                text = "Works on Windows laptops, Chromebooks, and Bluetooth keyboards.",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close shortcuts")
          }
        }
        HorizontalDivider()

        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          grouped.forEach { (groupName, entries) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = groupName.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.ExtraBold
                )
              )
              entries.forEach { shortcut ->
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = shortcut.label,
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                      modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    DesktopKeycapBadge(shortcut.keys)
                  }
                }
              }
            }
          }
        }

        HorizontalDivider()
        FlowRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.End
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_close_shortcuts_dialog")
          ) {
            Text("Done")
          }
        }
      }
    }
  }
}
