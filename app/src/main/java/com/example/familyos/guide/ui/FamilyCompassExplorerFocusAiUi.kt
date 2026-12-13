package com.example.familyos.guide.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.FamilyCompassEngine
import com.example.familyos.model.*
import com.example.familyos.ui.delegates.CompassAiUiState
import com.example.ui.theme.FrauncesFontFamily

// =========================================================================
// LENS 3: VISUAL FEATURE EXPLORER (ALL 16 FAMILYOS CAPABILITIES)
// =========================================================================

@Composable
fun CompassFeatureExplorerSection(
  telemetry: LiveHouseholdAdoptionTelemetry,
  focusVisibleSpaces: Set<GovernanceSpace>,
  onLaunchDestination: (GuideTargetDestination) -> Unit
) {
  var statusFilter by remember { mutableStateOf<FeatureAdoptionStatus?>(null) }
  val catalog = remember { FamilyCompassEngine.featureCatalog() }
  val enriched = remember(telemetry) {
    catalog.map { cap -> cap to FamilyCompassEngine.evaluateFeatureStatus(cap.id, telemetry) }
  }
  val filtered = remember(enriched, statusFilter) {
    if (statusFilter == null) enriched else enriched.filter { it.second == statusFilter }
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = "Visual Feature Explorer",
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = FrauncesFontFamily,
          fontWeight = FontWeight.SemiBold
        )
      )
      Text(
        text = "Every capability in FamilyOS at a glance — even spaces paused in Focus Mode can be launched right here.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FilterChip(
        selected = statusFilter == null,
        onClick = { statusFilter = null },
        label = { Text("All (${enriched.size})") },
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("explorer_filter_all")
      )
      FeatureAdoptionStatus.entries.forEach { st ->
        val count = enriched.count { it.second == st }
        FilterChip(
          selected = statusFilter == st,
          onClick = { statusFilter = st },
          label = { Text("${st.label} ($count)") },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("explorer_filter_${st.name.lowercase()}")
        )
      }
    }

    filtered.forEach { (cap, status) ->
      val isHiddenByFocus = cap.governanceSpace != null && cap.governanceSpace !in focusVisibleSpaces
      val statusColor = when (status) {
        FeatureAdoptionStatus.UNTAPPED -> CompassTerracotta
        FeatureAdoptionStatus.ACTIVE -> CompassHarborTeal
        FeatureAdoptionStatus.MASTERED -> CompassSage
      }
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = cap.category.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = cap.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
              )
            }
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = statusColor.copy(alpha = 0.14f)
            ) {
              Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = statusColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
              )
            }
          }

          Text(
            text = cap.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "Why it helps: ${cap.whyItHelps}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (isHiddenByFocus) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.VisibilityOff,
                  contentDescription = "Hidden in Focus Mode",
                  tint = CompassAmberBrass,
                  modifier = Modifier.size(14.dp)
                )
                Text(
                  text = "Paused in Focus Mode",
                  style = MaterialTheme.typography.labelSmall,
                  color = CompassAmberBrass
                )
              }
            } else {
              Text(
                text = "~${cap.estimatedMinutes} min quick start",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            Button(
              onClick = { onLaunchDestination(cap.targetDestination) },
              colors = ButtonDefaults.buttonColors(containerColor = statusColor),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("explorer_launch_${cap.id}")
            ) {
              Text(if (isHiddenByFocus) "Unlock & Open" else cap.quickTryAction)
              Spacer(Modifier.width(4.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
              )
            }
          }
        }
      }
    }
  }
}

// =========================================================================
// LENS 4: FOCUS MODE (ANTI-OVERWHELM) & GENTLE NUDGES (QUIET HOURS AWARE)
// =========================================================================

