package com.example.notebookia.ui.ink

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix as ComposeMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStrokeStyle
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputEventHandler
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.withSave
import androidx.ink.authoring.compose.InProgressStrokes
import androidx.ink.brush.Brush
import androidx.ink.brush.StockBrushes
import androidx.ink.brush.TextureBitmapStore
import androidx.ink.brush.compose.composeColor
import androidx.ink.brush.compose.createWithComposeColor
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import androidx.ink.strokes.Stroke as InkStroke
import androidx.ink.strokes.StrokeInput
import com.example.notebookia.data.ai.AiCredentialStore
import com.example.notebookia.data.ai.AiProvider
import com.example.notebookia.data.document.DocumentFormat
import com.example.notebookia.data.document.DocumentIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class TextRibbonTab { HOME, INSERT, REVIEW }

private const val SMART_SHAPE_HOLD_MS = 1_100L
private const val RAIL_AUTO_HIDE_DELAY_MS = 2_000L
private const val MAX_HISTORY_SIZE = 60
private val sharedTextureStore = TextureBitmapStore { null }

@Composable
internal fun InkPlaygroundScreen(
    sessionId: String,
    initialTitle: String,
    noteStore: InkNoteStore,
    onNoteSaved: (InkNoteSummary) -> Unit,
    initialPaperStyle: PaperStyle = PaperStyle.DOT,
    documentUri: Uri? = null,
    startInTextMode: Boolean = false,
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val credentialStore = remember(context) { AiCredentialStore(context.applicationContext) }

    // Document & undo/redo state
    var elements by remember(sessionId) { mutableStateOf(emptyList<CanvasElement>()) }
    var pendingStrokes by remember(sessionId) { mutableStateOf(emptyList<CanvasElement.Ink>()) }
    val history = remember(sessionId) { mutableListOf(emptyList<CanvasElement>()) }
    var historyIndex by remember(sessionId) { mutableIntStateOf(0) }
    var noteTitle by rememberSaveable(sessionId) { mutableStateOf(initialTitle) }
    var noteText by rememberSaveable(sessionId) { mutableStateOf("") }
    var isWordNoteOpen by rememberSaveable(sessionId) { mutableStateOf(false) }
    var persistedDocumentUri by rememberSaveable(sessionId) { mutableStateOf<String?>(null) }
    var noteLoaded by remember(sessionId) { mutableStateOf(false) }
    var loadError by remember(sessionId) { mutableStateOf<String?>(null) }
    var editRevision by remember(sessionId) { mutableIntStateOf(0) }
    var savedRevision by remember(sessionId) { mutableIntStateOf(0) }
    var isSavingNote by remember(sessionId) { mutableStateOf(false) }
    var showSaveMenu by remember { mutableStateOf(false) }
    var pendingExportFormat by remember { mutableStateOf(DocumentFormat.PDF) }
    var showExitConfirmation by rememberSaveable(sessionId) { mutableStateOf(false) }
    var showTitleEditor by rememberSaveable(sessionId) { mutableStateOf(false) }
    var titleDraft by rememberSaveable(sessionId) { mutableStateOf(initialTitle) }

    // Tool & style state
    var selectedTool by rememberSaveable(sessionId) {
        mutableStateOf(if (startInTextMode) DrawingTool.TEXT else DrawingTool.PEN)
    }
    var lastInkTool by rememberSaveable { mutableStateOf(DrawingTool.PEN) }
    var lastShapeTool by rememberSaveable { mutableStateOf(DrawingTool.LINE) }
    var selectedColor by remember { mutableStateOf(inkColors.first()) }
    var brushSize by rememberSaveable { mutableFloatStateOf(4f) }
    var eraserRadius by rememberSaveable { mutableFloatStateOf(32f) }
    var eraserMode by rememberSaveable { mutableStateOf(EraserMode.OBJECT) }
    var smartShapeEnabled by rememberSaveable { mutableStateOf(true) }
    var paperStyle by rememberSaveable(sessionId, initialPaperStyle) {
        mutableStateOf(initialPaperStyle)
    }

    // Word document mode & formatting state
    var wordStyle by remember(sessionId) {
        mutableStateOf(WordDocumentStyle(isDocumentMode = startInTextMode))
    }
    var selectedWordTab by rememberSaveable(sessionId) { mutableStateOf(WordRibbonTab.HOME) }
    var isRibbonCollapsed by rememberSaveable(sessionId) { mutableStateOf(false) }
    var isReadOnlyMode by rememberSaveable(sessionId) { mutableStateOf(false) }
    var placingFloatingTextBox by remember(sessionId) { mutableStateOf(false) }
    var docTextFieldValue by remember(sessionId) { mutableStateOf(TextFieldValue("")) }
    val textHistory = remember(sessionId) { mutableListOf(TextFieldValue("")) }
    var textHistoryIndex by remember(sessionId) { mutableIntStateOf(0) }
    var showFindReplace by rememberSaveable(sessionId) { mutableStateOf(false) }
    var findQuery by rememberSaveable(sessionId) { mutableStateOf("") }
    var replaceQuery by rememberSaveable(sessionId) { mutableStateOf("") }
    var activeMatchIndex by rememberSaveable(sessionId) { mutableIntStateOf(0) }
    val docScrollState = rememberScrollState()
    val docFocusRequester = remember { FocusRequester() }

    // Text tool state (canvas floating boxes)
    var textFontSize by rememberSaveable { mutableFloatStateOf(18f) }
    var textRibbonTab by rememberSaveable(sessionId) { mutableStateOf(TextRibbonTab.HOME) }
    var textBold by rememberSaveable { mutableStateOf(false) }
    var textItalic by rememberSaveable { mutableStateOf(false) }
    var textHasBackground by rememberSaveable { mutableStateOf(false) }
    var textMaxWidth by rememberSaveable(sessionId) {
        mutableFloatStateOf(
            (screenWidthDp * density.density * 0.68f)
                .coerceIn(420f, 1_100f),
        )
    }
    var editingTextElement by remember { mutableStateOf<CanvasElement.Text?>(null) }
    var pendingNewTextPos by remember { mutableStateOf<Offset?>(null) }
    var canvasTextDraft by remember { mutableStateOf("") }

    // Multi-page PDF state
    var pdfPageBitmap by remember(sessionId) { mutableStateOf<Bitmap?>(null) }
    var currentPageIndex by rememberSaveable(sessionId) { mutableIntStateOf(0) }
    var pdfPageCount by rememberSaveable(sessionId) { mutableIntStateOf(1) }

    // Layers
    val layers = remember(sessionId) { mutableStateListOf(*defaultLayers.toTypedArray()) }
    var activeLayerId by rememberSaveable(sessionId) { mutableIntStateOf(1) }

    // Dock & flyout state
    var isRailVisible by remember { mutableStateOf(true) }
    var isPinned by rememberSaveable { mutableStateOf(false) }
    var activeFlyout by remember { mutableStateOf(FlyoutPanel.NONE) }
    var railInteractionTick by remember { mutableIntStateOf(0) }

    // AI screen & status
    var showAiConnections by rememberSaveable { mutableStateOf(false) }
    var hasConfiguredAi by remember { mutableStateOf(false) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    // Active shape & eraser state
    var shapePreview by remember { mutableStateOf<CanvasElement.Shape?>(null) }
    var smartShapePreview by remember { mutableStateOf<CanvasElement.Shape?>(null) }
    var shapeDragStartWorld by remember { mutableStateOf<Offset?>(null) }
    var previousEraserWorld by remember { mutableStateOf<Offset?>(null) }
    var smartShapeDwellArmed by remember { mutableStateOf(false) }

    // Viewport pan & zoom
    var canvasScale by remember { mutableFloatStateOf(1f) }
    var canvasOffsetX by remember { mutableFloatStateOf(0f) }
    var canvasOffsetY by remember { mutableFloatStateOf(0f) }

    val coroutineScope = rememberCoroutineScope()
    val textFocusRequester = remember { FocusRequester() }
    val latestElements by rememberUpdatedState(elements)
    val latestActiveLayerId by rememberUpdatedState(activeLayerId)
    val latestSmartShape by rememberUpdatedState(smartShapeEnabled)
    val latestCurrentPageIndex by rememberUpdatedState(currentPageIndex)
    val latestSelectedColor by rememberUpdatedState(selectedColor.color)
    val latestBrushSize by rememberUpdatedState(brushSize / canvasScale)

    val renderer = remember { CanvasStrokeRenderer.create(sharedTextureStore) }
    val multiplyPaint = remember { Paint().apply { blendMode = BlendMode.Multiply } }
    val normalPaint = remember { Paint().apply { blendMode = BlendMode.SrcOver } }

    val effectiveDocumentUri = remember(documentUri, persistedDocumentUri) {
        documentUri ?: persistedDocumentUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
    }

    fun markEdited() {
        editRevision++
    }

    suspend fun persistNote(revision: Int): Boolean {
        if (isSavingNote) return false
        isSavingNote = true
        return try {
            val summary = noteStore.save(
                InkNoteSnapshot(
                    id = sessionId,
                    title = noteTitle,
                    paperStyle = paperStyle,
                    elements = elements.toList(),
                    layers = layers.toList(),
                    activeLayerId = activeLayerId,
                    noteText = noteText,
                    documentUri = effectiveDocumentUri?.toString(),
                    wordStyle = wordStyle,
                ),
            )
            savedRevision = revision
            if (editRevision == revision) noteTitle = summary.title
            onNoteSaved(summary)
            statusNotice = "Kaydedildi"
            true
        } catch (error: Exception) {
            statusNotice = error.message?.take(100) ?: "Not kaydedilemedi"
            false
        } finally {
            isSavingNote = false
        }
    }

    fun requestLeave() {
        if (editRevision != savedRevision) showExitConfirmation = true else onBack?.invoke()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val outputUri = result.data?.data
        if (result.resultCode == android.app.Activity.RESULT_OK && outputUri != null) {
            val targetFormat = pendingExportFormat
            val textContent = buildList {
                if (noteText.isNotBlank()) add(noteText)
                elements.filterIsInstance<CanvasElement.Text>()
                    .filter { it.pageIndex == currentPageIndex }
                    .forEach { add(it.text) }
            }.joinToString("\n\n")
            val exportFontSize = if (wordStyle.isDocumentMode) wordStyle.fontSizeSp.toInt() else textFontSize.toInt()
            val exportBold = if (wordStyle.isDocumentMode) wordStyle.bold else textBold
            coroutineScope.launch {
                runCatching {
                    DocumentIO.write(
                        resolver = context.contentResolver,
                        uri = outputUri,
                        format = targetFormat,
                        title = noteTitle,
                        content = textContent,
                        fontSize = exportFontSize,
                        bold = exportBold,
                    )
                }.onSuccess {
                    statusNotice = targetFormat.label + " dosyası dışa aktarıldı"
                }.onFailure {
                    statusNotice = it.message ?: "Dosya dışa aktarılamadı"
                }
            }
        }
    }

    fun exportAs(format: DocumentFormat) {
        pendingExportFormat = format
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = format.mimeType
            putExtra(Intent.EXTRA_TITLE, noteTitle + "." + format.extension)
        }
        exportLauncher.launch(intent)
    }

    // Load saved note once per session
    LaunchedEffect(sessionId, noteStore) {
        noteLoaded = false
        loadError = null
        runCatching { noteStore.load(sessionId) }
            .onSuccess { saved ->
                if (saved != null) {
                    noteTitle = saved.title
                    paperStyle = saved.paperStyle
                    elements = saved.elements
                    layers.clear()
                    layers.addAll(saved.layers)
                    activeLayerId = saved.activeLayerId
                    noteText = saved.noteText
                    docTextFieldValue = TextFieldValue(saved.noteText, TextRange(saved.noteText.length))
                    persistedDocumentUri = saved.documentUri
                    wordStyle = saved.wordStyle
                } else {
                    noteTitle = initialTitle
                    paperStyle = initialPaperStyle
                    noteText = ""
                    docTextFieldValue = TextFieldValue("")
                    persistedDocumentUri = documentUri?.toString()
                    wordStyle = WordDocumentStyle(isDocumentMode = startInTextMode)
                }
                textHistory.clear()
                textHistory.add(docTextFieldValue)
                textHistoryIndex = 0
                pendingStrokes = emptyList()
                history.clear()
                history.add(elements.toList())
                historyIndex = 0
                editRevision = 0
                savedRevision = 0
                noteLoaded = true
            }
            .onFailure { error ->
                loadError = error.message ?: "Not açılamadı."
                statusNotice = loadError
            }
    }

    LaunchedEffect(showAiConnections) {
        if (!showAiConnections) {
            hasConfiguredAi = runCatching {
                AiProvider.entries.any { credentialStore.hasCredential(it) }
            }.getOrDefault(false)
        }
    }

    LaunchedEffect(effectiveDocumentUri, currentPageIndex) {
        val uri = effectiveDocumentUri
        if (uri == null) {
            pdfPageBitmap = null
            pdfPageCount = 1
        } else {
            val renderedPage = runCatching {
                renderPdfPage(context.applicationContext, uri, currentPageIndex)
            }
            renderedPage.onSuccess { (bitmap, count) ->
                pdfPageCount = count.coerceAtLeast(1)
                if (currentPageIndex >= pdfPageCount) {
                    currentPageIndex = pdfPageCount - 1
                } else {
                    pdfPageBitmap = bitmap
                }
            }.onFailure {
                pdfPageBitmap = null
                statusNotice = "PDF sayfası açılamadı"
            }
        }
    }

    // Auto-hide side dock 2 seconds after interaction when no flyout is open and not pinned
    LaunchedEffect(isRailVisible, isPinned, activeFlyout, railInteractionTick) {
        if (isRailVisible && !isPinned && activeFlyout == FlyoutPanel.NONE) {
            delay(RAIL_AUTO_HIDE_DELAY_MS)
            isRailVisible = false
        }
    }

    // Auto-clear transient status notice
    LaunchedEffect(statusNotice) {
        if (statusNotice != null) {
            delay(1_800L)
            statusNotice = null
        }
    }

    // Synchronous wet-to-dry cleanup so there is zero flicker on handoff
    SideEffect {
        if (pendingStrokes.isNotEmpty()) {
            val committedIds = elements.mapTo(HashSet(elements.size)) { it.id }
            pendingStrokes = pendingStrokes.filterNot { it.id in committedIds }
        }
    }

    val activeLayer = layers.getOrNull(activeLayerId)
    val canDrawOnActiveLayer = activeLayer?.isVisible == true && !activeLayer.isLocked
    val latestCanDrawOnActiveLayer by rememberUpdatedState(canDrawOnActiveLayer)
    val inkEnabled = selectedTool.isInk && canDrawOnActiveLayer

    // Active Ink Brush scaled safely for zoom level
    val activeBrush = remember(selectedTool, selectedColor, brushSize, canvasScale, inkEnabled) {
        if (!inkEnabled) {
            null
        } else {
            val family = when (selectedTool) {
                DrawingTool.MARKER -> StockBrushes.marker()
                DrawingTool.HIGHLIGHTER -> StockBrushes.highlighter()
                else -> StockBrushes.pressurePen()
            }
            val color = when (selectedTool) {
                DrawingTool.HIGHLIGHTER -> selectedColor.color.copy(alpha = 0.34f)
                DrawingTool.PENCIL -> selectedColor.color.copy(alpha = 0.62f)
                else -> selectedColor.color
            }
            val profileSize = when (selectedTool) {
                DrawingTool.FINELINER -> min(brushSize, 2.2f)
                DrawingTool.PENCIL -> brushSize * 0.9f
                else -> brushSize
            }
            val worldBrushSize = (profileSize / canvasScale).coerceAtLeast(0.5f)
            val safeEpsilon = (0.1f / canvasScale).coerceIn(0.01f, worldBrushSize * 0.5f)
            Brush.createWithComposeColor(
                family = family,
                color = color,
                size = worldBrushSize,
                epsilon = safeEpsilon,
            )
        }
    }
    val latestBrush by rememberUpdatedState(activeBrush)

    fun commitElements(next: List<CanvasElement>) {
        val snapshot = next.toList()
        if (historyIndex < history.lastIndex) {
            history.subList(historyIndex + 1, history.size).clear()
        }
        history.add(snapshot)
        if (history.size > MAX_HISTORY_SIZE) history.removeAt(0)
        historyIndex = history.lastIndex
        elements = snapshot
        markEdited()
    }

    fun commitActiveText() {
        val text = canvasTextDraft
        val existing = editingTextElement
        val position = pendingNewTextPos
        if (existing != null) {
            val updated = existing.copy(
                text = text,
                color = selectedColor.color,
                fontSize = with(density) { textFontSize.sp.toPx() },
                isBold = textBold,
                isItalic = textItalic,
                hasBackground = textHasBackground,
                maxWidth = textMaxWidth,
            )
            commitElements(
                if (text.isBlank()) elements.filterNot { it.id == existing.id }
                else elements.map { if (it.id == existing.id) updated else it },
            )
        } else if (position != null && text.isNotBlank()) {
            commitElements(
                elements + CanvasElement.Text(
                    id = UUID.randomUUID().toString(),
                    layerId = activeLayerId,
                    position = position,
                    text = text,
                    color = selectedColor.color,
                    fontSize = with(density) { textFontSize.sp.toPx() },
                    isBold = textBold,
                    isItalic = textItalic,
                    hasBackground = textHasBackground,
                    maxWidth = textMaxWidth,
                    pageIndex = currentPageIndex,
                ),
            )
        }
        editingTextElement = null
        pendingNewTextPos = null
        canvasTextDraft = ""
        focusManager.clearFocus()
    }

    LaunchedEffect(noteLoaded, wordStyle.isDocumentMode) {
        if (noteLoaded && wordStyle.isDocumentMode && selectedTool == DrawingTool.TEXT && !isReadOnlyMode) {
            runCatching { docFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(pendingNewTextPos, editingTextElement) {
        if (pendingNewTextPos != null || editingTextElement != null) {
            runCatching { textFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = onBack != null && !showAiConnections) {
        if (isWordNoteOpen) {
            isWordNoteOpen = false
        } else {
            if (pendingNewTextPos != null || editingTextElement != null) commitActiveText()
            requestLeave()
        }
    }

    if (showAiConnections) {
        AiConnectionsScreen { showAiConnections = false }
        return
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Katmanı temizle?") },
            text = {
                Text("\"${activeLayer?.name ?: "Aktif katman"}\" içindeki bu sayfanın çizimleri silinecek.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        commitElements(
                            elements.filterNot {
                                it.layerId == activeLayerId && it.pageIndex == currentPageIndex
                            },
                        )
                        showClearConfirmation = false
                    },
                ) { Text("Temizle", color = Color(0xFFD92D20)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) { Text("Vazgeç") }
            },
        )
    }

    // Helper functions for Word document editing
    fun pushTextHistory(nextValue: TextFieldValue, forceRecord: Boolean = false) {
        val currentRecorded = textHistory.getOrNull(textHistoryIndex)
        val shouldRecord = forceRecord ||
            currentRecorded == null ||
            abs(nextValue.text.length - currentRecorded.text.length) >= 8 ||
            nextValue.text.endsWith(" ") ||
            nextValue.text.endsWith("\n")
        if (shouldRecord && nextValue.text != currentRecorded?.text) {
            if (textHistoryIndex < textHistory.lastIndex) {
                textHistory.subList(textHistoryIndex + 1, textHistory.size).clear()
            }
            textHistory.add(nextValue)
            if (textHistory.size > MAX_HISTORY_SIZE) textHistory.removeAt(0)
            textHistoryIndex = textHistory.lastIndex
        }
    }

    fun updateWordText(nextValue: TextFieldValue, forceHistory: Boolean = false) {
        val clamped = if (nextValue.text.length > 100_000) {
            nextValue.copy(text = nextValue.text.take(100_000))
        } else {
            nextValue
        }
        val textChanged = clamped.text != docTextFieldValue.text
        docTextFieldValue = clamped
        if (textChanged) {
            noteText = clamped.text
            pushTextHistory(clamped, forceRecord = forceHistory)
            markEdited()
        }
    }

    fun insertAtWordCursor(rawSnippet: String) {
        val resolved = when (rawSnippet) {
            "__DATE__" -> SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("tr-TR")).format(Date())
            "__TIME__" -> SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())
            else -> rawSnippet
        }
        val cur = docTextFieldValue
        val start = cur.selection.min.coerceIn(0, cur.text.length)
        val end = cur.selection.max.coerceIn(start, cur.text.length)
        val needsNewline = (resolved.startsWith("• ") || resolved.startsWith("1. ") ||
            resolved.startsWith("☐ ") || resolved.startsWith("#")) &&
            start > 0 && cur.text[start - 1] != '\n'
        val toInsert = if (needsNewline) "\n$resolved" else resolved
        val nextText = (cur.text.substring(0, start) + toInsert + cur.text.substring(end)).take(100_000)
        val nextCursor = (start + toInsert.length).coerceAtMost(nextText.length)
        isReadOnlyMode = false
        selectedTool = DrawingTool.TEXT
        updateWordText(TextFieldValue(nextText, TextRange(nextCursor)), forceHistory = true)
    }

    val findMatches = remember(docTextFieldValue.text, findQuery) {
        val q = findQuery.trim()
        if (q.isEmpty()) emptyList()
        else buildList {
            var idx = docTextFieldValue.text.indexOf(q, ignoreCase = true)
            while (idx >= 0) {
                add(idx until (idx + q.length))
                idx = docTextFieldValue.text.indexOf(q, startIndex = idx + q.length.coerceAtLeast(1), ignoreCase = true)
            }
        }
    }

    val wordCount = remember(docTextFieldValue.text) {
        docTextFieldValue.text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val lineCount = remember(docTextFieldValue.text) {
        if (docTextFieldValue.text.isEmpty()) 1 else docTextFieldValue.text.lineSequence().count()
    }

    val workspaceBgColor = if (wordStyle.isDocumentMode) {
        if (paperStyle.isDark) Color(0xFF0E1117) else Color(0xFFE8ECF2)
    } else {
        paperStyle.backgroundColor
    }

    val canPerformUndo = if (wordStyle.isDocumentMode && selectedTool == DrawingTool.TEXT && textHistoryIndex > 0) {
        true
    } else {
        historyIndex > 0
    }
    val canPerformRedo = if (wordStyle.isDocumentMode && selectedTool == DrawingTool.TEXT && textHistoryIndex < textHistory.lastIndex) {
        true
    } else {
        historyIndex < history.lastIndex
    }

    fun performUndo() {
        if (wordStyle.isDocumentMode && selectedTool == DrawingTool.TEXT && textHistoryIndex > 0) {
            textHistoryIndex--
            val prev = textHistory[textHistoryIndex]
            docTextFieldValue = prev
            noteText = prev.text
            markEdited()
        } else if (historyIndex > 0) {
            historyIndex--
            elements = history[historyIndex]
            markEdited()
        }
    }

    fun performRedo() {
        if (wordStyle.isDocumentMode && selectedTool == DrawingTool.TEXT && textHistoryIndex < textHistory.lastIndex) {
            textHistoryIndex++
            val next = textHistory[textHistoryIndex]
            docTextFieldValue = next
            noteText = next.text
            markEdited()
        } else if (historyIndex < history.lastIndex) {
            historyIndex++
            elements = history[historyIndex]
            markEdited()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(workspaceBgColor),
    ) {
        if (wordStyle.isDocumentMode) {
            WordRibbonBar(
                title = noteTitle,
                isDirty = editRevision != savedRevision,
                isSaving = isSavingNote,
                noteLoaded = noteLoaded,
                selectedTab = selectedWordTab,
                isRibbonCollapsed = isRibbonCollapsed,
                wordStyle = wordStyle,
                paperStyle = paperStyle,
                canvasScale = canvasScale,
                selectedTool = selectedTool,
                canUndo = canPerformUndo,
                canRedo = canPerformRedo,
                isReadOnlyMode = isReadOnlyMode,
                showFindReplace = showFindReplace,
                findQuery = findQuery,
                replaceQuery = replaceQuery,
                matchCount = findMatches.size,
                activeMatchNumber = if (findMatches.isEmpty()) 0 else (activeMatchIndex % findMatches.size) + 1,
                wordCount = wordCount,
                charCount = docTextFieldValue.text.length,
                lineCount = lineCount,
                onBack = onBack?.let {
                    {
                        if (pendingNewTextPos != null || editingTextElement != null) commitActiveText()
                        requestLeave()
                    }
                },
                onEditTitle = { titleDraft = noteTitle; showTitleEditor = true },
                onSaveNote = {
                    commitActiveText()
                    coroutineScope.launch { persistNote(editRevision) }
                },
                onExportFormat = { format ->
                    commitActiveText()
                    exportAs(format)
                },
                onUndo = { performUndo() },
                onRedo = { performRedo() },
                onSelectTab = { tab ->
                    if (selectedWordTab == tab && !isRibbonCollapsed) {
                        isRibbonCollapsed = true
                    } else {
                        selectedWordTab = tab
                        isRibbonCollapsed = false
                    }
                },
                onToggleCollapse = { isRibbonCollapsed = !isRibbonCollapsed },
                onSwitchToTextMode = {
                    if (pendingNewTextPos != null || editingTextElement != null) commitActiveText()
                    placingFloatingTextBox = false
                    selectedTool = DrawingTool.TEXT
                    isReadOnlyMode = false
                },
                onStyleChange = { updated ->
                    wordStyle = updated
                    markEdited()
                },
                onApplyPreset = { preset ->
                    wordStyle = when (preset) {
                        "h1" -> wordStyle.copy(fontSizeSp = 24f, bold = true)
                        "h2" -> wordStyle.copy(fontSizeSp = 20f, bold = true)
                        else -> wordStyle.copy(fontSizeSp = 16f, bold = false)
                    }
                    markEdited()
                },
                onInsertSnippet = { snippet -> insertAtWordCursor(snippet) },
                onInsertTable = {
                    insertAtWordCursor("\n| Sütun 1 | Sütun 2 | Sütun 3 |\n|---|---|---|\n|  |  |  |\n|  |  |  |\n")
                },
                onInsertFloatingTextBox = {
                    selectedTool = DrawingTool.TEXT
                    placingFloatingTextBox = true
                    statusNotice = "Metin kutusu eklemek için sayfaya dokunun"
                },
                onCopyDocumentText = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(ClipData.newPlainText(noteTitle, docTextFieldValue.text))
                    statusNotice = "Metin panoya kopyalandı"
                },
                onSelectPaperStyle = { style ->
                    paperStyle = style
                    markEdited()
                },
                onSetZoom = { targetScale ->
                    canvasScale = targetScale
                    statusNotice = "Yakınlaştırma ${(targetScale * 100).toInt()}%"
                },
                onResetView = {
                    canvasScale = 1f
                    canvasOffsetX = 0f
                    canvasOffsetY = 0f
                    coroutineScope.launch { docScrollState.scrollTo(0) }
                    statusNotice = "Görünüm sıfırlandı"
                },
                onToggleReadOnly = {
                    isReadOnlyMode = !isReadOnlyMode
                    if (isReadOnlyMode) focusManager.clearFocus()
                    statusNotice = if (isReadOnlyMode) "Okuma modu açık" else "Düzenleme modu açık"
                },
                onToggleFindReplace = {
                    showFindReplace = !showFindReplace
                    if (!showFindReplace) findQuery = ""
                },
                onFindQueryChange = {
                    findQuery = it
                    activeMatchIndex = 0
                },
                onReplaceQueryChange = { replaceQuery = it },
                onFindNext = {
                    if (findMatches.isNotEmpty()) {
                        val idx = activeMatchIndex % findMatches.size
                        val range = findMatches[idx]
                        docTextFieldValue = docTextFieldValue.copy(
                            selection = TextRange(range.first, range.last + 1),
                        )
                        activeMatchIndex = (idx + 1) % findMatches.size
                        runCatching { docFocusRequester.requestFocus() }
                    }
                },
                onReplaceCurrent = {
                    if (findMatches.isNotEmpty()) {
                        val idx = (activeMatchIndex - 1).floorMod(findMatches.size)
                        val range = findMatches[idx]
                        val updatedText = docTextFieldValue.text.replaceRange(range, replaceQuery)
                        val nextCursor = (range.first + replaceQuery.length).coerceAtMost(updatedText.length)
                        updateWordText(TextFieldValue(updatedText, TextRange(nextCursor)), forceHistory = true)
                    }
                },
                onReplaceAll = {
                    if (findQuery.isNotBlank() && findMatches.isNotEmpty()) {
                        val count = findMatches.size
                        val updatedText = docTextFieldValue.text.replace(findQuery, replaceQuery, ignoreCase = true)
                        updateWordText(TextFieldValue(updatedText, TextRange(updatedText.length)), forceHistory = true)
                        statusNotice = "$count eşleşme değiştirildi"
                    }
                },
            )
        }

        // Workspace Box (either full-screen canvas or centered Word A4 page + side pen dock)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding(),
        ) {
            val pageWidthDp = if (maxWidth >= 600.dp) {
                minOf(maxWidth - 156.dp, 720.dp)
            } else {
                (maxWidth - 32.dp).coerceAtLeast(260.dp)
            }
            val pageMinHeightDp = pageWidthDp * 1.414f
            val pageTopDp = 18.dp
            val pageLeftPx = if (wordStyle.isDocumentMode) {
                with(density) { ((maxWidth - pageWidthDp) / 2f).coerceAtLeast(0.dp).toPx() }
            } else {
                0f
            }
            val pageTopPx = if (wordStyle.isDocumentMode) {
                with(density) { pageTopDp.toPx() }
            } else {
                0f
            }
            val effectiveOffsetX = if (wordStyle.isDocumentMode) {
                canvasOffsetX + pageLeftPx * canvasScale
            } else {
                canvasOffsetX
            }
            val effectiveOffsetY = if (wordStyle.isDocumentMode) {
                canvasOffsetY + (pageTopPx - docScrollState.value.toFloat()) * canvasScale
            } else {
                canvasOffsetY
            }

            val docScreenToWorldMatrix = remember(canvasScale, effectiveOffsetX, effectiveOffsetY) {
                ComposeMatrix().apply {
                    scale(1f / canvasScale, 1f / canvasScale)
                    translate(-effectiveOffsetX, -effectiveOffsetY)
                }
            }
            val docWorldToScreenAndroidMatrix = remember(canvasScale, effectiveOffsetX, effectiveOffsetY) {
                AndroidMatrix().apply {
                    setScale(canvasScale, canvasScale)
                    postTranslate(effectiveOffsetX, effectiveOffsetY)
                }
            }

            fun pageScreenToWorld(screenPos: Offset): Offset = Offset(
                x = (screenPos.x - effectiveOffsetX) / canvasScale,
                y = (screenPos.y - effectiveOffsetY) / canvasScale,
            )

            // 0. Centered Word A4 Page (when in Document Mode)
            if (wordStyle.isDocumentMode) {
                val wordTextColor = effectiveWordTextColor(wordStyle, paperStyle)
                val wordTextStyle = TextStyle(
                    color = wordTextColor,
                    fontSize = wordStyle.fontSizeSp.sp,
                    fontWeight = if (wordStyle.bold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (wordStyle.italic) FontStyle.Italic else FontStyle.Normal,
                    textDecoration = if (wordStyle.underline) TextDecoration.Underline else TextDecoration.None,
                    fontFamily = when (wordStyle.fontFamily) {
                        DocFontFamily.SANS -> FontFamily.SansSerif
                        DocFontFamily.SERIF -> FontFamily.Serif
                        DocFontFamily.MONO -> FontFamily.Monospace
                    },
                    textAlign = when (wordStyle.align) {
                        DocAlign.LEFT -> TextAlign.Start
                        DocAlign.CENTER -> TextAlign.Center
                        DocAlign.RIGHT -> TextAlign.End
                    },
                    lineHeight = (wordStyle.fontSizeSp * wordStyle.lineSpacingMultiplier).sp,
                )

                val pageMinHeightPx = with(density) { pageMinHeightDp.toPx() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = canvasScale
                            scaleY = canvasScale
                            translationX = canvasOffsetX
                            translationY = canvasOffsetY
                        }
                        .verticalScroll(
                            state = docScrollState,
                            enabled = selectedTool == DrawingTool.TEXT && !placingFloatingTextBox,
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = pageTopDp, bottom = 56.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Surface(
                            modifier = Modifier
                                .width(pageWidthDp)
                                .heightIn(min = pageMinHeightDp),
                            shape = RoundedCornerShape(3.dp),
                            color = paperStyle.backgroundColor,
                            border = BorderStroke(
                                1.dp,
                                if (paperStyle.isDark) Color(0xFF282E3D) else Color(0xFFD5DBE3),
                            ),
                            shadowElevation = 6.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = pageMinHeightDp)
                                    .drawBehind {
                                        drawDocumentPagePattern(paperStyle, pageMinHeightPx)
                                    }
                                    .padding(
                                        horizontal = wordStyle.margin.horizontalDp.dp,
                                        vertical = wordStyle.margin.verticalDp.dp,
                                    ),
                            ) {
                                if (wordStyle.showHeaderFooter) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = noteTitle,
                                            fontSize = 11.sp,
                                            color = if (paperStyle.isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = paperStyle.label,
                                            fontSize = 10.sp,
                                            color = if (paperStyle.isDark) Color(0xFF475569) else Color(0xFFCBD5E1),
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    HorizontalDivider(
                                        color = if (paperStyle.isDark) Color(0xFF232836) else Color(0xFFF1F5F9),
                                    )
                                    Spacer(Modifier.height(14.dp))
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f, fill = false)
                                        .defaultMinSize(minHeight = (pageMinHeightDp - 140.dp).coerceAtLeast(220.dp)),
                                ) {
                                    if (selectedTool == DrawingTool.TEXT && !isReadOnlyMode && !placingFloatingTextBox) {
                                        BasicTextField(
                                            value = docTextFieldValue,
                                            onValueChange = { updateWordText(it) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = (pageMinHeightDp - 140.dp).coerceAtLeast(220.dp))
                                                .focusRequester(docFocusRequester),
                                            textStyle = wordTextStyle,
                                            cursorBrush = SolidColor(Color(0xFF185ABD)),
                                            decorationBox = { inner ->
                                                if (docTextFieldValue.text.isEmpty()) {
                                                    Text(
                                                        text = "Belgeye yazmaya başlayın…",
                                                        style = wordTextStyle.copy(
                                                            color = if (paperStyle.isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                                        ),
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                }
                                                inner()
                                            },
                                        )
                                    } else {
                                        val renderedText = remember(docTextFieldValue.text, findQuery, findMatches) {
                                            if (findQuery.isBlank() || findMatches.isEmpty()) {
                                                AnnotatedString(docTextFieldValue.text)
                                            } else {
                                                buildAnnotatedString {
                                                    append(docTextFieldValue.text)
                                                    findMatches.forEach { range ->
                                                        addStyle(
                                                            SpanStyle(background = Color(0xFFFDE047), color = Color(0xFF111827)),
                                                            range.first,
                                                            range.last + 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (docTextFieldValue.text.isEmpty()) {
                                            Text(
                                                text = if (isReadOnlyMode) "Boş belge" else "Yazmak için Metin aracını seçin veya soldan kalemle çizin",
                                                style = wordTextStyle.copy(
                                                    color = if (paperStyle.isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                                ),
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        } else {
                                            Text(
                                                text = renderedText,
                                                style = wordTextStyle,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }

                                if (wordStyle.showHeaderFooter) {
                                    Spacer(Modifier.height(16.dp))
                                    HorizontalDivider(
                                        color = if (paperStyle.isDark) Color(0xFF232836) else Color(0xFFF1F5F9),
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "$wordCount kelime",
                                            fontSize = 10.sp,
                                            color = if (paperStyle.isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                        )
                                        Text(
                                            text = "Sayfa 1",
                                            fontSize = 10.sp,
                                            color = if (paperStyle.isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        // 1. Paper template + dry strokes + shapes + text boxes
        val visibleLayerIds = remember(layers.toList()) {
            layers.filter { it.isVisible }.map { it.id }.toSet()
        }
        val elementsToDraw = remember(elements, pendingStrokes, currentPageIndex, editingTextElement) {
            val pageElements = elements.filter {
                it.pageIndex == currentPageIndex &&
                    !(it is CanvasElement.Text && it.id == editingTextElement?.id)
            }
            if (pendingStrokes.isEmpty()) {
                pageElements
            } else {
                val ids = pageElements.mapTo(HashSet(pageElements.size)) { it.id }
                pageElements + pendingStrokes.filterNot { it.id in ids || it.pageIndex != currentPageIndex }
            }
        }

        val pdfPageImage = remember(pdfPageBitmap) { pdfPageBitmap?.asImageBitmap() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!wordStyle.isDocumentMode) {
                withTransform({
                    translate(left = effectiveOffsetX, top = effectiveOffsetY)
                    scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
                }) {
                    if (pdfPageImage == null) {
                        drawPaperPattern(
                            style = paperStyle,
                            canvasScale = canvasScale,
                            offsetX = effectiveOffsetX,
                            offsetY = effectiveOffsetY,
                            viewportSize = size,
                        )
                    } else {
                        val fitScale = min(
                            size.width / pdfPageImage.width,
                            size.height / pdfPageImage.height,
                        )
                        val imageWidth = (pdfPageImage.width * fitScale).roundToInt()
                        val imageHeight = (pdfPageImage.height * fitScale).roundToInt()
                        drawImage(
                            image = pdfPageImage,
                            dstOffset = IntOffset(
                                x = ((size.width - imageWidth) / 2f).roundToInt(),
                                y = ((size.height - imageHeight) / 2f).roundToInt(),
                            ),
                            dstSize = IntSize(imageWidth, imageHeight),
                        )
                    }
                }
            }

            val nativeCanvas = drawContext.canvas.nativeCanvas
            val layerBounds = drawContext.size.toRect()
            elementsToDraw.forEach { element ->
                if (element.layerId !in visibleLayerIds) return@forEach
                when (element) {
                    is CanvasElement.Ink -> {
                        val paint = if (element.stroke.brush.family == StockBrushes.highlighter()) {
                            multiplyPaint
                        } else {
                            normalPaint
                        }
                        drawContext.canvas.withSaveLayer(layerBounds, paint) {
                            nativeCanvas.withSave {
                                clipOutEraseMasks(element.eraseMasks, docWorldToScreenAndroidMatrix)
                                renderer.draw(
                                    canvas = this,
                                    stroke = element.stroke,
                                    strokeToScreenTransform = docWorldToScreenAndroidMatrix,
                                )
                            }
                        }
                    }

                    is CanvasElement.Shape -> {
                        nativeCanvas.withSave {
                            clipOutEraseMasks(element.eraseMasks, docWorldToScreenAndroidMatrix)
                            withTransform({
                                translate(left = effectiveOffsetX, top = effectiveOffsetY)
                                scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
                            }) {
                                drawVectorShape(element)
                            }
                        }
                    }

                    is CanvasElement.Text -> {
                        withTransform({
                            translate(left = effectiveOffsetX, top = effectiveOffsetY)
                            scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
                        }) {
                            drawTextElement(
                                nativeCanvas = nativeCanvas,
                                element = element,
                                isDarkCanvas = paperStyle.isDark,
                                showEditOutline = selectedTool == DrawingTool.TEXT,
                            )
                        }
                    }
                }
            }

            shapePreview?.let { preview ->
                withTransform({
                    translate(left = effectiveOffsetX, top = effectiveOffsetY)
                    scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
                }) {
                    drawVectorShape(preview)
                }
            }
        }

        // 2. Wet ink layer directly in untransformed Box so SurfaceView renders cleanly at 0-latency
        InProgressStrokes(
            defaultBrush = activeBrush,
            nextBrush = { latestBrush },
            pointerEventToWorldTransform = docScreenToWorldMatrix,
            textureBitmapStore = sharedTextureStore,
            onStrokesFinished = { completedStrokes ->
                val targetLayerId = latestActiveLayerId
                val targetPage = latestCurrentPageIndex
                val shouldCorrect = latestSmartShape && smartShapeDwellArmed
                smartShapeDwellArmed = false
                smartShapePreview = null
                val newElements = completedStrokes.map { stroke ->
                    val inkElement = CanvasElement.Ink(
                        id = UUID.randomUUID().toString(),
                        layerId = targetLayerId,
                        stroke = stroke,
                        pageIndex = targetPage,
                    )
                    if (shouldCorrect) recognizeInkShape(inkElement) ?: inkElement else inkElement
                }
                pendingStrokes = pendingStrokes + newElements.filterIsInstance<CanvasElement.Ink>()
                commitElements(latestElements + newElements)
            },
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            smartShapePreview?.let { preview ->
                withTransform({
                    translate(left = effectiveOffsetX, top = effectiveOffsetY)
                    scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
                }) {
                    drawVectorShape(preview)
                }
            }
        }

        // 3. Non-ink gesture overlay (Pan/Zoom, Eyedropper, Text, Eraser, Shapes) OR pass-through dismiss detector
        if (selectedTool == DrawingTool.PAN) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            activeFlyout = FlyoutPanel.NONE
                            if (!isPinned) isRailVisible = false

                            val prevScale = canvasScale
                            val newScale = (prevScale * zoom).coerceIn(0.35f, 4.0f)
                            val scaleChange = newScale / prevScale

                            canvasOffsetX = centroid.x - (centroid.x - canvasOffsetX) * scaleChange + pan.x
                            canvasOffsetY = centroid.y - (centroid.y - canvasOffsetY) * scaleChange + pan.y
                            canvasScale = newScale
                        }
                    },
            )
        } else if (selectedTool == DrawingTool.EYEDROPPER) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedTool, canvasScale, effectiveOffsetX, effectiveOffsetY, elements, layers.toList(), currentPageIndex) {
                        detectTapGestures { screenPosition ->
                            val picked = sampleColorAtWorld(
                                worldPoint = pageScreenToWorld(screenPosition),
                                elements = latestElements,
                                pageIndex = currentPageIndex,
                                visibleLayerIds = layers.filter { it.isVisible }.map { it.id }.toSet(),
                                background = paperStyle.backgroundColor,
                            ).copy(alpha = 1f)
                            selectedColor = InkColorOption(picked.toHexString(), picked)
                            selectedTool = lastInkTool
                            statusNotice = "${picked.toHexString()} rengi seçildi"
                            activeFlyout = FlyoutPanel.NONE
                        }
                    },
            )
        } else if (selectedTool == DrawingTool.TEXT && (!wordStyle.isDocumentMode || placingFloatingTextBox || editingTextElement != null || pendingNewTextPos != null)) {
            var draggedTextId by remember { mutableStateOf<String?>(null) }
            var draggedTextStartPos by remember { mutableStateOf(Offset.Zero) }
            var dragStartWorldPos by remember { mutableStateOf(Offset.Zero) }
            var textDragSnapshot by remember { mutableStateOf<List<CanvasElement>?>(null) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(
                        selectedTool,
                        canvasScale,
                        effectiveOffsetX,
                        effectiveOffsetY,
                        activeLayerId,
                        canDrawOnActiveLayer,
                        currentPageIndex,
                        layers.toList(),
                        placingFloatingTextBox,
                    ) {
                        detectTapGestures { screenPos ->
                            if (pendingNewTextPos != null || editingTextElement != null) commitActiveText()
                            activeFlyout = FlyoutPanel.NONE
                            if (!isPinned) isRailVisible = false
                            val worldPos = pageScreenToWorld(screenPos)
                            val visibleIds = layers.filter { it.isVisible }.map { it.id }.toSet()
                            val hitText = findTextElementAt(
                                worldPoint = worldPos,
                                elements = latestElements,
                                pageIndex = currentPageIndex,
                                visibleLayerIds = visibleIds,
                            )
                            if (hitText != null) {
                                val targetLayer = layers.firstOrNull { it.id == hitText.layerId }
                                if (targetLayer?.isLocked == true) {
                                    statusNotice = "Metin katmanı kilitli"
                                } else {
                                    editingTextElement = hitText
                                    pendingNewTextPos = null
                                    canvasTextDraft = hitText.text
                                    textFontSize = with(density) { hitText.fontSize.toSp().value }.coerceIn(12f, 48f)
                                    textBold = hitText.isBold
                                    textItalic = hitText.isItalic
                                    textHasBackground = hitText.hasBackground
                                    textMaxWidth = hitText.maxWidth
                                    selectedColor = InkColorOption(hitText.color.toHexString(), hitText.color)
                                }
                            } else if (!wordStyle.isDocumentMode || placingFloatingTextBox) {
                                if (!canDrawOnActiveLayer) {
                                    statusNotice = if (activeLayer?.isLocked == true) {
                                        "Aktif katman kilitli"
                                    } else {
                                        "Aktif katman gizli"
                                    }
                                    return@detectTapGestures
                                }
                                editingTextElement = null
                                pendingNewTextPos = worldPos
                                canvasTextDraft = ""
                                placingFloatingTextBox = false
                            }
                        }
                    }
                    .pointerInput(
                        selectedTool,
                        canvasScale,
                        effectiveOffsetX,
                        effectiveOffsetY,
                        currentPageIndex,
                        layers.toList(),
                    ) {
                        detectDragGestures(
                            onDragStart = { startScreen ->
                                activeFlyout = FlyoutPanel.NONE
                                if (!isPinned) isRailVisible = false
                                val worldStart = pageScreenToWorld(startScreen)
                                val visibleIds = layers.filter { it.isVisible }.map { it.id }.toSet()
                                val hitText = findTextElementAt(
                                    worldPoint = worldStart,
                                    elements = latestElements,
                                    pageIndex = currentPageIndex,
                                    visibleLayerIds = visibleIds,
                                )
                                val targetLayer = hitText?.let { t -> layers.firstOrNull { it.id == t.layerId } }
                                if (hitText != null && targetLayer?.isLocked != true) {
                                    draggedTextId = hitText.id
                                    draggedTextStartPos = hitText.position
                                    dragStartWorldPos = worldStart
                                    textDragSnapshot = latestElements
                                } else {
                                    draggedTextId = null
                                }
                            },
                            onDrag = { change, _ ->
                                val id = draggedTextId ?: return@detectDragGestures
                                val currentWorld = pageScreenToWorld(change.position)
                                val delta = currentWorld - dragStartWorldPos
                                elements = elements.map { el ->
                                    if (el is CanvasElement.Text && el.id == id) {
                                        el.copy(position = draggedTextStartPos + delta)
                                    } else {
                                        el
                                    }
                                }
                                change.consume()
                            },
                            onDragEnd = {
                                val before = textDragSnapshot
                                if (draggedTextId != null && before != null && elements != before) {
                                    commitElements(elements)
                                }
                                draggedTextId = null
                                textDragSnapshot = null
                            },
                            onDragCancel = {
                                textDragSnapshot?.let { elements = it }
                                draggedTextId = null
                                textDragSnapshot = null
                            },
                        )
                    },
            )
        } else if (selectedTool == DrawingTool.TEXT) {
            // Word Document Mode normal typing: collapse unpinned rail/flyout without stealing focus/taps from BasicTextField,
            // and open existing floating text boxes if tapped directly.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInputWithSiblingFallthrough {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (activeFlyout != FlyoutPanel.NONE) activeFlyout = FlyoutPanel.NONE
                            if (!isPinned && isRailVisible) isRailVisible = false
                            val worldPos = pageScreenToWorld(down.position)
                            val visibleIds = layers.filter { it.isVisible }.map { it.id }.toSet()
                            val hitText = findTextElementAt(
                                worldPoint = worldPos,
                                elements = latestElements,
                                pageIndex = currentPageIndex,
                                visibleLayerIds = visibleIds,
                            )
                            if (hitText != null) {
                                val targetLayer = layers.firstOrNull { it.id == hitText.layerId }
                                if (targetLayer?.isLocked != true) {
                                    editingTextElement = hitText
                                    pendingNewTextPos = null
                                    canvasTextDraft = hitText.text
                                    textFontSize = with(density) { hitText.fontSize.toSp().value }.coerceIn(12f, 48f)
                                    textBold = hitText.isBold
                                    textItalic = hitText.isItalic
                                    textHasBackground = hitText.hasBackground
                                    textMaxWidth = hitText.maxWidth
                                    selectedColor = InkColorOption(hitText.color.toHexString(), hitText.color)
                                }
                            }
                        }
                    },
            )
        } else if (!selectedTool.isInk) {
            var eraserStart: List<CanvasElement>? = null
            var eraserWorking = emptyList<CanvasElement>()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(
                        selectedTool,
                        selectedColor,
                        brushSize,
                        eraserRadius,
                        eraserMode,
                        activeLayerId,
                        canDrawOnActiveLayer,
                        currentPageIndex,
                        canvasScale,
                        effectiveOffsetX,
                        effectiveOffsetY,
                    ) {
                        detectDragGestures(
                            onDragStart = { startScreen ->
                                activeFlyout = FlyoutPanel.NONE
                                if (!isPinned) isRailVisible = false

                                if (!canDrawOnActiveLayer) {
                                    statusNotice = if (activeLayer?.isLocked == true) {
                                        "Aktif katman kilitli"
                                    } else {
                                        "Aktif katman gizli"
                                    }
                                    return@detectDragGestures
                                }

                                val worldStart = pageScreenToWorld(startScreen)
                                previousEraserWorld = worldStart
                                shapeDragStartWorld = worldStart
                                if (selectedTool == DrawingTool.ERASER) {
                                    eraserStart = latestElements
                                    eraserWorking = latestElements
                                    eraserWorking = eraseAlongSegment(
                                        current = eraserWorking,
                                        targetLayerId = activeLayerId,
                                        targetPageIndex = currentPageIndex,
                                        mode = eraserMode,
                                        worldStart = worldStart,
                                        worldEnd = worldStart,
                                        radius = eraserRadius / canvasScale,
                                    )
                                    elements = eraserWorking
                                } else {
                                    shapePreview = createManualShape(
                                        tool = selectedTool,
                                        start = worldStart,
                                        end = worldStart,
                                        color = selectedColor.color,
                                        width = (brushSize / canvasScale).coerceAtLeast(0.5f),
                                        layerId = activeLayerId,
                                        pageIndex = currentPageIndex,
                                    )
                                }
                            },
                            onDrag = { change, _ ->
                                if (!canDrawOnActiveLayer) return@detectDragGestures
                                val worldPos = pageScreenToWorld(change.position)
                                val prevWorld = previousEraserWorld ?: worldPos
                                if (selectedTool == DrawingTool.ERASER) {
                                    eraserWorking = eraseAlongSegment(
                                        current = eraserWorking,
                                        targetLayerId = activeLayerId,
                                        targetPageIndex = currentPageIndex,
                                        mode = eraserMode,
                                        worldStart = prevWorld,
                                        worldEnd = worldPos,
                                        radius = eraserRadius / canvasScale,
                                    )
                                    elements = eraserWorking
                                } else {
                                    shapePreview = createManualShape(
                                        tool = selectedTool,
                                        start = shapeDragStartWorld ?: worldPos,
                                        end = worldPos,
                                        color = selectedColor.color,
                                        width = (brushSize / canvasScale).coerceAtLeast(0.5f),
                                        layerId = activeLayerId,
                                        pageIndex = currentPageIndex,
                                    )
                                }
                                previousEraserWorld = worldPos
                                change.consume()
                            },
                            onDragEnd = {
                                val preview = shapePreview
                                if (selectedTool == DrawingTool.ERASER) {
                                    val before = eraserStart
                                    if (before != null && eraserWorking != before) commitElements(eraserWorking)
                                    eraserStart = null
                                    eraserWorking = emptyList()
                                } else if (preview != null) {
                                    commitElements(elements + preview)
                                }
                                shapePreview = null
                                shapeDragStartWorld = null
                                previousEraserWorld = null
                            },
                            onDragCancel = {
                                if (selectedTool == DrawingTool.ERASER) {
                                    eraserStart?.let { elements = it }
                                    eraserStart = null
                                    eraserWorking = emptyList()
                                }
                                shapePreview = null
                                shapeDragStartWorld = null
                                previousEraserWorld = null
                            },
                        )
                    },
            )
        } else {
            // Ink mode active: dismiss flyout & collapse unpinned rail on canvas touch WITHOUT stealing pointer from InProgressStrokes!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInputWithSiblingFallthrough {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (activeFlyout != FlyoutPanel.NONE) {
                                activeFlyout = FlyoutPanel.NONE
                            }
                            if (!isPinned && isRailVisible) {
                                isRailVisible = false
                            }
                            if (!canDrawOnActiveLayer) {
                                statusNotice = if (activeLayer?.isLocked == true) {
                                    "Aktif katman kilitli"
                                } else {
                                    "Aktif katman gizli"
                                }
                            }

                            smartShapeDwellArmed = false
                            smartShapePreview = null
                            var pointerStillDown = true
                            var hasDrawn = false
                            var lastPosition = down.position
                            val tracePoints = mutableListOf(pageScreenToWorld(down.position))
                            var holdJob: kotlinx.coroutines.Job? = null
                            fun scheduleHoldCheck() {
                                holdJob?.cancel()
                                if (!hasDrawn || !latestSmartShape || !latestCanDrawOnActiveLayer) return
                                holdJob = coroutineScope.launch {
                                    delay(SMART_SHAPE_HOLD_MS)
                                    if (pointerStillDown) {
                                        val recognized = recognizeShapeFromPoints(tracePoints.toList())
                                        if (recognized != null) {
                                            smartShapeDwellArmed = true
                                            smartShapePreview = CanvasElement.Shape(
                                                id = "smart-preview",
                                                layerId = latestActiveLayerId,
                                                kind = recognized.kind,
                                                start = recognized.start,
                                                end = recognized.end,
                                                color = latestSelectedColor,
                                                strokeWidth = latestBrushSize.coerceAtLeast(0.5f),
                                                vertices = recognized.vertices,
                                                pageIndex = latestCurrentPageIndex,
                                            )
                                        }
                                    }
                                }
                            }
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    pointerStillDown = false
                                    break
                                }
                                if (distPoints(change.position, lastPosition) > 2.5f) {
                                    lastPosition = change.position
                                    tracePoints += pageScreenToWorld(change.position)
                                    hasDrawn = true
                                    smartShapeDwellArmed = false
                                    smartShapePreview = null
                                    scheduleHoldCheck()
                                }
                            } while (true)
                            pointerStillDown = false
                            holdJob?.cancel()
                        }
                    },
            )
        }

        // 4. Floating auto-hiding left tool dock + flyouts
        val countsByLayer = remember(elements, currentPageIndex) {
            elements
                .filter { it.pageIndex == currentPageIndex }
                .groupingBy { it.layerId }
                .eachCount()
        }
        NotebookSideDock(
            isRailVisible = isRailVisible,
            isPinned = isPinned,
            activeFlyout = activeFlyout,
            selectedTool = selectedTool,
            lastInkTool = lastInkTool,
            lastShapeTool = lastShapeTool,
            selectedColor = selectedColor,
            brushSize = brushSize,
            eraserRadius = eraserRadius,
            eraserMode = eraserMode,
            smartShapeEnabled = smartShapeEnabled,
            canvasScale = canvasScale,
            canUndo = historyIndex > 0,
            canRedo = historyIndex < history.lastIndex,
            activeLayerId = activeLayerId,
            layers = layers,
            elementCountsByLayer = countsByLayer,
            paperStyle = paperStyle,
            hasConfiguredAi = hasConfiguredAi,
            textFontSize = textFontSize,
            textBold = textBold,
            textItalic = textItalic,
            textHasBackground = textHasBackground,
            textMaxWidth = textMaxWidth,
            isWordNoteOpen = isWordNoteOpen,
            hasWordNoteContent = noteText.isNotBlank(),
            onTextFontSizeChange = {
                textFontSize = it
                railInteractionTick++
            },
            onToggleTextBold = {
                textBold = !textBold
                railInteractionTick++
            },
            onToggleTextItalic = {
                textItalic = !textItalic
                railInteractionTick++
            },
            onToggleTextBackground = {
                textHasBackground = !textHasBackground
                railInteractionTick++
            },
            onTextMaxWidthChange = {
                textMaxWidth = it
                railInteractionTick++
            },
            onToggleWordNote = {
                isWordNoteOpen = !isWordNoteOpen
                activeFlyout = FlyoutPanel.NONE
                railInteractionTick++
            },
            onExpandRail = {
                isRailVisible = true
                railInteractionTick++
            },
            onTogglePin = {
                isPinned = !isPinned
                statusNotice = if (isPinned) "Araç çubuğu sabitlendi" else "Araç çubuğu 2 sn sonra gizlenecek"
            },
            onSelectTool = { tool ->
                if (pendingNewTextPos != null || editingTextElement != null) commitActiveText()
                selectedTool = tool
                if (tool.isInk) lastInkTool = tool
                if (tool.isShape) {
                    lastShapeTool = tool
                    activeFlyout = FlyoutPanel.NONE
                }
                if (tool == DrawingTool.TEXT) {
                    placingFloatingTextBox = false
                    statusNotice = if (wordStyle.isDocumentMode) {
                        "Yazı modu"
                    } else {
                        "Metin modu · Ekleme için sayfaya dokun"
                    }
                }
                if (tool == DrawingTool.PAN) {
                    activeFlyout = FlyoutPanel.NONE
                    statusNotice = "Gezinme modu · İki parmakla yakınlaştır"
                }
                railInteractionTick++
            },
            onToggleFlyout = { panel ->
                activeFlyout = if (activeFlyout == panel) FlyoutPanel.NONE else panel
                railInteractionTick++
            },
            onSelectColor = { color ->
                selectedColor = color
                activeFlyout = FlyoutPanel.NONE
                railInteractionTick++
            },
            onCustomColorChange = { color ->
                selectedColor = color
                railInteractionTick++
            },
            onStartEyedropper = {
                selectedTool = DrawingTool.EYEDROPPER
                activeFlyout = FlyoutPanel.NONE
                statusNotice = "Rengini almak istediğin yere dokun"
                railInteractionTick++
            },
            onBrushSizeChange = { size ->
                brushSize = size
                railInteractionTick++
            },
            onEraserRadiusChange = { radius ->
                eraserRadius = radius
                railInteractionTick++
            },
            onEraserModeChange = { mode ->
                eraserMode = mode
                statusNotice = if (mode == EraserMode.OBJECT) "Nesne silgisi seçildi" else "Alan silgisi seçildi"
                railInteractionTick++
            },
            onToggleSmartShape = {
                smartShapeEnabled = !smartShapeEnabled
                railInteractionTick++
            },
            onUndo = {
                performUndo()
            },
            onRedo = {
                performRedo()
            },
            onClearActiveLayer = {
                activeFlyout = FlyoutPanel.NONE
                showClearConfirmation = true
            },
            onSetZoom = { targetScale ->
                canvasScale = targetScale
                activeFlyout = FlyoutPanel.NONE
                statusNotice = "Yakınlaştırma ${(targetScale * 100).toInt()}%"
                railInteractionTick++
            },
            onResetView = {
                canvasScale = 1f
                canvasOffsetX = 0f
                canvasOffsetY = 0f
                if (wordStyle.isDocumentMode) {
                    coroutineScope.launch { docScrollState.scrollTo(0) }
                }
                activeFlyout = FlyoutPanel.NONE
                statusNotice = "Görünüm sıfırlandı"
                railInteractionTick++
            },
            onSelectLayer = { layerId ->
                activeLayerId = layerId
                markEdited()
                railInteractionTick++
            },
            onToggleLayerVisibility = { layerId ->
                val idx = layers.indexOfFirst { it.id == layerId }
                if (idx >= 0) {
                    layers[idx] = layers[idx].copy(isVisible = !layers[idx].isVisible)
                    markEdited()
                }
                railInteractionTick++
            },
            onToggleLayerLock = { layerId ->
                val idx = layers.indexOfFirst { it.id == layerId }
                if (idx >= 0) {
                    layers[idx] = layers[idx].copy(isLocked = !layers[idx].isLocked)
                    markEdited()
                }
                railInteractionTick++
            },
            onSelectPaperStyle = { style ->
                paperStyle = style
                markEdited()
                activeFlyout = FlyoutPanel.NONE
                railInteractionTick++
            },
            onOpenAi = {
                activeFlyout = FlyoutPanel.NONE
                showAiConnections = true
            },
            onInteraction = {
                railInteractionTick++
            },
        )

        // 5. Word-style side note panel
        androidx.compose.animation.AnimatedVisibility(
            visible = isWordNoteOpen,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .statusBarsPadding()
                .imePadding()
                .padding(top = 16.dp, bottom = 16.dp, end = 14.dp),
        ) {
            WordSideNotePanel(
                title = noteTitle,
                text = noteText,
                onTextChange = { updated ->
                    noteText = updated
                    docTextFieldValue = TextFieldValue(updated, TextRange(updated.length))
                    markEdited()
                },
                onClose = { isWordNoteOpen = false },
            )
        }

        // 6. Top-right document pill (only when not in Word Document Mode, since WordRibbonBar handles it)
        if (onBack != null && !wordStyle.isDocumentMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(14.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.94f),
                shadowElevation = 5.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { titleDraft = noteTitle; showTitleEditor = true }) {
                        Text(noteTitle, color = Color(0xFF243B53), fontSize = 13.sp, maxLines = 1)
                    }
                    Box {
                        TextButton(
                            onClick = { showSaveMenu = true },
                            enabled = noteLoaded && !isSavingNote,
                        ) {
                            Text(
                                if (isSavingNote) "Kaydediliyor" else "Kaydet ▾",
                                color = Color(0xFF185ABD),
                                fontSize = 13.sp,
                            )
                        }
                        DropdownMenu(
                            expanded = showSaveMenu,
                            onDismissRequest = { showSaveMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Not olarak kaydet") },
                                onClick = {
                                    showSaveMenu = false
                                    commitActiveText()
                                    coroutineScope.launch { persistNote(editRevision) }
                                },
                            )
                            HorizontalDivider()
                            DocumentFormat.entries.forEach { format ->
                                DropdownMenuItem(
                                    text = { Text(format.label + " olarak dışa aktar") },
                                    onClick = {
                                        showSaveMenu = false
                                        commitActiveText()
                                        exportAs(format)
                                    },
                                )
                            }
                        }
                    }
                    TextButton(onClick = {
                        if (pendingNewTextPos != null || editingTextElement != null) commitActiveText()
                        requestLeave()
                    }) {
                        Text("‹", color = Color(0xFF243B53), fontSize = 20.sp)
                    }
                }
            }
        }

        if (selectedTool == DrawingTool.TEXT && !wordStyle.isDocumentMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 68.dp, start = 68.dp, end = 120.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 4.dp,
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(
                            TextRibbonTab.HOME to "Giriş",
                            TextRibbonTab.INSERT to "Ekle",
                            TextRibbonTab.REVIEW to "Gözden geçir",
                        ).forEach { (tab, label) ->
                            TextButton(onClick = { textRibbonTab = tab }) {
                                Text(
                                    label,
                                    color = if (textRibbonTab == tab) Color(0xFF174B70) else Color(0xFF667085),
                                    fontWeight = if (textRibbonTab == tab) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        when (textRibbonTab) {
                            TextRibbonTab.HOME -> {
                                TextButton(onClick = { textFontSize = (textFontSize - 2f).coerceAtLeast(12f) }) {
                                    Text("A−", fontSize = 13.sp)
                                }
                                Text(textFontSize.toInt().toString(), fontSize = 12.sp)
                                TextButton(onClick = { textFontSize = (textFontSize + 2f).coerceAtMost(48f) }) {
                                    Text("A+", fontSize = 13.sp)
                                }
                                TextButton(onClick = { textBold = !textBold }) {
                                    Text("B", fontWeight = FontWeight.Bold, color = if (textBold) Color(0xFF155EEF) else Color.DarkGray)
                                }
                                TextButton(onClick = { textItalic = !textItalic }) {
                                    Text("I", fontStyle = FontStyle.Italic, color = if (textItalic) Color(0xFF155EEF) else Color.DarkGray)
                                }
                                TextButton(onClick = { textHasBackground = !textHasBackground }) {
                                    Text(if (textHasBackground) "Vurgu açık" else "Vurgu", fontSize = 12.sp)
                                }
                            }
                            TextRibbonTab.INSERT -> {
                                TextButton(onClick = { canvasTextDraft += "\n• " }) { Text("Madde işareti", fontSize = 12.sp) }
                                TextButton(onClick = { canvasTextDraft += "\n\nİmza: __________________" }) {
                                    Text("İmza alanı", fontSize = 12.sp)
                                }
                            }
                            TextRibbonTab.REVIEW -> {
                                Text(
                                    canvasTextDraft.length.toString() + " karakter · " +
                                        canvasTextDraft.lineSequence().count() + " satır",
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    fontSize = 12.sp,
                                    color = Color(0xFF526474),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Multi-page PDF navigation bar
        if (pdfPageCount > 1) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (statusNotice != null) 64.dp else 18.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(
                        onClick = { if (currentPageIndex > 0) currentPageIndex-- },
                        enabled = currentPageIndex > 0,
                    ) {
                        Text("‹ Önceki", fontSize = 12.sp)
                    }
                    Text(
                        text = "Sayfa ${currentPageIndex + 1} / $pdfPageCount",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1E293B),
                    )
                    TextButton(
                        onClick = { if (currentPageIndex < pdfPageCount - 1) currentPageIndex++ },
                        enabled = currentPageIndex < pdfPageCount - 1,
                    ) {
                        Text("Sonraki ›", fontSize = 12.sp)
                    }
                }
            }
        }

        if (pendingNewTextPos != null || editingTextElement != null) {
            val textPosition = editingTextElement?.position ?: pendingNewTextPos ?: Offset.Zero
            BasicTextField(
                value = canvasTextDraft,
                onValueChange = { canvasTextDraft = it.take(100_000) },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            x = (textPosition.x * canvasScale + effectiveOffsetX).roundToInt(),
                            y = (textPosition.y * canvasScale + effectiveOffsetY).roundToInt(),
                        )
                    }
                    .width(with(density) { (textMaxWidth * canvasScale).toDp().coerceAtLeast(120.dp) })
                    .height(240.dp)
                    .focusRequester(textFocusRequester)
                    .padding(4.dp),
                textStyle = TextStyle(
                    color = selectedColor.color,
                    fontSize = (textFontSize * canvasScale).coerceIn(12f, 48f).sp,
                    fontWeight = if (textBold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (textItalic) FontStyle.Italic else FontStyle.Normal,
                ),
                cursorBrush = SolidColor(Color(0xFF155EEF)),
                decorationBox = { innerTextField ->
                    Box {
                        if (canvasTextDraft.isEmpty()) {
                            Text(
                                "Yazmaya başlayın…",
                                color = Color(0xFF98A2B3),
                                fontSize = (textFontSize * canvasScale).coerceIn(12f, 48f).sp,
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }

        if (showExitConfirmation) {
            AlertDialog(
                onDismissRequest = { showExitConfirmation = false },
                title = { Text("Değişiklikler kaydedilmedi") },
                text = { Text("Not çıkmadan önce kaydedilsin mi?") },
                confirmButton = {
                    TextButton(onClick = {
                        coroutineScope.launch {
                            if (persistNote(editRevision)) {
                                showExitConfirmation = false
                                onBack?.invoke()
                            }
                        }
                    }) { Text("Kaydet") }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = { showExitConfirmation = false; onBack?.invoke() }) { Text("At") }
                        TextButton(onClick = { showExitConfirmation = false }) { Text("Vazgeç") }
                    }
                },
            )
        }

        if (showTitleEditor) {
            AlertDialog(
                onDismissRequest = { showTitleEditor = false },
                title = { Text("Not adını düzenle") },
                text = {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it.take(120) },
                        singleLine = true,
                        label = { Text("Not adı") },
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val updatedTitle = titleDraft.trim().ifBlank { "Adsız not" }
                        if (updatedTitle != noteTitle) {
                            noteTitle = updatedTitle
                            markEdited()
                        }
                        showTitleEditor = false
                    }) { Text("Tamam") }
                },
                dismissButton = { TextButton(onClick = { showTitleEditor = false }) { Text("Vazgeç") } },
            )
        }

        if (loadError != null) {
            AlertDialog(
                onDismissRequest = { onBack?.invoke() },
                title = { Text("Not açılamadı") },
                text = { Text(loadError.orEmpty()) },
                confirmButton = { TextButton(onClick = { onBack?.invoke() }) { Text("Geri dön") } },
            )
        }

        if (!noteLoaded && loadError == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF8FAFC).copy(alpha = 0.94f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text("Not yükleniyor…", color = Color(0xFF475467), fontSize = 14.sp)
            }
        }

        // 9. Minimal transient toast pill
        androidx.compose.animation.AnimatedVisibility(
            visible = statusNotice != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (paperStyle.isDark) Color(0xFF282E3D) else Color(0xFF1E293B).copy(alpha = 0.88f),
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = statusNotice.orEmpty(),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = Color.White,
                    fontSize = 12.sp,
                )
            }
        }
        }
    }
}

