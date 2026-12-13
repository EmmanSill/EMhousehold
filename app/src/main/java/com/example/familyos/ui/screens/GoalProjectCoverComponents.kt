package com.example.familyos.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.familyos.domain.GoalProjectCoverMediaPipeline
import com.example.familyos.domain.GoalProjectEngine
import com.example.familyos.model.GoalCoverArtStyle
import com.example.familyos.model.GoalCoverTargetType
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GoalProjectCoverUiState
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.ResolvedGoalProjectCover
import com.example.familyos.ui.components.AdaptiveFormDialog
import com.example.familyos.ui.components.FullScreenImageViewerDialog
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class CoverStudioTarget(
  val targetType: GoalCoverTargetType,
  val targetId: String,
  val title: String,
  val subtitle: String = "",
  val goal: HouseholdGoal? = null,
  val project: GoalProject? = null
) {
  val targetKey: String
    get() = when (targetType) {
      GoalCoverTargetType.GOAL -> GoalProjectCoverMediaPipeline.targetKeyForGoal(targetId)
      GoalCoverTargetType.PROJECT -> GoalProjectCoverMediaPipeline.targetKeyForProject(targetId)
    }
}

/**
 * Reusable cover artwork banner for Goal cards, Project cards, Detail Hero headers, and
 * Vision Board gallery cards.
 *
 * Strictly adheres to the AI image mock ban: shows animated shimmer progress while generating
 * and surfaces authentic error messages with a Retry action if synthesis fails.
 */
@Composable
fun GoalProjectCoverBanner(
  title: String,
  badgeLabel: String,
  coverState: GoalProjectCoverUiState?,
  height: Dp = 144.dp,
  showEmptyCta: Boolean = true,
  isHeroHeader: Boolean = false,
  onOpenCoverStudio: (() -> Unit)? = null,
  onQuickGenerate: (() -> Unit)? = null,
  onTapImageFullscreen: ((ResolvedGoalProjectCover) -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val resolvedCover: ResolvedGoalProjectCover? = when (coverState) {
    is GoalProjectCoverUiState.Ready -> coverState.cover
    is GoalProjectCoverUiState.Loading -> coverState.previousCover
    is GoalProjectCoverUiState.Error -> coverState.previousCover
    else -> null
  }
  val isLoading = coverState is GoalProjectCoverUiState.Loading
  val errorMessage = (coverState as? GoalProjectCoverUiState.Error)?.message

  if (resolvedCover == null && !isLoading && errorMessage == null && !showEmptyCta) {
    return
  }

  val shimmerTransition = rememberInfiniteTransition(label = "cover_shimmer")
  val shimmerAlpha by shimmerTransition.animateFloat(
    initialValue = 0.25f,
    targetValue = 0.65f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1050, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "cover_shimmer_alpha"
  )

  val cornerShape = if (isHeroHeader) {
    RoundedCornerShape(18.dp)
  } else {
    RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
  }

  val imageRequest = remember(resolvedCover?.imageUri, resolvedCover?.generatedAtMillis) {
    resolvedCover?.let { cov ->
      val file = Uri.parse(cov.imageUri).path?.let { File(it) }
      ImageRequest.Builder(context)
        .data(file ?: cov.imageUri)
        .memoryCacheKey("${cov.targetKey}_${cov.generatedAtMillis}")
        .diskCacheKey("${cov.targetKey}_${cov.generatedAtMillis}")
        .crossfade(true)
        .build()
    }
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(if (resolvedCover == null && !isLoading && errorMessage == null) 66.dp else height)
      .clip(cornerShape)
      .background(
        Brush.linearGradient(
          listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isLoading) shimmerAlpha else 0.55f),
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = if (isLoading) shimmerAlpha else 0.35f)
          )
        )
      )
      .then(
        if (resolvedCover != null && onTapImageFullscreen != null) {
          Modifier.clickable { onTapImageFullscreen(resolvedCover) }
        } else {
          Modifier
        }
      )
  ) {
    if (imageRequest != null) {
      AsyncImage(
        model = imageRequest,
        contentDescription = "Cover artwork for $title",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
      // Subtle top and bottom scrim for crisp badge and title legibility
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color.Black.copy(alpha = 0.32f),
              0.42f to Color.Transparent,
              1.0f to Color.Black.copy(alpha = 0.62f)
            )
          )
      )
    }

    // Top-left category/style badge
    if (resolvedCover != null || isLoading || errorMessage != null) {
      Surface(
        shape = RoundedCornerShape(99.dp),
        color = Color.Black.copy(alpha = 0.52f),
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(10.dp)
      ) {
        Text(
          text = resolvedCover?.let { "$badgeLabel • ${it.style.shortLabel}" } ?: badgeLabel,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
      }
    }

    // Top-right artwork controls (Customize / Style Studio / Fullscreen)
    if (onOpenCoverStudio != null && (resolvedCover != null || isHeroHeader)) {
      Row(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (isHeroHeader && resolvedCover != null && onTapImageFullscreen != null) {
          Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.55f)
          ) {
            IconButton(
              onClick = { onTapImageFullscreen(resolvedCover) },
              modifier = Modifier
                .size(40.dp)
                .testTag("btn_cover_fullscreen")
            ) {
              Icon(
                Icons.Default.Fullscreen,
                contentDescription = "View artwork fullscreen",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
        Surface(
          shape = RoundedCornerShape(99.dp),
          color = Color.Black.copy(alpha = 0.58f),
          onClick = onOpenCoverStudio,
          modifier = Modifier.testTag("btn_open_cover_studio")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              Icons.Default.Palette,
              contentDescription = "Customize cover artwork",
              tint = Color.White,
              modifier = Modifier.size(14.dp)
            )
            Text(
              text = if (resolvedCover != null) "Art & Style" else "Add Cover",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White
            )
          }
        }
      }
    }

    // State overlays: Loading, Error, or Idle CTA
    when {
      isLoading -> {
        val loadingStyle = (coverState as GoalProjectCoverUiState.Loading).style
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (resolvedCover != null) 0.45f else 0.16f)),
          contentAlignment = Alignment.Center
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            tonalElevation = 4.dp
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp
              )
              Column {
                Text(
                  text = "Painting ${loadingStyle.shortLabel} cover…",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Gemini artwork takes ~20–45s",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }
      }

      errorMessage != null -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = if (resolvedCover != null) 0.84f else 0.92f))
            .padding(12.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              Icons.Default.BrokenImage,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Artwork failed",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
              Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
            if (onQuickGenerate != null || onOpenCoverStudio != null) {
              FilledTonalButton(
                onClick = { (onQuickGenerate ?: onOpenCoverStudio)?.invoke() },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Retry")
              }
            }
          }
        }
      }

      resolvedCover == null -> {
        // Compact, inviting Idle CTA bar for existing goals/projects created before auto-art
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp)
            )
            Text(
              text = "Visualize \"$title\" with editorial AI art or a photo",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
          Spacer(Modifier.width(8.dp))
          FilledTonalButton(
            onClick = { (onOpenCoverStudio ?: onQuickGenerate)?.invoke() },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
              .heightIn(min = 40.dp)
              .testTag("btn_generate_cover_cta")
          ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text("Generate Art", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }
  }
}

