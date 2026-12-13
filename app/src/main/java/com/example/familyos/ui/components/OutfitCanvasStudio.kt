package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.familyos.domain.AiOutfitStylistEngine
import com.example.familyos.domain.GarmentCutoutProcessor
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.OutfitCanvasMode
import com.example.familyos.model.OutfitCanvasPlacement
import com.example.familyos.model.OutfitSlotRole
import com.example.familyos.model.WardrobeCategory
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WardrobeSeason
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import kotlin.math.roundToInt

/**
 * Renders a garment's original uploaded photo inside a clean rounded frame (when [useFramedPhoto]
 * is true) or edge-to-edge cropped inside an existing card container. When no photo is uploaded,
 * renders a crisp, color-tinted garment silhouette for Caps, Scarfs, Clothes/Tops, Pants,
 * Dresses, Outerwear, and Shoes.
 */
@Composable
fun TransparentGarmentCutoutImage(
  item: WardrobeItem,
  modifier: Modifier = Modifier,
  contentDescription: String = item.name,
  useFramedPhoto: Boolean = true
) {
  val uri = item.effectiveDisplayPhotoUri
  if (uri.isNotBlank()) {
    if (useFramedPhoto) {
      Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
        shadowElevation = 2.dp
      ) {
        AsyncImage(
          model = uri,
          contentDescription = contentDescription,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
      }
    } else {
      AsyncImage(
        model = uri,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
      )
    }
  } else {
    val generatedBitmap = remember(item.category, item.color) {
      GarmentCutoutProcessor.renderVectorSilhouetteCutoutBitmap(
        category = item.category,
        colorName = item.color,
        width = 220,
        height = 220
      ).asImageBitmap()
    }
    Image(
      bitmap = generatedBitmap,
      contentDescription = contentDescription,
      contentScale = ContentScale.Fit,
      modifier = modifier
    )
  }
}

/**
 * Minimalist full-body human silhouette outline with subtle anatomical zone guides (Head, Neck,
 * Torso/Outerwear, Legs, Feet, and Side Accessory) scaled dynamically to DrawScope bounds.
 */
