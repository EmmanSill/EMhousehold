package com.example.familyos.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.ui.components.AppBrandLogo
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalMoodPaletteSpec
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class PeacefulCoverMoment(
  val greeting: String,
  val reflection: String,
  val isEveningOrNight: Boolean
)

private fun resolvePeacefulMoment(hourOfDay: Int): PeacefulCoverMoment = when (hourOfDay) {
  in 5..11 -> PeacefulCoverMoment(
    greeting = "Good Morning",
    reflection = "Take a slow breath. Your family's kitchen, finances, Home Bank, chores, wardrobe, and cherished relationships are calmly organized in one place.",
    isEveningOrNight = false
  )
  in 12..16 -> PeacefulCoverMoment(
    greeting = "Peaceful Afternoon",
    reflection = "Step into your household systems with focus — choose only the categories you need right now and keep everything else calmly out of the way.",
    isEveningOrNight = false
  )
  in 17..20 -> PeacefulCoverMoment(
    greeting = "Warm Evening",
    reflection = "Let the evening settle gently. Dinner prep, family budgets, check-ins, tomorrow's outfits, and wind-down routines are ready whenever you are.",
    isEveningOrNight = true
  )
  else -> PeacefulCoverMoment(
    greeting = "Quiet Night",
    reflection = "Rest easy tonight. Every recipe, financial milestone, chore streak, capsule list, and meaningful memory is safely saved for tomorrow.",
    isEveningOrNight = true
  )
}

/**
 * Serene, distraction-free FamilyOS Sanctuary Portal Cover Page.
 * All category cards live on the dedicated System Category Hub Page right after this cover.
 */
