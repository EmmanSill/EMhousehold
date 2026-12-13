package com.example.familyos.ui.screens

import com.example.familyos.ui.*
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.familyos.domain.DesktopCsvExportDataset
import com.example.familyos.domain.HouseholdDataExportEngine
import com.example.familyos.domain.HouseholdPrintPacketEngine
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.HealthMedicineSnapshot
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.PrintInkMode
import com.example.familyos.model.PrintPacketPreset
import com.example.familyos.model.PrintPaperSize
import com.example.familyos.model.PrintRenderOptions
import com.example.familyos.model.PrintSheetCategory
import com.example.familyos.model.PrintableSheetType
import com.example.familyos.ui.components.GlassCard
import com.example.familyos.ui.components.SemanticStatusPill
import com.example.familyos.ui.components.StatusPillTone
import com.example.familyos.ui.components.desktopHoverSurface
import com.example.familyos.ui.components.rememberResponsiveListPadding
import com.example.familyos.ui.components.responsiveScreenContainer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrintCenterScreen(
  snapshot: HouseholdPrintDataSnapshot,
  selectedSheets: List<PrintableSheetType>,
  activePreset: PrintPacketPreset?,
  renderOptions: PrintRenderOptions,
  activePreviewIndex: Int,
  onSelectPreset: (PrintPacketPreset) -> Unit,
  onToggleSheet: (PrintableSheetType) -> Unit,
  onMoveSheetUp: (PrintableSheetType) -> Unit,
  onMoveSheetDown: (PrintableSheetType) -> Unit,
  onClearSelection: () -> Unit,
  onSetInkMode: (PrintInkMode) -> Unit,
  onSetPaperSize: (PrintPaperSize) -> Unit,
  onSetDateWindowDays: (Int) -> Unit,
  onToggleIncludeBranding: () -> Unit,
  onToggleIncludePrivateNotes: () -> Unit,
  onSetActivePreviewIndex: (Int) -> Unit,
  onDispatchResult: (actionLabel: String, success: Boolean, pageCount: Int) -> Unit,
  onBack: () -> Unit,
  healthSnapshot: HealthMedicineSnapshot = HealthMedicineSnapshot(),
  emergencySnapshot: EmergencyReadinessSnapshot = EmergencyReadinessSnapshot(),
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var isExporting by remember { mutableStateOf(false) }
  var showZoomPreview by remember { mutableStateOf(false) }

  val safePreviewIndex = activePreviewIndex.coerceIn(0, (selectedSheets.size - 1).coerceAtLeast(0))
  val activeSheet = selectedSheets.getOrNull(safePreviewIndex)
  val packetTitle = activePreset?.title ?: "Custom Household Packet"

  var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var isRenderingPreview by remember { mutableStateOf(false) }

  LaunchedEffect(activeSheet, renderOptions, snapshot, selectedSheets.size, safePreviewIndex) {
    if (activeSheet == null) {
      previewBitmap = null
      isRenderingPreview = false
      return@LaunchedEffect
    }
    isRenderingPreview = true
    val rendered = withContext(Dispatchers.Default) {
      runCatching {
        HouseholdPrintPacketEngine.renderSheetBitmap(
          sheet = activeSheet,
          snapshot = snapshot,
          options = renderOptions,
          pageNumber = safePreviewIndex + 1,
          totalPages = selectedSheets.size.coerceAtLeast(1),
          scale = 0.55f,
          context = context
        )
      }.getOrNull()
    }
    val previous = previewBitmap
    previewBitmap = rendered
    if (previous != null && previous !== rendered && !previous.isRecycled) {
      previous.recycle()
    }
    isRenderingPreview = false
  }

  DisposableEffect(Unit) {
    onDispose {
      previewBitmap?.let { if (!it.isRecycled) it.recycle() }
      previewBitmap = null
    }
  }

  val handlePrintPacket: () -> Unit = {
    if (selectedSheets.isNotEmpty() && !isExporting) {
      isExporting = true
      val ok = HouseholdPrintPacketEngine.printPacket(
        context = context,
        packetTitle = packetTitle,
        sheets = selectedSheets,
        snapshot = snapshot,
        options = renderOptions
      )
      isExporting = false
      onDispatchResult("Print dialog", ok, selectedSheets.size)
    }
  }

  val handleSharePdf: () -> Unit = {
    if (selectedSheets.isNotEmpty() && !isExporting) {
      scope.launch {
        isExporting = true
        val ok = withContext(Dispatchers.IO) {
          HouseholdPrintPacketEngine.sharePacketPdf(
            context = context,
            packetTitle = packetTitle,
            sheets = selectedSheets,
            snapshot = snapshot,
            options = renderOptions
          )
        }
        isExporting = false
        onDispatchResult("Shared PDF packet", ok, selectedSheets.size)
      }
    }
  }

  var pendingCsvDataset by remember { mutableStateOf<DesktopCsvExportDataset?>(null) }

  val savePdfSafLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/pdf")
  ) { uri ->
    if (uri != null && selectedSheets.isNotEmpty()) {
      scope.launch {
        isExporting = true
        val ok = HouseholdDataExportEngine.writePrintPacketPdfToUri(
          context = context,
          uri = uri,
          sheets = selectedSheets,
          snapshot = snapshot,
          options = renderOptions
        )
        isExporting = false
        onDispatchResult("Saved PDF to device", ok, selectedSheets.size)
      }
    }
  }

  val saveCsvSafLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv")
  ) { uri ->
    val dataset = pendingCsvDataset
    pendingCsvDataset = null
    if (uri != null && dataset != null) {
      scope.launch {
        val csv = HouseholdDataExportEngine.buildCsvContent(
          dataset = dataset,
          printSnapshot = snapshot,
          healthSnapshot = healthSnapshot,
          emergencySnapshot = emergencySnapshot
        )
        val ok = HouseholdDataExportEngine.writeTextToUri(context, uri, csv)
        onDispatchResult("Saved ${dataset.title} CSV", ok, 1)
      }
    }
  }

  val handleSavePdf: () -> Unit = {
    if (selectedSheets.isNotEmpty() && !isExporting) {
      val slug = packetTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "packet" }
      val fileName = HouseholdDataExportEngine.suggestedFileName(slug, "pdf")
      runCatching { savePdfSafLauncher.launch(fileName) }.onFailure { handleSharePdf() }
    }
  }

  val handleExportCsv: (DesktopCsvExportDataset) -> Unit = { dataset ->
    pendingCsvDataset = dataset
    val fileName = HouseholdDataExportEngine.suggestedFileName(dataset.fileSlug, "csv")
    runCatching { saveCsvSafLauncher.launch(fileName) }.onFailure {
      pendingCsvDataset = null
      val csv = HouseholdDataExportEngine.buildCsvContent(
        dataset = dataset,
        printSnapshot = snapshot,
        healthSnapshot = healthSnapshot,
        emergencySnapshot = emergencySnapshot
      )
      val ok = HouseholdDataExportEngine.shareTextFile(
        context = context,
        fileName = fileName,
        mimeType = "text/csv",
        content = csv,
        chooserTitle = "Export ${dataset.title} CSV"
      )
      onDispatchResult("Shared ${dataset.title} CSV", ok, 1)
    }
  }

  val listPad = rememberResponsiveListPadding()

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .testTag("print_center_screen")
  ) {
    val isExpanded = maxWidth >= 840.dp

    if (isExpanded) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // Left Pane: Presets + Options + Custom Catalog
        LazyColumn(
          modifier = Modifier.weight(1.15f).fillMaxHeight().testTag("print_center_list"),
          contentPadding = PaddingValues(bottom = 28.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          item {
            PrintCenterHeaderCard(
              householdName = snapshot.householdName,
              selectedCount = selectedSheets.size,
              renderOptions = renderOptions,
              onBack = onBack
            )
          }
          item {
            PrintPresetsSection(
              activePreset = activePreset,
              onSelectPreset = onSelectPreset
            )
          }
          item {
            PrintStyleAndPrivacyCard(
              renderOptions = renderOptions,
              onSetInkMode = onSetInkMode,
              onSetPaperSize = onSetPaperSize,
              onSetDateWindowDays = onSetDateWindowDays,
              onToggleIncludeBranding = onToggleIncludeBranding,
              onToggleIncludePrivateNotes = onToggleIncludePrivateNotes
            )
          }
          item {
            PrintCustomPacketCatalogCard(
              snapshot = snapshot,
              selectedSheets = selectedSheets,
              renderOptions = renderOptions,
              onToggleSheet = onToggleSheet,
              onMoveSheetUp = onMoveSheetUp,
              onMoveSheetDown = onMoveSheetDown,
              onClearSelection = onClearSelection
            )
          }
          item {
            DesktopCsvExportsCard(onExportCsv = handleExportCsv)
          }
        }

        // Right Pane: Sticky Live Preview & Print/Share Action Console
        Column(
          modifier = Modifier.weight(0.85f).fillMaxHeight(),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          PrintLivePreviewCard(
            selectedSheets = selectedSheets,
            activeIndex = safePreviewIndex,
            previewBitmap = previewBitmap,
            isRendering = isRenderingPreview,
            snapshot = snapshot,
            renderOptions = renderOptions,
            onSelectPageIndex = onSetActivePreviewIndex,
            onMoveUp = onMoveSheetUp,
            onMoveDown = onMoveSheetDown,
            onOpenZoom = { showZoomPreview = true },
            modifier = Modifier.weight(1f)
          )
          PrintActionBar(
            selectedCount = selectedSheets.size,
            paperLabel = renderOptions.paperSize.shortLabel,
            inkLabel = renderOptions.inkMode.shortLabel,
            isExporting = isExporting,
            onPrint = handlePrintPacket,
            onSavePdf = handleSavePdf,
            onSharePdf = handleSharePdf
          )
        }
      }
    } else {
      Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .responsiveScreenContainer()
            .testTag("print_center_list"),
          contentPadding = listPad,
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          item {
            PrintCenterHeaderCard(
              householdName = snapshot.householdName,
              selectedCount = selectedSheets.size,
              renderOptions = renderOptions,
              onBack = onBack
            )
          }
          item {
            PrintPresetsSection(
              activePreset = activePreset,
              onSelectPreset = onSelectPreset
            )
          }
          item {
            PrintLivePreviewCard(
              selectedSheets = selectedSheets,
              activeIndex = safePreviewIndex,
              previewBitmap = previewBitmap,
              isRendering = isRenderingPreview,
              snapshot = snapshot,
              renderOptions = renderOptions,
              onSelectPageIndex = onSetActivePreviewIndex,
              onMoveUp = onMoveSheetUp,
              onMoveDown = onMoveSheetDown,
              onOpenZoom = { showZoomPreview = true }
            )
          }
          item {
            PrintStyleAndPrivacyCard(
              renderOptions = renderOptions,
              onSetInkMode = onSetInkMode,
              onSetPaperSize = onSetPaperSize,
              onSetDateWindowDays = onSetDateWindowDays,
              onToggleIncludeBranding = onToggleIncludeBranding,
              onToggleIncludePrivateNotes = onToggleIncludePrivateNotes
            )
          }
          item {
            PrintCustomPacketCatalogCard(
              snapshot = snapshot,
              selectedSheets = selectedSheets,
              renderOptions = renderOptions,
              onToggleSheet = onToggleSheet,
              onMoveSheetUp = onMoveSheetUp,
              onMoveSheetDown = onMoveSheetDown,
              onClearSelection = onClearSelection
            )
          }
          item {
            DesktopCsvExportsCard(onExportCsv = handleExportCsv)
          }
          item { Spacer(modifier = Modifier.height(12.dp)) }
        }

        Surface(
          tonalElevation = 6.dp,
          shadowElevation = 8.dp,
          color = MaterialTheme.colorScheme.surface
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .windowInsetsPadding(WindowInsets.navigationBars)
              .padding(horizontal = 16.dp, vertical = 10.dp)
          ) {
            PrintActionBar(
              selectedCount = selectedSheets.size,
              paperLabel = renderOptions.paperSize.shortLabel,
              inkLabel = renderOptions.inkMode.shortLabel,
              isExporting = isExporting,
              onPrint = handlePrintPacket,
              onSavePdf = handleSavePdf,
              onSharePdf = handleSharePdf
            )
          }
        }
      }
    }
  }

  if (showZoomPreview && activeSheet != null) {
    FullScreenPagePreviewDialog(
      sheet = activeSheet,
      pageNumber = safePreviewIndex + 1,
      totalPages = selectedSheets.size.coerceAtLeast(1),
      snapshot = snapshot,
      renderOptions = renderOptions,
      onDismiss = { showZoomPreview = false }
    )
  }
}

