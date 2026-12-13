package com.example.familyos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.AllergySentinel
import com.example.familyos.domain.RecipeMediaPipeline
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.MeasurementSystemPreference
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipePhotoSource
import com.example.familyos.ui.components.AllergyAlertBanner
import com.example.familyos.ui.components.MeasurementSystemSwitcherBar
import com.example.familyos.ui.components.OwnershipLockBadge
import com.example.familyos.ui.components.PrintableRecipeCardDialog
import com.example.familyos.ui.components.PrintableRecipeCardView
import com.example.familyos.ui.components.QuickMeasurementConverterDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeDetailScreen(
  recipe: Recipe,
  familyMembers: List<FamilyMember>,
  measurementSystem: MeasurementSystemPreference = MeasurementSystemPreference.IMPERIAL,
  onSelectMeasurementSystem: (MeasurementSystemPreference) -> Unit = {},
  onBack: () -> Unit,
  onStartCooking: (Recipe) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onDeleteRecipe: (String) -> Unit,
  onSaveRecipe: (Recipe) -> Unit = {},
  isUpdatingRecipePhoto: Boolean = false,
  onGenerateAiDishPhoto: ((Recipe) -> Unit)? = null,
  onPickRecipePhotoUri: ((Recipe, android.net.Uri) -> Unit)? = null,
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  modifier: Modifier = Modifier
) {
  var scaledServings by remember { mutableIntStateOf(recipe.servings) }
  var showPrintCardDialog by remember { mutableStateOf(false) }
  var initialPrintPreviewMode by remember { mutableIntStateOf(0) }
  var showCardDesignerDialog by remember { mutableStateOf(false) }
  var converterSeed by remember { mutableStateOf<Triple<Double, String, String>?>(null) }
  var currentRecipe by remember(recipe) { mutableStateOf(recipe) }
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      onPickRecipePhotoUri?.invoke(currentRecipe, uri)
    }
  }
  val servingRatio = if (currentRecipe.servings > 0) scaledServings.toDouble() / currentRecipe.servings else 1.0
  val allergyConflict = AllergySentinel.checkRecipe(currentRecipe, familyMembers)
  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()
  val canEditRecipe = actorGovernance.canEdit(
    space = com.example.familyos.model.GovernanceSpace.KITCHEN,
    createdByUid = currentRecipe.createdByUid,
    createdByMemberId = currentRecipe.createdByMemberId,
    createdByName = currentRecipe.createdByName
  )
  val canDeleteRecipe = actorGovernance.canDelete(
    space = com.example.familyos.model.GovernanceSpace.KITCHEN,
    createdByUid = currentRecipe.createdByUid,
    createdByMemberId = currentRecipe.createdByMemberId,
    createdByName = currentRecipe.createdByName
  )

  converterSeed?.let { (amt, unit, name) ->
    QuickMeasurementConverterDialog(
      activeSystem = measurementSystem,
      initialAmount = amt,
      initialUnit = unit,
      initialIngredientName = name,
      onSelectActiveSystem = onSelectMeasurementSystem,
      onDismiss = { converterSeed = null }
    )
  }

  if (showCardDesignerDialog) {
    com.example.familyos.ui.components.MealBoardCardDesignerDialog(
      recipe = currentRecipe,
      initialStyle = currentRecipe.cardStyle,
      onDismiss = { showCardDesignerDialog = false },
      onSaveStyle = { newStyle ->
        val updated = currentRecipe.copy(cardStyle = newStyle)
        currentRecipe = updated
        onSaveRecipe(updated)
        showCardDesignerDialog = false
      }
    )
  }

  Scaffold(
    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    topBar = {
      com.example.familyos.ui.components.SanctuarySubScreenTopBar(
        title = currentRecipe.category.displayName,
        subtitle = "${currentRecipe.prepTimeMinutes + currentRecipe.cookTimeMinutes} min • ${currentRecipe.servings} servings",
        onBack = onBack,
        backTestTag = "detail_back_button",
        trailingContent = {
          if (actorGovernance.canExportAndPrint()) {
            IconButton(
              onClick = { showPrintCardDialog = true },
              modifier = Modifier.testTag("detail_print_card_button")
            ) {
              Icon(
                imageVector = Icons.Default.Print,
                contentDescription = "Print Board Card",
                tint = MaterialTheme.colorScheme.primary
              )
            }
          }
          if (canEditRecipe) {
            IconButton(onClick = { onToggleFavorite(currentRecipe.id) }) {
              Icon(
                imageVector = if (currentRecipe.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (currentRecipe.isFavorite) com.example.ui.theme.SanctuaryTerracotta else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          if (canDeleteRecipe) {
            IconButton(
              onClick = {
                onDeleteRecipe(currentRecipe.id)
                onBack()
              },
              modifier = Modifier.testTag("detail_delete_recipe_button")
            ) {
              Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      )
    },
    bottomBar = {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = metrics.horizontalPadding, vertical = 12.dp),
          contentAlignment = Alignment.Center
        ) {
          Button(
            onClick = { onStartCooking(currentRecipe) },
            modifier = Modifier
              .widthIn(max = metrics.maxScreenContentWidth)
              .fillMaxWidth()
              .height(52.dp)
              .testTag("start_cooking_button"),
            shape = RoundedCornerShape(14.dp)
          ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Start Cooking Mode (${currentRecipe.cookTimeMinutes} min)",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .then(com.example.familyos.ui.components.responsiveScreenContainerModifier()),
        verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
        contentPadding = PaddingValues(top = metrics.verticalPadding, bottom = metrics.bottomStandardSafePadding)
      ) {
      item {
        Spacer(modifier = Modifier.height(2.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(metrics.heroBannerHeight)
            .clip(RoundedCornerShape(16.dp))
        ) {
          com.example.familyos.ui.components.RecipePhoto(
            title = currentRecipe.title,
            photoUri = currentRecipe.photoUri,
            recipeId = currentRecipe.id,
            photoFileName = currentRecipe.photoFileName,
            photoSource = currentRecipe.photoSource,
            syncedPhotoData = currentRecipe.syncedPhotoData,
            modifier = Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            categoryBadge = currentRecipe.category.displayName,
            quantityText = "${currentRecipe.prepTimeMinutes + currentRecipe.cookTimeMinutes} min • ${currentRecipe.servings} srv • ${currentRecipe.calories} kcal",
            subtitleText = currentRecipe.description
          )
          val sourceBadge = RecipePhotoSource.displayLabel(currentRecipe.photoSource)
          if (sourceBadge.isNotBlank()) {
            Box(
              modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xCC0F172A))
                .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
              Text(
                text = sourceBadge,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = Color.White,
                  fontWeight = FontWeight.Bold
                )
              )
            }
          }
          if (isUpdatingRecipePhoto) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(Color(0x99000000)),
              contentAlignment = Alignment.Center
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  strokeWidth = 2.5.dp,
                  color = Color.White
                )
                Text(
                  text = "Updating exact dish photo...",
                  style = MaterialTheme.typography.labelMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                  )
                )
              }
            }
          }
        }
        val displayPhotoName = currentRecipe.photoFileName.ifBlank {
          if (currentRecipe.photoUri.isNotBlank()) {
            RecipeMediaPipeline.buildRecipePhotoFileName(currentRecipe.title, currentRecipe.id)
          } else ""
        }
        if (displayPhotoName.isNotBlank() || (canEditRecipe && (onGenerateAiDishPhoto != null || onPickRecipePhotoUri != null))) {
          Spacer(modifier = Modifier.height(8.dp))
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            if (displayPhotoName.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                  )
                  Text(
                    text = displayPhotoName,
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
            if (canEditRecipe && actorGovernance.canUseAiAssistant() && onGenerateAiDishPhoto != null) {
              OutlinedButton(
                onClick = { onGenerateAiDishPhoto.invoke(currentRecipe) },
                enabled = !isUpdatingRecipePhoto,
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("btn_detail_generate_ai_photo"),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
              ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (currentRecipe.photoSource == RecipePhotoSource.AI_GENERATED) "Refresh AI Photo" else "AI Dish Photo",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            if (canEditRecipe && onPickRecipePhotoUri != null) {
              OutlinedButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                enabled = !isUpdatingRecipePhoto,
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("btn_detail_pick_photo"),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
              ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Change Photo",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = currentRecipe.title,
          style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
        )
        if (!canEditRecipe || !canDeleteRecipe) {
          Spacer(modifier = Modifier.height(6.dp))
          OwnershipLockBadge(
            createdByName = currentRecipe.createdByName,
            canEditOrDelete = canEditRecipe && canDeleteRecipe,
            canEdit = canEditRecipe,
            canDelete = canDeleteRecipe
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = currentRecipe.description,
          style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
      }

      // Allergy conflict banner
      if (allergyConflict.hasConflict) {
        item {
          AllergyAlertBanner(message = allergyConflict.details)
        }
      }

      // Metadata summary card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
          ) {
            MetaItem(label = "Prep", value = "${currentRecipe.prepTimeMinutes}m")
            MetaItem(label = "Cook", value = "${currentRecipe.cookTimeMinutes}m")
            MetaItem(label = "Est. Cost", value = UnitConverter.formatPrice((currentRecipe.estimatedCostCents * servingRatio).toInt()))
            MetaItem(label = "Difficulty", value = currentRecipe.difficulty)
          }
        }
      }

      // Serving Scaler
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Ingredients",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = "Quantities auto-scaled for your household",
              style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .clip(RoundedCornerShape(20.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(horizontal = 4.dp, vertical = 2.dp)
          ) {
            IconButton(
              onClick = { if (scaledServings > 1) scaledServings-- },
              modifier = Modifier.size(32.dp)
            ) {
              Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
            }
            Text(
              text = "$scaledServings servings",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              modifier = Modifier.padding(horizontal = 6.dp)
            )
            IconButton(
              onClick = { if (scaledServings < 16) scaledServings++ },
              modifier = Modifier.size(32.dp)
            ) {
              Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      // Measurement System Quick Switcher Bar
      item {
        MeasurementSystemSwitcherBar(
          activeSystem = measurementSystem,
          onSelectSystem = onSelectMeasurementSystem,
          onOpenConverter = {
            val firstIng = currentRecipe.ingredients.firstOrNull()
            converterSeed = if (firstIng != null) {
              Triple(firstIng.amount * servingRatio, firstIng.unit, firstIng.name)
            } else {
              Triple(1.0, "cup", "All-Purpose Flour")
            }
          }
        )
      }

      // Ingredients List (auto-converted to active measurement system; tap any row to compare all 5 systems)
      itemsIndexed(currentRecipe.ingredients) { index, ing ->
        val scaledAmount = ing.amount * servingRatio
        val converted = UnitConverter.convertForMeasurementSystem(
          amount = scaledAmount,
          unit = ing.unit,
          targetSystem = measurementSystem,
          ingredientName = ing.name
        )
        val originalLabel = "${UnitConverter.formatQuantity(scaledAmount)} ${ing.unit}".trim()
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable {
              converterSeed = Triple(scaledAmount, ing.unit, ing.name)
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("recipe_ingredient_row_$index"),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = ing.name,
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            )
            if (ing.notes.isNotBlank()) {
              Text(
                text = ing.notes,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = converted.formatted,
              style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
              )
            )
            if (converted.isConverted && converted.formatted != originalLabel) {
              Text(
                text = "orig: $originalLabel",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
          }
        }
      }

      // Step-by-Step Instructions
      item {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Instructions",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )
      }

      itemsIndexed(currentRecipe.instructions) { index, step ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp)
        ) {
          Box(
            modifier = Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "${index + 1}",
              style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold
              )
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = step,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
          )
        }
      }

      // Nutrition Facts Panel
      item {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Estimated Nutrition (per serving)",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
          FlowRow(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            NutriPill(label = "Calories", value = "${currentRecipe.calories} kcal")
            NutriPill(label = "Protein", value = "${currentRecipe.proteinGrams}g")
            NutriPill(label = "Carbs", value = "${currentRecipe.carbsGrams}g")
            NutriPill(label = "Fat", value = "${currentRecipe.fatGrams}g")
            NutriPill(label = "Fiber", value = "${currentRecipe.fiberGrams}g")
          }
        }
        Text(
          text = "*Estimated home culinary calculation; not verified clinical nutrition data.",
          style = MaterialTheme.typography.labelSmall.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant
          ),
          modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )
      }

      // Printable Kitchen Board Card Template Section
      item {
        Spacer(modifier = Modifier.height(8.dp))
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "Printable Recipe Card & Book Page",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = "Print 1 Card (47.6 × 47.6 mm) or 1 Illustrated Recipe Page with Photo • Theme: ${currentRecipe.cardStyle.preset.displayName}",
              style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            if (canEditRecipe) {
              Button(
                onClick = { showCardDesignerDialog = true },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = com.example.familyos.ui.components.CardStylePaletteHelper.parseComposeColor(
                    currentRecipe.cardStyle.resolveColors(currentRecipe.category).primaryBgHex
                  )
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_detail_card_designer")
              ) {
                Text("Edit Design & Color", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
            if (actorGovernance.canExportAndPrint()) {
              OutlinedButton(
                onClick = {
                  initialPrintPreviewMode = 0
                  showPrintCardDialog = true
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("open_print_studio_btn")
              ) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Print 1 Card", fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
              OutlinedButton(
                onClick = {
                  initialPrintPreviewMode = 2
                  showPrintCardDialog = true
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_detail_print_one_page")
              ) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Print 1 Page", fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        PrintableRecipeCardView(
          recipe = currentRecipe,
          monogram = currentRecipe.cardStyle.monogram,
          fillInDetails = true,
          customNote = currentRecipe.notes,
          onScanRecipeQr = {
            initialPrintPreviewMode = 0
            showPrintCardDialog = true
          },
          onScanInstructionsQr = { onStartCooking(currentRecipe) }
        )
        Spacer(modifier = Modifier.height(24.dp))
      }
      }
    }

    if (showPrintCardDialog) {
      PrintableRecipeCardDialog(
        initialRecipe = currentRecipe,
        allRecipes = listOf(currentRecipe),
        onDismiss = { showPrintCardDialog = false },
        onOpenRecipeOverview = { showPrintCardDialog = false },
        onStartCookingInstructions = { rec ->
          showPrintCardDialog = false
          onStartCooking(rec)
        },
        onSaveRecipeCardStyle = { updatedRec, _ ->
          if (canEditRecipe) {
            currentRecipe = updatedRec
            onSaveRecipe(updatedRec)
          }
        },
        initialPreviewMode = initialPrintPreviewMode
      )
    }
  }
}

@Composable
fun MetaItem(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
    )
  }
}

@Composable
fun NutriPill(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    )
  }
}
