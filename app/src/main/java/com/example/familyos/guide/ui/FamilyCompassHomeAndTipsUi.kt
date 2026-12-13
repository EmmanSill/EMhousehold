package com.example.familyos.guide.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.FamilyCompassEngine
import com.example.familyos.model.*
import com.example.ui.theme.FrauncesFontFamily

/**
 * Compact Home Card for FamilyOS Compass:
 * Displays ONE Smart Next-Best-Action (2-minute high-impact step), live Household Mastery %,
 * Streak pill, Focus Mode badge, and 1-tap "Do It Now" + "Guide Hub" buttons.
 */
@Composable
fun HomeFamilyCompassCard(
  overview: CompassOverviewSummary,
  nextAction: SmartNextBestAction,
  onDoNextAction: (GuideTargetDestination) -> Unit,
  onOpenGuideHub: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("home_family_compass_card")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(CompassHarborTeal, CompassDeepTeal)
          )
        )
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Top Meta Strip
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
            imageVector = Icons.Default.Explore,
            contentDescription = "FamilyOS Guide",
            tint = CompassBrassLight,
            modifier = Modifier.size(16.dp)
          )
          Text(
            text = nextAction.badgeLabel.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = CompassBrassLight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (overview.activeStreakDays > 0) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = Color.White.copy(alpha = 0.16f)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.LocalFireDepartment,
                  contentDescription = "Streak",
                  tint = CompassBrassLight,
                  modifier = Modifier.size(12.dp)
                )
                Text(
                  text = "${overview.activeStreakDays}d",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = CompassAmberBrass.copy(alpha = 0.3f)
          ) {
            Text(
              text = "${overview.householdMasteryPercent}% Mastery",
              style = MaterialTheme.typography.labelSmall,
              color = CompassBrassLight,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }
        }
      }

      // Single Smart Next-Best-Action Headline & Why
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = nextAction.title,
          style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = FrauncesFontFamily,
            fontWeight = FontWeight.SemiBold
          ),
          color = Color.White
        )
        Text(
          text = nextAction.reason,
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.85f),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }

      // Optional Focus Mode Indicator when simplified
      if (overview.hiddenSpaceCount > 0) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Icon(
            imageVector = Icons.Default.FilterCenterFocus,
            contentDescription = "Focus Mode active",
            tint = CompassBrassLight,
            modifier = Modifier.size(14.dp)
          )
          Text(
            text = "Focus Mode: ${overview.focusPreset.displayName} (${overview.visibleSpaceCount} spaces shown, ${overview.hiddenSpaceCount} paused)",
            style = MaterialTheme.typography.labelSmall,
            color = CompassBrassLight
          )
        }
      }

      // 1-Tap Launch + Guide Hub CTA Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = { onDoNextAction(nextAction.targetDestination) },
          colors = ButtonDefaults.buttonColors(
            containerColor = CompassAmberBrass,
            contentColor = Color.White
          ),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("home_compass_do_now_btn")
        ) {
          Text(
            text = "${nextAction.actionButtonLabel} (${nextAction.estimatedMinutes}m)",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(15.dp)
          )
        }

        OutlinedButton(
          onClick = onOpenGuideHub,
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("home_compass_guide_hub_btn")
        ) {
          Text("Guide Hub")
        }
      }
    }
  }
}

/**
 * Reusable collapsible Contextual Quick-Start Tip Banner for inside FamilyOS spaces.
 * Persists permanent "Got It" dismissal per member and stays gentle & non-intrusive.
 */
@Composable
fun SpaceQuickStartTipCard(
  tipKey: String,
  dismissedTipKeys: Set<String>,
  onDismissTip: (String) -> Unit,
  onOpenGuideHub: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val tip = remember(tipKey) { FamilyCompassEngine.quickStartTipForKey(tipKey) }
  var isVisibleLocally by remember(tipKey) { mutableStateOf(true) }
  val shouldShow = tip != null && tipKey !in dismissedTipKeys && isVisibleLocally

  AnimatedVisibility(visible = shouldShow) {
    if (tip != null) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CompassParchment),
        border = BorderStroke(1.dp, CompassAmberBrass.copy(alpha = 0.45f)),
        modifier = modifier
          .fillMaxWidth()
          .testTag("space_quick_tip_$tipKey")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = CompassAmberBrass.copy(alpha = 0.18f),
            modifier = Modifier.padding(top = 2.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Lightbulb,
              contentDescription = "Quick-start tip",
              tint = CompassAmberBrass,
              modifier = Modifier
                .padding(6.dp)
                .size(16.dp)
            )
          }
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
          ) {
            Text(
              text = "QUICK START · ${tip.headline}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = CompassHarborTeal
            )
            Text(
              text = tip.valueSummary,
              style = MaterialTheme.typography.bodySmall,
              color = CompassInk.copy(alpha = 0.85f)
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              TextButton(
                onClick = {
                  isVisibleLocally = false
                  onDismissTip(tipKey)
                },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("space_tip_got_it_$tipKey")
              ) {
                Text(
                  text = tip.tryActionLabel,
                  color = CompassHarborTeal,
                  fontWeight = FontWeight.Bold
                )
              }
              if (onOpenGuideHub != null) {
                TextButton(
                  onClick = onOpenGuideHub,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("space_tip_guide_$tipKey")
                ) {
                  Text(
                    text = "Open Guide Hub",
                    color = CompassAmberBrass,
                    fontWeight = FontWeight.SemiBold
                  )
                }
              }
            }
          }
          IconButton(
            onClick = {
              isVisibleLocally = false
              onDismissTip(tipKey)
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("space_tip_close_$tipKey")
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Dismiss tip",
              tint = CompassInk.copy(alpha = 0.6f),
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }
    }
  }
}
