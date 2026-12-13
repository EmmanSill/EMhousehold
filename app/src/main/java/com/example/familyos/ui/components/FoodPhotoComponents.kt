package com.example.familyos.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.familyos.domain.FoodPhotoProvider
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.StorageLocation
import kotlin.math.abs

@Composable
fun RecipePhoto(
  title: String,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
  categoryBadge: String = "Recipe Cookbook",
  quantityText: String = "",
  subtitleText: String = "",
  enableFullScreenOnClick: Boolean = true,
  photoUri: String = "",
  recipeId: String = "",
  photoFileName: String = "",
  photoSource: String = "",
  syncedPhotoData: String = "",
  contentDescription: String? = null,
  onUpdatePhotoUri: ((String) -> Unit)? = null
) {
  val context = LocalContext.current
  val overrideKey = if (recipeId.isNotBlank()) "recipe_id:$recipeId" else "recipe:$title"
  val customOverride = FoodPhotoProvider.getCustomOverride(overrideKey)
    ?: FoodPhotoProvider.getCustomOverride("recipe:$title")

  // Resolve exact recipe photo: local file://, materialized syncedPhotoData, or remote https://
  val resolvedExactUri = remember(photoUri, syncedPhotoData, photoFileName, recipeId, title) {
    val cleanUri = photoUri.trim()
    when {
      cleanUri.startsWith("file://") -> {
        val path = android.net.Uri.parse(cleanUri).path
        if (!path.isNullOrBlank() && java.io.File(path).exists() && java.io.File(path).length() > 0L) {
          cleanUri
        } else if (syncedPhotoData.isNotBlank()) {
          com.example.familyos.domain.RecipeMediaPipeline.materializeSyncedPhotoIfNeeded(
            context = context,
            recipe = com.example.familyos.model.Recipe(
              id = recipeId.ifBlank { title },
              title = title,
              description = "",
              category = com.example.familyos.model.RecipeCategory.DINNER,
              prepTimeMinutes = 0,
              cookTimeMinutes = 0,
              servings = 1,
              photoUri = cleanUri,
              photoFileName = photoFileName,
              photoSource = photoSource,
              syncedPhotoData = syncedPhotoData
            )
          ).photoUri
        } else {
          ""
        }
      }
      cleanUri.isNotBlank() -> cleanUri
      syncedPhotoData.isNotBlank() -> {
        com.example.familyos.domain.RecipeMediaPipeline.materializeSyncedPhotoIfNeeded(
          context = context,
          recipe = com.example.familyos.model.Recipe(
            id = recipeId.ifBlank { title },
            title = title,
            description = "",
            category = com.example.familyos.model.RecipeCategory.DINNER,
            prepTimeMinutes = 0,
            cookTimeMinutes = 0,
            servings = 1,
            photoUri = "",
            photoFileName = photoFileName,
            photoSource = photoSource,
            syncedPhotoData = syncedPhotoData
          )
        ).photoUri
      }
      else -> ""
    }
  }

  val localDrawable = if (resolvedExactUri.isBlank() && customOverride.isNullOrBlank()) {
    FoodPhotoProvider.getRecipeDrawableRes(title)
  } else {
    null
  }

  val primaryModel: Any = when {
    !customOverride.isNullOrBlank() -> customOverride
    resolvedExactUri.isNotBlank() -> {
      if (resolvedExactUri.startsWith("file://")) {
        val path = android.net.Uri.parse(resolvedExactUri).path
        if (!path.isNullOrBlank()) java.io.File(path) else resolvedExactUri
      } else {
        resolvedExactUri
      }
    }
    localDrawable != null -> localDrawable
    else -> FoodPhotoProvider.getFoodPhotoUrl(title)
  }

  val cacheBusterKey = remember(primaryModel, syncedPhotoData) {
    if (primaryModel is java.io.File && primaryModel.exists()) {
      "${primaryModel.absolutePath}:${primaryModel.lastModified()}:${primaryModel.length()}"
    } else {
      "${primaryModel}_${syncedPhotoData.length}"
    }
  }

  var showFullScreen by remember { mutableStateOf(false) }

  val clickModifier = if (enableFullScreenOnClick) {
    Modifier
      .clickable { showFullScreen = true }
      .testTag("recipe_photo_${title.take(18).lowercase().replace(" ", "_")}")
  } else {
    Modifier
  }

  val resolvedDescription = contentDescription ?: "$title photo (Tap for full screen)"

  Box(modifier = modifier.then(clickModifier)) {
    if (primaryModel is Int) {
      Image(
        painter = painterResource(id = primaryModel),
        contentDescription = resolvedDescription,
        modifier = Modifier.fillMaxSize(),
        contentScale = contentScale
      )
    } else {
      AsyncImage(
        model = ImageRequest.Builder(context)
          .data(primaryModel)
          .memoryCacheKey(cacheBusterKey)
          .diskCacheKey(cacheBusterKey)
          .crossfade(true)
          .build(),
        contentDescription = resolvedDescription,
        modifier = Modifier.fillMaxSize(),
        contentScale = contentScale
      )
    }

    if (enableFullScreenOnClick) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(6.dp)
          .size(22.dp)
          .clip(CircleShape)
          .background(Color(0xB80F172A)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.OpenInFull,
          contentDescription = "Expand Full Screen",
          tint = Color.White,
          modifier = Modifier.size(12.dp)
        )
      }
    }
  }

  if (showFullScreen) {
    val sourceLabel = com.example.familyos.model.RecipePhotoSource.displayLabel(photoSource)
    val fileMeta = buildString {
      if (photoFileName.isNotBlank()) append(photoFileName)
      if (sourceLabel.isNotBlank()) {
        if (isNotEmpty()) append(" • ")
        append(sourceLabel)
      }
    }
    FullScreenImageViewerDialog(
      title = title,
      categoryLabel = categoryBadge,
      quantityText = quantityText,
      locationLabel = fileMeta,
      subtitleText = subtitleText,
      itemImageModel = FoodPhotoProvider.toHighResPhotoModel(primaryModel),
      shelfImageModel = null,
      initialTab = 0,
      onUpdateItemPhotoUri = { newUri ->
        FoodPhotoProvider.setCustomOverride(overrideKey, newUri)
        onUpdatePhotoUri?.invoke(newUri)
      },
      onUpdateLocationPhotoUri = null,
      onDismiss = { showFullScreen = false }
    )
  }
}

