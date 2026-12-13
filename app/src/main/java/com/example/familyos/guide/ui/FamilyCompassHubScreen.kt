package com.example.familyos.guide.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.domain.FamilyCompassEngine
import com.example.familyos.model.*
import com.example.familyos.ui.*
import com.example.ui.theme.FrauncesFontFamily

// Warm Editorial Wayfinder & Brass Compass Palette
internal val CompassHarborTeal = Color(0xFF1A4D57)
internal val CompassDeepTeal = Color(0xFF0E3138)
internal val CompassAmberBrass = Color(0xFFC1862C)
internal val CompassBrassLight = Color(0xFFF6E7C8)
internal val CompassTerracotta = Color(0xFFB8553D)
internal val CompassSage = Color(0xFF3D6B59)
internal val CompassParchment = Color(0xFFFAF7F0)
internal val CompassInk = Color(0xFF1E292B)

@Composable
fun FamilyCompassScreenHost(
  viewModel: MainViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }

  val members by viewModel.familyMembers.collectAsStateWithLifecycle()
  val snapshot by viewModel.compassSnapshot.collectAsStateWithLifecycle()
  val activeLens by viewModel.compassActiveLens.collectAsStateWithLifecycle()
  val selectedMemberId by viewModel.compassSelectedMemberId.collectAsStateWithLifecycle()
  val selectedRoleTrack by viewModel.compassSelectedRoleTrack.collectAsStateWithLifecycle()
  val overview by viewModel.compassOverviewSummary.collectAsStateWithLifecycle()
  val telemetry by viewModel.compassTelemetry.collectAsStateWithLifecycle()
  val spotlight by viewModel.compassWeeklySpotlight.collectAsStateWithLifecycle()
  val completedDays by viewModel.compassCompletedRoadmapDays.collectAsStateWithLifecycle()
  val unlockedBadgeIds by viewModel.compassUnlockedBadgeIds.collectAsStateWithLifecycle()
  val aiState by viewModel.compassAiState.collectAsStateWithLifecycle()
  val celebration by viewModel.compassCelebrationBanner.collectAsStateWithLifecycle()
  val permissionsPolicy by viewModel.permissionsPolicy.collectAsStateWithLifecycle()

  LaunchedEffect(members.size) {
    viewModel.syncFamilyCompassRosterAndCloud()
    viewModel.refreshFamilyCompassTelemetry()
  }

  val activeMemberProgress = snapshot.memberProgress.firstOrNull { it.memberId == selectedMemberId }
    ?: snapshot.memberProgress.firstOrNull()

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp)
        .testTag("family_compass_hub_list"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // 1. Warm Brass Compass Hero Card
      item(key = "compass_hero") {
        CompassHeroHeaderCard(
          overview = overview,
          members = members,
          selectedMemberId = selectedMemberId,
          onSelectMember = viewModel::selectCompassMember,
          onQuickToggleCalmStart = {
            val next = if (overview.focusPreset == FocusModePreset.CALM_START) {
              FocusModePreset.FULL_FAMILYOS
            } else {
              FocusModePreset.CALM_START
            }
            viewModel.applyCompassFocusPreset(next)
          }
        )
      }

      // 2. Celebration Moment Banner (when badge / milestone unlocked)
      celebration?.let { activeBanner ->
        item(key = "compass_celebration") {
          CompassCelebrationCard(
            banner = activeBanner,
            onDismiss = viewModel::dismissCompassCelebration
          )
        }
      }

      // 3. 5-Lens Navigation Strip
      item(key = "compass_lenses") {
        CompassLensStrip(
          activeLens = activeLens,
          onSelectLens = viewModel::selectCompassLens
        )
      }

      // 4. Active Lens Content
      when (activeLens) {
        CompassLens.TODAY_ROADMAP -> {
          item(key = "daily_quest") {
            DailyHabitQuestCard(
              overview = overview,
              onLaunchQuest = { viewModel.navigateToGuideDestination(overview.dailyQuestDestination) },
              onMarkQuestDone = viewModel::completeCompassDailyHabitQuest
            )
          }
          item(key = "weekly_spotlight") {
            WeeklySpotlightCard(
              spotlight = spotlight,
              onLaunch = { viewModel.navigateToGuideDestination(spotlight.capability.targetDestination) }
            )
          }
          item(key = "roadmap_header") {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "14-Day Guided FamilyOS Roadmap",
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.SemiBold
                  )
                )
                Text(
                  text = "One calm 2-minute mission per day — real app usage checks off automatically.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = CompassHarborTeal.copy(alpha = 0.12f)
              ) {
                Text(
                  text = "${overview.roadmapCompletedCount}/${overview.roadmapTotalCount}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = CompassHarborTeal,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
              }
            }
          }
          items(FamilyCompassEngine.roadmapSteps(), key = { it.id }) { step ->
            val isAutoDone = FamilyCompassEngine.isRoadmapDayAutoCompleted(step.dayNumber, telemetry)
            val isDone = step.dayNumber in completedDays
            RoadmapMissionCard(
              step = step,
              isCompleted = isDone,
              isAutoDetected = isAutoDone,
              onLaunch = { viewModel.navigateToGuideDestination(step.targetDestination) },
              onMarkDone = { viewModel.completeCompassRoadmapDay(step) }
            )
          }
        }

        CompassLens.ROLE_PATHS -> {
          item(key = "role_selector") {
            RoleTrackSelectorCard(
              selectedTrack = selectedRoleTrack,
              completedRoleStepIds = activeMemberProgress?.completedRoleStepIds.orEmpty().toSet(),
              onSelectTrack = viewModel::selectCompassRoleTrack
            )
          }
          val steps = FamilyCompassEngine.roleStarterSteps(selectedRoleTrack)
          val doneSet = activeMemberProgress?.completedRoleStepIds.orEmpty().toSet()
          items(steps, key = { it.id }) { step ->
            RoleStarterStepCard(
              step = step,
              isCompleted = step.id in doneSet,
              onLaunch = { viewModel.navigateToGuideDestination(step.targetDestination) },
              onMarkDone = { viewModel.completeCompassRoleStep(step) }
            )
          }
        }

        CompassLens.EXPLORER -> {
          item(key = "feature_explorer") {
            CompassFeatureExplorerSection(
              telemetry = telemetry,
              focusVisibleSpaces = snapshot.focusMode.resolveVisibleSpaces(),
              onLaunchDestination = { dest -> viewModel.navigateToGuideDestination(dest) }
            )
          }
        }

        CompassLens.FOCUS_NUDGES -> {
          item(key = "focus_and_nudges") {
            CompassFocusAndNudgesSection(
              snapshot = snapshot,
              overview = overview,
              quietHours = permissionsPolicy.quietHours,
              onApplyPreset = viewModel::applyCompassFocusPreset,
              onToggleSpace = viewModel::toggleCompassFocusSpace,
              onUpdateNudge = viewModel::updateCompassNudgeConfig,
              onResetSpaceTips = viewModel::resetCompassSpaceTips
            )
          }
        }

        CompassLens.AI_BADGES -> {
          item(key = "ai_companion") {
            CompassAiCompanionSection(
              roleTrack = selectedRoleTrack,
              aiState = aiState,
              recentPlans = snapshot.recentAiPlans,
              onAskCompanion = viewModel::askCompassAiCompanion,
              onLaunchDestination = { dest -> viewModel.navigateToGuideDestination(dest) }
            )
          }
          item(key = "badges_gallery") {
            CompassBadgesGallerySection(
              unlockedBadgeIds = unlockedBadgeIds
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CompassHeroHeaderCard(
  overview: CompassOverviewSummary,
  members: List<FamilyMember>,
  selectedMemberId: String,
  onSelectMember: (String) -> Unit,
  onQuickToggleCalmStart: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(CompassHarborTeal, CompassDeepTeal)
          )
        )
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Explore,
              contentDescription = "FamilyOS Compass",
              tint = CompassBrassLight,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = "FAMILYOS COMPASS",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = CompassBrassLight
            )
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = overview.masteryRankTitle,
            style = MaterialTheme.typography.headlineSmall.copy(
              fontFamily = FrauncesFontFamily,
              fontWeight = FontWeight.SemiBold
            ),
            color = Color.White
          )
          Text(
            text = "${overview.activeSpacesCount}/${overview.totalSpacesCount} capabilities active · Next: ${overview.nextRankTitle}",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.84f)
          )
        }

        // Mastery Ring Badge
        Surface(
          shape = CircleShape,
          color = CompassAmberBrass.copy(alpha = 0.24f),
          border = BorderStroke(1.5.dp, CompassBrassLight)
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "${overview.householdMasteryPercent}%",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = CompassBrassLight
            )
            Text(
              text = "Mastery",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.9f)
            )
          }
        }
      }

      LinearProgressIndicator(
        progress = { (overview.householdMasteryPercent / 100f).coerceIn(0f, 1f) },
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(999.dp)),
        color = CompassAmberBrass,
        trackColor = Color.White.copy(alpha = 0.2f)
      )

      // Live KPI pills + 1-tap Focus Mode shortcut
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        HeroMetricPill(
          icon = Icons.Default.LocalFireDepartment,
          label = "${overview.activeStreakDays}d Streak"
        )
        HeroMetricPill(
          icon = Icons.Default.EmojiEvents,
          label = "${overview.unlockedBadgesCount}/${overview.totalBadgesCount} Badges"
        )
        Surface(
          onClick = onQuickToggleCalmStart,
          shape = RoundedCornerShape(999.dp),
          color = if (overview.focusPreset == FocusModePreset.CALM_START) {
            CompassAmberBrass
          } else {
            Color.White.copy(alpha = 0.16f)
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("compass_hero_focus_toggle")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Icon(
              imageVector = Icons.Default.FilterCenterFocus,
              contentDescription = "Toggle Focus Mode",
              tint = Color.White,
              modifier = Modifier.size(15.dp)
            )
            Text(
              text = if (overview.focusPreset == FocusModePreset.CALM_START) {
                "Calm Start Active · Expand"
              } else {
                "Focus: ${overview.focusPreset.shortLabel}"
              },
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }

      // Member Selector Row (when multiple members exist)
      if (members.size > 1) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Guide for:",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f)
          )
          members.forEach { member ->
            val selected = member.id == selectedMemberId
            Surface(
              onClick = { onSelectMember(member.id) },
              shape = RoundedCornerShape(999.dp),
              color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
              modifier = Modifier.testTag("compass_member_chip_${member.id}")
            ) {
              Text(
                text = member.name,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) CompassDeepTeal else Color.White,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HeroMetricPill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String
) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = Color.White.copy(alpha = 0.15f)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = CompassBrassLight,
        modifier = Modifier.size(14.dp)
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        fontWeight = FontWeight.Medium
      )
    }
  }
}

