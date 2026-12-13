package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.model.AppMoodTheme
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.Recipe
import com.example.familyos.model.WardrobeItem
import com.example.ui.theme.IndigoCanvasBottom
import com.example.ui.theme.IndigoCanvasTop
import com.example.ui.theme.IndigoDarkBorder
import com.example.ui.theme.IndigoDarkCanvasBottom
import com.example.ui.theme.IndigoDarkCanvasTop
import com.example.ui.theme.IndigoDarkCard
import com.example.ui.theme.IndigoGlassBorderLight
import com.example.ui.theme.IndigoGlassCardLight
import com.example.ui.theme.LocalAppMoodTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.PillAmberBg
import com.example.ui.theme.PillAmberInk
import com.example.ui.theme.PillEmeraldBg
import com.example.ui.theme.PillEmeraldInk
import com.example.ui.theme.PillRoseBg
import com.example.ui.theme.PillRoseInk
import com.example.ui.theme.PillSkyBg
import com.example.ui.theme.PillSkyInk
import com.example.ui.theme.PillVioletBg
import com.example.ui.theme.PillVioletInk
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class StatusPillTone {
  SUCCESS,
  WARNING,
  DANGER,
  INFO,
  VIOLET,
  NEUTRAL
}

@Composable
fun statusPillColors(tone: StatusPillTone): Pair<Color, Color> {
  val isDark = LocalIsDarkTheme.current
  return when (tone) {
    StatusPillTone.SUCCESS -> if (isDark) Color(0xFF154434) to Color(0xFF8FF2C8) else PillEmeraldBg to PillEmeraldInk
    StatusPillTone.WARNING -> if (isDark) Color(0xFF4A3516) to Color(0xFFFFDB94) else PillAmberBg to PillAmberInk
    StatusPillTone.DANGER -> if (isDark) Color(0xFF541D2B) to Color(0xFFFFB0BF) else PillRoseBg to PillRoseInk
    StatusPillTone.INFO -> if (isDark) Color(0xFF23356E) to Color(0xFFB4C8FF) else PillSkyBg to PillSkyInk
    StatusPillTone.VIOLET -> if (isDark) Color(0xFF382660) to Color(0xFFE0CCFF) else PillVioletBg to PillVioletInk
    StatusPillTone.NEUTRAL -> if (isDark) Color(0xFF28345C) to Color(0xFFE6ECFF) else MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
  }
}

/**
 * Atmospheric frosted-glass backdrop gradient that honors Royal Indigo Glass by default
 * and blends harmoniously with any of the other 5 user-selected mood themes.
 */
@Composable
fun HouseholdAtmosphericBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  val mood = LocalAppMoodTheme.current
  val isDark = LocalIsDarkTheme.current
  val bgColors = if (mood == AppMoodTheme.ROYAL_INDIGO_GLASS) {
    if (isDark) listOf(IndigoDarkCanvasTop, IndigoDarkCanvasBottom, Color(0xFF1A2242))
    else listOf(IndigoCanvasTop, IndigoCanvasBottom, Color(0xFFE7EBFC))
  } else {
    val base = MaterialTheme.colorScheme.background
    val tint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.72f)
    listOf(base, tint, base)
  }
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(bgColors))
  ) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
      content()
    }
  }
}

/**
 * Crisp frosted-glass surface card matching the 9 uploaded Family OS mockups.
 */
@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 20.dp,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit
) {
  val mood = LocalAppMoodTheme.current
  val isDark = LocalIsDarkTheme.current
  val containerColor = if (mood == AppMoodTheme.ROYAL_INDIGO_GLASS) {
    if (isDark) IndigoDarkCard.copy(alpha = 0.96f) else IndigoGlassCardLight
  } else {
    MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.96f else 0.96f)
  }
  val borderColor = if (mood == AppMoodTheme.ROYAL_INDIGO_GLASS) {
    if (isDark) IndigoDarkBorder else IndigoGlassBorderLight
  } else {
    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
  }

  val cardModifier = if (onClick != null) {
    modifier.clip(RoundedCornerShape(cornerRadius)).clickable(onClick = onClick)
  } else {
    modifier
  }

  Card(
    modifier = cardModifier,
    shape = RoundedCornerShape(cornerRadius),
    colors = CardDefaults.cardColors(
      containerColor = containerColor,
      contentColor = MaterialTheme.colorScheme.onSurface
    ),
    border = BorderStroke(1.dp, borderColor),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.5.dp)
  ) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
      Column(modifier = Modifier.padding(contentPadding), content = content)
    }
  }
}