@Composable
fun MinimalistBodySilhouetteBackdrop(
  modifier: Modifier = Modifier,
  hoveredRole: OutfitSlotRole? = null,
  activeTargetRole: OutfitSlotRole? = null,
  showZoneGuides: Boolean = true
) {
  val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.35f
  val topBg = if (isDark) Color(0xFF1A221E) else Color(0xFFFAF8F3)
  val bottomBg = if (isDark) Color(0xFF131A17) else Color(0xFFF0ECE2)
  val silhouetteStroke = if (isDark) Color(0xFF8AA899).copy(alpha = 0.34f) else Color(0xFF3E5649).copy(alpha = 0.24f)
  val silhouetteFill = if (isDark) Color(0xFF2B3A33).copy(alpha = 0.28f) else Color(0xFFD9D2C4).copy(alpha = 0.26f)
  val guideLineColor = if (isDark) Color(0xFF7D9A8B).copy(alpha = 0.16f) else Color(0xFF566B5E).copy(alpha = 0.12f)
  val hoverAccent = adaptivePlumAccent()
  val targetAccent = adaptiveForestAccent()

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    if (w <= 4f || h <= 4f) return@Canvas

    val cx = w * 0.50f
    // Proportional figure width so the silhouette looks naturally human on both narrow & wide stages
    val figW = minOf(w * 0.62f, h * 0.44f)

    // Soft editorial studio vertical gradient backdrop
    drawRect(
      brush = Brush.verticalGradient(listOf(topBg, bottomBg)),
      topLeft = Offset.Zero,
      size = size
    )

    // Subtle floor grounding shadow ellipse under feet
    drawOval(
      color = silhouetteStroke.copy(alpha = 0.14f),
      topLeft = Offset(cx - figW * 0.42f, h * 0.905f),
      size = Size(figW * 0.84f, h * 0.045f)
    )

    // Dashed horizontal anatomical zone guides & subtle spine centerline
    if (showZoneGuides) {
      val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
      drawLine(
        color = guideLineColor,
        start = Offset(cx, h * 0.04f),
        end = Offset(cx, h * 0.95f),
        strokeWidth = 1.2f,
        pathEffect = dashEffect
      )
      listOf(0.19f, 0.28f, 0.52f, 0.82f).forEach { yFrac ->
        drawLine(
          color = guideLineColor,
          start = Offset(w * 0.12f, h * yFrac),
          end = Offset(w * 0.88f, h * yFrac),
          strokeWidth = 1f,
          pathEffect = dashEffect
        )
      }
    }

    val strokeStyle = Stroke(
      width = (figW * 0.015f).coerceIn(1.5f, 3.2f),
      cap = StrokeCap.Round,
      join = StrokeJoin.Round
    )

    // 1. Head oval
    val headW = figW * 0.25f
    val headH = h * 0.105f
    val headTop = h * 0.088f
    drawOval(
      color = silhouetteFill,
      topLeft = Offset(cx - headW / 2f, headTop),
      size = Size(headW, headH)
    )
    drawOval(
      color = silhouetteStroke,
      topLeft = Offset(cx - headW / 2f, headTop),
      size = Size(headW, headH),
      style = strokeStyle
    )

    // 2. Neck & unified minimalist human figure path (shoulders, torso, relaxed arms, legs, feet)
    val neckHalfW = figW * 0.062f
    val shoulderHalfW = figW * 0.34f
    val waistHalfW = figW * 0.18f
    val hipHalfW = figW * 0.24f
    val armOuterHalfW = figW * 0.43f
    val ankleOuterHalfW = figW * 0.155f
    val ankleInnerHalfW = figW * 0.045f

    val bodyPath = Path().apply {
      // Neck top-left
      moveTo(cx - neckHalfW, h * 0.193f)
      lineTo(cx - neckHalfW, h * 0.228f)
      // Left shoulder slope
      quadraticTo(cx - shoulderHalfW * 0.72f, h * 0.236f, cx - shoulderHalfW, h * 0.268f)
      // Left outer arm down to hand
      quadraticTo(cx - armOuterHalfW, h * 0.39f, cx - armOuterHalfW * 0.94f, h * 0.535f)
      // Left hand curve back up inner arm
      quadraticTo(cx - armOuterHalfW * 0.76f, h * 0.555f, cx - hipHalfW * 1.08f, h * 0.515f)
      lineTo(cx - shoulderHalfW * 0.68f, h * 0.335f)
      // Left torso waist -> hip
      quadraticTo(cx - waistHalfW, h * 0.43f, cx - hipHalfW, h * 0.525f)
      // Left outer leg down to foot
      lineTo(cx - ankleOuterHalfW, h * 0.875f)
      quadraticTo(cx - ankleOuterHalfW * 1.15f, h * 0.915f, cx - ankleInnerHalfW * 1.2f, h * 0.915f)
      // Left inner leg up to inseam
      lineTo(cx - ankleInnerHalfW, h * 0.865f)
      lineTo(cx - figW * 0.025f, h * 0.565f)
      // Inseam bridge to right leg
      lineTo(cx + figW * 0.025f, h * 0.565f)
      lineTo(cx + ankleInnerHalfW, h * 0.865f)
      // Right foot & outer leg up to hip
      lineTo(cx + ankleInnerHalfW * 1.2f, h * 0.915f)
      quadraticTo(cx + ankleOuterHalfW * 1.15f, h * 0.915f, cx + ankleOuterHalfW, h * 0.875f)
      lineTo(cx + hipHalfW, h * 0.525f)
      // Right torso hip -> waist -> armpit
      quadraticTo(cx + waistHalfW, h * 0.43f, cx + shoulderHalfW * 0.68f, h * 0.335f)
      // Right inner arm down to hand & outer arm up to shoulder
      lineTo(cx + hipHalfW * 1.08f, h * 0.515f)
      quadraticTo(cx + armOuterHalfW * 0.76f, h * 0.555f, cx + armOuterHalfW * 0.94f, h * 0.535f)
      quadraticTo(cx + armOuterHalfW, h * 0.39f, cx + shoulderHalfW, h * 0.268f)
      quadraticTo(cx + shoulderHalfW * 0.72f, h * 0.236f, cx + neckHalfW, h * 0.228f)
      lineTo(cx + neckHalfW, h * 0.193f)
      close()
    }

    drawPath(path = bodyPath, color = silhouetteFill)
    drawPath(path = bodyPath, color = silhouetteStroke, style = strokeStyle)

    // 3. Highlight active target or hovered drag zone right over the silhouette
    val highlightRole = hoveredRole ?: activeTargetRole
    if (highlightRole != null) {
      val spec = AiOutfitStylistEngine.anatomicalSpecFor(highlightRole)
      val zoneW = (w * spec.widthFraction).coerceIn(w * 0.24f, w * 0.68f)
      val zoneH = (h * spec.heightFraction).coerceIn(h * 0.13f, h * 0.50f)
      val left = (w * spec.normalizedX - zoneW / 2f).coerceIn(6f, w - zoneW - 6f)
      val top = (h * spec.normalizedY - zoneH / 2f).coerceIn(6f, h - zoneH - 6f)
      val tint = if (hoveredRole != null) hoverAccent else targetAccent

      drawRoundRect(
        color = tint.copy(alpha = if (hoveredRole != null) 0.18f else 0.11f),
        topLeft = Offset(left, top),
        size = Size(zoneW, zoneH),
        cornerRadius = CornerRadius(18f, 18f)
      )
      drawRoundRect(
        color = tint.copy(alpha = 0.72f),
        topLeft = Offset(left, top),
        size = Size(zoneW, zoneH),
        cornerRadius = CornerRadius(18f, 18f),
        style = Stroke(
          width = 2.4f,
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
        )
      )
    }
  }
}

/**
 * Reusable portrait vertical head-to-toe outfit figure preview used across AI Stylist cards,
 * Saved Outfit cards, and compact summaries. Renders the minimalist human silhouette wearing
 * all chosen transparent garment cutouts in accurate vertical proportion and z-order.
 */
@Composable
fun VerticalOutfitFigurePreview(
  items: List<WardrobeItem>,
  placements: List<OutfitCanvasPlacement> = emptyList(),
  modifier: Modifier = Modifier,
  showZoneGuides: Boolean = false
) {
  val itemsById = remember(items) { items.associateBy { it.id } }
  val resolvedPlacements = remember(items, placements) {
    val base = if (placements.isNotEmpty()) {
      placements.filter { it.itemId in itemsById }
    } else {
      emptyList()
    }
    if (base.isNotEmpty()) {
      base.sortedBy { it.zIndex }
    } else {
      AiOutfitStylistEngine.buildPlacementsForItems(items, OutfitCanvasMode.HEAD_TO_TOE_SLOTS)
    }
  }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
      val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
      val density = LocalDensity.current

      MinimalistBodySilhouetteBackdrop(
        modifier = Modifier.fillMaxSize(),
        showZoneGuides = showZoneGuides
      )

      resolvedPlacements.forEach { placement ->
        val garment = itemsById[placement.itemId] ?: return@forEach
        val spec = AiOutfitStylistEngine.anatomicalSpecFor(placement.slotRole)
        val boxWPx = (stageW * spec.widthFraction).coerceIn(28f, stageW * 0.74f)
        val boxHPx = (stageH * spec.heightFraction).coerceIn(24f, stageH * 0.56f)
        val centerX = (placement.normalizedX * stageW).coerceIn(boxWPx * 0.35f, stageW - boxWPx * 0.35f)
        val centerY = (placement.normalizedY * stageH).coerceIn(boxHPx * 0.35f, stageH - boxHPx * 0.35f)
        val offsetX = (centerX - boxWPx / 2f).roundToInt()
        val offsetY = (centerY - boxHPx / 2f).roundToInt()

        val boxWDp = with(density) { boxWPx.toDp() }
        val boxHDp = with(density) { boxHPx.toDp() }

        Box(
          modifier = Modifier
            .offset { IntOffset(offsetX, offsetY) }
            .size(width = boxWDp, height = boxHDp)
            .graphicsLayer(
              scaleX = placement.scale,
              scaleY = placement.scale,
              rotationZ = placement.rotationDegrees
            ),
          contentAlignment = Alignment.Center
        ) {
          TransparentGarmentCutoutImage(
            item = garment,
            modifier = Modifier.fillMaxSize()
          )
        }
      }
    }
  }
}