private fun Int.floorMod(other: Int): Int {
    val m = this % other
    return if (m < 0) m + other else m
}

private fun DrawScope.drawDocumentPagePattern(
    style: PaperStyle,
    pageMinHeightPx: Float,
) {
    val strokeWidth = 1f
    val step = 30.dp.toPx()
    when (style) {
        PaperStyle.DOT -> {
            var x = step
            while (x < size.width - step * 0.4f) {
                var y = step
                while (y < size.height - step * 0.4f) {
                    drawCircle(
                        color = style.lineColor,
                        radius = 1.3f,
                        center = Offset(x, y),
                    )
                    y += step
                }
                x += step
            }
        }

        PaperStyle.GRID, PaperStyle.DARK_GRID -> {
            var x = step
            while (x < size.width) {
                drawLine(style.lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth)
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(style.lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth)
                y += step
            }
        }

        PaperStyle.LINED -> {
            var y = 68.dp.toPx()
            while (y < size.height - 24.dp.toPx()) {
                drawLine(style.lineColor, Offset(18.dp.toPx(), y), Offset(size.width - 18.dp.toPx(), y), strokeWidth)
                y += step
            }
        }

        PaperStyle.BLANK -> Unit
    }

    // Subtle A4 page break dividers if content spans more than 1 A4 height
    if (pageMinHeightPx > 100f && size.height > pageMinHeightPx + 32f) {
        val breakColor = if (style.isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
        val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
        var breakY = pageMinHeightPx
        while (breakY < size.height - 32f) {
            drawLine(
                color = breakColor,
                start = Offset(0f, breakY),
                end = Offset(size.width, breakY),
                strokeWidth = 1.5f,
                pathEffect = dash,
            )
            breakY += pageMinHeightPx
        }
    }
}

@Composable
private fun WordSideNotePanel(
    title: String,
    text: String,
    onTextChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val wordCount = remember(text) {
        text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    Surface(
        modifier = Modifier
            .widthIn(min = 280.dp, max = 380.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Not Defteri",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF185ABD),
                    )
                    Text(
                        text = "$title · $wordCount kelime",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                    )
                }
                TextButton(
                    onClick = onClose,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF475467)),
                ) {
                    Text("Kapat", fontSize = 12.sp)
                }
            }

            // Hızlı biçimlendirme şeridi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    "Başlık" to "\n# ",
                    "Madde" to "\n• ",
                    "Görev" to "\n☐ ",
                    "Ayraç" to "\n──────────\n",
                ).forEach { (label, snippet) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val next = if (text.isEmpty()) snippet.trimStart('\n') else text + snippet
                                onTextChange(next.take(100_000))
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFF1F5F9),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF1E293B),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFE2E8F0))

            OutlinedTextField(
                value = text,
                onValueChange = { onTextChange(it.take(100_000)) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                placeholder = {
                    Text(
                        "Ders notlarını, özetleri veya belge açıklamalarını buraya yaz...",
                        fontSize = 13.sp,
                        color = Color(0xFF94A3B8),
                    )
                },
            )
        }
    }
}