@Composable
fun PeacefulCoverScreen(
  householdName: String,
  activePersonName: String,
  todayMealCount: Int = 0,
  recipeCount: Int = 0,
  choresDueCount: Int = 0,
  wardrobeItemCount: Int = 0,
  wardrobeWashCount: Int = 0,
  bodyCareRoutineCount: Int = 0,
  bodyCareRefillCount: Int = 0,
  libraryBooksCount: Int = 0,
  growthGoalsCount: Int = 0,
  activeChecklistsCount: Int = 0,
  openChecklistItemsCount: Int = 0,
  relationshipCount: Int = 0,
  upcomingRelationshipDates: List<UpcomingRelationshipDate> = emptyList(),
  overdueCheckInsCount: Int = 0,
  currencySymbol: String = "$",
  isDeviceOnline: Boolean,
  appBranding: AppBrandingConfig = AppBrandingConfig(),
  onOpenSystemCategories: () -> Unit = {},
  onEnterSpace: (SpaceWorkspace) -> Unit = {},
  onEnterRelationships: () -> Unit = {},
  onEnterChecklists: () -> Unit = {},
  onEnterGoals: () -> Unit = {},
  openRoutinesCount: Int = 0,
  totalRoutinesCount: Int = 0,
  onEnterRoutines: () -> Unit = {},
  financeLiquidCashLabel: String = "",
  financeHealthScore: Int = 0,
  financeAlertsCount: Int = 0,
  pendingHomeBankTransfersCount: Int = 0,
  onEnterFinance: () -> Unit = {},
  actorGovernance: com.example.familyos.model.ActorGovernanceContext = com.example.familyos.model.ActorGovernanceContext(isFoundingCreator = true),
  permissionsPolicy: com.example.familyos.model.HouseholdPermissionsPolicy = com.example.familyos.model.HouseholdPermissionsPolicy(),
  modifier: Modifier = Modifier
) {
  val isDarkTheme = LocalIsDarkTheme.current
  val moodSpec = LocalMoodPaletteSpec.current
  val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
  val formattedDate = remember {
    SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
  }
  val moment = remember(currentHour) { resolvePeacefulMoment(currentHour) }

  var contentVisible by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    contentVisible = true
  }

  val ambientTransition = rememberInfiniteTransition(label = "peaceful_cover_ambient")
  val breathScale by ambientTransition.animateFloat(
    initialValue = 1.06f,
    targetValue = 1.11f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 6800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "cover_art_breath"
  )
  val glowAlpha by ambientTransition.animateFloat(
    initialValue = 0.14f,
    targetValue = 0.28f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "cover_sunlight_glow"
  )

  val scrimTopColor = moodSpec.coverScrimTop
  val scrimMidColor = moodSpec.coverScrimMid
  val scrimBottomColor = moodSpec.coverScrimBottom

  val topInkColor = moodSpec.coverTopInk
  val topSubtleInk = moodSpec.coverTopSubtleInk
  val pillBgColor = moodSpec.coverPillBg
  val pillBorderColor = moodSpec.coverPillBorder

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("peaceful_cover_screen")
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_peaceful_home_cover_1796141977554),
      contentDescription = stringResource(R.string.cover_artwork_content_description),
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer(
          scaleX = breathScale,
          scaleY = breathScale
        )
    )

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.radialGradient(
            colors = listOf(
              moodSpec.coverGlowTint.copy(alpha = if (isDarkTheme) glowAlpha * 0.45f else glowAlpha),
              Color.Transparent
            ),
            center = Offset(240f, 380f),
            radius = 900f
          )
        )
    )

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            0.0f to scrimTopColor,
            0.25f to scrimMidColor,
            0.52f to scrimMidColor,
            1.0f to scrimBottomColor
          )
        )
    )

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
      val isCompactHeight = maxHeight < 640.dp
      val isNarrowWidth = maxWidth < 340.dp
      val isLandscapeWide = maxWidth >= 680.dp && maxHeight < 580.dp
      val horizontalPad = when {
        maxWidth < 360.dp -> 14.dp
        maxWidth >= 840.dp -> 40.dp
        else -> 20.dp
      }
      val verticalPad = if (isCompactHeight) 14.dp else 26.dp

      val greetingSection: @Composable (Modifier) -> Unit = { sectionModifier ->
        AnimatedVisibility(
          visible = contentVisible,
          enter = fadeIn(tween(750)) + slideInVertically(tween(750)) { -24 },
          modifier = sectionModifier
        ) {
          Column(
            modifier = Modifier
              .widthIn(max = 560.dp)
              .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(pillBgColor)
                .border(1.dp, pillBorderColor, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
              Icon(
                imageVector = if (moment.isEveningOrNight) Icons.Default.NightsStay else Icons.Default.WbSunny,
                contentDescription = null,
                tint = if (isDarkTheme) moodSpec.heroAccent else moodSpec.choresAccent,
                modifier = Modifier.size(15.dp)
              )
              Text(
                text = formattedDate,
                style = MaterialTheme.typography.labelMedium.copy(
                  color = topInkColor,
                  fontWeight = FontWeight.SemiBold,
                  letterSpacing = 0.6.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 16.dp))

            Text(
              text = "${moment.greeting}, $activePersonName",
              style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = com.example.ui.theme.LoraFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = when {
                  isNarrowWidth -> 24.sp
                  isCompactHeight -> 27.sp
                  else -> 32.sp
                },
                lineHeight = when {
                  isNarrowWidth -> 30.sp
                  isCompactHeight -> 33.sp
                  else -> 38.sp
                },
                color = topInkColor,
                letterSpacing = 0.3.sp
              ),
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            val coverSubTitle = when {
              householdName.isNotBlank() && !householdName.equals(appBranding.effectiveAppName, ignoreCase = true) ->
                "${appBranding.effectiveAppName} • $householdName"
              else -> appBranding.effectiveAppName
            }
            Text(
              text = coverSubTitle,
              style = MaterialTheme.typography.bodyMedium.copy(
                color = topSubtleInk,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp
              ),
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      val sanctuaryPortalSection: @Composable (Modifier) -> Unit = { sectionModifier ->
        AnimatedVisibility(
          visible = contentVisible,
          enter = fadeIn(tween(900, delayMillis = 120)) + slideInVertically(tween(900, delayMillis = 120)) { 36 },
          modifier = sectionModifier
        ) {
          Surface(
            modifier = Modifier
              .widthIn(max = 540.dp)
              .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = moodSpec.coverPortalBg,
            border = BorderStroke(1.dp, moodSpec.heroAccentSoft.copy(alpha = 0.38f)),
            shadowElevation = 12.dp
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(
                  horizontal = if (isCompactHeight || maxWidth < 360.dp) 18.dp else 24.dp,
                  vertical = if (isCompactHeight) 18.dp else 24.dp
                ),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  AppBrandLogo(
                    branding = appBranding,
                    size = 30.dp,
                    containerColor = moodSpec.heroAccent.copy(alpha = 0.2f),
                    accentColor = moodSpec.heroAccent,
                    borderColor = moodSpec.heroAccent.copy(alpha = 0.48f),
                    contentDescription = appBranding.effectiveAppName,
                    modifier = Modifier.testTag("cover_app_brand_logo")
                  )
                  Text(
                    text = appBranding.effectiveTagline.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = moodSpec.heroAccentSoft,
                      fontWeight = FontWeight.SemiBold,
                      letterSpacing = 1.1.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                PeacefulSummaryChip(
                  icon = if (isDeviceOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                  label = if (isDeviceOnline) "Synced" else "Offline Ready"
                )
              }

              Text(
                text = "“${moment.reflection}”",
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontFamily = com.example.ui.theme.LoraFontFamily,
                  fontStyle = FontStyle.Italic,
                  color = moodSpec.heroInk,
                  lineHeight = 22.sp,
                  fontSize = 14.5.sp
                ),
                textAlign = TextAlign.Center
              )

              // Single Distraction-Free Primary Entry Button to System Category Hub Page
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 58.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .clickable(onClick = onOpenSystemCategories)
                  .testTag("btn_cover_open_system_categories"),
                shape = RoundedCornerShape(18.dp),
                color = moodSpec.heroAccent,
                border = BorderStroke(1.dp, moodSpec.heroAccentSoft.copy(alpha = 0.65f)),
                shadowElevation = 6.dp
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                  ) {
                    Box(
                      modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(moodSpec.heroOnAccent.copy(alpha = 0.14f)),
                      contentAlignment = Alignment.Center
                    ) {
                      Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = null,
                        tint = moodSpec.heroOnAccent,
                        modifier = Modifier.size(20.dp)
                      )
                    }
                    Column {
                      Text(
                        text = "Explore Household Systems",
                        style = MaterialTheme.typography.titleMedium.copy(
                          fontWeight = FontWeight.ExtraBold,
                          color = moodSpec.heroOnAccent
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        text = "Choose a category to focus or customize your sidebar",
                        style = MaterialTheme.typography.labelSmall.copy(
                          color = moodSpec.heroOnAccent.copy(alpha = 0.82f),
                          fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open System Categories",
                    tint = moodSpec.heroOnAccent,
                    modifier = Modifier.size(20.dp)
                  )
                }
              }
            }
          }
        }
      }

      if (isLandscapeWide) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontalPad, vertical = verticalPad),
          contentAlignment = Alignment.Center
        ) {
          Row(
            modifier = Modifier
              .widthIn(max = 1040.dp)
              .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
          ) {
            greetingSection(Modifier.weight(0.95f))
            sanctuaryPortalSection(Modifier.weight(1.1f))
          }
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontalPad, vertical = verticalPad),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween
        ) {
          greetingSection(Modifier)

          Spacer(modifier = Modifier.height(if (isCompactHeight) 18.dp else 28.dp))

          sanctuaryPortalSection(Modifier)
        }
      }
    }
  }
}

@Composable
private fun PeacefulSummaryChip(
  icon: ImageVector,
  label: String
) {
  val moodSpec = LocalMoodPaletteSpec.current
  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(50))
      .background(Color(0x24FFFFFF))
      .border(1.dp, moodSpec.heroAccentSoft.copy(alpha = 0.25f), RoundedCornerShape(50))
      .padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = moodSpec.heroAccent,
      modifier = Modifier.size(12.dp)
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        color = moodSpec.heroInk,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp
      ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}
