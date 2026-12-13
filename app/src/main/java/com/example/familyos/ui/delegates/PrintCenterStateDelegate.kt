package com.example.familyos.ui.delegates

import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.model.PrintInkMode
import com.example.familyos.model.PrintPacketPreset
import com.example.familyos.model.PrintPaperSize
import com.example.familyos.model.PrintRenderOptions
import com.example.familyos.model.PrintableSheetType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuickPrintSheetRequest(
  val title: String,
  val subtitle: String,
  val sheets: List<PrintableSheetType>,
  val recommendedDateWindowDays: Int? = null
)

class PrintCenterStateDelegate(
  private val scope: CoroutineScope,
  private val settingsStorageManager: SettingsStorageManager,
  private val onOpenPrintCenterScreen: () -> Unit,
  private val showBanner: (String) -> Unit
) {
  private val _selectedSheets = MutableStateFlow(PrintPacketPreset.WEEKLY_FRIDGE_PACK.sheets)
  val selectedSheets: StateFlow<List<PrintableSheetType>> = _selectedSheets.asStateFlow()

  private val _activePreset = MutableStateFlow<PrintPacketPreset?>(PrintPacketPreset.WEEKLY_FRIDGE_PACK)
  val activePreset: StateFlow<PrintPacketPreset?> = _activePreset.asStateFlow()

  private val _renderOptions = MutableStateFlow(PrintRenderOptions())
  val renderOptions: StateFlow<PrintRenderOptions> = _renderOptions.asStateFlow()

  private val _activePreviewIndex = MutableStateFlow(0)
  val activePreviewIndex: StateFlow<Int> = _activePreviewIndex.asStateFlow()

  private val _quickPrintRequest = MutableStateFlow<QuickPrintSheetRequest?>(null)
  val quickPrintRequest: StateFlow<QuickPrintSheetRequest?> = _quickPrintRequest.asStateFlow()

  @Volatile
  private var hasLocalMutation = false

  init {
    scope.launch {
      val bundle = settingsStorageManager.getCurrentBundle()
      if (hasLocalMutation) return@launch
      val loadedOptions = PrintRenderOptions(
        inkMode = PrintInkMode.entries.firstOrNull { it.name == bundle.printCenterInkMode } ?: PrintInkMode.COLOR,
        paperSize = PrintPaperSize.entries.firstOrNull { it.name == bundle.printCenterPaperSize } ?: PrintPaperSize.A4,
        dateWindowDays = bundle.printCenterDateWindowDays.coerceIn(7, 365),
        includeBrandingHeader = bundle.printCenterIncludeBranding,
        includePrivateNotes = false
      )
      _renderOptions.value = loadedOptions

      val restoredSheets = bundle.printCenterSelectedSheetsCsv
        .split(",")
        .mapNotNull { token -> PrintableSheetType.entries.firstOrNull { it.name == token.trim() } }
        .distinct()
      if (restoredSheets.isNotEmpty()) {
        _selectedSheets.value = restoredSheets
        _activePreset.value = resolveMatchingPreset(restoredSheets)
      }
    }
  }

  private fun resolveMatchingPreset(sheets: List<PrintableSheetType>): PrintPacketPreset? {
    return PrintPacketPreset.entries.firstOrNull { it.sheets == sheets }
  }

  private fun persistCurrentPrefs() {
    val opts = _renderOptions.value
    val csv = _selectedSheets.value.joinToString(",") { it.name }
    scope.launch {
      settingsStorageManager.savePrintCenterPreferences(
        inkModeName = opts.inkMode.name,
        paperSizeName = opts.paperSize.name,
        dateWindowDays = opts.dateWindowDays,
        includeBrandingHeader = opts.includeBrandingHeader,
        selectedSheetsCsv = csv
      )
    }
  }

  fun selectPreset(preset: PrintPacketPreset) {
    hasLocalMutation = true
    _selectedSheets.value = preset.sheets
    _activePreset.value = preset
    _activePreviewIndex.value = 0
    if (preset == PrintPacketPreset.WEEKLY_FRIDGE_PACK) {
      _renderOptions.value = _renderOptions.value.copy(dateWindowDays = 30)
    } else if (preset == PrintPacketPreset.RELATIONSHIPS_GIFT_BINDER) {
      _renderOptions.value = _renderOptions.value.copy(dateWindowDays = 365)
    }
    persistCurrentPrefs()
  }

  fun toggleSheet(sheet: PrintableSheetType) {
    hasLocalMutation = true
    val current = _selectedSheets.value.toMutableList()
    if (sheet in current) {
      current.remove(sheet)
    } else {
      current.add(sheet)
    }
    _selectedSheets.value = current
    _activePreset.value = resolveMatchingPreset(current)
    _activePreviewIndex.value = _activePreviewIndex.value.coerceIn(0, (current.size - 1).coerceAtLeast(0))
    persistCurrentPrefs()
  }

  fun moveSheetUp(sheet: PrintableSheetType) {
    val current = _selectedSheets.value.toMutableList()
    val idx = current.indexOf(sheet)
    if (idx > 0) {
      hasLocalMutation = true
      current[idx] = current[idx - 1]
      current[idx - 1] = sheet
      _selectedSheets.value = current
      _activePreset.value = resolveMatchingPreset(current)
      _activePreviewIndex.value = idx - 1
      persistCurrentPrefs()
    }
  }

  fun moveSheetDown(sheet: PrintableSheetType) {
    val current = _selectedSheets.value.toMutableList()
    val idx = current.indexOf(sheet)
    if (idx in 0 until current.lastIndex) {
      hasLocalMutation = true
      current[idx] = current[idx + 1]
      current[idx + 1] = sheet
      _selectedSheets.value = current
      _activePreset.value = resolveMatchingPreset(current)
      _activePreviewIndex.value = idx + 1
      persistCurrentPrefs()
    }
  }

  fun clearSelection() {
    hasLocalMutation = true
    _selectedSheets.value = emptyList()
    _activePreset.value = null
    _activePreviewIndex.value = 0
    persistCurrentPrefs()
  }

  fun setInkMode(mode: PrintInkMode) {
    if (_renderOptions.value.inkMode == mode) return
    hasLocalMutation = true
    _renderOptions.value = _renderOptions.value.copy(inkMode = mode)
    persistCurrentPrefs()
  }

  fun setPaperSize(size: PrintPaperSize) {
    if (_renderOptions.value.paperSize == size) return
    hasLocalMutation = true
    _renderOptions.value = _renderOptions.value.copy(paperSize = size)
    persistCurrentPrefs()
  }

  fun setDateWindowDays(days: Int) {
    val clamped = days.coerceIn(7, 365)
    if (_renderOptions.value.dateWindowDays == clamped) return
    hasLocalMutation = true
    _renderOptions.value = _renderOptions.value.copy(dateWindowDays = clamped)
    persistCurrentPrefs()
  }

  fun toggleIncludeBranding() {
    hasLocalMutation = true
    _renderOptions.value = _renderOptions.value.copy(
      includeBrandingHeader = !_renderOptions.value.includeBrandingHeader
    )
    persistCurrentPrefs()
  }

  fun toggleIncludePrivateNotes() {
    hasLocalMutation = true
    _renderOptions.value = _renderOptions.value.copy(
      includePrivateNotes = !_renderOptions.value.includePrivateNotes
    )
  }

  fun setActivePreviewIndex(index: Int) {
    val maxIdx = (_selectedSheets.value.size - 1).coerceAtLeast(0)
    _activePreviewIndex.value = index.coerceIn(0, maxIdx)
  }

  fun openQuickPrint(
    title: String,
    subtitle: String = "Preview, toggle Ink-Saver, print or share PDF",
    sheets: List<PrintableSheetType>,
    recommendedDateWindowDays: Int? = null
  ) {
    if (sheets.isEmpty()) return
    _quickPrintRequest.value = QuickPrintSheetRequest(
      title = title,
      subtitle = subtitle,
      sheets = sheets.distinct(),
      recommendedDateWindowDays = recommendedDateWindowDays
    )
  }

  fun dismissQuickPrint() {
    _quickPrintRequest.value = null
  }

  fun openPrintCenterWithSheets(
    sheets: List<PrintableSheetType>,
    recommendedDateWindowDays: Int? = null
  ) {
    hasLocalMutation = true
    val clean = sheets.distinct()
    if (clean.isNotEmpty()) {
      _selectedSheets.value = clean
      _activePreset.value = resolveMatchingPreset(clean)
      _activePreviewIndex.value = 0
    }
    if (recommendedDateWindowDays != null) {
      _renderOptions.value = _renderOptions.value.copy(dateWindowDays = recommendedDateWindowDays.coerceIn(7, 365))
    }
    _quickPrintRequest.value = null
    persistCurrentPrefs()
    onOpenPrintCenterScreen()
  }

  fun notifyPrintDispatchResult(actionLabel: String, success: Boolean, pageCount: Int) {
    if (success) {
      showBanner("$actionLabel ready ($pageCount ${if (pageCount == 1) "page" else "pages"}).")
    } else {
      showBanner("Could not start $actionLabel. Please check selected pages and try again.")
    }
  }
}