// ─── Text Element Rendering & Hit-Testing ────────────────────────────────────

private fun buildTextLayout(element: CanvasElement.Text): StaticLayout {
    val style = when {
        element.isBold && element.isItalic -> Typeface.BOLD_ITALIC
        element.isBold -> Typeface.BOLD
        element.isItalic -> Typeface.ITALIC
        else -> Typeface.NORMAL
    }
    val paint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = element.color.toArgb()
        textSize = element.fontSize
        typeface = Typeface.create(Typeface.DEFAULT, style)
    }
    val widthPx = element.maxWidth.roundToInt().coerceAtLeast(80)
    return StaticLayout.Builder
        .obtain(element.text, 0, element.text.length, paint, widthPx)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(0f, 1.15f)
        .setIncludePad(false)
        .build()
}

private fun textElementBounds(element: CanvasElement.Text): Rect {
    val layout = buildTextLayout(element)
    val padX = if (element.hasBackground) 10f else 4f
    val padY = if (element.hasBackground) 8f else 4f
    return Rect(
        left = element.position.x - padX,
        top = element.position.y - padY,
        right = element.position.x + layout.width + padX,
        bottom = element.position.y + layout.height + padY,
    )
}

private fun drawTextElement(
    nativeCanvas: android.graphics.Canvas,
    element: CanvasElement.Text,
    isDarkCanvas: Boolean,
    showEditOutline: Boolean,
) {
    val layout = buildTextLayout(element)
    val bounds = textElementBounds(element)

    if (element.hasBackground) {
        val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = if (isDarkCanvas) {
                Color(0xFF1E2430).copy(alpha = 0.90f).toArgb()
            } else {
                Color.White.copy(alpha = 0.92f).toArgb()
            }
        }
        val borderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = 1.5f
            color = element.color.copy(alpha = 0.35f).toArgb()
        }
        val rect = RectF(bounds.left, bounds.top, bounds.right, bounds.bottom)
        nativeCanvas.drawRoundRect(rect, 10f, 10f, bgPaint)
        nativeCanvas.drawRoundRect(rect, 10f, 10f, borderPaint)
    }

    if (showEditOutline) {
        val outlinePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = 1.5f
            color = Color(0xFF155EEF).copy(alpha = 0.55f).toArgb()
        }
        val rect = RectF(bounds.left, bounds.top, bounds.right, bounds.bottom)
        nativeCanvas.drawRoundRect(rect, 8f, 8f, outlinePaint)
    }

    nativeCanvas.withSave {
        translate(element.position.x, element.position.y)
        layout.draw(this)
    }
}

