package com.example.familyos.ui.components

import com.example.familyos.ui.*
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.familyos.domain.HouseholdPrintPacketEngine
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.PrintInkMode
import com.example.familyos.model.PrintPaperSize
import com.example.familyos.model.PrintRenderOptions
import com.example.familyos.model.PrintableSheetType
import com.example.familyos.ui.delegates.QuickPrintSheetRequest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Contextual Quick Print modal dialog launched from any FamilyOS module screen
 * (Relationships, Family Calendar, Home Maintenance, Wardrobe/Outfits, Household Budget).
 * Offers instant live thumbnail preview, Color / Ink-Saver toggle, A4 / US Letter switch,
 * Print Now, Share PDF, and "Customize in Print Center".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickPrintSheetDialog(
  request: QuickPrintSheetRequest,
  snapshot: HouseholdPrintDataSnapshot,
  renderOptions: PrintRenderOptions,
  onSetInkMode: (PrintInkMode) -> Unit,
  onSetPaperSize: (PrintPaperSize) -> Unit,
  onOpenInPrintCenter: (List<PrintableSheetType>, Int?) -> Unit,
  onDispatchResult: (actionLabel: String, success: Boolean, pageCount: Int) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var chosenSheets by remember(request) { mutableStateOf(request.sheets) }
  var isBusy by remember { mutableStateOf(false) }
  var previewBmp by remember { mutableStateOf<Bitmap?>(null) }

  val effectiveOptions = remember(renderOptions, request.recommendedDateWindowDays) {
    val recDays = request.recommendedDateWindowDays
    if (recDays != null) renderOptions.copy(dateWindowDays = recDays) else renderOptions
  }

  val firstSheet = chosenSheets.firstOrNull()

  LaunchedEffect(firstSheet, effectiveOptions, snapshot) {
    if (firstSheet == null) {
      previewBmp = null
      return@LaunchedEffect
    }
    val bmp = withContext(Dispatchers.Default) {
      runCatching {
        HouseholdPrintPacketEngine.renderSheetBitmap(
          sheet = firstSheet,
          snapshot = snapshot,
          options = effectiveOptions,
          pageNumber = 1,
          totalPages = chosenSheets.size.coerceAtLeast(1),
          scale = 0.45f,
          context = context
        )
      }.getOrNull()
    }
    val old = previewBmp
    previewBmp = bmp
    if (old != null && old !== bmp && !old.isRecycled) old.recycle()
  }

  DisposableEffect(Unit) {
    onDispose {
      previewBmp?.let { if (!it.isRecycled) it.recycle() }
      previewBmp = null
    }
  }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("quick_print_dialog"),
    title = request.title,
    subtitle = request.subtitle,
    maxWidth = 520.dp,
    shape = RoundedCornerShape(24.dp),
    contentSpacing = 10.dp,
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        FilledTonalButton(
          onClick = {
            if (!isBusy && chosenSheets.isNotEmpty()) {
              scope.launch {
                isBusy = true
                val ok = withContext(Dispatchers.IO) {
                  HouseholdPrintPacketEngine.sharePacketPdf(
                    context = context,
                    packetTitle = request.title,
                    sheets = chosenSheets,
                    snapshot = snapshot,
                    options = effectiveOptions
                  )
                }
                isBusy = false
                onDispatchResult("Shared PDF", ok, chosenSheets.size)
                if (ok) onDismiss()
              }
            }
          },
          enabled = !isBusy && chosenSheets.isNotEmpty(),
          shape = RoundedCornerShape(12.dp),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("quick_print_share_button")
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Share PDF", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }

        Button(
          onClick = {
            if (!isBusy && chosenSheets.isNotEmpty()) {
              val ok = HouseholdPrintPacketEngine.printPacket(
                context = context,
                packetTitle = request.title,
                sheets = chosenSheets,
                snapshot = snapshot,
                options = effectiveOptions
              )
              onDispatchResult("Print dialog", ok, chosenSheets.size)
              if (ok) onDismiss()
            }
          },
          enabled = !isBusy && chosenSheets.isNotEmpty(),
          shape = RoundedCornerShape(12.dp),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("quick_print_now_button")
        ) {
          Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Print", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  ) {
    if (request.sheets.size > 1) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        request.sheets.forEach { sheet ->
          val selected = sheet in chosenSheets
          FilterChip(
            selected = selected,
            onClick = {
              chosenSheets = if (selected) {
                if (chosenSheets.size > 1) chosenSheets - sheet else chosenSheets
              } else {
                chosenSheets + sheet
              }
            },
            label = { Text(sheet.shortTitle) }
          )
        }
      }
    }

    val metrics = rememberResponsiveMetrics()
    val previewBoxHeight = if (metrics.isShortHeight || metrics.screenHeightDp < 560) 136.dp else 196.dp
    val previewPageHeight = (previewBoxHeight - 16.dp).coerceAtLeast(100.dp)
    val ratio = effectiveOptions.paperSize.pdfWidthPts.toFloat() / effectiveOptions.paperSize.pdfHeightPts.toFloat()
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(previewBoxHeight)
        .clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
        .padding(8.dp),
      contentAlignment = Alignment.Center
    ) {
      val bmp = previewBmp
      if (bmp != null && !bmp.isRecycled) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          shadowElevation = 4.dp,
          color = Color.White,
          modifier = Modifier
            .height(previewPageHeight)
            .aspectRatio(ratio, matchHeightConstraintsFirst = true)
        ) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Quick print preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
          )
        }
      } else {
        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      PrintInkMode.entries.forEach { mode ->
        FilterChip(
          selected = effectiveOptions.inkMode == mode,
          onClick = { onSetInkMode(mode) },
          leadingIcon = {
            Icon(
              imageVector = if (mode == PrintInkMode.COLOR) Icons.Filled.Palette else Icons.Filled.Eco,
              contentDescription = null,
              modifier = Modifier.size(14.dp)
            )
          },
          label = { Text(mode.shortLabel) }
        )
      }
      PrintPaperSize.entries.forEach { size ->
        FilterChip(
          selected = effectiveOptions.paperSize == size,
          onClick = { onSetPaperSize(size) },
          label = { Text(size.shortLabel) }
        )
      }
    }

    OutlinedButton(
      onClick = { onOpenInPrintCenter(chosenSheets, request.recommendedDateWindowDays) },
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .testTag("quick_print_open_center_button"),
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
      Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = "Customize & Combine in Print Center",
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun QuickPrintSheetHost(
  viewModel: com.example.familyos.ui.MainViewModel
) {
  val request by viewModel.quickPrintRequest.collectAsStateWithLifecycle()
  val renderOptions by viewModel.printCenterRenderOptions.collectAsStateWithLifecycle()

  request?.let { activeRequest ->
    val snapshot = remember(activeRequest) {
      viewModel.buildHouseholdPrintSnapshot()
    }
    QuickPrintSheetDialog(
      request = activeRequest,
      snapshot = snapshot,
      renderOptions = renderOptions,
      onSetInkMode = { viewModel.setPrintInkMode(it) },
      onSetPaperSize = { viewModel.setPrintPaperSize(it) },
      onOpenInPrintCenter = { sheets, recDays ->
        viewModel.openPrintCenterWithSheets(sheets, recDays)
      },
      onDispatchResult = { actionLabel, success, pageCount ->
        viewModel.notifyPrintDispatchResult(actionLabel, success, pageCount)
      },
      onDismiss = { viewModel.dismissQuickPrint() }
    )
  }
}