@Composable
fun FoodItemThumbnail(
  name: String,
  category: InventoryCategory = InventoryCategory.PANTRY,
  customPhotoUri: String = "",
  size: Dp = 48.dp,
  shapeRadius: Dp = 10.dp,
  modifier: Modifier = Modifier,
  quantityText: String = "",
  location: StorageLocation? = null,
  subLocation: String = "",
  customLocationPhotoUri: String = "",
  subtitleText: String = "",
  enableFullScreenOnClick: Boolean = true,
  onUpdateItemPhotoUri: ((String) -> Unit)? = null,
  onUpdateLocationPhotoUri: ((String) -> Unit)? = null
) {
  val context = LocalContext.current
  val runtimeItemOverride = FoodPhotoProvider.getCustomOverride("item:$name")
  val runtimeShelfOverride = location?.let { FoodPhotoProvider.getCustomOverride("shelf:${it.name}:$subLocation:$name") }

  val effectiveItemUri = when {
    customPhotoUri.isNotBlank() -> customPhotoUri
    !runtimeItemOverride.isNullOrBlank() -> runtimeItemOverride
    else -> ""
  }
  val effectiveLocationUri = when {
    customLocationPhotoUri.isNotBlank() -> customLocationPhotoUri
    !runtimeShelfOverride.isNullOrBlank() -> runtimeShelfOverride
    else -> ""
  }

  val dataModel: Any = if (effectiveItemUri.isNotBlank()) {
    effectiveItemUri
  } else {
    FoodPhotoProvider.getRecipeDrawableRes(name)
      ?: FoodPhotoProvider.getFoodPhotoUrl(name, category)
  }

  val shelfModel: Any? = when {
    effectiveLocationUri.isNotBlank() -> effectiveLocationUri
    location != null -> FoodPhotoProvider.DRAWABLE_GROCERY_PANTRY
    subLocation.isNotBlank() -> FoodPhotoProvider.DRAWABLE_GROCERY_PANTRY
    else -> null
  }

  val locationCaption = buildString {
    if (location != null) {
      append(location.displayName)
      if (subLocation.isNotBlank()) {
        append(" • ")
        append(subLocation)
      }
    } else if (subLocation.isNotBlank()) {
      append(subLocation)
    }
  }

  var showFullScreen by remember { mutableStateOf(false) }

  val clickMod = if (enableFullScreenOnClick) {
    Modifier
      .clickable { showFullScreen = true }
      .testTag("food_thumbnail_${name.take(18).lowercase().replace(" ", "_")}")
  } else {
    Modifier
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(shapeRadius))
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .then(clickMod),
    contentAlignment = Alignment.Center
  ) {
    AsyncImage(
      model = ImageRequest.Builder(context)
        .data(dataModel)
        .crossfade(true)
        .build(),
      contentDescription = "$name photo (Tap for full screen)",
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Crop
    )

    if (enableFullScreenOnClick && size >= 34.dp) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(2.dp)
          .size(14.dp)
          .clip(CircleShape)
          .background(Color(0xB00F172A)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.OpenInFull,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(8.dp)
        )
      }
    }
  }

  if (showFullScreen) {
    FullScreenImageViewerDialog(
      title = name,
      categoryLabel = category.displayName,
      quantityText = quantityText,
      locationLabel = locationCaption,
      subtitleText = subtitleText,
      itemImageModel = FoodPhotoProvider.toHighResPhotoModel(dataModel),
      shelfImageModel = shelfModel?.let { FoodPhotoProvider.toHighResPhotoModel(it) },
      initialTab = 0,
      onUpdateItemPhotoUri = { newUri ->
        FoodPhotoProvider.setCustomOverride("item:$name", newUri)
        onUpdateItemPhotoUri?.invoke(newUri)
      },
      onUpdateLocationPhotoUri = if (shelfModel != null) {
        { newShelfUri ->
          if (location != null) {
            FoodPhotoProvider.setCustomOverride("shelf:${location.name}:$subLocation:$name", newShelfUri)
          }
          onUpdateLocationPhotoUri?.invoke(newShelfUri)
        }
      } else null,
      onDismiss = { showFullScreen = false }
    )
  }
}