@Composable
private fun PrintCenterHeaderCard(
  householdName: String,
  selectedCount: Int,
  renderOptions: PrintRenderOptions,
  onBack: () -> Unit
) {
  GlassCard(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("print_center_back_button")
      ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Print Center & Packet Studio",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "$householdName • Bundle, preview & print or share multi-page PDFs",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }
      SemanticStatusPill(
        text = "$selectedCount ${if (selectedCount == 1) "page" else "pages"} • ${renderOptions.paperSize.shortLabel}",
        tone = if (selectedCount > 0) StatusPillTone.INFO else StatusPillTone.WARNING
      )
    }
  }
}

@Composable
private fun PrintPresetsSection(
  activePreset: PrintPacketPreset?,
  onSelectPreset: (PrintPacketPreset) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "One-Tap Print Presets",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = "Instant multi-page bundles",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(vertical = 2.dp)
    ) {
      items(PrintPacketPreset.entries) { preset ->
        val isSelected = activePreset == preset
        Surface(
          modifier = Modifier
            .width(228.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onSelectPreset(preset) }
            .testTag("print_preset_${preset.name.lowercase()}"),
          shape = RoundedCornerShape(18.dp),
          color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surface
          },
          border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.outlineVariant
            }
          ),
          tonalElevation = if (isSelected) 4.dp else 1.dp
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = if (isSelected) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.secondaryContainer
                }
              ) {
                Text(
                  text = preset.badgeLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                  } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  },
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
              }
              if (isSelected) {
                Icon(
                  Icons.Filled.CheckCircle,
                  contentDescription = "Selected preset",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
              } else {
                Text(
                  text = "${preset.sheets.size} pgs",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Text(
              text = preset.title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = preset.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PrintLivePreviewCard(
  selectedSheets: List<PrintableSheetType>,
  activeIndex: Int,
  previewBitmap: Bitmap?,
  isRendering: Boolean,
  snapshot: HouseholdPrintDataSnapshot,
  renderOptions: PrintRenderOptions,
  onSelectPageIndex: (Int) -> Unit,
  onMoveUp: (PrintableSheetType) -> Unit,
  onMoveDown: (PrintableSheetType) -> Unit,
  onOpenZoom: () -> Unit,
  modifier: Modifier = Modifier
) {
  val activeSheet = selectedSheets.getOrNull(activeIndex)
  val paperRatio = renderOptions.paperSize.pdfWidthPts.toFloat() / renderOptions.paperSize.pdfHeightPts.toFloat()

  GlassCard(modifier = modifier.fillMaxWidth().testTag("print_live_preview_card")) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Live Page Preview",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = if (activeSheet != null) {
              "Page ${activeIndex + 1} of ${selectedSheets.size}: ${activeSheet.title}"
            } else {
              "Select at least one sheet below to preview"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        if (activeSheet != null) {
          IconButton(
            onClick = onOpenZoom,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("btn_zoom_page_preview")
          ) {
            Icon(Icons.Filled.ZoomIn, contentDescription = "Inspect full page preview")
          }
        }
      }

      if (selectedSheets.isNotEmpty()) {
        // Horizontal Page Pager Tabs with Reorder Controls
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          selectedSheets.forEachIndexed { idx, sheet ->
            FilterChip(
              selected = idx == activeIndex,
              onClick = { onSelectPageIndex(idx) },
              label = { Text("${idx + 1}. ${sheet.shortTitle}", maxLines = 1) },
              modifier = Modifier.testTag("preview_page_chip_$idx")
            )
          }
        }
      }

      if (activeSheet == null) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Icon(
              Icons.Filled.Description,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Your Print Packet is Empty",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Choose a preset above or check sheets in the catalog to assemble your printout.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      } else {
        val isSparse = remember(activeSheet, snapshot, renderOptions) {
          HouseholdPrintPacketEngine.isSheetSparse(activeSheet, snapshot, renderOptions)
        }
        if (isSparse) {
          SemanticStatusPill(
            text = "Includes clean blank write-in rows for refrigerator or clipboard notes",
            tone = StatusPillTone.NEUTRAL
          )
        }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 260.dp, max = 380.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable { onOpenZoom() }
            .padding(12.dp),
          contentAlignment = Alignment.Center
        ) {
          AnimatedContent(
            targetState = Triple(previewBitmap, isRendering, activeSheet),
            label = "print_preview_crossfade"
          ) { (bmp, loading, _) ->
            if (bmp != null && !bmp.isRecycled) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                shadowElevation = 6.dp,
                color = Color.White,
                modifier = Modifier
                  .fillMaxHeight()
                  .aspectRatio(paperRatio, matchHeightConstraintsFirst = true)
              ) {
                Image(
                  bitmap = bmp.asImageBitmap(),
                  contentDescription = "Preview of ${activeSheet.title}",
                  contentScale = ContentScale.Fit,
                  modifier = Modifier.fillMaxSize()
                )
              }
            } else if (loading) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                Text(
                  text = "Rendering ${renderOptions.inkMode.shortLabel} preview…",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            } else {
              Text(
                text = "Tap Print or Share to generate PDF",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        // Quick Page Reorder Row
        if (selectedSheets.size > 1) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Page Order (${activeIndex + 1}/${selectedSheets.size})",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(
                onClick = { onMoveUp(activeSheet) },
                enabled = activeIndex > 0,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_move_page_up")
              ) {
                Icon(Icons.Filled.ArrowUpward, contentDescription = "Move page earlier", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Earlier")
              }
              OutlinedButton(
                onClick = { onMoveDown(activeSheet) },
                enabled = activeIndex < selectedSheets.lastIndex,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_move_page_down")
              ) {
                Icon(Icons.Filled.ArrowDownward, contentDescription = "Move page later", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Later")
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrintStyleAndPrivacyCard(
  renderOptions: PrintRenderOptions,
  onSetInkMode: (PrintInkMode) -> Unit,
  onSetPaperSize: (PrintPaperSize) -> Unit,
  onSetDateWindowDays: (Int) -> Unit,
  onToggleIncludeBranding: () -> Unit,
  onToggleIncludePrivateNotes: () -> Unit
) {
  GlassCard(modifier = Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = "Print Style, Paper & Privacy",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )

      // Ink Mode Row
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Ink Style",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          PrintInkMode.entries.forEach { mode ->
            val selected = renderOptions.inkMode == mode
            FilterChip(
              selected = selected,
              onClick = { onSetInkMode(mode) },
              leadingIcon = {
                Icon(
                  imageVector = if (mode == PrintInkMode.COLOR) Icons.Filled.Palette else Icons.Filled.Eco,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
              },
              label = { Text(mode.displayName) },
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag(if (mode == PrintInkMode.COLOR) "print_ink_color" else "print_ink_saver")
            )
          }
        }
      }

      // Paper Size & Date Window
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        PrintPaperSize.entries.forEach { size ->
          FilterChip(
            selected = renderOptions.paperSize == size,
            onClick = { onSetPaperSize(size) },
            label = { Text(size.shortLabel) },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag(if (size == PrintPaperSize.A4) "print_paper_a4" else "print_paper_letter")
          )
        }
        listOf(7 to "7 Days", 30 to "30 Days", 365 to "Full Year").forEach { (days, label) ->
          FilterChip(
            selected = renderOptions.dateWindowDays == days,
            onClick = { onSetDateWindowDays(days) },
            label = { Text(label) },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("print_window_$days")
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Household Branding Header", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
          Text(
            "Include your FamilyOS name & custom crest on each sheet",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Switch(
          checked = renderOptions.includeBrandingHeader,
          onCheckedChange = { onToggleIncludeBranding() },
          modifier = Modifier.testTag("switch_print_branding")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
          )
          Column {
            Text("Include Private Notes & Contacts", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
              "Off by default so fridge printouts stay safe for guests & family",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Switch(
          checked = renderOptions.includePrivateNotes,
          onCheckedChange = { onToggleIncludePrivateNotes() },
          modifier = Modifier.testTag("switch_print_private_notes")
        )
      }
    }
  }
}

@Composable
private fun PrintCustomPacketCatalogCard(
  snapshot: HouseholdPrintDataSnapshot,
  selectedSheets: List<PrintableSheetType>,
  renderOptions: PrintRenderOptions,
  onToggleSheet: (PrintableSheetType) -> Unit,
  onMoveSheetUp: (PrintableSheetType) -> Unit,
  onMoveSheetDown: (PrintableSheetType) -> Unit,
  onClearSelection: () -> Unit
) {
  GlassCard(modifier = Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Custom Packet Builder",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Toggle any combination of FamilyOS sheets (${selectedSheets.size} selected)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        if (selectedSheets.isNotEmpty()) {
          TextButton(
            onClick = onClearSelection,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_clear_print_selection")
          ) {
            Text("Clear All")
          }
        }
      }

      PrintSheetCategory.entries.forEach { category ->
        val sheetsInCat = PrintableSheetType.entries.filter { it.category == category }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = category.displayName.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
          )

          sheetsInCat.forEach { sheet ->
            val orderIdx = selectedSheets.indexOf(sheet)
            val isChecked = orderIdx >= 0
            val summaryText = remember(sheet, snapshot, renderOptions) {
              HouseholdPrintPacketEngine.summarizeSheetContent(sheet, snapshot, renderOptions)
            }

            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onToggleSheet(sheet) }
                .testTag("print_sheet_row_${sheet.name.lowercase()}"),
              shape = RoundedCornerShape(14.dp),
              color = if (isChecked) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
              } else {
                MaterialTheme.colorScheme.surface
              },
              border = BorderStroke(
                width = if (isChecked) 1.5.dp else 1.dp,
                color = if (isChecked) {
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                } else {
                  MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                }
              )
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Checkbox(
                  checked = isChecked,
                  onCheckedChange = { onToggleSheet(sheet) }
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Text(
                      text = sheet.title,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false)
                    )
                    if (sheet.isNewUpgradeSheet) {
                      Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                      ) {
                        Text(
                          text = "NEW",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onTertiaryContainer,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                      }
                    }
                  }
                  Text(
                    text = "${sheet.subtitle} • $summaryText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                if (isChecked) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = "${orderIdx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                      )
                    }
                    if (selectedSheets.size > 1) {
                      IconButton(
                        onClick = { onMoveSheetUp(sheet) },
                        enabled = orderIdx > 0,
                        modifier = Modifier.size(48.dp)
                      ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Move ${sheet.shortTitle} up", modifier = Modifier.size(18.dp))
                      }
                      IconButton(
                        onClick = { onMoveSheetDown(sheet) },
                        enabled = orderIdx < selectedSheets.lastIndex,
                        modifier = Modifier.size(48.dp)
                      ) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Move ${sheet.shortTitle} down", modifier = Modifier.size(18.dp))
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
}

@Composable
private fun DesktopCsvExportsCard(
  onExportCsv: (DesktopCsvExportDataset) -> Unit
) {
  GlassCard(modifier = Modifier.fillMaxWidth().testTag("print_desktop_csv_exports_card")) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = Icons.Filled.TableChart,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Desktop CSV Spreadsheets (Excel-Ready)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = "Save UTF-8 CSV tables directly to your laptop folder for Microsoft Excel or Google Sheets.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      HorizontalDivider()
      DesktopCsvExportDataset.entries.forEach { dataset ->
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .desktopHoverSurface(
              shape = RoundedCornerShape(12.dp),
              onClick = { onExportCsv(dataset) }
            )
            .testTag("print_csv_export_${dataset.fileSlug}"),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Description,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = dataset.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = dataset.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
            IconButton(
              onClick = { onExportCsv(dataset) },
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(
                imageVector = Icons.Filled.Download,
                contentDescription = "Save ${dataset.title} CSV"
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PrintActionBar(
  selectedCount: Int,
  paperLabel: String,
  inkLabel: String,
  isExporting: Boolean,
  onPrint: () -> Unit,
  onSavePdf: () -> Unit,
  onSharePdf: () -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Button(
        onClick = onPrint,
        enabled = selectedCount > 0 && !isExporting,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .testTag("btn_print_packet"),
        shape = RoundedCornerShape(14.dp)
      ) {
        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (selectedCount > 0) "Print ($selectedCount)" else "Select Pages",
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )
      }

      FilledTonalButton(
        onClick = onSavePdf,
        enabled = selectedCount > 0 && !isExporting,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .testTag("btn_save_packet_pdf"),
        shape = RoundedCornerShape(14.dp)
      ) {
        if (isExporting) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        } else {
          Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Save PDF",
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )
      }

      OutlinedButton(
        onClick = onSharePdf,
        enabled = selectedCount > 0 && !isExporting,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("btn_share_packet_pdf"),
        shape = RoundedCornerShape(14.dp)
      ) {
        Icon(Icons.Filled.Share, contentDescription = "Share PDF", modifier = Modifier.size(18.dp))
      }
    }
    Text(
      text = if (selectedCount > 0) {
        "Ready: $selectedCount ${if (selectedCount == 1) "page" else "pages"} • $paperLabel • $inkLabel"
      } else {
        "Check at least one household sheet above to enable printing, saving PDF, or sharing."
      },
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}

@Composable
private fun FullScreenPagePreviewDialog(
  sheet: PrintableSheetType,
  pageNumber: Int,
  totalPages: Int,
  snapshot: HouseholdPrintDataSnapshot,
  renderOptions: PrintRenderOptions,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  var fullBmp by remember { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(sheet, renderOptions, pageNumber, totalPages) {
    val bmp = withContext(Dispatchers.Default) {
      runCatching {
        HouseholdPrintPacketEngine.renderSheetBitmap(
          sheet = sheet,
          snapshot = snapshot,
          options = renderOptions,
          pageNumber = pageNumber,
          totalPages = totalPages,
          scale = 0.85f,
          context = context
        )
      }.getOrNull()
    }
    val old = fullBmp
    fullBmp = bmp
    if (old != null && old !== bmp && !old.isRecycled) old.recycle()
  }

  DisposableEffect(Unit) {
    onDispose {
      fullBmp?.let { if (!it.isRecycled) it.recycle() }
      fullBmp = null
    }
  }

  com.example.familyos.ui.components.SafeAreaDialogHost(
    onDismissRequest = onDismiss,
    dismissOnClickOutside = true,
    backdropColor = Color(0xCC090D16),
    modifier = Modifier.padding(14.dp)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              sheet.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              "Page $pageNumber of $totalPages • ${renderOptions.paperSize.displayName} • ${renderOptions.inkMode.displayName}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_close_zoom_preview")
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Close preview")
          }
        }
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(8.dp),
          contentAlignment = Alignment.Center
        ) {
          val bmp = fullBmp
          if (bmp != null && !bmp.isRecycled) {
            Image(
              bitmap = bmp.asImageBitmap(),
              contentDescription = "High resolution preview of ${sheet.title}",
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize()
            )
          } else {
            CircularProgressIndicator()
          }
        }
      }
    }
  }
}

@Composable
fun PrintCenterScreenHost(
  viewModel: com.example.familyos.ui.MainViewModel,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val selectedSheets by viewModel.printCenterSelectedSheets.collectAsStateWithLifecycle()
  val activePreset by viewModel.printCenterActivePreset.collectAsStateWithLifecycle()
  val renderOptions by viewModel.printCenterRenderOptions.collectAsStateWithLifecycle()
  val activePreviewIndex by viewModel.printCenterActivePreviewIndex.collectAsStateWithLifecycle()

  // Observe key household data version signals so preview refreshes automatically if data changes
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()
  val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
  val foodBudget by viewModel.foodBudget.collectAsStateWithLifecycle()
  val giftBudgetPlan by viewModel.giftBudgetPlan.collectAsStateWithLifecycle()
  val upcomingDates by viewModel.upcomingRelationshipDates.collectAsStateWithLifecycle()
  val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
  val maintenanceTasks by viewModel.maintenanceTasks.collectAsStateWithLifecycle()
  val outfitPlans by viewModel.outfitPlans.collectAsStateWithLifecycle()
  val healthSnapshot by viewModel.healthMedicineSnapshot.collectAsStateWithLifecycle()
  val emergencySnapshot by viewModel.emergencySnapshot.collectAsStateWithLifecycle()

  val snapshot = remember(
    householdName,
    selectedDate,
    foodBudget,
    giftBudgetPlan,
    upcomingDates,
    calendarEvents,
    maintenanceTasks,
    outfitPlans
  ) {
    viewModel.buildHouseholdPrintSnapshot()
  }

  PrintCenterScreen(
    snapshot = snapshot,
    selectedSheets = selectedSheets,
    activePreset = activePreset,
    renderOptions = renderOptions,
    activePreviewIndex = activePreviewIndex,
    onSelectPreset = { viewModel.selectPrintPreset(it) },
    onToggleSheet = { viewModel.togglePrintSheet(it) },
    onMoveSheetUp = { viewModel.movePrintSheetUp(it) },
    onMoveSheetDown = { viewModel.movePrintSheetDown(it) },
    onClearSelection = { viewModel.clearPrintSelection() },
    onSetInkMode = { viewModel.setPrintInkMode(it) },
    onSetPaperSize = { viewModel.setPrintPaperSize(it) },
    onSetDateWindowDays = { viewModel.setPrintDateWindowDays(it) },
    onToggleIncludeBranding = { viewModel.togglePrintIncludeBranding() },
    onToggleIncludePrivateNotes = { viewModel.togglePrintIncludePrivateNotes() },
    onSetActivePreviewIndex = { viewModel.setPrintActivePreviewIndex(it) },
    onDispatchResult = { actionLabel, success, pageCount ->
      viewModel.notifyPrintDispatchResult(actionLabel, success, pageCount)
    },
    onBack = onBack,
    healthSnapshot = healthSnapshot,
    emergencySnapshot = emergencySnapshot,
    modifier = modifier
  )
}

