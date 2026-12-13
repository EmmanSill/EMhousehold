package com.example.familyos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.AllergySentinel
import com.example.familyos.domain.RecipeCardPrinter
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.MealBoardCardStyle
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.UiDesignEdition
import android.net.Uri
import com.example.familyos.ui.RecipeImportExtractionUiState
import com.example.familyos.ui.components.AdaptiveGridChunkRow
import com.example.familyos.ui.components.FilterChip
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.familyos.ui.components.OwnershipLockBadge
import com.example.familyos.ui.components.PrintableRecipeCardDialog
import com.example.familyos.ui.components.QrBoardScannerDialog
import com.example.familyos.ui.components.RecipePhoto
import com.example.familyos.ui.components.UniversalRecipeImporterDialog
import com.example.ui.theme.LocalUiDesignEdition
import com.example.ui.theme.RoseAllergy

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeLibraryScreen(
  recipes: List<Recipe>,
  familyMembers: List<FamilyMember>,
  searchQuery: String,
  selectedCategory: RecipeCategory?,
  onSearchChange: (String) -> Unit,
  onCategorySelect: (RecipeCategory?) -> Unit,
  onRecipeClick: (Recipe) -> Unit,
  onStartCooking: (Recipe) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onOpenNewRecipe: () -> Unit,
  onSaveRecipe: ((Recipe) -> Unit)? = null,
  onScanQrPayload: ((String) -> Unit)? = null,
  inventoryItems: List<InventoryItem> = emptyList(),
  defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle(),
  openImporterOnStartTab: Int? = null,
  onConsumedImporterTrigger: () -> Unit = {},
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  extractionState: RecipeImportExtractionUiState = RecipeImportExtractionUiState.Idle,
  onExtractPdfUri: ((Uri) -> Unit)? = null,
  onImportSamsungFood: ((String) -> Unit)? = null,
  onRetryExtraction: (() -> Unit)? = null,
  onClearExtractionState: (() -> Unit)? = null,
  onSaveMultipleRecipes: ((List<Recipe>) -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val designEdition = LocalUiDesignEdition.current
  val isMinimalist = designEdition == UiDesignEdition.MINIMALIST

  var onlyFavorites by remember { mutableStateOf(false) }
  var printStudioRecipe by remember { mutableStateOf<Recipe?>(null) }
  var showQrScannerDialog by remember { mutableStateOf(false) }
  var importerInitialTab by remember { mutableIntStateOf(0) }
  var showUniversalImporterDialog by remember { mutableStateOf(false) }

  LaunchedEffect(openImporterOnStartTab) {
    if (openImporterOnStartTab != null) {
      importerInitialTab = openImporterOnStartTab
      showUniversalImporterDialog = true
      onConsumedImporterTrigger()
    }
  }

  val filteredRecipes = recipes.filter { recipe ->
    val matchesSearch = searchQuery.isBlank() ||
      recipe.title.contains(searchQuery, ignoreCase = true) ||
      recipe.description.contains(searchQuery, ignoreCase = true) ||
      recipe.ingredients.any { it.name.contains(searchQuery, ignoreCase = true) }

    val matchesCategory = selectedCategory == null || recipe.category == selectedCategory
    val matchesFav = !onlyFavorites || recipe.isFavorite

    matchesSearch && matchesCategory && matchesFav
  }

  var showImporterBanner by remember { mutableStateOf(true) }
  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()
  val canCreateKitchen = actorGovernance.canCreate(GovernanceSpace.KITCHEN)

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .then(com.example.familyos.ui.components.responsiveScreenContainerModifier()),
      verticalArrangement = Arrangement.spacedBy(if (isMinimalist) metrics.itemSpacing else metrics.sectionSpacing),
      contentPadding = PaddingValues(top = metrics.verticalPadding, bottom = metrics.bottomFabSafePadding)
    ) {
      // 1. Compact Search Bar + Quick Collapse/Expand Studio Toggle (Scrolls away when browsing recipes)
      item(key = "cookbook_search_and_filters") {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .border(
                  1.dp,
                  MaterialTheme.colorScheme.outlineVariant,
                  RoundedCornerShape(12.dp)
                )
                .padding(start = 12.dp, end = if (searchQuery.isNotBlank()) 2.dp else 12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
              ) {
                if (searchQuery.isEmpty()) {
                  Text(
                    text = "Search recipes or ingredients...",
                    style = MaterialTheme.typography.bodySmall.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                BasicTextField(
                  value = searchQuery,
                  onValueChange = onSearchChange,
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                  ),
                  cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recipe_search_input")
                )
              }
              if (searchQuery.isNotBlank()) {
                IconButton(
                  onClick = { onSearchChange("") },
                  modifier = Modifier.testTag("recipe_search_clear_button")
                ) {
                  Icon(
                    Icons.Default.Clear,
                    contentDescription = "Clear search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            }

            // Compact toggle pill to collapse/expand the Importer & Print bar manually as well
            Box(
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  if (showImporterBanner) com.example.ui.theme.moodHeroSurface()
                  else MaterialTheme.colorScheme.surfaceVariant
                )
                .clickable { showImporterBanner = !showImporterBanner }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("cookbook_toggle_tools_button"),
              contentAlignment = Alignment.Center
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Default.QrCodeScanner,
                  contentDescription = "Toggle Importer & Print Studio",
                  tint = if (showImporterBanner) com.example.ui.theme.moodHeroAccent() else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (showImporterBanner) "Hide Tools" else "Import/Print",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = if (showImporterBanner) com.example.ui.theme.moodHeroInk() else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }

          // 2. Category Filter Chips
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            item {
              val isSel = selectedCategory == null && !onlyFavorites
              FilterChip(
                label = "All (${recipes.size})",
                selected = isSel,
                onClick = {
                  onCategorySelect(null)
                  onlyFavorites = false
                }
              )
            }
            item {
              FilterChip(
                label = "❤️ Favorites",
                selected = onlyFavorites,
                onClick = { onlyFavorites = !onlyFavorites }
              )
            }
            items(RecipeCategory.values()) { cat ->
              val isSel = selectedCategory == cat && !onlyFavorites
              FilterChip(
                label = cat.displayName,
                selected = isSel,
                onClick = {
                  onCategorySelect(if (isSel) null else cat)
                  onlyFavorites = false
                }
              )
            }
          }
        }
      }

      // 2.5 Universal Recipe Importer (QR, YouTube, Web, AI, Text) & 47.6mm Print Studio Bar
      // Placed inside LazyColumn so it automatically drops back / scrolls out of view when scrolling recipes!
      if (showImporterBanner) {
        item(key = "cookbook_importer_and_print_studio") {
          if (isMinimalist) {
            // Minimalist View: Clean, distraction-free single-row action strip
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
              ) {
                if (canCreateKitchen) {
                  item {
                    FilterChip(
                      label = "📄 PDF (AI)",
                      selected = false,
                      onClick = {
                        importerInitialTab = 0
                        showUniversalImporterDialog = true
                      }
                    )
                  }
                  item {
                    FilterChip(
                      label = "📲 Samsung Food",
                      selected = false,
                      onClick = {
                        importerInitialTab = 1
                        showUniversalImporterDialog = true
                      }
                    )
                  }
                  item {
                    FilterChip(
                      label = "📷 Scan QR Card",
                      selected = false,
                      onClick = {
                        importerInitialTab = 2
                        showUniversalImporterDialog = true
                      }
                    )
                  }
                  item {
                    FilterChip(
                      label = "🎥 YouTube / Web",
                      selected = false,
                      onClick = {
                        importerInitialTab = 3
                        showUniversalImporterDialog = true
                      }
                    )
                  }
                  item {
                    FilterChip(
                      label = "📋 Paste Text",
                      selected = false,
                      onClick = {
                        importerInitialTab = 4
                        showUniversalImporterDialog = true
                      }
                    )
                  }
                }
                item {
                  FilterChip(
                    label = "🖨️ 47.6mm Cards",
                    selected = false,
                    onClick = {
                      printStudioRecipe = filteredRecipes.firstOrNull() ?: recipes.firstOrNull()
                    }
                  )
                }
              }
            }
          } else {
            // Premium Editorial View: Sleek, compact Botanical Teal & Saffron Gold Importer + A4 Print Studio Card
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, com.example.ui.theme.moodHeroAccent().copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.moodHeroSurface())
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Recipe Importer & Board Card Studio",
                      style = MaterialTheme.typography.titleSmall.copy(
                        color = com.example.ui.theme.moodHeroInk(),
                        fontWeight = FontWeight.Bold
                      ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = "PDF (AI) • Samsung Food • QR Cards • Web • Notes",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = com.example.ui.theme.moodHeroAccentSoft().copy(alpha = 0.85f)
                      ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }

                  IconButton(
                    onClick = { showQrScannerDialog = true },
                    modifier = Modifier
                      .clip(RoundedCornerShape(12.dp))
                      .background(Color.White.copy(alpha = 0.14f))
                      .size(44.dp)
                      .testTag("btn_open_qr_board_scanner")
                  ) {
                    Icon(
                      Icons.Default.QrCodeScanner,
                      contentDescription = "Scan Board QR",
                      tint = com.example.ui.theme.moodHeroAccent(),
                      modifier = Modifier.size(20.dp)
                    )
                  }
                }

                // 5 Quick Import Pills: PDF (AI), Samsung Food, QR Card, YouTube/Website, Paste Text
                if (canCreateKitchen) {
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val importButtons = listOf(
                      Triple(0, "PDF (AI)", "btn_import_pdf_ai"),
                      Triple(1, "Samsung Food", "btn_import_samsung_food"),
                      Triple(2, "Scan QR", "btn_import_qr_card"),
                      Triple(3, "YouTube / Web", "btn_import_youtube_web"),
                      Triple(4, "Paste Text", "btn_import_paste_text")
                    )
                    items(importButtons, key = { it.first }) { (tabIdx, label, tag) ->
                      Box(
                        modifier = Modifier
                          .heightIn(min = 38.dp)
                          .clip(RoundedCornerShape(10.dp))
                          .background(Color.White.copy(alpha = 0.1f))
                          .border(1.dp, com.example.ui.theme.moodHeroAccent().copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                          .clickable {
                            importerInitialTab = tabIdx
                            showUniversalImporterDialog = true
                          }
                          .padding(horizontal = 12.dp, vertical = 8.dp)
                          .testTag(tag),
                        contentAlignment = Alignment.Center
                      ) {
                        Text(
                          text = label,
                          style = MaterialTheme.typography.labelSmall.copy(
                            color = com.example.ui.theme.moodHeroInk(),
                            fontWeight = FontWeight.SemiBold
                          ),
                          maxLines = 1
                        )
                      }
                    }
                  }
                } else {
                  Text(
                    text = actorGovernance.explainCreateLockReason(GovernanceSpace.KITCHEN),
                    style = MaterialTheme.typography.labelSmall,
                    color = com.example.ui.theme.moodHeroAccentSoft()
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Button(
                    onClick = {
                      printStudioRecipe = filteredRecipes.firstOrNull() ?: recipes.firstOrNull()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.moodHeroAccent()),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .testTag("btn_open_board_card_template")
                  ) {
                    Icon(
                      Icons.Default.Print,
                      contentDescription = null,
                      tint = com.example.ui.theme.moodHeroOnAccent(),
                      modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (metrics.isCompactNarrow) "Card / Page" else "Print Card / Page",
                      style = MaterialTheme.typography.labelMedium.copy(
                        color = com.example.ui.theme.moodHeroOnAccent(),
                        fontWeight = FontWeight.Bold
                      ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }

                  Button(
                    onClick = {
                      RecipeCardPrinter.printWholeRecipeBookPdf(
                        context = context,
                        recipes = recipes,
                        monogram = "E&M"
                      )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.surface,
                      contentColor = MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 42.dp)
                      .testTag("btn_print_recipe_book_pdf")
                  ) {
                    Icon(
                      Icons.Default.Print,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (metrics.isCompactNarrow) "Book PDF" else "Recipe Book PDF",
                      style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                      ),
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

      // 3. Recipe Cards List (Minimalist vs. Premium Editorial Layout)
      if (filteredRecipes.isEmpty()) {
        item(key = "empty_recipes_state") {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 48.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "No matching recipes found",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Import from PDF (AI), Samsung Food, QR, YouTube, or Website above.",
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
          }
        }
      } else {
        val recipeColumns = if (metrics.gridColumns >= 2) 2 else 1
        val recipeRows = filteredRecipes.chunked(recipeColumns)
        items(recipeRows, key = { row -> row.joinToString("_") { it.id } }) { rowRecipes ->
          AdaptiveGridChunkRow(
            itemsInRow = rowRecipes,
            columns = recipeColumns,
            horizontalSpacing = metrics.itemSpacing
          ) { recipe ->
            val conflict = AllergySentinel.checkRecipe(recipe, familyMembers)
            val canEditOrDelete = actorGovernance.canEditOrDelete(
              createdByUid = recipe.createdByUid,
              createdByMemberId = recipe.createdByMemberId,
              createdByName = recipe.createdByName
            )

            if (isMinimalist) {
              // MINIMALIST VIEW: Crisp Nordic typographic card with subtle hairline border
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surface)
                  .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                  .clickable { onRecipeClick(recipe) }
                  .padding(12.dp)
                  .testTag("recipe_card_${recipe.id}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                RecipePhoto(
                  title = recipe.title,
                  photoUri = recipe.photoUri,
                  recipeId = recipe.id,
                  photoFileName = recipe.photoFileName,
                  photoSource = recipe.photoSource,
                  syncedPhotoData = recipe.syncedPhotoData,
                  modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(10.dp)),
                  contentScale = ContentScale.Crop,
                  categoryBadge = recipe.category.displayName,
                  quantityText = "${recipe.prepTimeMinutes + recipe.cookTimeMinutes} min • ${recipe.servings} srv • ${recipe.calories} kcal",
                  subtitleText = recipe.description
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = recipe.title,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false)
                    )
                    if (conflict.hasConflict) {
                      Spacer(modifier = Modifier.width(6.dp))
                      Icon(
                        Icons.Default.Warning,
                        contentDescription = "Allergy Conflict",
                        tint = RoseAllergy,
                        modifier = Modifier.size(14.dp)
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "${recipe.category.displayName} • ${recipe.prepTimeMinutes + recipe.cookTimeMinutes} min • ${recipe.servings} serv • ${recipe.calories} kcal",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  if (recipe.tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = recipe.tags.take(3).joinToString(" • "),
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                      ),
                      maxLines = 1
                    )
                  }
                  if (!canEditOrDelete) {
                    Spacer(modifier = Modifier.height(4.dp))
                    OwnershipLockBadge(
                      createdByName = recipe.createdByName,
                      canEditOrDelete = false
                    )
                  }
                }

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                  IconButton(
                    onClick = { printStudioRecipe = recipe },
                    modifier = Modifier
                      .size(44.dp)
                      .testTag("print_card_btn_${recipe.id}")
                  ) {
                    Icon(
                      Icons.Default.Print,
                      contentDescription = "47.6mm QR Card",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp)
                    )
                  }
                  IconButton(
                    onClick = { onStartCooking(recipe) },
                    modifier = Modifier.size(44.dp)
                  ) {
                    Icon(
                      Icons.Default.PlayArrow,
                      contentDescription = "Cook",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(22.dp)
                    )
                  }
                }
              }
            } else {
              // PREMIUM EDITORIAL VIEW: Full Culinary Magazine Card with Photo Banner & Rich Badges
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onRecipeClick(recipe) }
                  .testTag("recipe_card_${recipe.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
              ) {
                Column {
                  Box {
                    RecipePhoto(
                      title = recipe.title,
                      photoUri = recipe.photoUri,
                      recipeId = recipe.id,
                      photoFileName = recipe.photoFileName,
                      photoSource = recipe.photoSource,
                      syncedPhotoData = recipe.syncedPhotoData,
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(metrics.cardMediaHeight),
                      contentScale = ContentScale.Crop,
                      categoryBadge = recipe.category.displayName,
                      quantityText = "${recipe.prepTimeMinutes + recipe.cookTimeMinutes} min • ${recipe.servings} srv • ${recipe.calories} kcal",
                      subtitleText = recipe.description
                    )
                    // Category & Source Badge Overlay on Photo
                    Row(
                      modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Box(
                        modifier = Modifier
                          .clip(RoundedCornerShape(10.dp))
                          .background(com.example.ui.theme.moodHeroSurface().copy(alpha = 0.88f))
                          .padding(horizontal = 9.dp, vertical = 4.dp)
                      ) {
                        Text(
                          text = recipe.category.displayName,
                          style = MaterialTheme.typography.labelSmall.copy(
                            color = com.example.ui.theme.moodHeroAccent(),
                            fontWeight = FontWeight.Bold
                          )
                        )
                      }
                    }
                  }

                  Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.Top
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = recipe.title,
                          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                          text = recipe.description,
                          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                      if (canEditOrDelete) {
                        IconButton(
                          onClick = { onToggleFavorite(recipe.id) },
                          modifier = Modifier.size(32.dp)
                        ) {
                          Icon(
                            imageVector = if (recipe.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (recipe.isFavorite) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant
                          )
                        }
                      } else {
                        OwnershipLockBadge(
                          createdByName = recipe.createdByName,
                          canEditOrDelete = false
                        )
                      }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Stats row (wraps safely in 2-column grid and narrow screens)
                    FlowRow(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                      verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          Icons.Default.Timer,
                          contentDescription = null,
                          modifier = Modifier.size(14.dp),
                          tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                          text = "${recipe.prepTimeMinutes + recipe.cookTimeMinutes} min",
                          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                      }

                      Text(
                        text = "${recipe.servings} servings",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                      )

                      Text(
                        text = UnitConverter.formatPrice(recipe.estimatedCostCents),
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.primary
                        )
                      )

                      Text(
                        text = "${recipe.calories} kcal",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                      )
                    }

                    // Allergy alert badge if conflict
                    if (conflict.hasConflict) {
                      Spacer(modifier = Modifier.height(8.dp))
                      Row(
                        modifier = Modifier
                          .clip(RoundedCornerShape(8.dp))
                          .background(RoseAllergy.copy(alpha = 0.15f))
                          .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Icon(
                          Icons.Default.Warning,
                          contentDescription = null,
                          tint = RoseAllergy,
                          modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = "Allergy conflict: ${conflict.allergensFound.joinToString()} (${conflict.conflictingMemberNames.joinToString()})",
                          style = MaterialTheme.typography.labelSmall.copy(
                            color = RoseAllergy,
                            fontWeight = FontWeight.Bold
                          ),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }

                    // Tags row + Print Card & Start Cook Buttons
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                      ) {
                        items(recipe.tags) { tag ->
                          Box(
                            modifier = Modifier
                              .clip(RoundedCornerShape(8.dp))
                              .background(MaterialTheme.colorScheme.surfaceVariant)
                              .padding(horizontal = 8.dp, vertical = 4.dp)
                          ) {
                            Text(
                              text = tag,
                              style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                              )
                            )
                          }
                        }
                      }

                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                          onClick = { printStudioRecipe = recipe },
                          modifier = Modifier
                            .clip(CircleShape)
                            .background(com.example.ui.theme.moodHeroSurface())
                            .size(44.dp)
                            .testTag("print_card_btn_${recipe.id}")
                        ) {
                          Icon(
                            Icons.Default.Print,
                            contentDescription = "Printable Board Card",
                            tint = com.example.ui.theme.moodHeroInk(),
                            modifier = Modifier.size(18.dp)
                          )
                        }

                        IconButton(
                          onClick = { onStartCooking(recipe) },
                          modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .size(36.dp)
                        ) {
                          Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Start Cook Mode",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                          )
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
      }

    // FAB to Add Recipe manually (only when Kitchen creation is enabled)
    if (canCreateKitchen) {
      FloatingActionButton(
        onClick = onOpenNewRecipe,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("fab_add_recipe"),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add Recipe")
      }
    }

    // Universal Multi-Source Recipe Importer Studio Modal (PDF AI, Samsung Food, QR, YouTube, Web, Text)
    if (showUniversalImporterDialog) {
      UniversalRecipeImporterDialog(
        existingRecipes = recipes,
        familyMembers = familyMembers,
        inventoryItems = inventoryItems,
        defaultCardStyle = defaultCardStyle,
        initialTabIndex = importerInitialTab,
        extractionState = extractionState,
        onExtractPdfUri = onExtractPdfUri,
        onImportSamsungFood = onImportSamsungFood,
        onRetryExtraction = onRetryExtraction,
        onClearExtractionState = onClearExtractionState,
        onSaveMultipleRecipes = { extractedList ->
          onSaveMultipleRecipes?.invoke(extractedList)
          showUniversalImporterDialog = false
        },
        canCreateKitchen = canCreateKitchen,
        onDismiss = { showUniversalImporterDialog = false },
        onSaveRecipeOnly = { importedRecipe ->
          onSaveRecipe?.invoke(importedRecipe)
          showUniversalImporterDialog = false
          onRecipeClick(importedRecipe)
        },
        onSaveAndOpenQrCardStudio = { importedRecipe ->
          onSaveRecipe?.invoke(importedRecipe)
          showUniversalImporterDialog = false
          printStudioRecipe = importedRecipe
        }
      )
    }

    // Printable Board Recipe Card Studio Modal (47.6 x 47.6 mm with Dual QR Codes)
    printStudioRecipe?.let { studioRecipe ->
      PrintableRecipeCardDialog(
        initialRecipe = studioRecipe,
        allRecipes = (recipes + studioRecipe).distinctBy { it.id },
        onDismiss = { printStudioRecipe = null },
        onOpenRecipeOverview = { rec ->
          printStudioRecipe = null
          onRecipeClick(rec)
        },
        onStartCookingInstructions = { rec ->
          printStudioRecipe = null
          onStartCooking(rec)
        },
        onSaveRecipeCardStyle = { updatedRecipe, _ ->
          printStudioRecipe = updatedRecipe
          onSaveRecipe?.invoke(updatedRecipe)
        }
      )
    }

    // Kitchen Board QR Scanner Modal
    if (showQrScannerDialog) {
      QrBoardScannerDialog(
        recipes = recipes,
        onDismiss = { showQrScannerDialog = false },
        onSelectRecipeOverview = { rec ->
          showQrScannerDialog = false
          onRecipeClick(rec)
        },
        onSelectCookingInstructions = { rec ->
          showQrScannerDialog = false
          onStartCooking(rec)
        },
        onOpenPrintStudio = { rec ->
          showQrScannerDialog = false
          printStudioRecipe = rec
        },
        onScanRawPayload = onScanQrPayload
      )
    }
  }
}