@Composable
private fun CompassCelebrationCard(
  banner: CompassCelebrationBanner,
  onDismiss: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = CompassBrassLight),
    border = BorderStroke(1.dp, CompassAmberBrass),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("compass_celebration_banner")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Surface(shape = CircleShape, color = CompassAmberBrass) {
        Icon(
          imageVector = Icons.Default.Star,
          contentDescription = "Celebration",
          tint = Color.White,
          modifier = Modifier
            .padding(8.dp)
            .size(20.dp)
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = banner.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = CompassInk
        )
        Text(
          text = banner.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = CompassInk.copy(alpha = 0.85f)
        )
      }
      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("compass_celebration_dismiss")
      ) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Dismiss celebration",
          tint = CompassInk
        )
      }
    }
  }
}

@Composable
private fun CompassLensStrip(
  activeLens: CompassLens,
  onSelectLens: (CompassLens) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    CompassLens.entries.forEach { lens ->
      val selected = lens == activeLens
      val icon = when (lens) {
        CompassLens.TODAY_ROADMAP -> Icons.Default.Map
        CompassLens.ROLE_PATHS -> Icons.Default.Groups
        CompassLens.EXPLORER -> Icons.Default.Explore
        CompassLens.FOCUS_NUDGES -> Icons.Default.FilterCenterFocus
        CompassLens.AI_BADGES -> Icons.Default.AutoAwesome
      }
      FilterChip(
        selected = selected,
        onClick = { onSelectLens(lens) },
        label = { Text(lens.shortLabel) },
        leadingIcon = {
          Icon(
            imageVector = icon,
            contentDescription = lens.fullTitle,
            modifier = Modifier.size(16.dp)
          )
        },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = CompassHarborTeal,
          selectedLabelColor = Color.White,
          selectedLeadingIconColor = CompassBrassLight
        ),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("compass_lens_${lens.name.lowercase()}")
      )
    }
  }
}

