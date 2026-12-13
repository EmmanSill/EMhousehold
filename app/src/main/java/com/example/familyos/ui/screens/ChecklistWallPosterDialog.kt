package com.example.familyos.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.domain.ChecklistPosterMediaPipeline
import com.example.familyos.domain.ChecklistWallPosterRenderer
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.ChecklistPosterOptions
import com.example.familyos.model.ChecklistPosterUiState
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.PrintInkMode
import com.example.familyos.model.PrintPaperSize
import com.example.ui.theme.LocalAppMoodTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.resolveMoodPaletteSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Celebration prompt banner that automatically offers one-tap AI Animated Wall Poster generation
 * whenever a user creates or saves a checklist.
 */
@Composable
fun NewlySavedChecklistPosterOfferBanner(
  checklist: HouseholdChecklist,
  onGenerateWallPoster: (HouseholdChecklist) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  val mood = resolveMoodPaletteSpec(LocalAppMoodTheme.current, LocalIsDarkTheme.current)
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    tonalElevation = 3.dp,
    modifier = modifier
      .fillMaxWidth()
      .testTag("banner_auto_offer_wall_poster")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        ) {
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .padding(10.dp)
              .size(22.dp)
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Turn '${checklist.title}' into a Wall Poster?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
          )
          Text(
            text = "Let AI illustrate a friendly animated storyboard with big checkboxes, reward stars & QR code to print and stick on the wall.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("btn_auto_offer_dismiss_poster")
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Dismiss poster prompt",
            tint = MaterialTheme.colorScheme.onPrimaryContainer
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = { onGenerateWallPoster(checklist) },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_auto_offer_generate_poster"),
          colors = ButtonDefaults.buttonColors(
            containerColor = mood.sageAccent,
            contentColor = Color.White
          )
        ) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Generate Animated Wall Poster", fontWeight = FontWeight.Bold)
        }
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Later")
        }
      }
    }
  }
}

