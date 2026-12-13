package com.example.familyos.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.AllergySentinel
import com.example.familyos.domain.PdfRecipeExtractionResult
import com.example.familyos.domain.RecipeCardPrinter
import com.example.familyos.domain.RecipeImportEngine
import com.example.familyos.domain.RecipeMediaPipeline
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.MealBoardCardStyle
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecipeImportSource
import com.example.familyos.model.RecipeIngredient
import com.example.familyos.model.RecipePhotoSource
import com.example.familyos.ui.RecipeImportExtractionUiState
import com.example.familyos.ui.RecipeImportRetryAction
import com.example.ui.theme.RoseAllergy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun UniversalRecipeImporterDialog(
  existingRecipes: List<Recipe>,
  familyMembers: List<FamilyMember>,
  inventoryItems: List<InventoryItem> = emptyList(),
  defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle(),
  initialSource: RecipeImportSource? = null,
  initialTabIndex: Int = when (initialSource) {
    RecipeImportSource.PDF_DOCUMENT -> 0
    RecipeImportSource.SAMSUNG_FOOD -> 1
    RecipeImportSource.QR_CARD -> 2
    RecipeImportSource.YOUTUBE, RecipeImportSource.WEBSITE -> 3
    RecipeImportSource.PASTED_TEXT -> 4
    null -> 0
  },
  extractionState: RecipeImportExtractionUiState = RecipeImportExtractionUiState.Idle,
  onExtractPdfUri: ((Uri) -> Unit)? = null,
  onImportSamsungFood: ((String) -> Unit)? = null,
  onRetryExtraction: (() -> Unit)? = null,
  onClearExtractionState: (() -> Unit)? = null,
  onSaveMultipleRecipes: ((List<Recipe>) -> Unit)? = null,
  onDismiss: () -> Unit,
  onSaveRecipeOnly: (Recipe) -> Unit = {},
  onSaveAndOpenQrCardStudio: (Recipe) -> Unit = {},
  onSaveImportedRecipe: ((Recipe, Boolean) -> Unit)? = null,
  onStartCookingNow: ((Recipe) -> Unit)? = null,
  canCreateKitchen: Boolean = true
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  // 0 = PDF (Gemini AI), 1 = Samsung Food, 2 = Scan QR Card, 3 = YouTube / Website URL, 4 = Paste Text / Notes
  var activeTab by remember(initialTabIndex) { mutableIntStateOf(initialTabIndex) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var statusBanner by remember { mutableStateOf<String?>(null) }
  var showDedicatedQrScanner by remember { mutableStateOf(false) }

  // Tab inputs
  var selectedPdfName by remember { mutableStateOf<String?>(null) }
  var lastSelectedPdfUri by remember { mutableStateOf<Uri?>(null) }
  var localMultiPdfResult by remember { mutableStateOf<PdfRecipeExtractionResult?>(null) }
  var samsungFoodInput by remember { mutableStateOf("") }
  var qrPayloadInput by remember { mutableStateOf("") }
  var urlInput by remember { mutableStateOf("") }
  var rawTextInput by remember { mutableStateOf("") }

  // Editable Preview State (populated as soon as a recipe is extracted)
  var importedSource by remember { mutableStateOf<RecipeImportSource?>(null) }
  var draftRecipeId by remember { mutableStateOf("") }
  var draftTitle by remember { mutableStateOf("") }
  var draftDescription by remember { mutableStateOf("") }
  var draftCategory by remember { mutableStateOf(RecipeCategory.DINNER) }
  var draftDifficulty by remember { mutableStateOf("Medium") }
  var draftCostDollars by remember { mutableStateOf("0.00") }
  var draftPrepMinutes by remember { mutableStateOf("15") }
  var draftCookMinutes by remember { mutableStateOf("20") }
  var draftServings by remember { mutableStateOf("4") }
  var draftCalories by remember { mutableStateOf("480") }
  var draftProtein by remember { mutableStateOf("32") }
  var draftCarbs by remember { mutableStateOf("38") }
  var draftFat by remember { mutableStateOf("18") }
  var draftFiber by remember { mutableStateOf("6") }
  var draftTags by remember { mutableStateOf<List<String>>(emptyList()) }
  var draftNotes by remember { mutableStateOf("") }
  var draftPhotoUri by remember { mutableStateOf("") }
  var draftPhotoFileName by remember { mutableStateOf("") }
  var draftPhotoSource by remember { mutableStateOf("") }
  var draftSyncedPhotoData by remember { mutableStateOf("") }
  var draftPhotoWarning by remember { mutableStateOf<String?>(null) }
  var isUpdatingDraftPhoto by remember { mutableStateOf(false) }
  var localProgressText by remember { mutableStateOf<String?>(null) }
  val draftIngredients = remember { mutableStateListOf<RecipeIngredient>() }
  val draftSteps = remember { mutableStateListOf<String>() }
  var lastLoadedExtractionId by remember { mutableStateOf<String?>(null) }
  var selectedMultiRecipeIndex by remember { mutableIntStateOf(0) }
  var newIngName by remember { mutableStateOf("") }
  var newIngAmount by remember { mutableStateOf("1") }
  var newIngUnit by remember { mutableStateOf("cup") }
  var newStepText by remember { mutableStateOf("") }

  fun loadIntoEditor(
    recipe: Recipe,
    source: RecipeImportSource,
    note: String,
    photoWarning: String? = null
  ) {
    importedSource = source
    statusBanner = note
    errorMessage = null
    draftPhotoWarning = photoWarning
    draftRecipeId = recipe.id
    draftTitle = recipe.title
    draftDescription = recipe.description
    draftCategory = recipe.category
    draftDifficulty = recipe.difficulty.ifBlank { "Medium" }
    draftCostDollars = if (recipe.estimatedCostCents > 0) {
      String.format(java.util.Locale.US, "%.2f", recipe.estimatedCostCents / 100.0)
    } else {
      "0.00"
    }
    draftPrepMinutes = recipe.prepTimeMinutes.toString()
    draftCookMinutes = recipe.cookTimeMinutes.toString()
    draftServings = recipe.servings.toString()
    draftCalories = recipe.calories.toString()
    draftProtein = recipe.proteinGrams.toString()
    draftCarbs = recipe.carbsGrams.toString()
    draftFat = recipe.fatGrams.toString()
    draftFiber = recipe.fiberGrams.toString()
    draftTags = recipe.tags
    draftNotes = recipe.notes
    draftPhotoUri = recipe.photoUri
    draftPhotoFileName = recipe.photoFileName
    draftPhotoSource = recipe.photoSource
    draftSyncedPhotoData = recipe.syncedPhotoData
    draftIngredients.clear()
    draftIngredients.addAll(recipe.ingredients)
    draftSteps.clear()
    draftSteps.addAll(recipe.instructions)
  }

  val draftPhotoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        isUpdatingDraftPhoto = true
        draftPhotoWarning = null
        val saved = RecipeMediaPipeline.saveFromContentUri(
          context = context,
          sourceUri = uri,
          recipeTitle = draftTitle.ifBlank { "Imported Recipe" },
          recipeId = draftRecipeId
        )
        val resolved = saved.getOrNull()
        if (resolved != null) {
          draftPhotoUri = resolved.photoUri
          draftPhotoFileName = resolved.photoFileName
          draftPhotoSource = resolved.photoSource
          draftSyncedPhotoData = resolved.syncedPhotoData
        } else {
          draftPhotoWarning = saved.exceptionOrNull()?.message ?: "Could not save selected photo."
        }
        isUpdatingDraftPhoto = false
      }
    }
  }

  fun extractLocalPdfUri(uri: Uri, displayName: String) {
    scope.launch {
      isLoading = true
      localProgressText = "Reading '$displayName'..."
      errorMessage = null
      localMultiPdfResult = null
      try {
        val pdfBytes = withContext(Dispatchers.IO) {
          context.contentResolver.openInputStream(uri)?.use { stream ->
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            var total = 0
            while (true) {
              val read = stream.read(chunk)
              if (read <= 0) break
              total += read
              if (total > RecipeImportEngine.MAX_INLINE_PDF_BYTES) {
                throw IllegalArgumentException(
                  "PDF '$displayName' exceeds the 20 MB limit. Please split it into a smaller file."
                )
              }
              buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
          } ?: throw IllegalStateException("Could not open '$displayName'.")
        }
        val res = RecipeImportEngine.extractRecipesFromPdf(
          pdfBytes = pdfBytes,
          fileName = displayName,
          defaultCardStyle = defaultCardStyle,
          familyMembers = familyMembers,
          context = context,
          onProgress = { localProgressText = it }
        )
        if (res.recipes.size == 1) {
          loadIntoEditor(res.recipes.first(), RecipeImportSource.PDF_DOCUMENT, res.statusNote, res.photoWarning)
        } else {
          localMultiPdfResult = res
          selectedMultiRecipeIndex = 0
          loadIntoEditor(
            res.recipes.first(),
            RecipeImportSource.PDF_DOCUMENT,
            "${res.statusNote} (Viewing 1 of ${res.recipes.size})",
            res.photoWarning
          )
        }
      } catch (e: Exception) {
        errorMessage = e.message ?: e.localizedMessage ?: "Failed to extract recipes from PDF."
      } finally {
        localProgressText = null
        isLoading = false
      }
    }
  }

  val pdfPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      val name = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
          if (c.moveToFirst()) {
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) c.getString(idx) else null
          } else null
        }
      }.getOrNull()?.takeIf { it.isNotBlank() } ?: "recipe.pdf"
      selectedPdfName = name
      lastSelectedPdfUri = uri
      localMultiPdfResult = null
      errorMessage = null
      if (onExtractPdfUri != null) {
        onExtractPdfUri.invoke(uri)
      } else {
        extractLocalPdfUri(uri, name)
      }
    }
  }

  LaunchedEffect(extractionState) {
    when (extractionState) {
      is RecipeImportExtractionUiState.SuccessSingle -> {
        val result = extractionState.result
        if (lastLoadedExtractionId != result.recipe.id) {
          lastLoadedExtractionId = result.recipe.id
          localMultiPdfResult = null
          if (result.source == RecipeImportSource.SAMSUNG_FOOD && samsungFoodInput.isBlank() &&
            result.sourceReference.startsWith("http")
          ) {
            samsungFoodInput = result.sourceReference
          }
          loadIntoEditor(result.recipe, result.source, result.statusNote, result.photoWarning)
        }
      }
      is RecipeImportExtractionUiState.SuccessMultiple -> {
        val batchKey = "${extractionState.fileName}_${extractionState.recipes.size}_${extractionState.recipes.firstOrNull()?.id}"
        if (lastLoadedExtractionId != batchKey && extractionState.recipes.isNotEmpty()) {
          lastLoadedExtractionId = batchKey
          selectedPdfName = extractionState.fileName
          selectedMultiRecipeIndex = 0
          loadIntoEditor(
            extractionState.recipes.first(),
            RecipeImportSource.PDF_DOCUMENT,
            "${extractionState.statusNote} (Viewing 1 of ${extractionState.recipes.size})",
            extractionState.photoWarning
          )
        }
      }
      is RecipeImportExtractionUiState.Error -> {
        if (extractionState.retryAction == RecipeImportRetryAction.SAMSUNG_FOOD &&
          !extractionState.lastSamsungFoodInput.isNullOrBlank() &&
          samsungFoodInput.isBlank()
        ) {
          samsungFoodInput = extractionState.lastSamsungFoodInput
        }
        if (extractionState.retryAction == RecipeImportRetryAction.PDF &&
          !extractionState.lastPdfFileName.isNullOrBlank()
        ) {
          selectedPdfName = extractionState.lastPdfFileName
        }
      }
      else -> Unit
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      onClearExtractionState?.invoke()
    }
  }

  fun buildFinalRecipe(): Recipe {
    val resolvedCostCents = ((draftCostDollars.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) * 100).toInt()
    val mergedTags = (draftTags + listOfNotNull(importedSource?.badgeLabel)).distinct()
    val resolvedId = draftRecipeId.ifBlank { "imp_${java.util.UUID.randomUUID().toString().take(8)}" }
    val resolvedTitle = draftTitle.trim().ifBlank { "Imported Household Recipe" }
    return Recipe(
      id = resolvedId,
      title = resolvedTitle,
      description = draftDescription.trim().ifBlank { "Imported via ${importedSource?.displayName ?: "Recipe Studio"}" },
      category = draftCategory,
      prepTimeMinutes = draftPrepMinutes.toIntOrNull()?.coerceAtLeast(1) ?: 15,
      cookTimeMinutes = draftCookMinutes.toIntOrNull()?.coerceAtLeast(0) ?: 20,
      servings = draftServings.toIntOrNull()?.coerceAtLeast(1) ?: 4,
      difficulty = draftDifficulty.ifBlank { "Medium" },
      estimatedCostCents = resolvedCostCents,
      ingredients = draftIngredients.toList(),
      instructions = draftSteps.toList(),
      calories = draftCalories.toIntOrNull()?.coerceAtLeast(0) ?: 480,
      proteinGrams = draftProtein.toIntOrNull()?.coerceAtLeast(0) ?: 28,
      carbsGrams = draftCarbs.toIntOrNull()?.coerceAtLeast(0) ?: 40,
      fatGrams = draftFat.toIntOrNull()?.coerceAtLeast(0) ?: 18,
      fiberGrams = draftFiber.toIntOrNull()?.coerceAtLeast(0) ?: 6,
      tags = mergedTags.ifEmpty { listOf("Imported") },
      notes = draftNotes,
      cardStyle = defaultCardStyle,
      photoUri = draftPhotoUri,
      photoFileName = draftPhotoFileName.ifBlank {
        if (draftPhotoUri.isNotBlank()) RecipeMediaPipeline.buildRecipePhotoFileName(resolvedTitle, resolvedId) else ""
      },
      photoSource = draftPhotoSource,
      syncedPhotoData = draftSyncedPhotoData
    )
  }

  val externalSampleCards = remember {
    listOf(
      Recipe(
        id = "qr_ext_herb_chicken",
        title = "Lemon Herb Grilled Chicken Souvlaki",
        description = "Mediterranean oregano & garlic chicken skewers with tzatziki and warm pita",
        category = RecipeCategory.DINNER,
        prepTimeMinutes = 15,
        cookTimeMinutes = 15,
        servings = 4,
        ingredients = listOf(
          RecipeIngredient("Chicken Breast", 1.5, "lbs"),
          RecipeIngredient("Greek Yogurt", 1.0, "cup"),
          RecipeIngredient("Fresh Lemon Juice", 3.0, "tbsp"),
          RecipeIngredient("Garlic Cloves", 4.0, "cloves"),
          RecipeIngredient("Dried Oregano", 2.0, "tsp"),
          RecipeIngredient("Olive Oil", 2.0, "tbsp")
        ),
        instructions = listOf(
          "Whisk olive oil, lemon juice, minced garlic, and oregano in a bowl.",
          "Marinate cubed chicken breast for 10 minutes and thread onto skewers.",
          "Grill over medium-high heat for 6-7 minutes per side until charred and cooked through.",
          "Serve warm with chilled Greek yogurt tzatziki and pita."
        ),
        calories = 460,
        proteinGrams = 42,
        carbsGrams = 18,
        fatGrams = 21,
        fiberGrams = 3,
        notes = "Shared via 47.6 mm Friend Recipe Card QR"
      ),
      Recipe(
        id = "qr_ext_ricotta_pancakes",
        title = "Saffron Lemon Ricotta Berry Pancakes",
        description = "Fluffy cloud-like ricotta pancakes topped with warm blueberry compote",
        category = RecipeCategory.BREAKFAST,
        prepTimeMinutes = 10,
        cookTimeMinutes = 12,
        servings = 4,
        ingredients = listOf(
          RecipeIngredient("Whole Milk Ricotta", 1.0, "cup"),
          RecipeIngredient("All-Purpose Flour", 1.25, "cups"),
          RecipeIngredient("Fresh Blueberries", 1.5, "cups"),
          RecipeIngredient("Eggs", 3.0, "whole"),
          RecipeIngredient("Pure Maple Syrup", 0.25, "cup")
        ),
        instructions = listOf(
          "Fold ricotta, egg yolks, milk, and lemon zest together until smooth.",
          "Gently fold in flour and whipped egg whites for airy volume.",
          "Cook golden pancakes on a buttered griddle and top with warm berries."
        ),
        calories = 410,
        proteinGrams = 16,
        carbsGrams = 48,
        fatGrams = 15,
        fiberGrams = 4,
        notes = "Shared via 47.6 mm Friend Recipe Card QR"
      )
    )
  }

  if (showDedicatedQrScanner) {
    QrBoardScannerDialog(
      recipes = existingRecipes + externalSampleCards,
      onDismiss = { showDedicatedQrScanner = false },
      onSelectRecipeOverview = { rec ->
        showDedicatedQrScanner = false
        loadIntoEditor(rec, RecipeImportSource.QR_CARD, "Scanned 47.6 mm Recipe Card QR (${rec.title})")
      },
      onSelectCookingInstructions = { rec ->
        showDedicatedQrScanner = false
        loadIntoEditor(rec, RecipeImportSource.QR_CARD, "Scanned Instructions QR (${rec.title})")
      },
      onOpenPrintStudio = { rec ->
        showDedicatedQrScanner = false
        loadIntoEditor(rec, RecipeImportSource.QR_CARD, "Scanned Board Card QR (${rec.title})")
      },
      onScanRawPayload = { scannedPayload ->
        showDedicatedQrScanner = false
        qrPayloadInput = scannedPayload
        scope.launch {
          isLoading = true
          errorMessage = null
          try {
            val result = RecipeImportEngine.importFromQrPayload(
              qrPayload = scannedPayload,
              existingRecipes = existingRecipes + externalSampleCards,
              defaultCardStyle = defaultCardStyle,
              context = context,
              onProgress = { localProgressText = it }
            )
            loadIntoEditor(result.recipe, result.source, result.statusNote, result.photoWarning)
          } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: "Failed to decode QR payload."
          } finally {
            localProgressText = null
            isLoading = false
          }
        }
      }
    )
  }

  val familyAllergies = remember(familyMembers) {
    familyMembers.flatMap { it.allergies }.distinct()
  }
  val kitchenStockNames = remember(inventoryItems) {
    inventoryItems.filter { it.quantity > 0 }.map { it.name }
  }

  val metrics = rememberResponsiveMetrics()
  val hasDraftReady = importedSource != null || draftTitle.isNotBlank()
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("universal_recipe_importer_dialog"),
    contentSpacing = metrics.sectionSpacing,
    header = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Universal Recipe Importer & QR Studio",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "Get recipes from PDFs (AI), Samsung Food, QR Cards, YouTube & Notes",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(48.dp)
            .testTag("btn_close_recipe_importer")
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close")
        }
      }
    },
    footer = {
      if (hasDraftReady) {
        val canSaveDraft = canCreateKitchen && draftTitle.isNotBlank()
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (!canCreateKitchen) {
            Text(
              text = "View-only Kitchen access: saving new recipes is disabled for your profile.",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold
              )
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
              onClick = {
                val finalRec = buildFinalRecipe()
                if (onSaveImportedRecipe != null) {
                  onSaveImportedRecipe.invoke(finalRec, false)
                } else {
                  onSaveRecipeOnly(finalRec)
                }
              },
              enabled = canSaveDraft,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_importer_save_recipe"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Text(
                text = "Save to Cookbook",
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }

            Button(
              onClick = {
                val finalRec = buildFinalRecipe()
                if (onSaveImportedRecipe != null) {
                  onSaveImportedRecipe.invoke(finalRec, true)
                } else {
                  onSaveAndOpenQrCardStudio(finalRec)
                }
              },
              enabled = canSaveDraft,
              modifier = Modifier
                .weight(1.35f)
                .heightIn(min = 48.dp)
                .testTag("btn_importer_save_and_open_qr_card"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.moodHeroAccent())
            ) {
              Icon(
                Icons.Default.Print,
                contentDescription = null,
                tint = com.example.ui.theme.moodHeroOnAccent(),
                modifier = Modifier.size(17.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Save & 47.6mm QR Card",
                style = MaterialTheme.typography.labelLarge.copy(
                  color = com.example.ui.theme.moodHeroOnAccent(),
                  fontWeight = FontWeight.ExtraBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp)
          ) {
            Text("Close", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  ) {

        // 5 Import Source Tabs
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val tabs = listOf(
            Triple(0, "PDF (AI)", Icons.Default.PictureAsPdf),
            Triple(1, "Samsung Food", Icons.Default.BookmarkAdded),
            Triple(2, "Scan QR Card", Icons.Default.QrCodeScanner),
            Triple(3, "YouTube / Web", Icons.Default.Language),
            Triple(4, "Paste Text", Icons.Default.ContentPaste)
          )
          items(tabs, key = { it.first }) { (idx, label, icon) ->
            val selected = activeTab == idx
            Row(
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                )
                .clickable { activeTab = idx }
                .padding(horizontal = 12.dp, vertical = 9.dp)
                .testTag("importer_tab_$idx"),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
          }
        }

        val vmLoadingState = extractionState as? RecipeImportExtractionUiState.Loading
        val vmErrorState = extractionState as? RecipeImportExtractionUiState.Error
        val vmMultiState = extractionState as? RecipeImportExtractionUiState.SuccessMultiple
        val multiRecipesList = vmMultiState?.recipes ?: localMultiPdfResult?.recipes.orEmpty()
        val multiDocSummary = vmMultiState?.documentSummary ?: localMultiPdfResult?.documentSummary.orEmpty()
        val multiFileName = vmMultiState?.fileName ?: localMultiPdfResult?.fileName.orEmpty()

        // Source-Specific Input Card
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
          )
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            when (activeTab) {
              // TAB 0: PDF RECIPE & INSTRUCTION EXTRACTION (GEMINI AI)
              0 -> {
                val isPdfLoading = isLoading || vmLoadingState != null
                val pdfErrorMsg = vmErrorState?.takeIf { it.retryAction == RecipeImportRetryAction.PDF }?.message ?: errorMessage

                Text(
                  text = "Detect & Extract Recipes from PDF (Gemini AI)",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                  text = "Pick a digital or scanned recipe PDF (single dish or multi-recipe cookbook under 20 MB). Gemini AI detects every recipe, ingredient quantity, and step-by-step instruction.",
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                Button(
                  onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                  enabled = !isPdfLoading,
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_pick_recipe_pdf"),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = if (selectedPdfName == null) "Choose PDF Recipe File" else "Choose Another PDF",
                    fontWeight = FontWeight.Bold
                  )
                }

                if (!selectedPdfName.isNullOrBlank()) {
                  Text(
                    text = "Selected PDF: $selectedPdfName",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.SemiBold
                    )
                  )
                }

                if (pdfErrorMsg != null && !isPdfLoading) {
                  Card(
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("pdf_importer_error_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          Icons.Default.Warning,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.onErrorContainer,
                          modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                          text = pdfErrorMsg,
                          style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.SemiBold
                          )
                        )
                      }
                      val canRetryPdf = (vmErrorState?.retryAction == RecipeImportRetryAction.PDF && onRetryExtraction != null) ||
                        lastSelectedPdfUri != null
                      if (canRetryPdf) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.End
                        ) {
                          Button(
                            onClick = {
                              if (vmErrorState?.retryAction == RecipeImportRetryAction.PDF && onRetryExtraction != null) {
                                onRetryExtraction.invoke()
                              } else {
                                lastSelectedPdfUri?.let { uri ->
                                  extractLocalPdfUri(uri, selectedPdfName ?: "recipe.pdf")
                                }
                              }
                            },
                            modifier = Modifier
                              .minimumInteractiveComponentSize()
                              .testTag("btn_retry_pdf_extraction"),
                            colors = ButtonDefaults.buttonColors(
                              containerColor = MaterialTheme.colorScheme.error,
                              contentColor = MaterialTheme.colorScheme.onError
                            ),
                            shape = RoundedCornerShape(10.dp)
                          ) {
                            Text("Retry", fontWeight = FontWeight.Bold)
                          }
                        }
                      }
                    }
                  }
                }
              }

              // TAB 1: SAMSUNG FOOD RECIPE IMPORT (LINK, SHARE SHEET, OR TEXT)
              1 -> {
                val isSamsungLoading = isLoading || vmLoadingState != null
                val samsungErrorMsg = vmErrorState?.takeIf { it.retryAction == RecipeImportRetryAction.SAMSUNG_FOOD }?.message ?: errorMessage

                Text(
                  text = "Import Recipes from Samsung Food",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                  text = "Paste a Samsung Food link (app.samsungfood.com, samsungfood.com, whi.sk), share directly from Samsung Food via Android Share Sheet, or paste copied recipe text.",
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                OutlinedButton(
                  onClick = {
                    val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://app.samsungfood.com/")).apply {
                      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                      context.startActivity(viewIntent)
                    } catch (_: Exception) {
                      errorMessage = "No browser or Samsung Food app found to open app.samsungfood.com."
                    }
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_open_samsung_food"),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Open Samsung Food", fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                  value = samsungFoodInput,
                  onValueChange = {
                    samsungFoodInput = it
                    if (errorMessage != null) errorMessage = null
                  },
                  label = { Text("Samsung Food URL, Share Text, or Copied Recipe") },
                  placeholder = { Text("https://app.samsungfood.com/recipes/... or copied ingredients & steps") },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_samsung_food"),
                  minLines = 3
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = {
                      samsungFoodInput = """
                        Roasted Garlic Lemon Herb Chicken (Samsung Food)
                        Ingredients:
                        1.5 lbs Chicken Thighs
                        2 tbsp Olive Oil
                        4 cloves Garlic
                        1 Whole Lemon
                        Steps:
                        1. Toss chicken thighs with olive oil, minced garlic, lemon zest, and thyme.
                        2. Roast at 400F for 25 minutes until golden brown and juicy.
                      """.trimIndent()
                      errorMessage = null
                    },
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp)
                  ) {
                    Text("Sample Note", fontSize = 12.sp)
                  }

                  Button(
                    onClick = {
                      val trimmed = samsungFoodInput.trim()
                      if (trimmed.isBlank()) {
                        errorMessage = "Paste a Samsung Food link or recipe text before importing."
                      } else if (onImportSamsungFood != null) {
                        errorMessage = null
                        lastLoadedExtractionId = null
                        onImportSamsungFood.invoke(trimmed)
                      } else {
                        scope.launch {
                          isLoading = true
                          errorMessage = null
                          try {
                            val res = RecipeImportEngine.importFromSamsungFood(
                              rawInput = trimmed,
                              defaultCardStyle = defaultCardStyle,
                              context = context,
                              onProgress = { localProgressText = it }
                            )
                            loadIntoEditor(res.recipe, res.source, res.statusNote, res.photoWarning)
                          } catch (e: Exception) {
                            errorMessage = e.message ?: e.localizedMessage ?: "Samsung Food import failed."
                          } finally {
                            localProgressText = null
                            isLoading = false
                          }
                        }
                      }
                    },
                    enabled = !isSamsungLoading,
                    modifier = Modifier
                      .weight(1.5f)
                      .heightIn(min = 48.dp)
                      .testTag("btn_import_samsung_food"),
                    shape = RoundedCornerShape(10.dp)
                  ) {
                    Icon(Icons.Default.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSamsungLoading) "Importing..." else "Import Recipe", fontWeight = FontWeight.Bold)
                  }
                }

                if (samsungErrorMsg != null && !isSamsungLoading) {
                  Card(
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("samsung_food_error_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          Icons.Default.Warning,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.onErrorContainer,
                          modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                          text = samsungErrorMsg,
                          style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.SemiBold
                          )
                        )
                      }
                      if (samsungFoodInput.isNotBlank()) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.End
                        ) {
                          Button(
                            onClick = {
                              if (vmErrorState?.retryAction == RecipeImportRetryAction.SAMSUNG_FOOD && onRetryExtraction != null) {
                                onRetryExtraction.invoke()
                              } else if (onImportSamsungFood != null) {
                                onImportSamsungFood.invoke(samsungFoodInput.trim())
                              }
                            },
                            modifier = Modifier
                              .minimumInteractiveComponentSize()
                              .testTag("btn_retry_samsung_food"),
                            colors = ButtonDefaults.buttonColors(
                              containerColor = MaterialTheme.colorScheme.error,
                              contentColor = MaterialTheme.colorScheme.onError
                            ),
                            shape = RoundedCornerShape(10.dp)
                          ) {
                            Text("Retry", fontWeight = FontWeight.Bold)
                          }
                        }
                      }
                    }
                  }
                }
              }

              // TAB 2: SCAN QR RECIPE CARD
              2 -> {
                Text(
                  text = "Scan Physical 47.6 mm Recipe Card QR or Web QR Code",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                  text = "Scan a friend's printed 47.6 × 47.6 mm FamilyOS board card or any QR code linking to an online recipe.",
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                Button(
                  onClick = { showDedicatedQrScanner = true },
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_open_qr_card_scanner"),
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F4649))
                ) {
                  Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = Color.White)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Open Camera / Photo QR Card Scanner", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Text(
                  text = "Quick-Scan External Friend QR Recipe Cards:",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(externalSampleCards, key = { it.id }) { extCard ->
                    val payload = RecipeCardPrinter.buildRecipeQrPayload(extCard)
                    FilterChip(
                      label = "📲 Scan '${extCard.title}' QR",
                      selected = false,
                      onClick = {
                        qrPayloadInput = payload
                        scope.launch {
                          isLoading = true
                          val res = RecipeImportEngine.importFromQrPayload(
                            qrPayload = payload,
                            existingRecipes = existingRecipes,
                            defaultCardStyle = defaultCardStyle,
                            context = context,
                            onProgress = { localProgressText = it }
                          )
                          loadIntoEditor(res.recipe, res.source, res.statusNote, res.photoWarning)
                          localProgressText = null
                          isLoading = false
                        }
                      }
                    )
                  }
                }

                OutlinedTextField(
                  value = qrPayloadInput,
                  onValueChange = { qrPayloadInput = it },
                  label = { Text("Or paste decoded QR payload / familyos:// URI / URL") },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_qr_payload"),
                  singleLine = true
                )

                Button(
                  onClick = {
                    if (qrPayloadInput.isNotBlank()) {
                      scope.launch {
                        isLoading = true
                        errorMessage = null
                        try {
                          val res = RecipeImportEngine.importFromQrPayload(
                            qrPayload = qrPayloadInput,
                            existingRecipes = existingRecipes + externalSampleCards,
                            defaultCardStyle = defaultCardStyle,
                            context = context,
                            onProgress = { localProgressText = it }
                          )
                          loadIntoEditor(res.recipe, res.source, res.statusNote, res.photoWarning)
                        } catch (e: Exception) {
                          errorMessage = e.localizedMessage ?: "Could not decode QR recipe."
                        } finally {
                          localProgressText = null
                          isLoading = false
                        }
                      }
                    }
                  },
                  enabled = qrPayloadInput.isNotBlank() && !isLoading,
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                  shape = RoundedCornerShape(10.dp)
                ) {
                  Text("Decode QR Recipe Card")
                }
              }

              // TAB 3: YOUTUBE VIDEO & FOOD RECIPE WEBSITE URL
              3 -> {
                Text(
                  text = "Import from YouTube Video or Food Recipe Website",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                  text = "Paste a YouTube cooking video link (youtube.com / youtu.be) or any recipe website URL (Allrecipes, NYT Cooking, BBC Good Food, Serious Eats, food blogs).",
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                OutlinedTextField(
                  value = urlInput,
                  onValueChange = { urlInput = it },
                  label = { Text("Paste YouTube URL or Recipe Website URL") },
                  placeholder = { Text("https://www.youtube.com/watch?v=... or https://...") },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_recipe_url"),
                  singleLine = true
                )

                Text(
                  text = "Quick-Try Sample YouTube & Food Blog URLs:",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
                val sampleUrls = listOf(
                  "🎥 YouTube: Crispy Honey Garlic Salmon" to "https://www.youtube.com/watch?v=crispy-honey-garlic-salmon-bowl",
                  "🎥 YouTube: 15-Min Thai Basil Chicken" to "https://youtu.be/thai-basil-chicken-stir-fry",
                  "🌐 Web: Creamy Tuscan Garlic Pasta" to "https://www.seriouseats.com/creamy-tuscan-garlic-penne-pasta-recipe",
                  "🌐 Web: Mediterranean Chickpea Salad" to "https://www.allrecipes.com/recipe/mediterranean-chickpea-feta-salad"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(sampleUrls, key = { it.second }) { (label, sampleUrl) ->
                    FilterChip(
                      label = label,
                      selected = urlInput == sampleUrl,
                      onClick = { urlInput = sampleUrl }
                    )
                  }
                }

                Button(
                  onClick = {
                    if (urlInput.isNotBlank()) {
                      scope.launch {
                        isLoading = true
                        errorMessage = null
                        try {
                          val res = RecipeImportEngine.importFromUrl(
                            urlInput = urlInput,
                            defaultCardStyle = defaultCardStyle,
                            context = context,
                            onProgress = { localProgressText = it }
                          )
                          loadIntoEditor(res.recipe, res.source, res.statusNote, res.photoWarning)
                        } catch (e: Exception) {
                          errorMessage = e.localizedMessage ?: "Failed to extract recipe from URL."
                        } finally {
                          localProgressText = null
                          isLoading = false
                        }
                      }
                    }
                  },
                  enabled = urlInput.isNotBlank() && !isLoading,
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_extract_from_url"),
                  shape = RoundedCornerShape(10.dp)
                ) {
                  Icon(Icons.Default.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Extract Recipe from URL with AI")
                }
              }

              // TAB 4: PASTE RECIPE TEXT / SOCIAL NOTES
              4 -> {
                Text(
                  text = "Import from Pasted Recipe Text, Notes, or Social Captions",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                  text = "Paste raw ingredients and directions from Instagram/TikTok captions, messages, or notes.",
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                OutlinedTextField(
                  value = rawTextInput,
                  onValueChange = { rawTextInput = it },
                  label = { Text("Paste Recipe Text or Notes") },
                  placeholder = {
                    Text("Garlic Herb Shrimp Pasta\nIngredients:\n1 lb shrimp\n2 tbsp olive oil\nSteps:\n1. Boil pasta...")
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_raw_recipe_text"),
                  minLines = 4
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = {
                      rawTextInput = """
                        Creamy Sun-Dried Tomato Basil Chicken
                        Ingredients:
                        1.5 lbs chicken breast
                        2 tbsp olive oil
                        4 cloves garlic
                        0.5 cup sun-dried tomatoes
                        1 cup spinach
                        Steps:
                        1. Sear seasoned chicken breasts in olive oil for 6 minutes per side until golden.
                        2. Sauté minced garlic and sun-dried tomatoes until fragrant.
                        3. Wilt fresh spinach into the pan sauce and spoon over the chicken.
                      """.trimIndent()
                    },
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp)
                  ) {
                    Text("Load Sample Note", fontSize = 11.sp)
                  }

                  Button(
                    onClick = {
                      if (rawTextInput.isNotBlank()) {
                        scope.launch {
                          isLoading = true
                          errorMessage = null
                          try {
                            val res = RecipeImportEngine.importFromRawText(
                              rawText = rawTextInput,
                              sourceType = RecipeImportSource.PASTED_TEXT,
                              defaultCardStyle = defaultCardStyle,
                              context = context,
                              onProgress = { localProgressText = it }
                            )
                            loadIntoEditor(res.recipe, res.source, res.statusNote, res.photoWarning)
                          } catch (e: Exception) {
                            errorMessage = e.localizedMessage ?: "Failed to parse recipe text."
                          } finally {
                            localProgressText = null
                            isLoading = false
                          }
                        }
                      }
                    },
                    enabled = rawTextInput.isNotBlank() && !isLoading,
                    modifier = Modifier
                      .weight(1.4f)
                      .heightIn(min = 48.dp)
                      .testTag("btn_parse_raw_recipe_text"),
                    shape = RoundedCornerShape(10.dp)
                  ) {
                    Text("Structure Recipe")
                  }
                }
              }
            }

            val showSharedLoading = isLoading || vmLoadingState != null
            if (showSharedLoading) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
              ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = vmLoadingState?.detailText
                    ?: localProgressText
                    ?: "Extracting & structuring recipe ingredients, steps & exact dish photo...",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
              }
            }

            val currentError = errorMessage
            if (activeTab >= 2 && currentError != null) {
              Text(
                text = currentError,
                style = MaterialTheme.typography.bodySmall.copy(
                  color = MaterialTheme.colorScheme.error,
                  fontWeight = FontWeight.Bold
                )
              )
            }
          }
        }

        // MULTI-RECIPE PDF SELECTOR CARD (shown when PDF AI detects 2+ distinct recipes)
        if (multiRecipesList.size > 1) {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("multi_recipe_pdf_selector_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "Detected ${multiRecipesList.size} Recipes in ${multiFileName.ifBlank { "PDF" }}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
              )
              if (multiDocSummary.isNotBlank()) {
                Text(
                  text = multiDocSummary,
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              }
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(multiRecipesList.indices.toList(), key = { it }) { idx ->
                  val candidate = multiRecipesList[idx]
                  val allergyHit = AllergySentinel.checkRecipe(candidate, familyMembers).hasConflict
                  FilterChip(
                    label = if (allergyHit) "⚠️ ${candidate.title}" else "${idx + 1}. ${candidate.title}",
                    selected = selectedMultiRecipeIndex == idx,
                    onClick = {
                      selectedMultiRecipeIndex = idx
                      loadIntoEditor(
                        candidate,
                        RecipeImportSource.PDF_DOCUMENT,
                        "Extracted from ${multiFileName.ifBlank { "PDF" }} (${idx + 1} of ${multiRecipesList.size})"
                      )
                    }
                  )
                }
              }
              Button(
                onClick = {
                  if (onSaveMultipleRecipes != null) {
                    onSaveMultipleRecipes.invoke(multiRecipesList)
                  } else {
                    multiRecipesList.forEach(onSaveRecipeOnly)
                  }
                  onDismiss()
                },
                enabled = canCreateKitchen,
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("btn_import_all_pdf_recipes"),
                shape = RoundedCornerShape(10.dp)
              ) {
                Text("Import All ${multiRecipesList.size} Recipes to Cookbook", fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        // INTERACTIVE PREVIEW, EDIT & 47.6MM QR CARD GENERATOR SECTION
        if (importedSource != null || draftTitle.isNotBlank()) {
          val previewRecipe = buildFinalRecipe()
          val allergyResult = AllergySentinel.checkRecipe(previewRecipe, familyMembers)

          Card(
            modifier = Modifier
              .fillMaxWidth()
              .border(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(16.dp)
              ),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF059669),
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = statusBanner ?: "Recipe Ready — Preview & Edit Before Saving",
                    style = MaterialTheme.typography.labelLarge.copy(
                      fontWeight = FontWeight.ExtraBold,
                      color = MaterialTheme.colorScheme.primary
                    )
                  )
                }

                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1F4649))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                  Text(
                    text = importedSource?.badgeLabel ?: "Imported",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = Color.White,
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }

              // Exact Captured / Generated Dish Photo Preview Card
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("importer_exact_dish_photo_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                )
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(172.dp)
                      .clip(RoundedCornerShape(12.dp))
                  ) {
                    RecipePhoto(
                      title = previewRecipe.title,
                      photoUri = draftPhotoUri,
                      recipeId = previewRecipe.id,
                      photoFileName = draftPhotoFileName,
                      photoSource = draftPhotoSource,
                      syncedPhotoData = draftSyncedPhotoData,
                      modifier = Modifier.fillMaxSize(),
                      contentDescription = previewRecipe.title
                    )

                    val sourceBadge = RecipePhotoSource.displayLabel(draftPhotoSource)
                    if (sourceBadge.isNotBlank()) {
                      Box(
                        modifier = Modifier
                          .align(Alignment.TopStart)
                          .padding(8.dp)
                          .clip(RoundedCornerShape(8.dp))
                          .background(Color(0xCC111827))
                          .padding(horizontal = 8.dp, vertical = 4.dp)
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

                    if (isUpdatingDraftPhoto) {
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
                            text = "Creating exact dish photo...",
                            style = MaterialTheme.typography.labelMedium.copy(
                              color = Color.White,
                              fontWeight = FontWeight.Bold
                            )
                          )
                        }
                      }
                    }
                  }

                  val resolvedFileName = draftPhotoFileName.ifBlank {
                    RecipeMediaPipeline.buildRecipePhotoFileName(previewRecipe.title, previewRecipe.id)
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Image,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp)
                    )
                    Text(
                      text = "Saved image: $resolvedFileName",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                      ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f)
                    )
                  }

                  val warningText = draftPhotoWarning
                  if (!warningText.isNullOrBlank()) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                      )
                      Text(
                        text = warningText,
                        style = MaterialTheme.typography.labelSmall.copy(
                          color = MaterialTheme.colorScheme.onErrorContainer,
                          fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.weight(1f)
                      )
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    OutlinedButton(
                      onClick = {
                        scope.launch {
                          isUpdatingDraftPhoto = true
                          draftPhotoWarning = null
                          val aiRes = RecipeMediaPipeline.generateExactDishPhoto(
                            context = context,
                            recipeTitle = draftTitle.ifBlank { previewRecipe.title },
                            description = draftDescription,
                            ingredients = draftIngredients.toList(),
                            category = draftCategory,
                            recipeId = previewRecipe.id
                          )
                          val resolved = aiRes.getOrNull()
                          if (resolved != null) {
                            draftPhotoUri = resolved.photoUri
                            draftPhotoFileName = resolved.photoFileName
                            draftPhotoSource = resolved.photoSource
                            draftSyncedPhotoData = resolved.syncedPhotoData
                          } else {
                            draftPhotoWarning = aiRes.exceptionOrNull()?.message
                              ?: "Could not generate AI dish photo. Tap Retry."
                          }
                          isUpdatingDraftPhoto = false
                        }
                      },
                      enabled = !isUpdatingDraftPhoto && draftTitle.isNotBlank(),
                      modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_importer_regenerate_ai_photo"),
                      shape = RoundedCornerShape(10.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                      Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = if (draftPhotoSource == RecipePhotoSource.AI_GENERATED) "Regenerate AI Photo" else "AI Dish Photo",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }

                    OutlinedButton(
                      onClick = {
                        draftPhotoPickerLauncher.launch(
                          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                      },
                      enabled = !isUpdatingDraftPhoto,
                      modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_importer_pick_photo"),
                      shape = RoundedCornerShape(10.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                      Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = "Pick Photo",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                }
              }

              // Family Allergy Sentinel Banner
              if (allergyResult.hasConflict) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(RoseAllergy.copy(alpha = 0.14f))
                    .padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(Icons.Default.Warning, contentDescription = null, tint = RoseAllergy)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Allergy Alert: Conflicts with ${allergyResult.conflictingMemberNames.joinToString(", ")} (${allergyResult.allergensFound.joinToString(", ")})",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = RoseAllergy,
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }

              // Editable Title & Description
              OutlinedTextField(
                value = draftTitle,
                onValueChange = { draftTitle = it },
                label = { Text("Recipe Title") },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("importer_edit_title"),
                singleLine = true
              )

              OutlinedTextField(
                value = draftDescription,
                onValueChange = { draftDescription = it },
                label = { Text("Short Description / Card Note") },
                modifier = Modifier.fillMaxWidth()
              )

              // Category Selector Chips
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RecipeCategory.values().toList(), key = { it.name }) { cat ->
                  FilterChip(
                    label = cat.displayName,
                    selected = draftCategory == cat,
                    onClick = { draftCategory = cat }
                  )
                }
              }

              // Timings & Servings Row
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = draftPrepMinutes,
                  onValueChange = { draftPrepMinutes = it },
                  label = { Text("Prep (min)") },
                  modifier = Modifier.weight(1f),
                  singleLine = true
                )
                OutlinedTextField(
                  value = draftCookMinutes,
                  onValueChange = { draftCookMinutes = it },
                  label = { Text("Cook (min)") },
                  modifier = Modifier.weight(1f),
                  singleLine = true
                )
                OutlinedTextField(
                  value = draftServings,
                  onValueChange = { draftServings = it },
                  label = { Text("Servings") },
                  modifier = Modifier.weight(1f),
                  singleLine = true
                )
              }

              // Macros Row
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = draftCalories,
                  onValueChange = { draftCalories = it },
                  label = { Text("Calories") },
                  modifier = Modifier.weight(1f),
                  singleLine = true
                )
                OutlinedTextField(
                  value = draftProtein,
                  onValueChange = { draftProtein = it },
                  label = { Text("Protein (g)") },
                  modifier = Modifier.weight(1f),
                  singleLine = true
                )
                OutlinedTextField(
                  value = draftCarbs,
                  onValueChange = { draftCarbs = it },
                  label = { Text("Carbs (g)") },
                  modifier = Modifier.weight(1f),
                  singleLine = true
                )
                OutlinedTextField(
                  value = draftFat,
                  onValueChange = { draftFat = it },
                  label = { Text("Fat (g)") },
                  modifier = Modifier.weight(1f),
                  singleLine = true
                )
              }

              // Difficulty, Estimated Cost & Fiber Row
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedTextField(
                  value = draftCostDollars,
                  onValueChange = { draftCostDollars = it },
                  label = { Text("Est. Cost ($)") },
                  modifier = Modifier.weight(1f),
                  singleLine = true
                )
                OutlinedTextField(
                  value = draftFiber,
                  onValueChange = { draftFiber = it },
                  label = { Text("Fiber (g)") },
                  modifier = Modifier.weight(1f),
                  singleLine = true
                )
              }

              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Easy", "Medium", "Hard"), key = { it }) { diff ->
                  FilterChip(
                    label = "Difficulty: $diff",
                    selected = draftDifficulty.equals(diff, ignoreCase = true),
                    onClick = { draftDifficulty = diff }
                  )
                }
              }

              HorizontalDivider()

              // Editable Ingredients Section
              Text(
                text = "Ingredients (${draftIngredients.size}):",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
              )
              draftIngredients.forEachIndexed { idx, ing ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "• ${ing.amount} ${ing.unit}  ${ing.name}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                  )
                  IconButton(
                    onClick = { draftIngredients.removeAt(idx) },
                    modifier = Modifier.size(24.dp)
                  ) {
                    Icon(
                      Icons.Default.Delete,
                      contentDescription = "Remove Ingredient",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(15.dp)
                    )
                  }
                }
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedTextField(
                  value = newIngName,
                  onValueChange = { newIngName = it },
                  label = { Text("Add Ingredient") },
                  modifier = Modifier.weight(1.5f),
                  singleLine = true
                )
                OutlinedTextField(
                  value = newIngAmount,
                  onValueChange = { newIngAmount = it },
                  label = { Text("Qty") },
                  modifier = Modifier.weight(0.7f),
                  singleLine = true
                )
                OutlinedTextField(
                  value = newIngUnit,
                  onValueChange = { newIngUnit = it },
                  label = { Text("Unit") },
                  modifier = Modifier.weight(0.8f),
                  singleLine = true
                )
                IconButton(
                  onClick = {
                    if (newIngName.isNotBlank()) {
                      draftIngredients.add(
                        RecipeIngredient(
                          name = newIngName.trim(),
                          amount = newIngAmount.toDoubleOrNull() ?: 1.0,
                          unit = newIngUnit.trim().ifBlank { "unit" }
                        )
                      )
                      newIngName = ""
                    }
                  }
                ) {
                  Icon(Icons.Default.Add, contentDescription = "Add Ingredient")
                }
              }

              HorizontalDivider()

              // Editable Steps Section
              Text(
                text = "Cooking Steps (${draftSteps.size}):",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
              )
              draftSteps.forEachIndexed { idx, step ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "${idx + 1}. $step",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                  )
                  IconButton(
                    onClick = { draftSteps.removeAt(idx) },
                    modifier = Modifier.size(24.dp)
                  ) {
                    Icon(
                      Icons.Default.Delete,
                      contentDescription = "Remove Step",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(15.dp)
                    )
                  }
                }
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedTextField(
                  value = newStepText,
                  onValueChange = { newStepText = it },
                  label = { Text("Add Cooking Step") },
                  modifier = Modifier.weight(1f),
                  singleLine = true
                )
                IconButton(
                  onClick = {
                    if (newStepText.isNotBlank()) {
                      draftSteps.add(newStepText.trim())
                      newStepText = ""
                    }
                  }
                ) {
                  Icon(Icons.Default.Add, contentDescription = "Add Step")
                }
              }

            }
          }
        }
  }
}