@Composable
private fun DailyHabitQuestCard(
  overview: CompassOverviewSummary,
  onLaunchQuest: () -> Unit,
  onMarkQuestDone: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      1.dp,
      if (overview.dailyQuestCompletedToday) CompassSage.copy(alpha = 0.5f) else CompassAmberBrass.copy(alpha = 0.45f)
    ),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Bolt,
            contentDescription = "Daily Habit Quest",
            tint = CompassAmberBrass,
            modifier = Modifier.size(18.dp)
          )
          Text(
            text = "DAILY 2-MINUTE HABIT QUEST",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = CompassAmberBrass
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = if (overview.dailyQuestCompletedToday) {
            CompassSage.copy(alpha = 0.16f)
          } else {
            CompassAmberBrass.copy(alpha = 0.16f)
          }
        ) {
          Text(
            text = if (overview.dailyQuestCompletedToday) "Completed Today" else "+20 pts · Streak",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (overview.dailyQuestCompletedToday) CompassSage else CompassAmberBrass,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
          )
        }
      }

      Text(
        text = overview.dailyQuestTitle,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
      )
      Text(
        text = overview.dailyQuestSubtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Button(
          onClick = onLaunchQuest,
          colors = ButtonDefaults.buttonColors(containerColor = CompassHarborTeal),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("compass_daily_quest_launch")
        ) {
          Text("Try Now")
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
        }
        OutlinedButton(
          onClick = onMarkQuestDone,
          enabled = !overview.dailyQuestCompletedToday,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("compass_daily_quest_done")
        ) {
          Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(Modifier.width(4.dp))
          Text(if (overview.dailyQuestCompletedToday) "Done!" else "Log Done")
        }
      }
    }
  }
}