@Composable
fun CompassFocusAndNudgesSection(
  snapshot: FamilyCompassSnapshot,
  overview: CompassOverviewSummary,
  quietHours: HouseholdQuietHoursConfig,
  onApplyPreset: (FocusModePreset) -> Unit,
  onToggleSpace: (GovernanceSpace, Boolean) -> Unit,
  onUpdateNudge: ((GentleNudgeConfig) -> GentleNudgeConfig) -> Unit,
  onResetSpaceTips: () -> Unit
) {
  val visibleSpaces = snapshot.focusMode.resolveVisibleSpaces()
  val nudges = snapshot.nudgeConfig

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // Focus Mode Presets Card
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, CompassHarborTeal.copy(alpha = 0.25f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Default.FilterCenterFocus,
            contentDescription = "Focus Mode",
            tint = CompassHarborTeal
          )
          Text(
            text = "Focus Mode — Hide Extra Spaces Until Ready",
            style = MaterialTheme.typography.titleMedium.copy(
              fontFamily = FrauncesFontFamily,
              fontWeight = FontWeight.SemiBold
            )
          )
        }
        Text(
          text = "Feeling overwhelmed? Simplify your Sidebar and Home screen right now. Zero data is ever deleted, and you can expand anytime.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        listOf(
          FocusModePreset.CALM_START,
          FocusModePreset.GROWING_RHYTHM,
          FocusModePreset.FULL_FAMILYOS
        ).forEach { preset ->
          val selected = snapshot.focusMode.preset == preset
          Surface(
            onClick = { onApplyPreset(preset) },
            shape = RoundedCornerShape(14.dp),
            color = if (selected) CompassHarborTeal.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            border = BorderStroke(
              width = if (selected) 1.5.dp else 1.dp,
              color = if (selected) CompassHarborTeal else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("focus_preset_${preset.name.lowercase()}")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${preset.displayName} (${preset.defaultSpaces.size} spaces)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (selected) CompassHarborTeal else MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = preset.tagline,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              if (selected) {
                Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = "Selected preset",
                  tint = CompassHarborTeal
                )
              }
            }
          }
        }
      }
    }

    // Individual Space Visibility Switches
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = "Customize Visible Spaces (${visibleSpaces.size}/${GovernanceSpace.entries.size})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold
        )
        GovernanceSpace.entries.forEachIndexed { idx, space ->
          val isOn = space in visibleSpaces
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = space.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
              )
              Text(
                text = space.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Switch(
              checked = isOn,
              onCheckedChange = { onToggleSpace(space, it) },
              modifier = Modifier.testTag("focus_space_switch_${space.name.lowercase()}")
            )
          }
          if (idx < GovernanceSpace.entries.lastIndex) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }
        }
      }
    }

    // Gentle Routine Nudges & Quiet Hours Card
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, CompassSage.copy(alpha = 0.35f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Default.NotificationsActive,
            contentDescription = "Gentle Nudges",
            tint = CompassSage
          )
          Text(
            text = "Gentle Routine Nudges & Quiet Hours",
            style = MaterialTheme.typography.titleMedium.copy(
              fontFamily = FrauncesFontFamily,
              fontWeight = FontWeight.SemiBold
            )
          )
        }

        // Live Quiet Hours Status Pill
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (overview.quietHoursActiveNow) CompassHarborTeal.copy(alpha = 0.14f) else CompassSage.copy(alpha = 0.12f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Default.NightsStay,
              contentDescription = "Quiet Hours",
              tint = if (overview.quietHoursActiveNow) CompassHarborTeal else CompassSage
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (overview.quietHoursActiveNow) "Quiet Hours Active Right Now" else "Quiet Hours Guard",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = overview.quietHoursSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        NudgeToggleRow(
          title = "Enable Gentle Nudges",
          subtitle = "Calm, non-nagging daily rhythm prompts inside FamilyOS",
          checked = nudges.enabled,
          testTag = "nudge_master_switch",
          onCheckedChange = { on -> onUpdateNudge { it.copy(enabled = on) } }
        )
        if (nudges.enabled) {
          NudgeToggleRow(
            title = "${NudgeWindow.MORNING.label} (${NudgeWindow.MORNING.defaultTime})",
            subtitle = NudgeWindow.MORNING.description,
            checked = nudges.morningEnabled,
            testTag = "nudge_morning_switch",
            onCheckedChange = { on -> onUpdateNudge { it.copy(morningEnabled = on) } }
          )
          NudgeToggleRow(
            title = "${NudgeWindow.AFTERNOON.label} (${NudgeWindow.AFTERNOON.defaultTime})",
            subtitle = NudgeWindow.AFTERNOON.description,
            checked = nudges.afternoonEnabled,
            testTag = "nudge_afternoon_switch",
            onCheckedChange = { on -> onUpdateNudge { it.copy(afternoonEnabled = on) } }
          )
          NudgeToggleRow(
            title = "${NudgeWindow.EVENING.label} (${NudgeWindow.EVENING.defaultTime})",
            subtitle = NudgeWindow.EVENING.description,
            checked = nudges.eveningEnabled,
            testTag = "nudge_evening_switch",
            onCheckedChange = { on -> onUpdateNudge { it.copy(eveningEnabled = on) } }
          )
          NudgeToggleRow(
            title = "Always Respect Family Quiet Hours",
            subtitle = if (quietHours.enabled) "Paused automatically ${quietHours.startTime}–${quietHours.endTime}" else "Honors Quiet Hours whenever enabled in Governance",
            checked = nudges.respectQuietHours,
            testTag = "nudge_quiet_hours_switch",
            onCheckedChange = { on -> onUpdateNudge { it.copy(respectQuietHours = on) } }
          )
        }

        HorizontalDivider()

        OutlinedButton(
          onClick = onResetSpaceTips,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("compass_reset_space_tips")
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(Modifier.width(6.dp))
          Text("Restore Dismissed In-Space Quick-Start Tips")
        }
      }
    }
  }
}

@Composable
private fun NudgeToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag)
    )
  }
}

// =========================================================================
// LENS 5: OPTIONAL AI FAMILYOS COMPANION & 16 MASTERY BADGES GALLERY
// =========================================================================