private fun findTextElementAt(
    worldPoint: Offset,
    elements: List<CanvasElement>,
    pageIndex: Int,
    visibleLayerIds: Set<Int>,
): CanvasElement.Text? {
    return elements.asReversed()
        .filterIsInstance<CanvasElement.Text>()
        .firstOrNull { element ->
            element.pageIndex == pageIndex &&
                    element.layerId in visibleLayerIds &&
                    textElementBounds(element).inflate(10f).contains(worldPoint)
        }
}

private fun textTouchesSegment(
    element: CanvasElement.Text,
    segStart: Offset,
    segEnd: Offset,
    radius: Float,
): Boolean {
    val expanded = textElementBounds(element).inflate(radius)
    val length = distPoints(segStart, segEnd)
    val samples = (length / max(4f, radius * 0.5f)).toInt().coerceIn(1, 200)
    return (0..samples).any { index ->
        val t = index.toFloat() / samples
        val pt = Offset(
            segStart.x + (segEnd.x - segStart.x) * t,
            segStart.y + (segEnd.y - segStart.y) * t,
        )
        expanded.contains(pt)
    }
}

// ─── Sibling Pointer Fallthrough Helper ───────────────────────────────────────

private fun Modifier.pointerInputWithSiblingFallthrough(
    handler: PointerInputEventHandler,
): Modifier = this then PointerInputSiblingFallthroughElement(handler)