@Composable
fun StorageLocationThumbnail(
  location: StorageLocation,
  subLocation: String = "",
  customLocationPhotoUri: String = "",
  size: Dp = 44.dp,
  shapeRadius: Dp = 8.dp,
  modifier: Modifier = Modifier,
  itemName: String = "",
  itemCategory: InventoryCategory = InventoryCategory.PANTRY,
  customItemPhotoUri: String = "",
  quantityText: String = "",
  enableFullScreenOnClick: Boolean = true,
  onUpdateLocationPhotoUri: ((String) -> Unit)? = null,
  onUpdateItemPhotoUri: ((String) -> Unit)? = null
) {
  val context = LocalContext.current
  val zoneBadgeColor = when (location) {
    StorageLocation.REFRIGERATOR -> Color(0xFF0284C7)
    StorageLocation.FREEZER -> Color(0xFF2563EB)
    StorageLocation.PANTRY -> Color(0xFF059669)
    StorageLocation.SPICE_RACK -> Color(0xFFD97706)
  }

  val runtimeShelfOverride = FoodPhotoProvider.getCustomOverride("shelf:${location.name}:$subLocation:$itemName")
  val runtimeItemOverride = if (itemName.isNotBlank()) FoodPhotoProvider.getCustomOverride("item:$itemName") else null

  val effectiveLocationUri = when {
    customLocationPhotoUri.isNotBlank() -> customLocationPhotoUri
    !runtimeShelfOverride.isNullOrBlank() -> runtimeShelfOverride
    else -> ""
  }

  val effectiveItemUri = when {
    customItemPhotoUri.isNotBlank() -> customItemPhotoUri
    !runtimeItemOverride.isNullOrBlank() -> runtimeItemOverride
    else -> ""
  }

  val shelfModel: Any = if (effectiveLocationUri.isNotBlank()) {
    effectiveLocationUri
  } else {
    FoodPhotoProvider.DRAWABLE_GROCERY_PANTRY
  }

  val itemModel: Any = if (itemName.isNotBlank()) {
    if (effectiveItemUri.isNotBlank()) {
      effectiveItemUri
    } else {
      FoodPhotoProvider.getRecipeDrawableRes(itemName)
        ?: FoodPhotoProvider.getFoodPhotoUrl(itemName, itemCategory)
    }
  } else {
    shelfModel
  }

  val locationCaption = buildString {
    append(location.displayName)
    if (subLocation.isNotBlank()) {
      append(" • ")
      append(subLocation)
    }
  }

  var showFullScreen by remember { mutableStateOf(false) }

  val clickMod = if (enableFullScreenOnClick) {
    Modifier
      .clickable { showFullScreen = true }
      .testTag("shelf_thumbnail_${location.name.lowercase()}_${itemName.take(12).lowercase().replace(" ", "_")}")
  } else {
    Modifier
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(shapeRadius))
      .border(1.dp, zoneBadgeColor.copy(alpha = 0.6f), RoundedCornerShape(shapeRadius))
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .then(clickMod),
    contentAlignment = Alignment.Center
  ) {
    if (effectiveLocationUri.isNotBlank()) {
      AsyncImage(
        model = ImageRequest.Builder(context)
          .data(effectiveLocationUri)
          .crossfade(true)
          .build(),
        contentDescription = "${location.displayName} $subLocation photo (Tap for full screen)",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
      )
    } else {
      Image(
        painter = painterResource(id = FoodPhotoProvider.DRAWABLE_GROCERY_PANTRY),
        contentDescription = "${location.displayName} photo (Tap for full screen)",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
      )
    }

    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .background(zoneBadgeColor.copy(alpha = 0.88f))
        .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
      Text(
        text = location.displayName.take(6).uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
          color = Color.White,
          fontSize = 7.sp,
          fontWeight = FontWeight.ExtraBold
        ),
        maxLines = 1
      )
    }
  }

  if (showFullScreen) {
    FullScreenImageViewerDialog(
      title = itemName.ifBlank { location.displayName },
      categoryLabel = if (itemName.isNotBlank()) itemCategory.displayName else "Storage Zone",
      quantityText = quantityText,
      locationLabel = locationCaption,
      subtitleText = if (subLocation.isNotBlank()) "Stored at: $subLocation" else "Zone: ${location.displayName}",
      itemImageModel = FoodPhotoProvider.toHighResPhotoModel(itemModel),
      shelfImageModel = FoodPhotoProvider.toHighResPhotoModel(shelfModel),
      initialTab = if (itemName.isNotBlank()) 1 else 0,
      onUpdateItemPhotoUri = if (itemName.isNotBlank()) {
        { newUri ->
          FoodPhotoProvider.setCustomOverride("item:$itemName", newUri)
          onUpdateItemPhotoUri?.invoke(newUri)
        }
      } else {
        { newUri ->
          FoodPhotoProvider.setCustomOverride("shelf:${location.name}:$subLocation:$itemName", newUri)
          onUpdateLocationPhotoUri?.invoke(newUri)
        }
      },
      onUpdateLocationPhotoUri = { newShelfUri ->
        FoodPhotoProvider.setCustomOverride("shelf:${location.name}:$subLocation:$itemName", newShelfUri)
        onUpdateLocationPhotoUri?.invoke(newShelfUri)
      },
      onDismiss = { showFullScreen = false }
    )
  }
}