@Composable
fun CompassAiCompanionSection(
  roleTrack: CompassRoleTrack,
  aiState: CompassAiUiState,
  recentPlans: List<AiCompassPlan>,
  onAskCompanion: (String) -> Unit,
  onLaunchDestination: (GuideTargetDestination) -> Unit
) {
  var promptText by remember { mutableStateOf("") }
  val starterChips = remember {
    listOf(
      "Chaotic school mornings",
      "Kids forget their chores",
      "Stop 5 PM dinner stress",
      "Teach kids money & eco habits",
      "Better family communication",
      "Get ready for emergencies"
    )
  }

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = CompassParchment),
    border = BorderStroke(1.dp, CompassAmberBrass.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = Icons.Default.AutoAwesome,
          contentDescription = "AI FamilyOS Companion",
          tint = CompassAmberBrass
        )
        Column {
          Text(
            text = "AI FamilyOS Companion (Optional)",
            style = MaterialTheme.typography.titleMedium.copy(
              fontFamily = FrauncesFontFamily,
              fontWeight = FontWeight.SemiBold
            ),
            color = CompassInk
          )
          Text(
            text = "Tell me one everyday family friction — I'll map it to 3 calm 2-minute steps inside FamilyOS.",
            style = MaterialTheme.typography.bodySmall,
            color = CompassInk.copy(alpha = 0.78f)
          )
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        starterChips.forEachIndexed { i, chip ->
          FilterChip(
            selected = promptText == chip,
            onClick = {
              promptText = chip
              onAskCompanion(chip)
            },
            label = { Text(chip) },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("compass_ai_chip_$i")
          )
        }
      }

      OutlinedTextField(
        value = promptText,
        onValueChange = { promptText = it },
        label = { Text("What would you like FamilyOS to make easier? (${roleTrack.shortLabel})") },
        placeholder = { Text("e.g., Reduce grocery waste and plan calm weeknights") },
        maxLines = 2,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("compass_ai_prompt_input")
      )

      Button(
        onClick = { onAskCompanion(promptText) },
        enabled = !aiState.isGenerating && promptText.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = CompassHarborTeal),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("compass_ai_build_plan_btn")
      ) {
        if (aiState.isGenerating) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = Color.White
          )
          Spacer(Modifier.width(8.dp))
          Text("Crafting your 3-step plan...")
        } else {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Build My 3-Step FamilyOS Plan")
        }
      }

      if (!aiState.errorMessage.isNullOrBlank()) {
        Text(
          text = aiState.errorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = CompassTerracotta
        )
      }

      val planToShow = aiState.latestPlan ?: recentPlans.firstOrNull()
      if (planToShow != null) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color.White,
          border = BorderStroke(1.dp, CompassHarborTeal.copy(alpha = 0.2f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Text(
              text = planToShow.headline,
              style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.Bold
              ),
              color = CompassHarborTeal
            )
            Text(
              text = planToShow.encouragement,
              style = MaterialTheme.typography.bodySmall,
              color = CompassInk.copy(alpha = 0.85f)
            )
            planToShow.steps.forEach { step ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = CompassParchment,
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Surface(shape = CircleShape, color = CompassHarborTeal) {
                    Text(
                      text = "${step.stepNumber}",
                      style = MaterialTheme.typography.labelMedium,
                      color = Color.White,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = step.title,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = CompassInk
                    )
                    Text(
                      text = step.instruction,
                      style = MaterialTheme.typography.bodySmall,
                      color = CompassInk.copy(alpha = 0.8f)
                    )
                  }
                  OutlinedButton(
                    onClick = { onLaunchDestination(step.targetDestination) },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("compass_ai_step_launch_${step.stepNumber}")
                  ) {
                    Text("Open")
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CompassBadgesGallerySection(
  unlockedBadgeIds: Set<String>
) {
  val allBadges = remember { FamilyCompassEngine.allBadges() }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text(
          text = "Household Mastery Badges",
          style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = FrauncesFontFamily,
            fontWeight = FontWeight.SemiBold
          )
        )
        Text(
          text = "Celebration milestones unlocked automatically as your family builds rhythm.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = CompassBrassLight
      ) {
        Text(
          text = "${unlockedBadgeIds.size}/${allBadges.size}",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = CompassInk,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
      }
    }

    allBadges.chunked(2).forEach { pair ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        pair.forEach { badge ->
          val unlocked = badge.id in unlockedBadgeIds
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (unlocked) CompassBrassLight.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ),
            border = BorderStroke(
              1.dp,
              if (unlocked) CompassAmberBrass else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.weight(1f)
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                  contentDescription = badge.title,
                  tint = if (unlocked) CompassAmberBrass else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp)
                )
                Text(
                  text = badge.category.uppercase(),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (unlocked) CompassHarborTeal else MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Text(
                text = badge.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (unlocked) CompassInk else MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = badge.description,
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) CompassInk.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
        if (pair.size == 1) Spacer(Modifier.weight(1f))
      }
    }
  }
}