/**
 * Full-featured AI Animated Checklist Wall Poster Studio dialog.
 * Allows generating/regenerating the animated cartoon storyboard (`gemini-nano-banana-2.1`),
 * previewing the full printable wall poster with big checkboxes, toggling the 7-star reward
 * punch card and QR code, and printing or saving a PDF directly.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChecklistWallPosterStudioDialog(
  checklist: HouseholdChecklist,
  posterState: ChecklistPosterUiState,
  householdName: String,
  appBranding: AppBrandingConfig,
  onGeneratePoster: () -> Unit,
  onPrintPoster: (ChecklistPosterOptions) -> Unit,
  onSharePosterPdf: (ChecklistPosterOptions) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val mood = resolveMoodPaletteSpec(LocalAppMoodTheme.current, LocalIsDarkTheme.current)

  var options by remember(checklist.id) { mutableStateOf(ChecklistPosterOptions()) }
  var previewTab by remember(checklist.id) { mutableIntStateOf(0) } // 0: Full Printable Poster, 1: AI Storyboard Art
  var renderedPosterPreview by remember(checklist.id) { mutableStateOf<Bitmap?>(null) }
  var rawIllustrationBitmap by remember(checklist.id) { mutableStateOf<Bitmap?>(null) }

  val isGeneratingForThis = posterState is ChecklistPosterUiState.Generating &&
    posterState.checklistId == checklist.id
  val errorForThis = (posterState as? ChecklistPosterUiState.Error)
    ?.takeIf { it.checklistId == checklist.id }
  val readyTimestamp = (posterState as? ChecklistPosterUiState.Ready)
    ?.takeIf { it.checklistId == checklist.id }
    ?.generatedAtMillis ?: 0L

  val hasCachedIllustration = remember(checklist.id, readyTimestamp, posterState) {
    ChecklistPosterMediaPipeline.hasGeneratedPoster(context, checklist.id, checklist.title)
  }

  LaunchedEffect(checklist, options, readyTimestamp, hasCachedIllustration) {
    withContext(Dispatchers.Default) {
      val artBmp = ChecklistPosterMediaPipeline.decodePosterIllustrationBitmap(
        context = context,
        checklistId = checklist.id,
        checklistTitle = checklist.title,
        maxEdgePx = 1024
      )
      val posterBmp = ChecklistWallPosterRenderer.renderWallPosterBitmap(
        context = context,
        checklist = checklist,
        householdName = householdName,
        branding = appBranding,
        options = options,
        illustrationOverride = artBmp,
        scale = 0.55f
      )
      rawIllustrationBitmap = artBmp
      renderedPosterPreview = posterBmp
    }
  }

  com.example.familyos.ui.components.SafeAreaDialogHost(
    onDismissRequest = onDismiss,
    dismissOnClickOutside = true,
    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
  ) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 760.dp)
        .heightIn(max = maxHeight)
        .testTag("dialog_checklist_wall_poster_studio")
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Fixed Studio Header
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer
          ) {
            Icon(
              imageVector = Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier
                .padding(10.dp)
                .size(22.dp)
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "AI Printable Wall Poster Studio",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${checklist.title} • ${checklist.items.size} steps • Friendly Animated Storyboard",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("btn_close_wall_poster_studio")
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close Wall Poster Studio")
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Scrollable Studio Body
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

        // 2. AI Generation Action & Status Card
        when {
          isGeneratingForThis -> {
            val statusText = (posterState as? ChecklistPosterUiState.Generating)?.statusMessage
              ?: "Illustrating friendly animated storyboard (may take 30–60s)…"
            AnimatedPosterGenerationShimmerCard(
              checklist = checklist,
              statusMessage = statusText
            )
          }

          errorForThis != null -> {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.errorContainer,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("card_poster_ai_error")
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "AI Storyboard Generation Paused",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                      text = errorForThis.message,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer
                    )
                  }
                }
                Button(
                  onClick = onGeneratePoster,
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_retry_poster_ai"),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                  )
                ) {
                  Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Retry AI Storyboard Generation")
                }
              }
            }
          }

          else -> {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (hasCachedIllustration) {
                mood.sageAccent.copy(alpha = 0.14f)
              } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
              },
              border = BorderStroke(
                1.dp,
                if (hasCachedIllustration) mood.sageAccent.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
              )
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (hasCachedIllustration) {
                      "AI Animated Storyboard Ready to Print!"
                    } else {
                      "Create Animated Storyboard Artwork"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                  )
                  Text(
                    text = if (hasCachedIllustration) {
                      "Your cartoon step storyboard is embedded in the printable wall poster below. Regenerate anytime if you edited steps."
                    } else {
                      "Gemini AI will illustrate friendly cartoon scenes for '${checklist.title}' so kids and guests can follow along visually."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                if (hasCachedIllustration) {
                  OutlinedButton(
                    onClick = onGeneratePoster,
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("btn_regenerate_checklist_wall_poster")
                  ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Regenerate")
                  }
                } else {
                  Button(
                    onClick = onGeneratePoster,
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("btn_generate_checklist_wall_poster")
                  ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Generate Art")
                  }
                }
              }
            }
          }
        }

        // 3. Preview Mode Switcher & Poster Customization Controls
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            FilterChip(
              selected = previewTab == 0,
              onClick = { previewTab = 0 },
              leadingIcon = { Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text("Full Wall Poster Sheet") },
              modifier = Modifier.heightIn(min = 44.dp)
            )
            if (rawIllustrationBitmap != null) {
              FilterChip(
                selected = previewTab == 1,
                onClick = { previewTab = 1 },
                leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("AI Storyboard Art Close-Up") },
                modifier = Modifier.heightIn(min = 44.dp)
              )
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            FilterChip(
              selected = options.inkMode == PrintInkMode.COLOR,
              onClick = {
                options = options.copy(
                  inkMode = if (options.inkMode == PrintInkMode.COLOR) PrintInkMode.INK_SAVER else PrintInkMode.COLOR
                )
              },
              label = {
                Text(if (options.inkMode == PrintInkMode.COLOR) "Full Color Poster" else "Ink-Saver B&W")
              },
              modifier = Modifier.testTag("toggle_poster_ink_mode")
            )
            FilterChip(
              selected = options.paperSize == PrintPaperSize.A4,
              onClick = {
                options = options.copy(
                  paperSize = if (options.paperSize == PrintPaperSize.A4) PrintPaperSize.US_LETTER else PrintPaperSize.A4
                )
              },
              label = { Text("Paper: ${options.paperSize.shortLabel}") },
              modifier = Modifier.testTag("toggle_poster_paper_size")
            )
            FilterChip(
              selected = options.includeRewardStarTracker,
              onClick = {
                options = options.copy(includeRewardStarTracker = !options.includeRewardStarTracker)
              },
              leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text("7-Star Reward Strip") },
              modifier = Modifier.testTag("toggle_poster_reward_stars")
            )
            FilterChip(
              selected = options.includeQrCode,
              onClick = {
                options = options.copy(includeQrCode = !options.includeQrCode)
              },
              leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text("Wall QR Code") },
              modifier = Modifier.testTag("toggle_poster_qr_code")
            )
          }
        }

        // 4. Live Printable Wall Poster Sheet Preview
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("wall_poster_live_preview_container")
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            contentAlignment = Alignment.Center
          ) {
            val artBmp = rawIllustrationBitmap
            if (previewTab == 1 && artBmp != null && !artBmp.isRecycled) {
              Image(
                bitmap = artBmp.asImageBitmap(),
                contentDescription = "AI Animated Storyboard Artwork for ${checklist.title}",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
              )
            } else {
              val posterBmp = renderedPosterPreview
              if (posterBmp != null && !posterBmp.isRecycled) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  shadowElevation = 6.dp,
                  color = Color.White
                ) {
                  Image(
                    bitmap = posterBmp.asImageBitmap(),
                    contentDescription = "Printable Wall Poster Preview for ${checklist.title}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                      .fillMaxWidth()
                      .aspectRatio(
                        options.paperSize.renderWidthPx.toFloat() /
                          options.paperSize.renderHeightPx.toFloat()
                      )
                  )
                }
              } else {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                  contentAlignment = Alignment.Center
                ) {
                  CircularProgressIndicator()
                }
              }
            }
          }
        }

        }

        // 5. Pinned Direct Print & Save/Share PDF Action Bar (always visible above nav bar)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          FilledTonalButton(
            onClick = { onSharePosterPdf(options) },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_share_wall_poster_pdf")
          ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = "Share PDF",
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }
          Button(
            onClick = { onPrintPoster(options) },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier
              .weight(1.15f)
              .heightIn(min = 48.dp)
              .testTag("btn_print_wall_poster"),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary
            )
          ) {
            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = "Print Poster",
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimatedPosterGenerationShimmerCard(
  checklist: HouseholdChecklist,
  statusMessage: String
) {
  val transition = rememberInfiniteTransition(label = "poster_shimmer")
  val pulse by transition.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.90f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1100, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "poster_pulse"
  )

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = pulse)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("card_poster_ai_loading")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            listOf(
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
              MaterialTheme.colorScheme.secondaryContainer.copy(alpha = pulse * 0.45f)
            )
          )
        )
        .padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      CircularProgressIndicator(modifier = Modifier.size(36.dp))
      Text(
        text = statusMessage,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold
      )
      Text(
        text = "Gemini is painting friendly cartoon scenes for each step so anyone can understand the poster at a glance.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      val previewSteps = checklist.items.sortedBy { it.sortOrder }.take(4)
      if (previewSteps.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          previewSteps.forEachIndexed { index, item ->
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
              Text(
                text = "Scene ${index + 1}: ${item.title}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
              )
            }
          }
        }
      }
    }
  }
}