@Composable
fun SemanticStatusPill(
  text: String,
  tone: StatusPillTone,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null
) {
  val isDark = LocalIsDarkTheme.current
  val (bg, fg) = statusPillColors(tone)
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = bg,
    contentColor = fg,
    border = if (isDark) BorderStroke(1.dp, fg.copy(alpha = 0.28f)) else null
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint = fg,
          modifier = Modifier.size(12.dp)
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun DashboardReminderBanner(
  text: String,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null
) {
  val (amberBg, amberInk) = statusPillColors(StatusPillTone.WARNING)
  GlassCard(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 16.dp,
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
    onClick = onClick
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(amberBg),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Filled.NotificationsActive,
          contentDescription = "Reminder",
          tint = amberInk,
          modifier = Modifier.size(16.dp)
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
      if (onClick != null) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = "Open reminder",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp)
        )
      }
    }
  }
}

@Composable
fun KpiSummaryTile(
  title: String,
  primaryMetric: String,
  secondaryMetric: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null
) {
  val isDark = LocalIsDarkTheme.current
  val effectiveAccent = if (isDark && accentColor.luminance() < 0.45f) {
    lerp(accentColor, Color.White, 0.42f)
  } else {
    accentColor
  }
  GlassCard(
    modifier = modifier,
    cornerRadius = 18.dp,
    contentPadding = PaddingValues(13.dp),
    onClick = onClick
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(effectiveAccent.copy(alpha = if (isDark) 0.22f else 0.14f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = effectiveAccent,
          modifier = Modifier.size(19.dp)
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = primaryMetric,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = effectiveAccent,
          maxLines = 1
        )
      }
    }
    if (secondaryMetric.isNotBlank()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = secondaryMetric,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

data class WeekDotDay(
  val dateString: String,
  val dayShort: String,
  val dayNumber: String,
  val dotColors: List<Color> = emptyList()
)

@Composable
fun WeekDotCalendarStrip(
  selectedDate: String,
  onSelectDate: (String) -> Unit,
  dotProvider: (String) -> List<Color>,
  modifier: Modifier = Modifier,
  anchorDate: LocalDate = LocalDate.now()
) {
  val dayFmt = remember { DateTimeFormatter.ofPattern("EEE", Locale.US) }
  val isoFmt = remember { DateTimeFormatter.ISO_LOCAL_DATE }
  val days = remember(anchorDate, dotProvider) {
    (-1..5).map { offset ->
      val d = anchorDate.plusDays(offset.toLong())
      val iso = d.format(isoFmt)
      WeekDotDay(
        dateString = iso,
        dayShort = d.format(dayFmt),
        dayNumber = d.dayOfMonth.toString(),
        dotColors = dotProvider(iso)
      )
    }
  }

  GlassCard(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 18.dp,
    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
  ) {
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      items(days, key = { it.dateString }) { day ->
        val isSelected = day.dateString == selectedDate
        val bg = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
        val fg = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        val subFg = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
        else MaterialTheme.colorScheme.onSurfaceVariant

        Column(
          modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable { onSelectDate(day.dateString) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = day.dayShort,
            style = MaterialTheme.typography.labelSmall,
            color = subFg
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = day.dayNumber,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = fg
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (day.dotColors.isEmpty()) {
              Box(modifier = Modifier.size(5.dp))
            } else {
              day.dotColors.take(3).forEach { dotColor ->
                Box(
                  modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else dotColor)
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun MemberAvatarDot(
  name: String,
  colorHex: String,
  size: Dp = 28.dp,
  photoUri: String? = null,
  modifier: Modifier = Modifier
) {
  val parsedColor = remember(colorHex) {
    runCatching { Color(android.graphics.Color.parseColor(colorHex)) }
      .getOrElse { Color(0xFF4A66F5) }
  }
  val initials = remember(name) {
    name.trim().split(" ").filter { it.isNotBlank() }.take(2)
      .joinToString("") { it.first().uppercase() }.ifBlank { "F" }
  }
  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(parsedColor)
      .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = initials,
      color = Color.White,
      fontSize = (size.value * 0.38f).sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1
    )
    if (!photoUri.isNullOrBlank()) {
      AsyncImage(
        model = photoUri,
        contentDescription = "$name profile picture",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .clip(CircleShape)
      )
    }
  }
}

@Composable
fun MemberAvatarStack(
  names: List<String>,
  members: List<FamilyMember>,
  avatarSize: Dp = 24.dp,
  modifier: Modifier = Modifier
) {
  val resolved = names.filter { it.isNotBlank() }.distinct().take(4)
  if (resolved.isEmpty()) return
  Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    resolved.forEachIndexed { index, name ->
      val matchedMember = members.firstOrNull { it.name.equals(name, ignoreCase = true) }
      val colorHex = matchedMember?.avatarColorHex
        ?: listOf("#4A66F5", "#10B981", "#F59E0B", "#EC4899")[index % 4]
      MemberAvatarDot(
        name = name,
        colorHex = colorHex,
        size = avatarSize,
        photoUri = matchedMember?.avatarPhotoUri,
        modifier = if (index > 0) Modifier.offset(x = (-6 * index).dp) else Modifier
      )
    }
  }
}

// ============================================================================
// Native Compose Canvas Analytics Charts (Donut, Stacked Usage, Weekly Bars)
// ============================================================================

data class DonutChartSlice(
  val label: String,
  val value: Float,
  val color: Color,
  val detailText: String = ""
)

@Composable
fun DonutCategoryChart(
  title: String,
  slices: List<DonutChartSlice>,
  centerLabel: String,
  centerSublabel: String = "",
  modifier: Modifier = Modifier
) {
  val total = slices.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(0.001f)
  val validSlices = slices.filter { it.value > 0f }

  GlassCard(modifier = modifier.fillMaxWidth()) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(modifier = Modifier.height(14.dp))
    if (validSlices.isEmpty()) {
      Text(
        text = "Add items to see live category analytics.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        Box(
          modifier = Modifier.size(116.dp),
          contentAlignment = Alignment.Center
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 20.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            var startAngle = -90f
            validSlices.forEach { slice ->
              val sweep = (slice.value / total) * 360f
              drawArc(
                color = slice.color,
                startAngle = startAngle,
                sweepAngle = (sweep - 2.5f).coerceAtLeast(2f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
              )
              startAngle += sweep
            }
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = centerLabel,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            if (centerSublabel.isNotBlank()) {
              Text(
                text = centerSublabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
          validSlices.take(5).forEach { slice ->
            val pct = ((slice.value / total) * 100f).toInt()
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
              ) {
                Box(
                  modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(slice.color)
                )
                Text(
                  text = slice.label,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Text(
                text = if (slice.detailText.isNotBlank()) slice.detailText else "$pct%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun SegmentedUsageBarChart(
  title: String,
  totalLabel: String,
  slices: List<DonutChartSlice>,
  modifier: Modifier = Modifier
) {
  val total = slices.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(0.001f)
  val validSlices = slices.filter { it.value > 0f }
  val trackBg = MaterialTheme.colorScheme.surfaceVariant

  GlassCard(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )
      SemanticStatusPill(text = totalLabel, tone = StatusPillTone.INFO)
    }
    Spacer(modifier = Modifier.height(12.dp))
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(14.dp)
        .clip(RoundedCornerShape(999.dp))
    ) {
      drawRoundRect(
        color = trackBg,
        size = size,
        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
      )
      var currentX = 0f
      validSlices.forEach { slice ->
        val segWidth = (slice.value / total) * size.width
        drawRect(
          color = slice.color,
          topLeft = Offset(currentX, 0f),
          size = Size((segWidth - 2f).coerceAtLeast(2f), size.height)
        )
        currentX += segWidth
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      validSlices.take(5).forEach { slice ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(slice.color)
            )
            Text(
              text = slice.label,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface
            )
          }
          Text(
            text = slice.detailText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

data class WeeklyActivityBarItem(
  val dayLabel: String,
  val primaryCount: Int,
  val secondaryCount: Int
)

@Composable
fun WeeklyActivityBarChart(
  title: String,
  items: List<WeeklyActivityBarItem>,
  primaryLegend: String,
  secondaryLegend: String,
  modifier: Modifier = Modifier
) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
  val maxVal = (items.maxOfOrNull { maxOf(it.primaryCount, it.secondaryCount) } ?: 1).coerceAtLeast(2)

  GlassCard(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(primaryColor))
          Text(primaryLegend, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(secondaryColor))
          Text(secondaryLegend, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
    Spacer(modifier = Modifier.height(14.dp))
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(110.dp)
    ) {
      val slotCount = items.size.coerceAtLeast(1)
      val slotWidth = size.width / slotCount
      val barWidth = (slotWidth * 0.28f).coerceIn(8.dp.toPx(), 18.dp.toPx())
      val gap = 4.dp.toPx()

      // Subtle horizontal guide lines
      for (i in 0..2) {
        val y = size.height * (i / 2f)
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
      }

      items.forEachIndexed { index, item ->
        val centerX = slotWidth * index + slotWidth / 2f
        val pHeight = (item.primaryCount.toFloat() / maxVal.toFloat()) * (size.height - 8.dp.toPx())
        val sHeight = (item.secondaryCount.toFloat() / maxVal.toFloat()) * (size.height - 8.dp.toPx())

        if (pHeight > 0f) {
          drawRoundRect(
            color = primaryColor,
            topLeft = Offset(centerX - barWidth - gap / 2f, size.height - pHeight),
            size = Size(barWidth, pHeight),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
          )
        }
        if (sHeight > 0f) {
          drawRoundRect(
            color = secondaryColor,
            topLeft = Offset(centerX + gap / 2f, size.height - sHeight),
            size = Size(barWidth, sHeight),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
      items.forEach { item ->
        Text(
          text = item.dayLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

// ============================================================================
// Universal Live Search Modal ("Search Family OS...")
// ============================================================================

data class UniversalSearchHit(
  val id: String,
  val title: String,
  val subtitle: String,
  val badge: String,
  val icon: ImageVector,
  val onNavigate: () -> Unit
)

@Composable
fun UniversalSearchOverlayDialog(
  onDismiss: () -> Unit,
  recipes: List<Recipe>,
  inventory: List<InventoryItem>,
  groceries: List<GroceryItem>,
  chores: List<HouseholdChore>,
  maintenanceTasks: List<MaintenanceTask>,
  wardrobeItems: List<WardrobeItem>,
  outfitPlans: List<OutfitPlan>,
  calendarEvents: List<FamilyCalendarEvent>,
  onOpenRecipe: (Recipe) -> Unit,
  onJumpToInventory: () -> Unit,
  onJumpToShopping: () -> Unit,
  onJumpToChores: () -> Unit,
  onJumpToMaintenance: () -> Unit,
  onJumpToWardrobe: () -> Unit,
  onJumpToOutfitPlanner: () -> Unit,
  onJumpToCalendar: () -> Unit
) {
  var query by remember { mutableStateOf("") }
  val trimmed = query.trim().lowercase(Locale.US)

  val hits = remember(
    trimmed, recipes, inventory, groceries, chores, maintenanceTasks, wardrobeItems, outfitPlans, calendarEvents
  ) {
    if (trimmed.isBlank()) {
      listOf(
        UniversalSearchHit("q_maint", "Home Maintenance Tracker", "${maintenanceTasks.size} tasks tracked", "Module", Icons.Filled.HomeRepairService, onJumpToMaintenance),
        UniversalSearchHit("q_shop", "Shopping List", "${groceries.count { !it.isPurchased }} items needed", "Module", Icons.Filled.ShoppingCart, onJumpToShopping),
        UniversalSearchHit("q_inv", "Inventory Management", "${inventory.size} household items", "Module", Icons.Filled.Kitchen, onJumpToInventory),
        UniversalSearchHit("q_chores", "Task & Chore Planner", "${chores.count { !it.isDeleted }} active chores", "Module", Icons.Filled.TaskAlt, onJumpToChores),
        UniversalSearchHit("q_outfit", "Outfit Planner", "${outfitPlans.size} planned outfits", "Module", Icons.Filled.Checkroom, onJumpToOutfitPlanner),
        UniversalSearchHit("q_cal", "Family Calendar", "${calendarEvents.size} scheduled events", "Module", Icons.Filled.CalendarMonth, onJumpToCalendar)
      )
    } else {
      val list = mutableListOf<UniversalSearchHit>()
      maintenanceTasks.filter { it.title.lowercase().contains(trimmed) || it.systemCategory.displayName.lowercase().contains(trimmed) }
        .take(5)
        .forEach { task ->
          list.add(UniversalSearchHit("m_${task.id}", task.title, "${task.systemCategory.shortLabel} • Due ${task.dueDateString}", "Maintenance", Icons.Filled.HomeRepairService, onJumpToMaintenance))
        }
      chores.filter { !it.isDeleted && it.title.lowercase().contains(trimmed) }
        .take(5)
        .forEach { c ->
          list.add(UniversalSearchHit("c_${c.id}", c.title, "${c.assignedMemberName.ifBlank { "Household" }} • ${c.dueDateString}", "Chore", Icons.Filled.TaskAlt, onJumpToChores))
        }
      recipes.filter { !it.isArchived && it.title.lowercase().contains(trimmed) }
        .take(5)
        .forEach { r ->
          list.add(UniversalSearchHit("r_${r.id}", r.title, "${r.prepTimeMinutes + r.cookTimeMinutes} min • ${r.calories} cal", "Recipe", Icons.Filled.RestaurantMenu) { onOpenRecipe(r) })
        }
      groceries.filter { it.name.lowercase().contains(trimmed) }
        .take(5)
        .forEach { g ->
          list.add(UniversalSearchHit("g_${g.id}", g.name, "${g.quantity} ${g.unit} • ${g.category.displayName}", "Shopping", Icons.Filled.ShoppingCart, onJumpToShopping))
        }
      inventory.filter { it.name.lowercase().contains(trimmed) }
        .take(5)
        .forEach { inv ->
          list.add(UniversalSearchHit("i_${inv.id}", inv.name, "${inv.quantity} ${inv.unit} • ${inv.location.displayName}", "Inventory", Icons.Filled.Kitchen, onJumpToInventory))
        }
      wardrobeItems.filter { it.name.lowercase().contains(trimmed) || it.color.lowercase().contains(trimmed) }
        .take(5)
        .forEach { w ->
          list.add(UniversalSearchHit("w_${w.id}", w.name, "${w.category.displayName} • ${w.ownerMemberName}", "Wardrobe", Icons.Filled.Checkroom, onJumpToWardrobe))
        }
      calendarEvents.filter { it.title.lowercase().contains(trimmed) }
        .take(5)
        .forEach { ev ->
          list.add(UniversalSearchHit("e_${ev.id}", ev.title, "${ev.dateString} • ${ev.startTime}", "Calendar", Icons.Filled.CalendarMonth, onJumpToCalendar))
        }
      list
    }
  }

  SafeAreaDialogHost(
    onDismissRequest = onDismiss,
    dismissOnClickOutside = true,
    contentAlignment = Alignment.TopCenter,
    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
  ) {
    GlassCard(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 580.dp)
        .heightIn(max = (this.maxHeight * 0.96f).coerceAtLeast(220.dp)),
      cornerRadius = 24.dp,
      contentPadding = PaddingValues(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "Search Family OS",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("universal_search_close")
        ) {
          Icon(Icons.Filled.Close, contentDescription = "Close search", tint = MaterialTheme.colorScheme.onSurface)
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth().testTag("universal_search_input"),
        placeholder = { Text("Search tasks, maintenance, meals, groceries, closet...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        )
      )
      Spacer(modifier = Modifier.height(12.dp))
      if (hits.isEmpty()) {
        Text(
          text = "No matching items found for \"$query\".",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 20.dp)
        )
      } else {
        LazyColumn(
          modifier = Modifier.weight(1f, fill = false),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          items(hits, key = { it.id }) { hit ->
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  onDismiss()
                  hit.onNavigate()
                },
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              contentColor = MaterialTheme.colorScheme.onSurface
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(
                  imageVector = hit.icon,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = hit.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = hit.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                SemanticStatusPill(text = hit.badge, tone = StatusPillTone.INFO)
              }
            }
          }
        }
      }
    }
  }
}