private class PointerInputSiblingFallthroughNode(
    handler: PointerInputEventHandler,
) : PointerInputModifierNode, DelegatingNode() {
    var pointerInputEventHandler: PointerInputEventHandler
        get() = delegateNode.pointerInputEventHandler
        set(value) {
            delegateNode.pointerInputEventHandler = value
        }

    private val delegateNode = delegate(
        androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode(handler),
    )

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize,
    ) {
        delegateNode.onPointerEvent(pointerEvent, pass, bounds)
    }

    override fun onCancelPointerInput() {
        delegateNode.onCancelPointerInput()
    }

    override fun sharePointerInputWithSiblings(): Boolean = true
}

private data class PointerInputSiblingFallthroughElement(
    val handler: PointerInputEventHandler,
) : ModifierNodeElement<PointerInputSiblingFallthroughNode>() {
    override fun create() = PointerInputSiblingFallthroughNode(handler)
    override fun update(node: PointerInputSiblingFallthroughNode) {
        node.pointerInputEventHandler = handler
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "pointerInputWithSiblingFallthrough"
    }
}

// ─── Paper Rendering ──────────────────────────────────────────────────────────

private fun DrawScope.drawPaperPattern(
    style: PaperStyle,
    canvasScale: Float,
    offsetX: Float,
    offsetY: Float,
    viewportSize: Size,
) {
    if (style == PaperStyle.BLANK) return

    val step = 36.dp.toPx()
    val worldLeft = (-offsetX / canvasScale) - step
    val worldTop = (-offsetY / canvasScale) - step
    val worldRight = ((viewportSize.width - offsetX) / canvasScale) + step
    val worldBottom = ((viewportSize.height - offsetY) / canvasScale) + step

    val startX = (kotlin.math.floor((worldLeft / step).toDouble()) * step).toFloat()
    val startY = (kotlin.math.floor((worldTop / step).toDouble()) * step).toFloat()
    val strokeWidth = (1f / canvasScale).coerceIn(0.4f, 2f)

    when (style) {
        PaperStyle.DOT -> {
            val dotRadius = (1.4f / canvasScale).coerceIn(0.8f, 2.5f)
            var x = startX
            while (x <= worldRight) {
                var y = startY
                while (y <= worldBottom) {
                    drawCircle(
                        color = style.lineColor,
                        radius = dotRadius,
                        center = Offset(x, y),
                    )
                    y += step
                }
                x += step
            }
        }

        PaperStyle.GRID, PaperStyle.DARK_GRID -> {
            var x = startX
            while (x <= worldRight) {
                drawLine(
                    color = style.lineColor,
                    start = Offset(x, worldTop),
                    end = Offset(x, worldBottom),
                    strokeWidth = strokeWidth,
                )
                x += step
            }
            var y = startY
            while (y <= worldBottom) {
                drawLine(
                    color = style.lineColor,
                    start = Offset(worldLeft, y),
                    end = Offset(worldRight, y),
                    strokeWidth = strokeWidth,
                )
                y += step
            }
        }

        PaperStyle.LINED -> {
            var y = startY
            while (y <= worldBottom) {
                drawLine(
                    color = style.lineColor,
                    start = Offset(worldLeft, y),
                    end = Offset(worldRight, y),
                    strokeWidth = strokeWidth,
                )
                y += step
            }
        }

        else -> Unit
    }
}