/**
 * Full-Screen Lightbox Image Viewer Dialog with:
 * - Pinch-to-zoom (1.0x to 4.0x), double-tap zoom (1.0x <-> 2.5x), and bounded 2D pan
 * - Explicit Zoom In / Zoom Out / Reset 1x pill buttons for one-handed or emulator accessibility
 * - Segmented toggle and horizontal swipe between Item Photo and Shelf Location Photo
 * - Rich bottom caption sheet (Title, Category, Quantity/Time/Calories, Shelf Location)
 * - Direct photo update/replacement via zero-permission Android Photo Picker (ActivityResultContracts.PickVisualMedia)
 */
@Composable
fun FullScreenImageViewerDialog(
  title: String,
  categoryLabel: String = "",
  quantityText: String = "",
  locationLabel: String = "",
  subtitleText: String = "",
  itemImageModel: Any,
  shelfImageModel: Any? = null,
  initialTab: Int = 0,
  onUpdateItemPhotoUri: ((String) -> Unit)? = null,
  onUpdateLocationPhotoUri: ((String) -> Unit)? = null,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val hasShelfTab = shelfImageModel != null
  var activeTab by remember(initialTab, hasShelfTab) {
    mutableIntStateOf(if (hasShelfTab) initialTab.coerceIn(0, 1) else 0)
  }

  var currentItemModel by remember(itemImageModel) { mutableStateOf(itemImageModel) }
  var currentShelfModel by remember(shelfImageModel) { mutableStateOf(shelfImageModel) }
  var statusFeedback by remember { mutableStateOf<String?>(null) }

  var scale by remember(activeTab) { mutableFloatStateOf(1f) }
  var offset by remember(activeTab) { mutableStateOf(Offset.Zero) }
  var containerSize by remember { mutableStateOf(IntSize.Zero) }

  val itemPhotoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      val savedUri = FoodPhotoProvider.copyPickerUriToInternalStorage(context, uri, "fullscreen_item")
      if (savedUri.isNotBlank()) {
        currentItemModel = savedUri
        onUpdateItemPhotoUri?.invoke(savedUri)
        statusFeedback = "Updated item photo!"
      }
    }
  }

  val shelfPhotoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      val savedUri = FoodPhotoProvider.copyPickerUriToInternalStorage(context, uri, "fullscreen_shelf")
      if (savedUri.isNotBlank()) {
        currentShelfModel = savedUri
        onUpdateLocationPhotoUri?.invoke(savedUri)
        statusFeedback = "Updated shelf location photo!"
      }
    }
  }

  val shelfModel = currentShelfModel
  val displayedModel: Any = if (activeTab == 1 && shelfModel != null) {
    shelfModel
  } else {
    currentItemModel
  }

  SafeAreaDialogHost(
    onDismissRequest = onDismiss,
    dismissOnBackPress = true,
    dismissOnClickOutside = false,
    backdropColor = Color(0xF5090D16),
    contentAlignment = Alignment.TopCenter,
    modifier = Modifier.testTag("fullscreen_image_viewer_dialog")
  ) {
    val isCompactHeight = maxHeight < 620.dp
    val isVeryShortHeight = maxHeight < 480.dp
    val outerHorizontalPad = if (maxWidth < 360.dp) 10.dp else 12.dp

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(
          horizontal = outerHorizontalPad,
          vertical = if (isCompactHeight) 6.dp else 10.dp
        ),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // 1. Compact Top Controls Header: Item/Shelf Toggle, Zoom Bar & Close Button
      Column(
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (hasShelfTab) {
            // Segmented Toggle Pill: Item Photo vs Shelf Location Photo
            Row(
              modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xD91E293B))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                .padding(3.dp),
              horizontalArrangement = Arrangement.spacedBy(3.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              val itemSelected = activeTab == 0
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(20.dp))
                  .background(if (itemSelected) Color(0xFF059669) else Color.Transparent)
                  .clickable {
                    activeTab = 0
                    scale = 1f
                    offset = Offset.Zero
                  }
                  .padding(horizontal = 11.dp, vertical = 8.dp)
                  .testTag("fullscreen_tab_item_photo")
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Item Photo",
                    style = MaterialTheme.typography.labelMedium.copy(
                      color = Color.White,
                      fontWeight = if (itemSelected) FontWeight.ExtraBold else FontWeight.Medium,
                      fontSize = 11.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              val shelfSelected = activeTab == 1
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(20.dp))
                  .background(if (shelfSelected) Color(0xFF0284C7) else Color.Transparent)
                  .clickable {
                    activeTab = 1
                    scale = 1f
                    offset = Offset.Zero
                  }
                  .padding(horizontal = 11.dp, vertical = 8.dp)
                  .testTag("fullscreen_tab_shelf_photo")
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Shelf Photo",
                    style = MaterialTheme.typography.labelMedium.copy(
                      color = Color.White,
                      fontWeight = if (shelfSelected) FontWeight.ExtraBold else FontWeight.Medium,
                      fontSize = 11.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          } else {
            // Single Photo Mode Badge
            Box(
              modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xD91E293B))
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                .padding(horizontal = 11.dp, vertical = 7.dp)
            ) {
              Text(
                text = "Pinch or Double-Tap to Zoom",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = Color.White.copy(alpha = 0.9f),
                  fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          Spacer(modifier = Modifier.width(8.dp))

          // Close Button (48.dp touch target)
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(Color(0xD91E293B))
              .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
              .testTag("btn_close_fullscreen_image")
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close Full Screen View",
              tint = Color.White
            )
          }
        }

        // Quick Zoom Pill Bar (- / 1.0x / + / Reset)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(24.dp))
              .background(Color(0xCC1E293B))
              .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
          ) {
            IconButton(
              onClick = {
                scale = (scale - 0.5f).coerceAtLeast(1f)
                if (scale <= 1.02f) offset = Offset.Zero
              },
              modifier = Modifier
                .size(44.dp)
                .testTag("btn_fullscreen_zoom_out")
            ) {
              Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = "Zoom Out",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
              )
            }
            Text(
              text = "${String.format(java.util.Locale.US, "%.1f", scale)}x",
              style = MaterialTheme.typography.labelMedium.copy(
                color = Color(0xFFF5A623),
                fontWeight = FontWeight.ExtraBold
              )
            )
            IconButton(
              onClick = {
                scale = (scale + 0.5f).coerceAtMost(4f)
              },
              modifier = Modifier
                .size(44.dp)
                .testTag("btn_fullscreen_zoom_in")
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Zoom In",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
              )
            }
            if (scale > 1.05f) {
              Text(
                text = "Reset 1x",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = Color.White,
                  fontWeight = FontWeight.Bold
                ),
                modifier = Modifier
                  .clip(RoundedCornerShape(14.dp))
                  .background(Color.White.copy(alpha = 0.16f))
                  .clickable {
                    scale = 1f
                    offset = Offset.Zero
                  }
                  .padding(horizontal = 10.dp, vertical = 6.dp)
                  .testTag("btn_fullscreen_zoom_reset")
              )
            }
          }

          if (hasShelfTab && !isVeryShortHeight) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (activeTab == 0) "Swipe left for Shelf →" else "← Swipe right for Item",
              style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 10.sp
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      // 2. Flex-Fitted Interactive Image Viewport (guaranteed never to push bottom buttons off screen)
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(vertical = if (isCompactHeight) 6.dp else 10.dp)
          .clipToBounds()
          .onSizeChanged { containerSize = it }
          .pointerInput(activeTab, hasShelfTab) {
            detectTapGestures(
              onDoubleTap = {
                if (scale > 1.15f) {
                  scale = 1f
                  offset = Offset.Zero
                } else {
                  scale = 2.5f
                }
              }
            )
          }
          .pointerInput(activeTab, hasShelfTab) {
            detectTransformGestures { _, pan, zoom, _ ->
              val newScale = (scale * zoom).coerceIn(1f, 4f)
              if (newScale <= 1.04f && zoom == 1f && hasShelfTab && abs(pan.x) > 42f && abs(pan.x) > abs(pan.y) * 1.5f) {
                if (pan.x < 0 && activeTab == 0) {
                  activeTab = 1
                  scale = 1f
                  offset = Offset.Zero
                } else if (pan.x > 0 && activeTab == 1) {
                  activeTab = 0
                  scale = 1f
                  offset = Offset.Zero
                }
              } else {
                scale = newScale
                if (scale > 1.01f) {
                  val maxX = (containerSize.width * (scale - 1f)) / 2f
                  val maxY = (containerSize.height * (scale - 1f)) / 2f
                  offset = Offset(
                    x = (offset.x + pan.x).coerceIn(-maxX.coerceAtLeast(0f), maxX.coerceAtLeast(0f)),
                    y = (offset.y + pan.y).coerceIn(-maxY.coerceAtLeast(0f), maxY.coerceAtLeast(0f))
                  )
                } else {
                  offset = Offset.Zero
                }
              }
            }
          },
        contentAlignment = Alignment.Center
      ) {
        if (displayedModel is Int) {
          Image(
            painter = painterResource(id = displayedModel),
            contentDescription = "$title full screen image",
            modifier = Modifier
              .fillMaxSize()
              .graphicsLayer(
                scaleX = scale,
                scaleY = scale,
                translationX = offset.x,
                translationY = offset.y
              ),
            contentScale = ContentScale.Fit
          )
        } else {
          val localFileMissing = remember(displayedModel) {
            val raw = displayedModel as? String ?: return@remember false
            if (raw.startsWith("file://")) {
              val path = android.net.Uri.parse(raw).path
              path.isNullOrBlank() || !java.io.File(path).exists()
            } else {
              false
            }
          }
          var photoLoadError by remember(displayedModel) { mutableStateOf(localFileMissing) }
          var photoLoading by remember(displayedModel) { mutableStateOf(!localFileMissing) }

          if (!localFileMissing) {
            AsyncImage(
              model = ImageRequest.Builder(context)
                .data(displayedModel)
                .crossfade(true)
                .build(),
              contentDescription = "$title full screen image",
              onLoading = {
                photoLoading = true
                photoLoadError = false
              },
              onSuccess = {
                photoLoading = false
                photoLoadError = false
              },
              onError = {
                photoLoading = false
                photoLoadError = true
              },
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                  scaleX = scale,
                  scaleY = scale,
                  translationX = offset.x,
                  translationY = offset.y
                ),
              contentScale = ContentScale.Fit
            )
          }

          if (photoLoading && !photoLoadError) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.5.dp,
              modifier = Modifier.size(34.dp)
            )
          } else if (photoLoadError) {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = Color(0xCC1E293B),
              border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.BrokenImage,
                  contentDescription = null,
                  tint = Color.White.copy(alpha = 0.85f),
                  modifier = Modifier.size(36.dp)
                )
                Text(
                  text = "Photo unavailable on this device",
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "The image may be offline or stored on another family member's device.",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.72f),
                  textAlign = TextAlign.Center
                )
              }
            }
          }
        }
      }

      // 3. Always-Visible Bottom Metadata Caption & Action Buttons Sheet (strictly above nav bar)
      Surface(
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xEB111827),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(
              horizontal = if (isCompactHeight) 12.dp else 14.dp,
              vertical = if (isCompactHeight) 10.dp else 12.dp
            ),
          verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                  color = Color.White,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = if (isCompactHeight) 14.sp else 16.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              if (subtitleText.isNotBlank() && !isVeryShortHeight) {
                Text(
                  text = subtitleText,
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.5.sp
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }

            if (quantityText.isNotBlank()) {
              Spacer(modifier = Modifier.width(8.dp))
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(10.dp))
                  .background(Color(0xFF059669).copy(alpha = 0.25f))
                  .border(1.dp, Color(0xFF10B981).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                  .padding(horizontal = 9.dp, vertical = 4.dp)
              ) {
                Text(
                  text = quantityText,
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFF6EE7B7),
                    fontWeight = FontWeight.ExtraBold
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }

          // Badges Row: Category + Shelf Location Caption
          if ((categoryLabel.isNotBlank() || locationLabel.isNotBlank()) && !isVeryShortHeight) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (categoryLabel.isNotBlank()) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                  Text(
                    text = categoryLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = Color(0xFFF5A623),
                      fontWeight = FontWeight.Bold,
                      fontSize = 10.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              if (locationLabel.isNotBlank()) {
                Box(
                  modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0284C7).copy(alpha = 0.24f))
                    .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                  Text(
                    text = "📍 $locationLabel",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = Color(0xFFBAE6FD),
                      fontWeight = FontWeight.Bold,
                      fontSize = 10.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }

          if (!statusFeedback.isNullOrBlank()) {
            Text(
              text = "✓ $statusFeedback",
              style = MaterialTheme.typography.labelSmall.copy(
                color = Color(0xFF34D399),
                fontWeight = FontWeight.Bold
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          // Quick Action Row: Replace / Update Photo + Done Button (always fully visible)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            val isEditingShelf = activeTab == 1 && hasShelfTab && onUpdateLocationPhotoUri != null
            Button(
              onClick = {
                if (isEditingShelf) {
                  shelfPhotoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                } else {
                  itemPhotoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                }
              },
              modifier = Modifier
                .weight(1.25f)
                .heightIn(min = 48.dp)
                .testTag("btn_fullscreen_replace_photo"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (isEditingShelf) Color(0xFF0284C7) else Color(0xFF059669)
              ),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
              Icon(
                imageVector = Icons.Default.PhotoLibrary,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (isEditingShelf) "Update Shelf Photo" else "Update Photo",
                style = MaterialTheme.typography.labelLarge.copy(
                  color = Color.White,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 12.5.sp
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
              )
            }

            OutlinedButton(
              onClick = onDismiss,
              modifier = Modifier
                .weight(0.75f)
                .heightIn(min = 48.dp)
                .testTag("btn_fullscreen_done"),
              shape = RoundedCornerShape(12.dp),
              border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
              Text(
                text = "Done",
                style = MaterialTheme.typography.labelLarge.copy(
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.5.sp
                ),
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
}