/**
 * Compatibility wrapper so any existing mini-collage call sites automatically render the vertical
 * full-body outfit figure preview.
 */
@Composable
fun OutfitMiniCutoutCollage(
  items: List<WardrobeItem>,
  placements: List<OutfitCanvasPlacement> = emptyList(),
  modifier: Modifier = Modifier
) {
  if (items.isEmpty()) return
  val metrics = rememberResponsiveMetrics()
  VerticalOutfitFigurePreview(
    items = items,
    placements = placements,
    modifier = modifier
      .fillMaxWidth()
      .height(metrics.savedOutfitPreviewHeight)
  )
}

/**
 * Switchable Vertical Full-Body Drag-and-Drop Outfit Canvas Studio supporting:
 * 1. Vertical Head-to-Toe Human Silhouette Body Mode with smart auto-layering
 *    (Dress replaces Top+Pants; Outerwear layers over Top/Dress; Scarf layers over Collar; Cap on Head; Shoes at Feet)
 * 2. Freeform 2D Collage Mode inside the same portrait stage with drag, zoom, rotate, and layer depth
 * 3. Filterable Closet Transparent Cutout Tray with hold-and-drag live ghost + 1-tap snap
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveOutfitCanvasBoard(
  closetItems: List<WardrobeItem>,
  canvasMode: OutfitCanvasMode,
  onCanvasModeChange: (OutfitCanvasMode) -> Unit,
  placements: List<OutfitCanvasPlacement>,
  onPlacementsChange: (List<OutfitCanvasPlacement>) -> Unit,
  activeSeason: WardrobeSeason = WardrobeSeason.ALL_SEASON,
  onRequestAiSuggest: (() -> Unit)? = null,
  compactStage: Boolean = false,
  modifier: Modifier = Modifier
) {
  val itemsById = remember(closetItems) { closetItems.associateBy { it.id } }
  val placedItems = remember(placements, itemsById) {
    placements.mapNotNull { itemsById[it.itemId] }
  }
  val (harmonyScore, harmonyBadge) = remember(placedItems) {
    AiOutfitStylistEngine.scoreColorHarmony(placedItems)
  }

  var showMannequin by remember { mutableStateOf(true) }

  var selectedItemId by remember { mutableStateOf<String?>(null) }
  var activeTargetSlot by remember { mutableStateOf<OutfitSlotRole?>(null) }
  var traySeasonFilter by remember(activeSeason) { mutableStateOf<WardrobeSeason?>(null) }
  var trayCategoryFilter by remember { mutableStateOf<WardrobeCategory?>(null) }

  val currentPlacements by rememberUpdatedState(placements)
  val currentOnPlacementsChange by rememberUpdatedState(onPlacementsChange)
  val currentCanvasMode by rememberUpdatedState(canvasMode)

  // Root-coordinate bounds tracking for drag-and-drop from Closet Tray onto Vertical Body Zones or Canvas
  val slotBoundsMap = remember { mutableStateMapOf<OutfitSlotRole, Rect>() }
  var containerRootTopLeft by remember { mutableStateOf(Offset.Zero) }
  var stageRootBounds by remember { mutableStateOf<Rect?>(null) }
  var draggingTrayItem by remember { mutableStateOf<WardrobeItem?>(null) }
  var dragRootPoint by remember { mutableStateOf(Offset.Zero) }
  var hoveredSlotRole by remember { mutableStateOf<OutfitSlotRole?>(null) }

  /**
   * Resolves which anatomical role a dragged item should snap into when dropped over the body silhouette.
   * For example, dropping a Dress or Coat onto the central Torso region automatically snaps to
   * FULL_DRESS or OUTER_LAYER so the user never has to hunt for sub-slots.
   */
  fun resolveDropRoleForItem(item: WardrobeItem, hitRole: OutfitSlotRole?): OutfitSlotRole {
    if (hitRole == null) return activeTargetSlot ?: item.category.defaultSlotRole
    return when (hitRole) {
      OutfitSlotRole.UPPER_TOP -> when (item.category) {
        WardrobeCategory.DRESSES_SUITS -> OutfitSlotRole.FULL_DRESS
        WardrobeCategory.OUTERWEAR -> OutfitSlotRole.OUTER_LAYER
        WardrobeCategory.SCARFS -> OutfitSlotRole.NECK_SCARF
        else -> OutfitSlotRole.UPPER_TOP
      }
      OutfitSlotRole.LOWER_PANTS -> when (item.category) {
        WardrobeCategory.DRESSES_SUITS -> OutfitSlotRole.FULL_DRESS
        else -> OutfitSlotRole.LOWER_PANTS
      }
      else -> hitRole
    }
  }

  fun placeOrSnapGarment(
    item: WardrobeItem,
    explicitRole: OutfitSlotRole? = null,
    explicitFraction: Offset? = null
  ) {
    val activeMode = currentCanvasMode
    val targetRole = explicitRole ?: activeTargetSlot ?: item.category.defaultSlotRole
    val updated = AiOutfitStylistEngine.applySmartBodyPlacement(
      currentPlacements = currentPlacements,
      item = item,
      mode = activeMode,
      explicitRole = targetRole,
      explicitNormalizedX = explicitFraction?.x,
      explicitNormalizedY = explicitFraction?.y
    )
    currentOnPlacementsChange(updated)
    selectedItemId = item.id
    activeTargetSlot = null
  }

  fun removePlacedGarment(itemId: String) {
    currentOnPlacementsChange(currentPlacements.filterNot { it.itemId == itemId })
    if (selectedItemId == itemId) selectedItemId = null
  }

  fun updateSelectedPlacement(transform: (OutfitCanvasPlacement) -> OutfitCanvasPlacement) {
    val targetId = selectedItemId ?: return
    currentOnPlacementsChange(
      currentPlacements.map { if (it.itemId == targetId) transform(it) else it }
    )
  }

  // Outer gesture host: intentionally unclipped so the floating drag ghost glides smoothly from Tray -> Body
  Box(
    modifier = modifier
      .fillMaxWidth()
      .onGloballyPositioned { coords ->
        containerRootTopLeft = coords.boundsInRoot().topLeft
      }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Responsive Wrapping Top Toolbar: Mode Switcher + Mannequin Toggle + AI Auto-Assemble
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        FilterChip(
          selected = canvasMode == OutfitCanvasMode.HEAD_TO_TOE_SLOTS,
          onClick = {
            onCanvasModeChange(OutfitCanvasMode.HEAD_TO_TOE_SLOTS)
            val reAligned = AiOutfitStylistEngine.buildPlacementsForItems(
              placedItems,
              OutfitCanvasMode.HEAD_TO_TOE_SLOTS
            )
            onPlacementsChange(reAligned)
          },
          label = { Text("Head-to-Toe Body") },
          leadingIcon = {
            Icon(Icons.Default.AccessibilityNew, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("outfit_mode_slots_chip")
        )
        FilterChip(
          selected = canvasMode == OutfitCanvasMode.FREEFORM_COLLAGE,
          onClick = { onCanvasModeChange(OutfitCanvasMode.FREEFORM_COLLAGE) },
          label = { Text("Freeform Collage") },
          leadingIcon = {
            Icon(Icons.Default.DashboardCustomize, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("outfit_mode_collage_chip")
        )
        FilterChip(
          selected = showMannequin,
          onClick = { showMannequin = !showMannequin },
          label = { Text(if (showMannequin) "Mannequin: On" else "Mannequin: Off") },
          leadingIcon = {
            Icon(Icons.Default.AccessibilityNew, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("outfit_mannequin_toggle_chip")
        )

        if (onRequestAiSuggest != null) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = adaptivePlumAccent().copy(alpha = 0.14f),
            border = BorderStroke(1.dp, adaptivePlumAccent().copy(alpha = 0.38f)),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onRequestAiSuggest)
              .testTag("canvas_ai_suggest_btn")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = adaptivePlumAccent(),
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = "AI Auto-Assemble",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = adaptivePlumAccent()
              )
            }
          }
        }
      }

      // Color Harmony & Clean Laundry Readiness Banner
      if (placedItems.isNotEmpty()) {
        val allWearable = placedItems.all { it.isWearableNow }
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Text(
                text = "$harmonyBadge • $harmonyScore% Harmony",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = adaptiveForestAccent()
              )
              Text(
                text = "${placedItems.size} piece(s) worn • " +
                  if (allWearable) "All Clean & Ready" else "Includes item in wash/care",
                style = MaterialTheme.typography.bodySmall,
                color = if (allWearable) MaterialTheme.colorScheme.onSurfaceVariant else adaptiveTerracottaAccent()
              )
            }
            OutlinedButton(
              onClick = {
                onPlacementsChange(emptyList())
                selectedItemId = null
                activeTargetSlot = null
              },
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Text("Clear", style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }

      // Centered Portrait Human-Figure Dressing Stage Container (height-proportional across screen sizes)
      val metrics = rememberResponsiveMetrics()
      val stageHeight = if (compactStage) metrics.compactOutfitStageHeight else metrics.outfitStageHeight
      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 390.dp)
            .height(stageHeight)
            .onGloballyPositioned { coords ->
              stageRootBounds = coords.boundsInRoot()
            }
            .testTag(
              if (canvasMode == OutfitCanvasMode.HEAD_TO_TOE_SLOTS) {
                "outfit_head_to_toe_slots_board"
              } else {
                "outfit_freeform_collage_board"
              }
            ),
          shape = RoundedCornerShape(22.dp),
          border = BorderStroke(
            width = if (draggingTrayItem != null) 2.dp else 1.dp,
            color = if (draggingTrayItem != null) adaptivePlumAccent() else MaterialTheme.colorScheme.outlineVariant
          ),
          tonalElevation = 1.dp
        ) {
          BoxWithConstraints(
            modifier = Modifier
              .fillMaxSize()
              .clip(RoundedCornerShape(22.dp))
          ) {
            val boardWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val boardHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val density = LocalDensity.current

            // 1. Minimalist Full-Body Human Silhouette & Zone Guides Backdrop (optional)
            if (showMannequin) {
              MinimalistBodySilhouetteBackdrop(
                modifier = Modifier.fillMaxSize(),
                hoveredRole = if (canvasMode == OutfitCanvasMode.HEAD_TO_TOE_SLOTS) hoveredSlotRole else null,
                activeTargetRole = if (canvasMode == OutfitCanvasMode.HEAD_TO_TOE_SLOTS) activeTargetSlot else null,
                showZoneGuides = true
              )
            } else {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(MaterialTheme.colorScheme.surface)
              )
            }

            // 2. Invisible Vertical Anatomical Drop-Zone Hitboxes (Head -> Neck -> Torso -> Legs -> Feet + Hip Accessory)
            if (canvasMode == OutfitCanvasMode.HEAD_TO_TOE_SLOTS) {
              Column(
                modifier = Modifier
                  .fillMaxHeight()
                  .fillMaxWidth(0.68f)
                  .align(Alignment.Center)
              ) {
                // Head / Cap (top 18%)
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.18f)
                    .onGloballyPositioned { slotBoundsMap[OutfitSlotRole.HEAD_CAP] = it.boundsInRoot() }
                    .testTag("outfit_slot_head_cap")
                )
                // Neck / Scarf (12%)
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.12f)
                    .onGloballyPositioned { slotBoundsMap[OutfitSlotRole.NECK_SCARF] = it.boundsInRoot() }
                    .testTag("outfit_slot_neck_scarf")
                )
                // Torso / Top / Coat / Dress (26%)
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.26f)
                    .onGloballyPositioned { coords ->
                      val rect = coords.boundsInRoot()
                      slotBoundsMap[OutfitSlotRole.UPPER_TOP] = rect
                      slotBoundsMap[OutfitSlotRole.OUTER_LAYER] = rect
                      slotBoundsMap[OutfitSlotRole.FULL_DRESS] = rect
                    }
                    .testTag("outfit_slot_upper_top")
                )
                // Lower Body / Pants (26%)
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.26f)
                    .onGloballyPositioned { slotBoundsMap[OutfitSlotRole.LOWER_PANTS] = it.boundsInRoot() }
                    .testTag("outfit_slot_lower_pants")
                )
                // Feet / Shoes (18%)
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.18f)
                    .onGloballyPositioned { slotBoundsMap[OutfitSlotRole.FEET_SHOES] = it.boundsInRoot() }
                    .testTag("outfit_slot_feet_shoes")
                )
              }

              // Right-hip Accessory Drop Hitbox
              Box(
                modifier = Modifier
                  .align(Alignment.CenterEnd)
                  .fillMaxWidth(0.24f)
                  .fillMaxHeight(0.24f)
                  .offset(y = 14.dp)
                  .onGloballyPositioned { slotBoundsMap[OutfitSlotRole.ACCENT_ACCESSORY] = it.boundsInRoot() }
                  .testTag("outfit_slot_accent_accessory")
              )
            }

            // 3. Layered Transparent Garment Cutouts worn directly on the vertical human figure
            val sortedPlacements = remember(placements) {
              placements.sortedBy { it.zIndex }
            }

            sortedPlacements.forEach { placement ->
              val garment = itemsById[placement.itemId] ?: return@forEach
              val isSelected = selectedItemId == garment.id
              val spec = AiOutfitStylistEngine.anatomicalSpecFor(placement.slotRole)
              val boxWPx = (boardWidthPx * spec.widthFraction).coerceIn(48f, boardWidthPx * 0.72f)
              val boxHPx = (boardHeightPx * spec.heightFraction).coerceIn(40f, boardHeightPx * 0.56f)

              val centerX = (placement.normalizedX * boardWidthPx).coerceIn(
                boxWPx * 0.35f,
                boardWidthPx - boxWPx * 0.35f
              )
              val centerY = (placement.normalizedY * boardHeightPx).coerceIn(
                boxHPx * 0.35f,
                boardHeightPx - boxHPx * 0.35f
              )
              val offsetX = (centerX - boxWPx / 2f).roundToInt()
              val offsetY = (centerY - boxHPx / 2f).roundToInt()
              val boxWDp = with(density) { boxWPx.toDp() }
              val boxHDp = with(density) { boxHPx.toDp() }

              val dragModifier = if (canvasMode == OutfitCanvasMode.FREEFORM_COLLAGE) {
                Modifier.pointerInput(garment.id, boardWidthPx, boardHeightPx) {
                  detectDragGestures(
                    onDragStart = { selectedItemId = garment.id },
                    onDrag = { change, dragAmount ->
                      change.consume()
                      val latest = currentPlacements
                      val current = latest.firstOrNull { it.itemId == garment.id } ?: return@detectDragGestures
                      val nextX = (current.normalizedX + (dragAmount.x / boardWidthPx)).coerceIn(0.10f, 0.90f)
                      val nextY = (current.normalizedY + (dragAmount.y / boardHeightPx)).coerceIn(0.08f, 0.92f)
                      currentOnPlacementsChange(
                        latest.map {
                          if (it.itemId == garment.id) it.copy(normalizedX = nextX, normalizedY = nextY) else it
                        }
                      )
                    }
                  )
                }
              } else {
                Modifier
              }

              Box(
                modifier = Modifier
                  .offset { IntOffset(offsetX, offsetY) }
                  .size(width = boxWDp, height = boxHDp)
                  .graphicsLayer(
                    scaleX = placement.scale,
                    scaleY = placement.scale,
                    rotationZ = placement.rotationDegrees
                  )
                  .clip(RoundedCornerShape(12.dp))
                  .then(
                    if (isSelected) {
                      Modifier.border(
                        BorderStroke(1.8.dp, adaptiveForestAccent().copy(alpha = 0.85f)),
                        RoundedCornerShape(12.dp)
                      )
                    } else {
                      Modifier
                    }
                  )
                  .clickable { selectedItemId = if (selectedItemId == garment.id) null else garment.id }
                  .then(dragModifier),
                contentAlignment = Alignment.Center
              ) {
                TransparentGarmentCutoutImage(
                  item = garment,
                  modifier = Modifier.fillMaxSize()
                )
              }
            }

            // 4. Margin-Aligned Vertical Zone Pills (keeps center body silhouette completely unobstructed)
            if (canvasMode == OutfitCanvasMode.HEAD_TO_TOE_SLOTS) {
              val leftZoneRoles = listOf(
                OutfitSlotRole.HEAD_CAP,
                OutfitSlotRole.UPPER_TOP,
                OutfitSlotRole.LOWER_PANTS,
                OutfitSlotRole.FEET_SHOES
              )
              val rightZoneRoles = listOf(
                OutfitSlotRole.NECK_SCARF,
                OutfitSlotRole.OUTER_LAYER,
                OutfitSlotRole.FULL_DRESS,
                OutfitSlotRole.ACCENT_ACCESSORY
              )

              Column(
                modifier = Modifier
                  .align(Alignment.CenterStart)
                  .fillMaxHeight()
                  .padding(start = 8.dp, top = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
              ) {
                leftZoneRoles.forEach { role ->
                  val occupant = placements.firstOrNull { it.slotRole == role }?.let { itemsById[it.itemId] }
                  BodyZoneMarginPill(
                    role = role,
                    occupant = occupant,
                    isTarget = activeTargetSlot == role,
                    isHovered = hoveredSlotRole == role,
                    onClick = {
                      if (occupant != null && activeTargetSlot != role) {
                        selectedItemId = occupant.id
                        activeTargetSlot = role
                      } else {
                        activeTargetSlot = if (activeTargetSlot == role) null else role
                      }
                    }
                  )
                }
              }

              Column(
                modifier = Modifier
                  .align(Alignment.CenterEnd)
                  .fillMaxHeight()
                  .padding(end = 8.dp, top = 40.dp, bottom = 46.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
              ) {
                rightZoneRoles.forEach { role ->
                  val occupant = placements.firstOrNull { it.slotRole == role }?.let { itemsById[it.itemId] }
                  BodyZoneMarginPill(
                    role = role,
                    occupant = occupant,
                    isTarget = activeTargetSlot == role,
                    isHovered = hoveredSlotRole == role,
                    onClick = {
                      if (occupant != null && activeTargetSlot != role) {
                        selectedItemId = occupant.id
                        activeTargetSlot = role
                      } else {
                        activeTargetSlot = if (activeTargetSlot == role) null else role
                      }
                    }
                  )
                }
              }
            }

            // 5. Subtle Top Caption Pill guiding the user
            val currentHoveredSlot = hoveredSlotRole
            val currentTargetSlot = activeTargetSlot
            val stageHint = when {
              draggingTrayItem != null && currentHoveredSlot != null ->
                "Drop on ${currentHoveredSlot.shortLabel}"
              draggingTrayItem != null ->
                "Drop onto the figure to wear"
              currentTargetSlot != null ->
                "Tap a garment below for ${currentTargetSlot.shortLabel}"
              placements.isEmpty() ->
                "Hold & drag garments onto the figure"
              canvasMode == OutfitCanvasMode.FREEFORM_COLLAGE ->
                "Drag any garment freely • Tap to scale/rotate"
              else ->
                "Tap any piece to inspect • Drag new items to layer"
            }
            Surface(
              modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp),
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
              border = BorderStroke(
                1.dp,
                if (draggingTrayItem != null) adaptivePlumAccent().copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outlineVariant
              )
            ) {
              Text(
                text = stageHint,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (draggingTrayItem != null) adaptivePlumAccent() else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      // Selected Piece Inspector / Transform Controls Bar
      val selectedPlacement = selectedItemId?.let { id -> placements.firstOrNull { it.itemId == id } }
      val selectedGarment = selectedPlacement?.let { itemsById[it.itemId] }
      if (selectedGarment != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          if (canvasMode == OutfitCanvasMode.HEAD_TO_TOE_SLOTS) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = selectedGarment.name,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${selectedPlacement.slotRole.displayName} • ${selectedGarment.color} • ${selectedGarment.status.displayName}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              OutlinedButton(
                onClick = { removePlacedGarment(selectedGarment.id) },
                modifier = Modifier.heightIn(min = 48.dp)
              ) {
                Icon(
                  Icons.Default.Close,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Remove", color = MaterialTheme.colorScheme.error)
              }
            }
          } else {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Text(
                text = selectedGarment.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                  .widthIn(max = 110.dp)
                  .padding(end = 6.dp)
              )
              IconButton(
                onClick = {
                  updateSelectedPlacement {
                    it.copy(scale = (it.scale - 0.12f).coerceIn(0.55f, 1.75f))
                  }
                }
              ) {
                Icon(Icons.Default.ZoomOut, contentDescription = "Shrink Garment")
              }
              IconButton(
                onClick = {
                  updateSelectedPlacement {
                    it.copy(scale = (it.scale + 0.12f).coerceIn(0.55f, 1.75f))
                  }
                }
              ) {
                Icon(Icons.Default.ZoomIn, contentDescription = "Enlarge Garment")
              }
              IconButton(
                onClick = {
                  updateSelectedPlacement {
                    it.copy(rotationDegrees = it.rotationDegrees - 15f)
                  }
                }
              ) {
                Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "Rotate Left")
              }
              IconButton(
                onClick = {
                  updateSelectedPlacement {
                    it.copy(rotationDegrees = it.rotationDegrees + 15f)
                  }
                }
              ) {
                Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate Right")
              }
              IconButton(
                onClick = {
                  val maxZ = (placements.maxOfOrNull { it.zIndex } ?: 1) + 1
                  updateSelectedPlacement { it.copy(zIndex = maxZ) }
                }
              ) {
                Icon(Icons.Default.FlipToFront, contentDescription = "Bring Forward")
              }
              IconButton(
                onClick = {
                  val minZ = (placements.minOfOrNull { it.zIndex } ?: 1) - 1
                  updateSelectedPlacement { it.copy(zIndex = minZ) }
                }
              ) {
                Icon(Icons.Default.FlipToBack, contentDescription = "Send Backward")
              }
              IconButton(
                onClick = {
                  onPlacementsChange(
                    AiOutfitStylistEngine.buildPlacementsForItems(
                      placedItems,
                      OutfitCanvasMode.FREEFORM_COLLAGE
                    )
                  )
                }
              ) {
                Icon(Icons.Default.Refresh, contentDescription = "Re-Align to Person")
              }
              IconButton(
                onClick = { removePlacedGarment(selectedGarment.id) }
              ) {
                Icon(
                  Icons.Default.Close,
                  contentDescription = "Remove from Canvas",
                  tint = MaterialTheme.colorScheme.error
                )
              }
            }
          }
        }
      }

      // Closet Tray with Season & Category Filters + Hold-to-Drag / 1-Tap Snap
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              text = "Closet Tray",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold
            )
            val activeSlotHint = activeTargetSlot?.displayName
            Text(
              text = if (activeSlotHint != null) "Target: $activeSlotHint" else "Hold & drag to body, or tap to wear",
              style = MaterialTheme.typography.labelSmall,
              color = if (activeSlotHint != null) adaptiveForestAccent() else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          // Season Filter Row
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            FilterChip(
              selected = traySeasonFilter == null,
              onClick = { traySeasonFilter = null },
              label = { Text("All Seasons") }
            )
            listOf(
              WardrobeSeason.SPRING,
              WardrobeSeason.SUMMER,
              WardrobeSeason.AUTUMN,
              WardrobeSeason.WINTER
            ).forEach { season ->
              FilterChip(
                selected = traySeasonFilter == season,
                onClick = {
                  traySeasonFilter = if (traySeasonFilter == season) null else season
                },
                label = { Text(season.displayName) }
              )
            }
          }

          // Category Filter Row (Clothes/Tops, Caps, Scarfs, Pants, Dresses, Shoes, Outerwear, Accessories)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            FilterChip(
              selected = trayCategoryFilter == null,
              onClick = { trayCategoryFilter = null },
              label = { Text("All Items") }
            )
            listOf(
              WardrobeCategory.CAPS,
              WardrobeCategory.SCARFS,
              WardrobeCategory.TOPS,
              WardrobeCategory.OUTERWEAR,
              WardrobeCategory.DRESSES_SUITS,
              WardrobeCategory.BOTTOMS,
              WardrobeCategory.SHOES,
              WardrobeCategory.ACCESSORIES
            ).forEach { cat ->
              FilterChip(
                selected = trayCategoryFilter == cat,
                onClick = {
                  trayCategoryFilter = if (trayCategoryFilter == cat) null else cat
                },
                label = { Text(cat.shortLabel) }
              )
            }
          }

          val filteredTrayItems = remember(closetItems, traySeasonFilter, trayCategoryFilter) {
            val activeSeasonFilter = traySeasonFilter
            closetItems.filter { item ->
              val seasonMatch = activeSeasonFilter == null ||
                WardrobeBodyCareEngine.itemMatchesSeason(item, activeSeasonFilter)
              val catMatch = trayCategoryFilter == null || item.category == trayCategoryFilter
              seasonMatch && catMatch
            }
          }

          if (filteredTrayItems.isEmpty()) {
            Text(
              text = "No garments match this season/category filter.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 8.dp)
            )
          } else {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              items(filteredTrayItems, key = { it.id }) { item ->
                val isOnBoard = placements.any { it.itemId == item.id }
                var cardRootTopLeft by remember { mutableStateOf(Offset.Zero) }

                Surface(
                  modifier = Modifier
                    .width(98.dp)
                    .onGloballyPositioned { coords ->
                      cardRootTopLeft = coords.boundsInRoot().topLeft
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                      if (isOnBoard && activeTargetSlot == null) {
                        removePlacedGarment(item.id)
                      } else {
                        placeOrSnapGarment(item)
                      }
                    }
                    .pointerInput(item.id) {
                      detectDragGesturesAfterLongPress(
                        onDragStart = { localOffset ->
                          draggingTrayItem = item
                          dragRootPoint = cardRootTopLeft + localOffset
                        },
                        onDrag = { change, dragAmount ->
                          change.consume()
                          dragRootPoint += dragAmount
                          val rawHit = slotBoundsMap.entries
                            .firstOrNull { (_, rect) -> rect.contains(dragRootPoint) }
                            ?.key
                          hoveredSlotRole = if (rawHit != null) {
                            resolveDropRoleForItem(item, rawHit)
                          } else {
                            null
                          }
                        },
                        onDragCancel = {
                          draggingTrayItem = null
                          hoveredSlotRole = null
                        },
                        onDragEnd = {
                          val droppedItem = draggingTrayItem
                          if (droppedItem != null) {
                            if (currentCanvasMode == OutfitCanvasMode.HEAD_TO_TOE_SLOTS) {
                              val rawHit = slotBoundsMap.entries
                                .firstOrNull { (_, rect) -> rect.contains(dragRootPoint) }
                                ?.key
                              val resolvedRole = resolveDropRoleForItem(droppedItem, rawHit)
                              placeOrSnapGarment(droppedItem, explicitRole = resolvedRole)
                            } else {
                              val bounds = stageRootBounds
                              if (bounds != null && bounds.contains(dragRootPoint)) {
                                val fx = ((dragRootPoint.x - bounds.left) / bounds.width.coerceAtLeast(1f))
                                  .coerceIn(0.12f, 0.88f)
                                val fy = ((dragRootPoint.y - bounds.top) / bounds.height.coerceAtLeast(1f))
                                  .coerceIn(0.08f, 0.92f)
                                placeOrSnapGarment(droppedItem, explicitFraction = Offset(fx, fy))
                              } else {
                                placeOrSnapGarment(droppedItem)
                              }
                            }
                          }
                          draggingTrayItem = null
                          hoveredSlotRole = null
                        }
                      )
                    }
                    .testTag("tray_cutout_item_${item.id}"),
                  shape = RoundedCornerShape(14.dp),
                  color = if (isOnBoard) {
                    adaptiveForestAccent().copy(alpha = 0.14f)
                  } else {
                    MaterialTheme.colorScheme.surface
                  },
                  border = BorderStroke(
                    width = if (isOnBoard) 1.5.dp else 1.dp,
                    color = if (isOnBoard) adaptiveForestAccent() else MaterialTheme.colorScheme.outlineVariant
                  )
                ) {
                  Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Box(
                      modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
                      contentAlignment = Alignment.Center
                    ) {
                      TransparentGarmentCutoutImage(
                        item = item,
                        modifier = if (item.effectiveDisplayPhotoUri.isNotBlank()) {
                          Modifier.fillMaxSize()
                        } else {
                          Modifier
                            .fillMaxSize()
                            .padding(5.dp)
                        },
                        useFramedPhoto = false
                      )
                      if (isOnBoard) {
                        Box(
                          modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(adaptiveForestAccent()),
                          contentAlignment = Alignment.Center
                        ) {
                          Icon(
                            Icons.Default.Check,
                            contentDescription = "Worn on figure",
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                          )
                        }
                      }
                    }

                    Text(
                      text = item.name,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )

                    val statusTint = when (item.status) {
                      GarmentStatus.CLEAN -> adaptiveSageAccent()
                      GarmentStatus.WORN -> adaptiveHoneyAccent()
                      GarmentStatus.IN_WASH, GarmentStatus.NEEDS_REPAIR -> adaptiveTerracottaAccent()
                    }
                    Text(
                      text = "${item.category.shortLabel} • ${item.status.badgeLabel}",
                      style = MaterialTheme.typography.labelSmall,
                      color = statusTint,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // Live Unclipped Floating Transparent Cutout Ghost under finger while dragging from Closet Tray
    val activeDragItem = draggingTrayItem
    if (activeDragItem != null) {
      val ghostSizeDp = 92.dp
      val ghostHalfPx = with(LocalDensity.current) { (ghostSizeDp / 2).toPx() }
      val localOffset = dragRootPoint - containerRootTopLeft
      Surface(
        modifier = Modifier
          .offset {
            IntOffset(
              x = (localOffset.x - ghostHalfPx).roundToInt(),
              y = (localOffset.y - ghostHalfPx).roundToInt()
            )
          }
          .size(ghostSizeDp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        border = BorderStroke(2.dp, adaptivePlumAccent()),
        shadowElevation = 10.dp
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(if (activeDragItem.effectiveDisplayPhotoUri.isNotBlank()) 0.dp else 6.dp),
          contentAlignment = Alignment.Center
        ) {
          TransparentGarmentCutoutImage(
            item = activeDragItem,
            modifier = Modifier.fillMaxSize(),
            useFramedPhoto = false
          )
        }
      }
    }
  }
}

/**
 * Compact margin indicator pill aligned beside each anatomical body zone so users can target
 * or inspect Cap, Scarf, Top, Coat, Dress, Pants, Shoes, and Bag without obstructing the silhouette.
 */
@Composable
private fun BodyZoneMarginPill(
  role: OutfitSlotRole,
  occupant: WardrobeItem?,
  isTarget: Boolean,
  isHovered: Boolean,
  onClick: () -> Unit
) {
  val forestAccent = adaptiveForestAccent()
  val plumAccent = adaptivePlumAccent()
  val filled = occupant != null
  val borderColor = when {
    isHovered -> plumAccent
    isTarget -> forestAccent
    filled -> forestAccent.copy(alpha = 0.45f)
    else -> MaterialTheme.colorScheme.outlineVariant
  }
  val bgColor = when {
    isHovered -> plumAccent.copy(alpha = 0.18f)
    isTarget -> forestAccent.copy(alpha = 0.16f)
    filled -> MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
  }

  Surface(
    modifier = Modifier
      .heightIn(min = 34.dp)
      .clip(RoundedCornerShape(999.dp))
      .clickable(onClick = onClick)
      .testTag("body_zone_pill_${role.name.lowercase()}"),
    shape = RoundedCornerShape(999.dp),
    color = bgColor,
    border = BorderStroke(if (isHovered || isTarget) 1.5.dp else 1.dp, borderColor)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Icon(
        imageVector = if (filled) Icons.Default.Check else Icons.Default.Add,
        contentDescription = null,
        tint = if (isHovered) plumAccent else if (filled || isTarget) forestAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(12.dp)
      )
      Text(
        text = role.shortLabel,
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = 10.sp,
          fontWeight = if (filled || isTarget || isHovered) FontWeight.Bold else FontWeight.Medium
        ),
        color = if (isHovered) plumAccent else if (filled || isTarget) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
      )
    }
  }
}