// ─── Shapes & Geometry ────────────────────────────────────────────────────────

private fun createManualShape(
    tool: DrawingTool,
    start: Offset,
    end: Offset,
    color: Color,
    width: Float,
    layerId: Int,
    pageIndex: Int,
): CanvasElement.Shape? {
    val kind = when (tool) {
        DrawingTool.LINE -> ShapeKind.LINE
        DrawingTool.ARROW -> ShapeKind.ARROW
        DrawingTool.RECTANGLE -> ShapeKind.RECTANGLE
        DrawingTool.ELLIPSE -> ShapeKind.ELLIPSE
        DrawingTool.TRIANGLE -> ShapeKind.TRIANGLE
        DrawingTool.DIAMOND -> ShapeKind.DIAMOND
        DrawingTool.PENTAGON -> ShapeKind.PENTAGON
        DrawingTool.HEXAGON -> ShapeKind.HEXAGON
        DrawingTool.PARALLELOGRAM -> ShapeKind.PARALLELOGRAM
        DrawingTool.TRAPEZOID -> ShapeKind.TRAPEZOID
        DrawingTool.STAR -> ShapeKind.STAR
        else -> return null
    }
    return CanvasElement.Shape(
        id = UUID.randomUUID().toString(),
        layerId = layerId,
        kind = kind,
        start = start,
        end = end,
        color = color,
        strokeWidth = width,
        pageIndex = pageIndex,
    )
}