@Composable
private fun WeeklySpotlightCard(
  spotlight: WeeklyFeatureSpotlight,
  onLaunch: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = CompassParchment),
    border = BorderStroke(1.dp, CompassTerracotta.copy(alpha = 0.28f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "WEEKLY FEATURE SPOTLIGHT",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = CompassTerracotta
        )
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = CompassTerracotta.copy(alpha = 0.14f)
        ) {
          Text(
            text = "${spotlight.capability.estimatedMinutes} min · ${spotlight.status.label}",
            style = MaterialTheme.typography.labelSmall,
            color = CompassTerracotta,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
          )
        }
      }
      Text(
        text = spotlight.capability.title,
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = FrauncesFontFamily,
          fontWeight = FontWeight.SemiBold
        ),
        color = CompassInk
      )
      Text(
        text = "${spotlight.hookLine} ${spotlight.capability.whyItHelps}",
        style = MaterialTheme.typography.bodySmall,
        color = CompassInk.copy(alpha = 0.8f)
      )
      Button(
        onClick = onLaunch,
        colors = ButtonDefaults.buttonColors(containerColor = CompassTerracotta),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("compass_weekly_spotlight_launch")
      ) {
        Text("Try in ${spotlight.capability.estimatedMinutes} Minutes")
        Spacer(Modifier.width(6.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

@Composable
private fun RoadmapMissionCard(
  step: CompassRoadmapStep,
  isCompleted: Boolean,
  isAutoDetected: Boolean,
  onLaunch: () -> Unit,
  onMarkDone: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isCompleted) {
        CompassSage.copy(alpha = 0.08f)
      } else {
        MaterialTheme.colorScheme.surface
      }
    ),
    border = BorderStroke(
      1.dp,
      if (isCompleted) CompassSage.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
    ),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Surface(
          shape = CircleShape,
          color = if (isCompleted) CompassSage else CompassHarborTeal.copy(alpha = 0.14f)
        ) {
          Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center
          ) {
            if (isCompleted) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Completed",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
              )
            } else {
              Text(
                text = "D${step.dayNumber}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = CompassHarborTeal
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = step.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = step.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        Surface(
          shape = RoundedCornerShape(999.dp),
          color = if (isCompleted) CompassSage.copy(alpha = 0.15f) else CompassBrassLight
        ) {
          Text(
            text = when {
              isAutoDetected -> "Auto-Detected"
              isCompleted -> "Done"
              else -> "${step.estimatedMinutes}m · +${step.pointsReward}"
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isCompleted) CompassSage else CompassInk,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      if (!isCompleted) {
        Text(
          text = step.actionPrompt,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = onLaunch,
            colors = ButtonDefaults.buttonColors(containerColor = CompassHarborTeal),
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("compass_roadmap_launch_${step.dayNumber}")
          ) {
            Text(step.targetDestination.shortActionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          OutlinedButton(
            onClick = onMarkDone,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("compass_roadmap_done_${step.dayNumber}")
          ) {
            Text("Mark Done")
          }
        }
      }
    }
  }
}

@Composable
private fun RoleTrackSelectorCard(
  selectedTrack: CompassRoleTrack,
  completedRoleStepIds: Set<String>,
  onSelectTrack: (CompassRoleTrack) -> Unit
) {
  val stepsForTrack = FamilyCompassEngine.roleStarterSteps(selectedTrack)
  val completedCount = stepsForTrack.count { it.id in completedRoleStepIds }

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(
        text = "Role-Based Starter Paths",
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = FrauncesFontFamily,
          fontWeight = FontWeight.SemiBold
        )
      )
      Text(
        text = "Every family member gets a calm, tailored track matched to how they use FamilyOS.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        CompassRoleTrack.entries.forEach { track ->
          FilterChip(
            selected = track == selectedTrack,
            onClick = { onSelectTrack(track) },
            label = { Text(track.shortLabel) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = CompassAmberBrass,
              selectedLabelColor = Color.White
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("compass_role_track_${track.name.lowercase()}")
          )
        }
      }
      Text(
        text = selectedTrack.tagline,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        color = CompassHarborTeal
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        LinearProgressIndicator(
          progress = { (completedCount.toFloat() / stepsForTrack.size.coerceAtLeast(1)).coerceIn(0f, 1f) },
          modifier = Modifier
            .weight(1f)
            .height(7.dp)
            .clip(RoundedCornerShape(999.dp)),
          color = CompassAmberBrass
        )
        Text(
          text = "$completedCount/${stepsForTrack.size} done",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}

@Composable
private fun RoleStarterStepCard(
  step: RoleStarterStep,
  isCompleted: Boolean,
  onLaunch: () -> Unit,
  onMarkDone: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isCompleted) CompassSage.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
    ),
    border = BorderStroke(
      1.dp,
      if (isCompleted) CompassSage.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
    ),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(
          imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.Explore,
          contentDescription = if (isCompleted) "Completed" else "Step ${step.orderIndex}",
          tint = if (isCompleted) CompassSage else CompassAmberBrass,
          modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${step.orderIndex}. ${step.title}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = step.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Text(
          text = "${step.estimatedMinutes}m",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = onLaunch,
          colors = ButtonDefaults.buttonColors(containerColor = CompassHarborTeal),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("compass_role_launch_${step.id}")
        ) {
          Text(step.targetDestination.shortActionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!isCompleted) {
          OutlinedButton(
            onClick = onMarkDone,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("compass_role_done_${step.id}")
          ) {
            Text("Done +${step.pointsReward}")
          }
        }
      }
    }
  }
}