/**
 * Interactive Cover Art Studio dialog letting users regenerate artwork, pick among 4 curated
 * AI art styles, add an optional scene direction hint, upload a personal photo via zero-permission
 * Android Photo Picker (`PickVisualMedia`), or inspect the artwork fullscreen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalProjectCoverStudioDialog(
  target: CoverStudioTarget,
  coverState: GoalProjectCoverUiState?,
  onGenerateWithStyle: (style: GoalCoverArtStyle, customHint: String) -> Unit,
  onUploadPhoto: (Uri) -> Unit,
  onRemoveCover: () -> Unit,
  onDismiss: () -> Unit
) {
  val currentCover = when (coverState) {
    is GoalProjectCoverUiState.Ready -> coverState.cover
    is GoalProjectCoverUiState.Loading -> coverState.previousCover
    is GoalProjectCoverUiState.Error -> coverState.previousCover
    else -> null
  }
  val isLoading = coverState is GoalProjectCoverUiState.Loading
  var selectedStyle by remember(target.targetKey) {
    mutableStateOf(
      currentCover?.style?.takeIf { it.isAiStyle } ?: GoalCoverArtStyle.EDITORIAL_ILLUSTRATION
    )
  }
  var customHint by remember(target.targetKey) {
    mutableStateOf(currentCover?.customPromptHint.orEmpty())
  }
  var fullscreenCover by remember { mutableStateOf<ResolvedGoalProjectCover?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      onUploadPhoto(uri)
    }
  }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "${target.targetType.label} Cover Art Studio",
    subtitle = target.title,
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
        ) {
          Text("Done")
        }
        Button(
          onClick = { onGenerateWithStyle(selectedStyle, customHint) },
          enabled = !isLoading,
          modifier = Modifier
            .weight(1.4f)
            .minimumInteractiveComponentSize()
            .testTag("btn_studio_generate_artwork")
        ) {
          Icon(
            imageVector = if (currentCover != null) Icons.Default.Refresh else Icons.Default.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(Modifier.width(6.dp))
          Text(if (currentCover != null) "Regenerate Art" else "Generate Art")
        }
      }
    }
  ) {
    GoalProjectCoverBanner(
      title = target.title,
      badgeLabel = target.targetType.label,
      coverState = coverState,
      height = 192.dp,
      showEmptyCta = false,
      isHeroHeader = true,
      onTapImageFullscreen = { cov -> fullscreenCover = cov }
    )

    if (currentCover == null && !isLoading && coverState !is GoalProjectCoverUiState.Error) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = "Choose an art style below to generate bespoke AI artwork, or upload your own family photo from your gallery.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(12.dp)
        )
      }
    }

    Text(
      text = "AI Art Style",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      GoalCoverArtStyle.aiStyles.forEach { style ->
        FilterChip(
          selected = selectedStyle == style,
          onClick = { selectedStyle = style },
          label = { Text(style.shortLabel) },
          modifier = Modifier.testTag("chip_cover_style_${style.name}")
        )
      }
    }
    Text(
      text = "${selectedStyle.displayName} — ${selectedStyle.description}",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    OutlinedTextField(
      value = customHint,
      onValueChange = { customHint = it },
      label = { Text("Optional scene direction") },
      placeholder = { Text("e.g., golden hour over Kyoto, cozy sunroom, mountain trail...") },
      maxLines = 2,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("input_cover_custom_hint")
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FilledTonalButton(
        onClick = {
          photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
        enabled = !isLoading,
        modifier = Modifier
          .weight(1f)
          .minimumInteractiveComponentSize()
          .testTag("btn_studio_upload_photo")
      ) {
        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Upload Photo")
      }
      if (currentCover != null) {
        OutlinedButton(
          onClick = onRemoveCover,
          enabled = !isLoading,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("btn_studio_remove_cover")
        ) {
          Icon(
            Icons.Default.Delete,
            contentDescription = "Remove cover",
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.error
          )
          Spacer(Modifier.width(4.dp))
          Text("Remove", color = MaterialTheme.colorScheme.error)
        }
      }
    }
  }

  fullscreenCover?.let { cov ->
    FullScreenImageViewerDialog(
      title = target.title,
      categoryLabel = "${target.targetType.label} • ${cov.style.displayName}",
      subtitleText = target.subtitle,
      itemImageModel = Uri.parse(cov.imageUri).path?.let { File(it) } ?: cov.imageUri,
      onDismiss = { fullscreenCover = null }
    )
  }
}

/**
 * Inspiring Vision Board Gallery view inside the Goals & Projects Hub showcasing all active
 * Goals and Projects with full-bleed cover artwork, progress rings, style customization, and
 * a one-tap batch action to generate artwork for any items missing covers.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalsVisionBoardGallerySection(
  goals: List<HouseholdGoal>,
  projects: List<GoalProject>,
  tasks: List<ProjectTask>,
  checklistsById: Map<String, HouseholdChecklist>,
  coverStates: Map<String, GoalProjectCoverUiState>,
  onOpenGoal: (HouseholdGoal) -> Unit,
  onOpenProject: (GoalProject) -> Unit,
  onOpenCoverStudio: (CoverStudioTarget) -> Unit,
  onGenerateMissingCovers: (GoalCoverArtStyle) -> Unit,
  onTapImageFullscreen: (title: String, subtitle: String, cover: ResolvedGoalProjectCover) -> Unit
) {
  val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
  var preferredBatchStyle by remember { mutableStateOf(GoalCoverArtStyle.EDITORIAL_ILLUSTRATION) }

  val totalItems = goals.size + projects.size
  val illustratedCount = remember(goals, projects, coverStates) {
    val goalCount = goals.count { coverStates[GoalProjectCoverMediaPipeline.targetKeyForGoal(it.id)] is GoalProjectCoverUiState.Ready }
    val projCount = projects.count { coverStates[GoalProjectCoverMediaPipeline.targetKeyForProject(it.id)] is GoalProjectCoverUiState.Ready }
    goalCount + projCount
  }
  val missingCount = (totalItems - illustratedCount).coerceAtLeast(0)

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("goals_vision_board_gallery"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Vision Board Header & Batch Generator
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text(
                text = "Family Vision Board",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
              )
            }
            Text(
              text = "$illustratedCount of $totalItems Goals & Projects illustrated • Tap any art to customize or zoom",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        if (missingCount > 0) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            GoalCoverArtStyle.aiStyles.forEach { style ->
              FilterChip(
                selected = preferredBatchStyle == style,
                onClick = { preferredBatchStyle = style },
                label = { Text(style.shortLabel) }
              )
            }
          }
          Button(
            onClick = { onGenerateMissingCovers(preferredBatchStyle) },
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("btn_vision_board_generate_missing")
          ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Generate AI Artwork for $missingCount Missing Item${if (missingCount == 1) "" else "s"}")
          }
        }
      }
    }

    if (totalItems == 0) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = "Create your first Goal or Project to start building your household Vision Board.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(16.dp)
        )
      }
    } else {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 620.dp) 2 else 1
        val entries: List<VisionBoardTileEntry> = buildList {
          goals.forEach { goal ->
            val rollup = GoalProjectEngine.computeGoalRollup(goal, projects, tasks, checklistsById)
            add(
              VisionBoardTileEntry(
                key = GoalProjectCoverMediaPipeline.targetKeyForGoal(goal.id),
                target = CoverStudioTarget(
                  targetType = GoalCoverTargetType.GOAL,
                  targetId = goal.id,
                  title = goal.title,
                  subtitle = "${goal.category.displayName} • ${goal.status.displayName}",
                  goal = goal
                ),
                badgeLabel = "Goal • ${goal.category.shortLabel}",
                progressFraction = rollup.progressFraction,
                metaLine = buildString {
                  append("${rollup.completedMilestonesCount}/${rollup.totalMilestonesCount} milestones")
                  append(" • ${rollup.projectCount} projects")
                  goal.targetDateEpochDay?.let { append(" • ${LocalDate.ofEpochDay(it).format(dateFmt)}") }
                },
                onOpen = { onOpenGoal(goal) }
              )
            )
          }
          projects.forEach { proj ->
            val rollup = GoalProjectEngine.computeProjectRollup(proj, tasks, checklistsById)
            add(
              VisionBoardTileEntry(
                key = GoalProjectCoverMediaPipeline.targetKeyForProject(proj.id),
                target = CoverStudioTarget(
                  targetType = GoalCoverTargetType.PROJECT,
                  targetId = proj.id,
                  title = proj.title,
                  subtitle = "Project • ${proj.status.displayName}",
                  project = proj
                ),
                badgeLabel = "Project • ${proj.priority.displayName}",
                progressFraction = rollup.progressFraction,
                metaLine = buildString {
                  append("${rollup.doneTasksCount}/${rollup.totalTasksCount} tasks")
                  proj.targetDateEpochDay?.let { append(" • ${LocalDate.ofEpochDay(it).format(dateFmt)}") }
                },
                onOpen = { onOpenProject(proj) }
              )
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          entries.chunked(columns).forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              rowItems.forEach { entry ->
                val state = coverStates[entry.key]
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                  onClick = entry.onOpen,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("vision_board_card_${entry.key}")
                ) {
                  Column {
                    GoalProjectCoverBanner(
                      title = entry.target.title,
                      badgeLabel = entry.badgeLabel,
                      coverState = state,
                      height = 160.dp,
                      showEmptyCta = true,
                      onOpenCoverStudio = { onOpenCoverStudio(entry.target) },
                      onTapImageFullscreen = { cov ->
                        onTapImageFullscreen(entry.target.title, entry.target.subtitle, cov)
                      }
                    )
                    Column(
                      modifier = Modifier.padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                        Icon(
                          imageVector = if (entry.target.targetType == GoalCoverTargetType.GOAL) Icons.Default.Flag else Icons.Default.FolderOpen,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(16.dp)
                        )
                        Text(
                          text = entry.target.title,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.ExtraBold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f)
                        )
                        Text(
                          text = "${(entry.progressFraction * 100).toInt()}%",
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.primary
                        )
                      }
                      LinearProgressIndicator(
                        progress = { entry.progressFraction },
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(5.dp)
                      )
                      Text(
                        text = entry.metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                }
              }
              if (rowItems.size < columns) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }
    }
  }
}

private data class VisionBoardTileEntry(
  val key: String,
  val target: CoverStudioTarget,
  val badgeLabel: String,
  val progressFraction: Float,
  val metaLine: String,
  val onOpen: () -> Unit
)