private fun DrawScope.drawVectorShape(shape: CanvasElement.Shape) {
    val topLeft = Offset(min(shape.start.x, shape.end.x), min(shape.start.y, shape.end.y))
    val shapeSize = Size(
        width = abs(shape.end.x - shape.start.x).coerceAtLeast(1f),
        height = abs(shape.end.y - shape.start.y).coerceAtLeast(1f),
    )
    val style = ComposeStrokeStyle(
        width = shape.strokeWidth,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )

    when (shape.kind) {
        ShapeKind.LINE -> {
            drawLine(shape.color, shape.start, shape.end, shape.strokeWidth, cap = StrokeCap.Round)
        }

        ShapeKind.ARROW -> {
            drawLine(shape.color, shape.start, shape.end, shape.strokeWidth, cap = StrokeCap.Round)
            val len = distPoints(shape.start, shape.end)
            if (len > 4f) {
                val angle = atan2(shape.end.y - shape.start.y, shape.end.x - shape.start.x)
                val headLen = (len * 0.22f).coerceIn(shape.strokeWidth * 3f, 36f)
                val left = Offset(
                    shape.end.x - headLen * cos(angle - 0.50f),
                    shape.end.y - headLen * sin(angle - 0.50f),
                )
                val right = Offset(
                    shape.end.x - headLen * cos(angle + 0.50f),
                    shape.end.y - headLen * sin(angle + 0.50f),
                )
                drawLine(shape.color, shape.end, left, shape.strokeWidth, cap = StrokeCap.Round)
                drawLine(shape.color, shape.end, right, shape.strokeWidth, cap = StrokeCap.Round)
            }
        }

        ShapeKind.RECTANGLE -> {
            drawRect(shape.color, topLeft, shapeSize, style = style)
        }

        ShapeKind.ELLIPSE -> {
            drawOval(shape.color, topLeft, shapeSize, style = style)
        }

        ShapeKind.TRIANGLE,
        ShapeKind.DIAMOND,
        ShapeKind.PENTAGON,
        ShapeKind.HEXAGON,
        ShapeKind.PARALLELOGRAM,
        ShapeKind.TRAPEZOID,
        ShapeKind.STAR,
            -> {
            val points = shapePolygonPoints(shape.kind, topLeft, shapeSize, shape.vertices)
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            drawPath(path, shape.color, style = style)
        }
    }
}

private fun shapePolygonPoints(
    kind: ShapeKind,
    topLeft: Offset,
    size: Size,
    customVertices: List<Offset>? = null,
): List<Offset> {
    if (customVertices != null && customVertices.size >= 3) return customVertices
    val left = topLeft.x
    val top = topLeft.y
    val right = left + size.width
    val bottom = top + size.height
    val cx = (left + right) / 2f
    val cy = (top + bottom) / 2f
    return when (kind) {
        ShapeKind.TRIANGLE -> listOf(Offset(cx, top), Offset(right, bottom), Offset(left, bottom))
        ShapeKind.DIAMOND -> listOf(Offset(cx, top), Offset(right, cy), Offset(cx, bottom), Offset(left, cy))
        ShapeKind.PARALLELOGRAM -> listOf(
            Offset(left + size.width * .24f, top), Offset(right, top),
            Offset(right - size.width * .24f, bottom), Offset(left, bottom),
        )
        ShapeKind.TRAPEZOID -> listOf(
            Offset(left + size.width * .25f, top), Offset(right - size.width * .25f, top),
            Offset(right, bottom), Offset(left, bottom),
        )
        ShapeKind.STAR -> (0 until 10).map { index ->
            val radius = if (index % 2 == 0) 1f else .43f
            val angle = -Math.PI / 2.0 + index * Math.PI / 5.0
            Offset(
                cx + cos(angle).toFloat() * size.width * .5f * radius,
                cy + sin(angle).toFloat() * size.height * .5f * radius,
            )
        }
        ShapeKind.PENTAGON, ShapeKind.HEXAGON -> {
            val sides = if (kind == ShapeKind.PENTAGON) 5 else 6
            (0 until sides).map { index ->
                val angle = -Math.PI / 2.0 + index * 2.0 * Math.PI / sides
                Offset(
                    cx + cos(angle).toFloat() * size.width * .5f,
                    cy + sin(angle).toFloat() * size.height * .5f,
                )
            }
        }
        else -> emptyList()
    }
}

private fun android.graphics.Canvas.clipOutEraseMasks(
    masks: List<EraseMask>,
    worldToScreen: AndroidMatrix,
) {
    if (masks.isEmpty()) return
    val combinedMask = AndroidPath()
    val maskPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    masks.forEach { mask ->
        val sourcePath = AndroidPath()
        val pathPoints = mask.points
        val hasMovement = pathPoints.any { distPoints(pathPoints.first(), it) >= .01f }
        if (!hasMovement) {
            sourcePath.addCircle(mask.start.x, mask.start.y, mask.radius, AndroidPath.Direction.CW)
            combinedMask.addPath(sourcePath)
        } else {
            sourcePath.moveTo(pathPoints.first().x, pathPoints.first().y)
            pathPoints.drop(1).forEach { sourcePath.lineTo(it.x, it.y) }
            val filledPath = AndroidPath()
            maskPaint.strokeWidth = mask.radius * 2f
            maskPaint.getFillPath(sourcePath, filledPath)
            combinedMask.addPath(filledPath)
        }
    }
    combinedMask.transform(worldToScreen)
    clipOutPath(combinedMask)
}

private fun strokeTouchesSegment(
    stroke: InkStroke,
    segStart: Offset,
    segEnd: Offset,
    radius: Float,
): Boolean {
    val batch = stroke.inputs
    if (batch.isEmpty()) return false
    val input = StrokeInput()
    val step = max(1, batch.size / 500)
    var i = 0
    while (i < batch.size) {
        batch.populate(i, input)
        if (distancePointToSegment(Offset(input.x, input.y), segStart, segEnd) <= radius + stroke.brush.size * .5f) return true
        i += step
    }
    batch.populate(batch.size - 1, input)
    return distancePointToSegment(Offset(input.x, input.y), segStart, segEnd) <= radius + stroke.brush.size * .5f
}

private fun shapeTouchesSegment(
    shape: CanvasElement.Shape,
    segStart: Offset,
    segEnd: Offset,
    radius: Float,
): Boolean {
    val length = distPoints(segStart, segEnd)
    val step = max(4f, radius * .5f)
    val samples = (length / step).toInt().coerceIn(1, 400)
    val hitRadius = radius + shape.strokeWidth * .5f
    return (0..samples).any { index ->
        val fraction = index.toFloat() / samples
        val point = Offset(
            segStart.x + (segEnd.x - segStart.x) * fraction,
            segStart.y + (segEnd.y - segStart.y) * fraction,
        )
        shapeDistanceToPoint(shape, point) <= hitRadius
    }
}

private fun eraseAlongSegment(
    current: List<CanvasElement>,
    targetLayerId: Int,
    targetPageIndex: Int,
    mode: EraserMode,
    worldStart: Offset,
    worldEnd: Offset,
    radius: Float,
): List<CanvasElement> {
    if (mode == EraserMode.OBJECT) {
        return current.filterNot { element ->
            element.pageIndex == targetPageIndex &&
                    element.layerId == targetLayerId &&
                    elementTouchesSegment(element, worldStart, worldEnd, radius)
        }
    }
    val mask = EraseMask(worldStart, worldEnd, radius)
    return current.map { element ->
        if (
            element.pageIndex != targetPageIndex ||
            element.layerId != targetLayerId ||
            !elementTouchesSegment(element, worldStart, worldEnd, radius)
        ) {
            element
        } else {
            when (element) {
                is CanvasElement.Ink -> element.copy(eraseMasks = addOrExtendEraseMask(element.eraseMasks, mask))
                is CanvasElement.Shape -> element.copy(eraseMasks = addOrExtendEraseMask(element.eraseMasks, mask))
                is CanvasElement.Text -> element
            }
        }
    }
}

private fun addOrExtendEraseMask(masks: List<EraseMask>, next: EraseMask): List<EraseMask> {
    val previous = masks.lastOrNull()
    if (previous != null && abs(previous.radius - next.radius) < .01f && distPoints(previous.end, next.start) < .5f) {
        val extendedPoints = if (distPoints(previous.end, next.end) < .01f) {
            previous.points
        } else {
            previous.points + next.end
        }
        return masks.dropLast(1) + previous.copy(end = next.end, points = extendedPoints)
    }
    return masks + next
}

private fun elementTouchesSegment(element: CanvasElement, start: Offset, end: Offset, radius: Float): Boolean =
    when (element) {
        is CanvasElement.Ink -> strokeTouchesSegment(element.stroke, start, end, radius)
        is CanvasElement.Shape -> shapeTouchesSegment(element, start, end, radius)
        is CanvasElement.Text -> textTouchesSegment(element, start, end, radius)
    }

private fun elementIsErasedAt(element: CanvasElement, point: Offset): Boolean =
    when (element) {
        is CanvasElement.Ink -> element.eraseMasks
        is CanvasElement.Shape -> element.eraseMasks
        is CanvasElement.Text -> emptyList()
    }.any { distanceToEraseMask(point, it) <= it.radius }

private fun distanceToEraseMask(point: Offset, mask: EraseMask): Float {
    if (mask.points.size == 1) return distPoints(point, mask.points.first())
    return mask.points.zipWithNext().minOfOrNull { (start, end) ->
        distancePointToSegment(point, start, end)
    } ?: distancePointToSegment(point, mask.start, mask.end)
}

private fun sampleColorAtWorld(
    worldPoint: Offset,
    elements: List<CanvasElement>,
    pageIndex: Int,
    visibleLayerIds: Set<Int>,
    background: Color,
): Color {
    elements.asReversed().forEach { element ->
        if (
            element.pageIndex != pageIndex ||
            element.layerId !in visibleLayerIds ||
            elementIsErasedAt(element, worldPoint)
        ) {
            return@forEach
        }
        when (element) {
            is CanvasElement.Ink -> {
                if (strokeDistanceToPoint(element.stroke, worldPoint) <= element.stroke.brush.size * .5f + 7f) {
                    return element.stroke.brush.composeColor
                }
            }
            is CanvasElement.Shape -> {
                if (shapeDistanceToPoint(element, worldPoint) <= element.strokeWidth * .5f + 7f) {
                    return element.color
                }
            }
            is CanvasElement.Text -> {
                if (textElementBounds(element).contains(worldPoint)) {
                    return element.color
                }
            }
        }
    }
    return background
}

private fun strokeDistanceToPoint(stroke: InkStroke, point: Offset): Float {
    val batch = stroke.inputs
    if (batch.isEmpty()) return Float.POSITIVE_INFINITY
    val input = StrokeInput()
    val step = max(1, batch.size / 600)
    var best = Float.POSITIVE_INFINITY
    var index = 0
    while (index < batch.size) {
        batch.populate(index, input)
        best = min(best, distPoints(point, Offset(input.x, input.y)))
        index += step
    }
    batch.populate(batch.size - 1, input)
    return min(best, distPoints(point, Offset(input.x, input.y)))
}

private fun shapeDistanceToPoint(shape: CanvasElement.Shape, point: Offset): Float {
    if (shape.kind == ShapeKind.ELLIPSE) {
        val left = min(shape.start.x, shape.end.x)
        val right = max(shape.start.x, shape.end.x)
        val top = min(shape.start.y, shape.end.y)
        val bottom = max(shape.start.y, shape.end.y)
        val rx = max(1f, (right - left) * .5f)
        val ry = max(1f, (bottom - top) * .5f)
        val normalizedRadius = kotlin.math.hypot((point.x - (left + right) * .5f) / rx, (point.y - (top + bottom) * .5f) / ry)
        return abs(normalizedRadius - 1f) * min(rx, ry)
    }
    if (shape.kind == ShapeKind.ARROW) {
        val len = distPoints(shape.start, shape.end)
        val angle = atan2(shape.end.y - shape.start.y, shape.end.x - shape.start.x)
        val headLen = (len * .22f).coerceIn(shape.strokeWidth * 3f, 36f)
        val left = Offset(shape.end.x - headLen * cos(angle - .5f), shape.end.y - headLen * sin(angle - .5f))
        val right = Offset(shape.end.x - headLen * cos(angle + .5f), shape.end.y - headLen * sin(angle + .5f))
        return minOf(
            distancePointToSegment(point, shape.start, shape.end),
            distancePointToSegment(point, shape.end, left),
            distancePointToSegment(point, shape.end, right),
        )
    }
    val points = when (shape.kind) {
        ShapeKind.LINE -> listOf(shape.start, shape.end)
        ShapeKind.ARROW -> emptyList()
        ShapeKind.RECTANGLE -> shapePolygonPoints(
            shape.kind,
            Offset(min(shape.start.x, shape.end.x), min(shape.start.y, shape.end.y)),
            Size(abs(shape.end.x - shape.start.x), abs(shape.end.y - shape.start.y)),
        ).ifEmpty {
            val l = min(shape.start.x, shape.end.x); val r = max(shape.start.x, shape.end.x)
            val t = min(shape.start.y, shape.end.y); val b = max(shape.start.y, shape.end.y)
            listOf(Offset(l, t), Offset(r, t), Offset(r, b), Offset(l, b))
        }
        else -> shapePolygonPoints(
            shape.kind,
            Offset(min(shape.start.x, shape.end.x), min(shape.start.y, shape.end.y)),
            Size(abs(shape.end.x - shape.start.x).coerceAtLeast(1f), abs(shape.end.y - shape.start.y).coerceAtLeast(1f)),
            shape.vertices,
        )
    }
    val closed = shape.kind != ShapeKind.LINE && shape.kind != ShapeKind.ARROW
    val edges = if (closed) points.size else points.size - 1
    if (edges <= 0) return Float.POSITIVE_INFINITY
    return (0 until edges).minOf { index ->
        distancePointToSegment(point, points[index], points[(index + 1) % points.size])
    }
}

private suspend fun renderPdfPage(
    context: Context,
    uri: Uri,
    pageIndex: Int,
): Pair<Bitmap, Int> =
    withContext(Dispatchers.IO) {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("PDF dosyası açılamadı")
        descriptor.use { fileDescriptor ->
            PdfRenderer(fileDescriptor).use { renderer ->
                val count = renderer.pageCount
                check(count > 0) { "PDF boş" }
                val safeIndex = pageIndex.coerceIn(0, count - 1)
                val page = renderer.openPage(safeIndex)
                try {
                    val longestSide = max(page.width, page.height).toFloat()
                    val scale = min(1.5f, 2048f / longestSide)
                    val width = (page.width * scale).roundToInt().coerceAtLeast(1)
                    val height = (page.height * scale).roundToInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bmp ->
                        page.render(
                            bmp,
                            null,
                            null,
                            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY,
                        )
                    }
                    bitmap to count
                } finally {
                    page.close()
                }
            }
        }
    }