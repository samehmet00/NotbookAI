package com.example.notebookia._1_Arayuz_Ekranlar.CizimVeBelgeEkrani
/** Bu bölüm çizim, metin kutusu, belge gezinme ve dışa aktarma ekranını birleştirir. */
import com.example.notebookia._1_Arayuz_Ekranlar.AyarlarEkrani.*
import com.example.notebookia._1_Arayuz_Ekranlar.Tema.*
import com.example.notebookia._1_Arayuz_Ekranlar.YapayZekaPaneli.*
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import com.example.notebookia._3_Yapay_Zeka_Sistemi.*
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.*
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
import android.graphics.Canvas as AndroidCanvas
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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputEventHandler
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.ink.brush.InputToolType
import androidx.ink.brush.StockBrushes
import androidx.ink.brush.TextureBitmapStore
import androidx.ink.brush.compose.composeColor
import androidx.ink.brush.compose.createWithComposeColor
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import androidx.ink.strokes.Stroke as InkStroke
import androidx.ink.strokes.StrokeInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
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
private const val SMART_SHAPE_HOLD_MS = 500L
private const val MAX_HISTORY_SIZE = 60
private val sharedTextureStore = TextureBitmapStore { null }

/** Sayfa arka planı, kuru çizimler ve canlı kalem katmanının ortak sabit çerçevesi. */
@Composable
private fun PageStage(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.clipToBounds(), content = content)
}

private data class WordTextHistoryEntry(
    val value: TextFieldValue,
    val objects: List<WordDocumentObject>,
)
private fun resizeTableDraft(draft: String, rowCount: Int, columnCount: Int): String {
    val existingRows = draft.split('\n').map { it.split('\t') }
    return List(rowCount.coerceAtLeast(1)) { rowIndex ->
        List(columnCount.coerceAtLeast(1)) { columnIndex ->
            existingRows.getOrNull(rowIndex)?.getOrNull(columnIndex).orEmpty()
                .replace('\n', ' ')
                .replace('\t', ' ')
        }.joinToString("\t")
    }.joinToString("\n")
}
@Composable
internal fun CizimVeBelgeEkrani(
    sessionId: String,
    noteId: String = sessionId,
    initialTitle: String,
    noteStore: BelgeVeritabani,
    onNoteSaved: (InkNoteSummary) -> Unit,
    initialPaperStyle: PaperStyle = PaperStyle.DOT,
    documentUri: Uri? = null,
    startInTextMode: Boolean = false,
    initialContent: String = "",
    documentFormat: DocumentFormat? = null,
    initialDocumentDateMillis: Long = System.currentTimeMillis(),
    onConvertNoteToPdf: suspend (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val screenWidthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp().value.toInt() }
    // Document & undo/redo state
    var elements by remember(sessionId) { mutableStateOf(emptyList<CanvasElement>()) }
    var pendingStrokes by remember(sessionId) { mutableStateOf(emptyList<CanvasElement.Ink>()) }
    val history = remember(sessionId) { mutableListOf(emptyList<CanvasElement>()) }
    var historyIndex by remember(sessionId) { mutableIntStateOf(0) }
    var noteTitle by rememberSaveable(sessionId) { mutableStateOf(initialTitle) }
    var documentDateMillis by rememberSaveable(sessionId) {
        mutableLongStateOf(initialDocumentDateMillis)
    }
    var noteText by rememberSaveable(sessionId) { mutableStateOf("") }
    var isWordNoteOpen by rememberSaveable(sessionId) { mutableStateOf(false) }
    var persistedDocumentUri by rememberSaveable(sessionId) { mutableStateOf<String?>(null) }
    var persistedDocumentFormatName by rememberSaveable(sessionId) {
        mutableStateOf(documentFormat?.name)
    }
    var noteLoaded by remember(sessionId) { mutableStateOf(false) }
    var loadError by remember(sessionId) { mutableStateOf<String?>(null) }
    var editRevision by remember(sessionId) { mutableIntStateOf(0) }
    var savedRevision by remember(sessionId) { mutableIntStateOf(0) }
    var isSavingNote by remember(sessionId) { mutableStateOf(false) }
    var showSaveMenu by remember { mutableStateOf(false) }
    var pendingExportFormat by remember { mutableStateOf(DocumentFormat.PDF) }
    var deleteNoteAfterPdfExport by remember { mutableStateOf(false) }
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
    var typingFontSizeSp by rememberSaveable(sessionId) { mutableFloatStateOf(16f) }
    var typingBold by rememberSaveable(sessionId) { mutableStateOf(false) }
    var typingItalic by rememberSaveable(sessionId) { mutableStateOf(false) }
    var typingUnderline by rememberSaveable(sessionId) { mutableStateOf(false) }
    var typingFontFamily by rememberSaveable(sessionId) { mutableStateOf(DocFontFamily.SANS) }
    var typingTextColorArgb by rememberSaveable(sessionId) { mutableIntStateOf(DEFAULT_WORD_TEXT_COLOR_ARGB) }
    var showWordImportInfo by rememberSaveable(sessionId) {
        mutableStateOf(false)
    }
    var selectedWordTab by rememberSaveable(sessionId) {
        mutableStateOf(
            if (startInTextMode && initialContent.isBlank()) WordRibbonTab.DRAW else WordRibbonTab.HOME,
        )
    }
    var isRibbonCollapsed by rememberSaveable(sessionId) { mutableStateOf(false) }
    var isReadOnlyMode by rememberSaveable(sessionId) { mutableStateOf(false) }
    var placingFloatingTextBox by remember(sessionId) { mutableStateOf(false) }
    var docTextFieldValue by remember(sessionId) { mutableStateOf(TextFieldValue("")) }
    var wordObjects by remember(sessionId) { mutableStateOf(emptyList<WordDocumentObject>()) }
    val textHistory = remember(sessionId) {
        mutableListOf(WordTextHistoryEntry(TextFieldValue(""), emptyList()))
    }
    var textHistoryIndex by remember(sessionId) { mutableIntStateOf(0) }
    var showFindReplace by rememberSaveable(sessionId) { mutableStateOf(false) }
    var showTableDialog by rememberSaveable(sessionId) { mutableStateOf(false) }
    var showDateTimeDialog by rememberSaveable(sessionId) { mutableStateOf(false) }
    var selectedDateFormatName by rememberSaveable(sessionId) { mutableStateOf(WordDateFormat.LONG_DATE.name) }
    var updateDateAutomatically by rememberSaveable(sessionId) { mutableStateOf(false) }
    var tableRows by rememberSaveable(sessionId) { mutableIntStateOf(3) }
    var tableColumns by rememberSaveable(sessionId) { mutableIntStateOf(3) }
    var tableCellDraft by rememberSaveable(sessionId) { mutableStateOf("") }
    var findQuery by rememberSaveable(sessionId) { mutableStateOf("") }
    var replaceQuery by rememberSaveable(sessionId) { mutableStateOf("") }
    var activeMatchIndex by rememberSaveable(sessionId) { mutableIntStateOf(0) }
    val docScrollState = rememberScrollState()
    val docHorizontalScrollState = rememberScrollState()
    val docFocusRequester = remember { FocusRequester() }
    var shouldFocusDocumentText by rememberSaveable(sessionId) { mutableStateOf(false) }
    // Text tool state (canvas floating boxes)
    var textFontSize by rememberSaveable { mutableFloatStateOf(18f) }
    var textRibbonTab by rememberSaveable(sessionId) { mutableStateOf(TextRibbonTab.HOME) }
    var textBold by rememberSaveable { mutableStateOf(false) }
    var textItalic by rememberSaveable { mutableStateOf(false) }
    var textHasBackground by rememberSaveable { mutableStateOf(false) }
    var textMaxHeight by remember { mutableStateOf<Float?>(null) }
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
    val pdfPageBitmapCache = remember(sessionId) { linkedMapOf<Pair<String, Int>, Bitmap>() }
    var currentPageIndex by rememberSaveable(sessionId) { mutableIntStateOf(0) }
    var pdfPageCount by rememberSaveable(sessionId) { mutableIntStateOf(1) }
    var blankPageCount by rememberSaveable(sessionId) { mutableIntStateOf(1) }
    var coordinatePageWidth by rememberSaveable(sessionId) { mutableFloatStateOf(0f) }
    var currentPageWorldBounds by remember(sessionId) {
        mutableStateOf(Rect(0f, 0f, LOGICAL_PAGE_WIDTH, LOGICAL_A4_PAGE_HEIGHT))
    }
    // Layers
    val layers = remember(sessionId) { mutableStateListOf(*defaultLayers.toTypedArray()) }
    var activeLayerId by rememberSaveable(sessionId) { mutableIntStateOf(1) }
    // Dock & flyout state (always open by default; collapsed only via bottom-left chevron)
    var isRailVisible by rememberSaveable(sessionId) { mutableStateOf(true) }
    var isFocusMode by rememberSaveable(sessionId) { mutableStateOf(false) }
    var allowFingerDrawing by rememberSaveable(sessionId) { mutableStateOf(false) }
    var isPageFlipping by remember { mutableStateOf(false) }
    var pageFlipDirection by remember { mutableIntStateOf(1) }
    val pageFlipRotation = remember { Animatable(0f) }
    var suppressCurrentInkGesture by remember { mutableStateOf(false) }
    var rejectTouchInkUntilGestureEnd by remember { mutableStateOf(false) }
    var activeFlyout by remember { mutableStateOf(FlyoutPanel.NONE) }
    // Local AI entry point
    var showAiAssistant by rememberSaveable(sessionId) { mutableStateOf(false) }
    var showAiConnections by rememberSaveable(sessionId) { mutableStateOf(false) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    val aiCredentialStore = remember(context) { GuvenliAnahtarKasasi(context.applicationContext) }
    var aiProviderConfig by remember { mutableStateOf(AiProviderConfig()) }
    LaunchedEffect(aiCredentialStore) {
        aiProviderConfig = aiCredentialStore.loadActiveConfig()
    }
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
    var lastViewportWidthPx by remember { mutableFloatStateOf(0f) }
    var lastViewportHeightPx by remember { mutableFloatStateOf(0f) }
    var previousZoomScale by remember(sessionId) { mutableFloatStateOf(1f) }
    var resetZoomScrollPending by remember(sessionId) { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val textFocusRequester = remember { FocusRequester() }
    val latestElements by rememberUpdatedState(elements)
    val latestActiveLayerId by rememberUpdatedState(activeLayerId)
    val latestSmartShape by rememberUpdatedState(smartShapeEnabled)
    val latestCurrentPageIndex by rememberUpdatedState(currentPageIndex)
    val latestTextMaxWidth by rememberUpdatedState(textMaxWidth)
    val latestSelectedColor by rememberUpdatedState(selectedColor.color)
    val latestBrushSize by rememberUpdatedState(brushSize / canvasScale)
    val renderer = remember { CanvasStrokeRenderer.create(sharedTextureStore) }
    val multiplyPaint = remember { Paint().apply { blendMode = BlendMode.Multiply } }
    val normalPaint = remember { Paint().apply { blendMode = BlendMode.SrcOver } }
    val effectiveDocumentUri = remember(documentUri, persistedDocumentUri) {
        documentUri ?: persistedDocumentUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
    }
    val effectiveDocumentFormat = persistedDocumentFormatName?.let { formatName ->
        DocumentFormat.entries.firstOrNull { it.name == formatName }
    } ?: documentFormat
    val isPdfDocument = effectiveDocumentUri != null &&
        (effectiveDocumentFormat == DocumentFormat.PDF || !wordStyle.isDocumentMode)
    val wordPageStartOffsets = remember(docTextFieldValue.text) {
        CokluSayfaYoneticisi.pageStartOffsets(docTextFieldValue.text)
    }
    val wordCurrentPageIndex = wordPageStartOffsets.indexOfLast {
        it <= docTextFieldValue.selection.min
    }.coerceAtLeast(0)
    val editorPageCount = when {
        isPdfDocument -> pdfPageCount.coerceAtLeast(1)
        wordStyle.isDocumentMode -> wordPageStartOffsets.size.coerceAtLeast(1)
        else -> maxOf(blankPageCount, (elements.maxOfOrNull { it.pageIndex } ?: -1) + 1).coerceAtLeast(1)
    }
    LaunchedEffect(wordStyle.isDocumentMode, docTextFieldValue.text, docTextFieldValue.selection) {
        if (wordStyle.isDocumentMode) currentPageIndex = wordCurrentPageIndex
    }
    val pdfPageImage = remember(pdfPageBitmap) { pdfPageBitmap?.asImageBitmap() }
    val availableExportFormats = if (!isPdfDocument || wordStyle.isDocumentMode || effectiveDocumentFormat == DocumentFormat.PDF) {
        listOf(DocumentFormat.PDF)
    } else {
        emptyList()
    }
    fun setZoom(targetScale: Float) {
        val nextScale = targetScale.coerceIn(0.5f, 2.5f)
        if (abs(nextScale - canvasScale) < 0.001f) return
        val factor = nextScale / canvasScale
        val centerX = lastViewportWidthPx * 0.5f
        val centerY = lastViewportHeightPx * 0.5f
        canvasOffsetX = centerX - (centerX - canvasOffsetX) * factor
        canvasOffsetY = centerY - (centerY - canvasOffsetY) * factor
        canvasScale = nextScale
        activeFlyout = FlyoutPanel.NONE
    }
    fun fitPage() {
        setZoom(1f)
        canvasOffsetX = 0f
        canvasOffsetY = 0f
        resetZoomScrollPending = true
    }
    fun syncTypingWordStyle(value: TextFieldValue) {
        val textLength = value.text.length
        val anchor = if (value.selection.collapsed) {
            (value.selection.start - 1).coerceIn(0, (textLength - 1).coerceAtLeast(0))
        } else {
            value.selection.min.coerceIn(0, (textLength - 1).coerceAtLeast(0))
        }
        var size = wordStyle.fontSizeSp
        var bold = wordStyle.bold
        var italic = wordStyle.italic
        var underline = wordStyle.underline
        var family = wordStyle.fontFamily
        var color = wordStyle.textColorArgb
        if (textLength > 0) {
            value.annotatedString.spanStyles.forEach { range ->
                if (anchor >= range.start && anchor < range.end) {
                    range.item.fontSize.value.takeIf { it.isFinite() }?.let { size = it }
                    range.item.fontWeight?.let { bold = it.weight >= 600 }
                    range.item.fontStyle?.let { italic = it == FontStyle.Italic }
                    range.item.textDecoration?.let { underline = it.contains(TextDecoration.Underline) }
                    range.item.fontFamily?.let {
                        family = when (it) {
                            FontFamily.Serif -> DocFontFamily.SERIF
                            FontFamily.Monospace -> DocFontFamily.MONO
                            else -> DocFontFamily.SANS
                        }
                    }
                    range.item.color.takeUnless { it == Color.Unspecified }?.let { color = it.toArgb() }
                }
            }
        }
        typingFontSizeSp = size
        typingBold = bold
        typingItalic = italic
        typingUnderline = underline
        typingFontFamily = family
        typingTextColorArgb = color
    }
    fun markEdited() {
        editRevision++
    }
    fun elementsForPersistence(): List<CanvasElement> {
        val activeText = editingTextElement
        val savedElements = elements
            .filterNot { activeText != null && it.id == activeText.id }
            .toMutableList()
        if (canvasTextDraft.isNotBlank()) {
            if (activeText != null) {
                savedElements += activeText.copy(
                    text = canvasTextDraft,
                    color = selectedColor.color,
                    fontSize = with(density) { textFontSize.sp.toPx() },
                    isBold = textBold,
                    isItalic = textItalic,
                    hasBackground = textHasBackground,
                    maxWidth = textMaxWidth,
                    maxHeight = textMaxHeight,
                )
            } else {
                pendingNewTextPos?.let { position ->
                    savedElements += CanvasElement.Text(
                        id = "draft:${UUID.nameUUIDFromBytes(noteId.toByteArray())}",
                        layerId = activeLayerId,
                        position = position,
                        text = canvasTextDraft,
                        color = selectedColor.color,
                        fontSize = with(density) { textFontSize.sp.toPx() },
                        isBold = textBold,
                        isItalic = textItalic,
                        hasBackground = textHasBackground,
                        maxWidth = textMaxWidth,
                        maxHeight = textMaxHeight,
                        pageIndex = currentPageIndex,
                    )
                }
            }
        }
        return savedElements
    }
    suspend fun persistNote(revision: Int, showSuccessNotice: Boolean = true): Boolean {
        if (isSavingNote) return false
        isSavingNote = true
        return try {
            // Imported files are treated as immutable sources. Saving writes the
            // complete working copy to NotebookIA first, so a failed write or a
            // partial document implementation can never erase the original file.
            val persistedText = if (wordStyle.isDocumentMode) {
                docTextFieldValue.text
            } else {
                noteText
            }
            val wordTextSpans = if (wordStyle.isDocumentMode) {
                docTextFieldValue.annotatedString.spanStyles.map { range ->
                    WordTextSpan(
                        start = range.start,
                        end = range.end,
                        bold = range.item.fontWeight?.let { it.weight >= 600 },
                        italic = range.item.fontStyle?.let { it == FontStyle.Italic },
                        underline = range.item.textDecoration?.let { it.contains(TextDecoration.Underline) },
                        fontSizeSp = range.item.fontSize.value.takeIf { it.isFinite() },
                        colorArgb = range.item.color.takeUnless { it == Color.Unspecified }?.toArgb(),
                        fontFamily = when (range.item.fontFamily) {
                            FontFamily.Serif -> DocFontFamily.SERIF
                            FontFamily.Monospace -> DocFontFamily.MONO
                            FontFamily.SansSerif -> DocFontFamily.SANS
                            else -> null
                        },
                    )
                }.take(10_000)
            } else {
                emptyList()
            }
            val summary = noteStore.save(
                InkNoteSnapshot(
                    id = noteId,
                    title = noteTitle,
                    paperStyle = paperStyle,
                    elements = elementsForPersistence(),
                    layers = layers.toList(),
                    activeLayerId = activeLayerId,
                    noteText = persistedText,
                    documentUri = effectiveDocumentUri?.toString(),
                    documentFormatName = effectiveDocumentFormat?.name,
                    wordStyle = wordStyle,
                    wordTextSpans = wordTextSpans,
                    wordObjects = if (wordStyle.isDocumentMode) wordObjects.toList() else emptyList(),
                    pages = if (wordStyle.isDocumentMode) {
                        CokluSayfaYoneticisi.splitLegacyNoteToPages(persistedText, wordTextSpans, wordObjects)
                    } else {
                        CokluSayfaYoneticisi.blankPageSnapshots(blankPageCount)
                    },
                    coordinatePageWidth = coordinatePageWidth.takeIf { it > 0f } ?: currentPageWorldBounds.width,
                    documentDateMillis = documentDateMillis,
                ),
            )
            savedRevision = revision
            if (editRevision == revision) noteTitle = summary.title
            onNoteSaved(summary)
            if (showSuccessNotice) statusNotice = "Çalışma kaydedildi"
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
            val shouldDeleteNote = deleteNoteAfterPdfExport
            deleteNoteAfterPdfExport = false
            val sourceUri = effectiveDocumentUri
            val pagesSnapshot = if (wordStyle.isDocumentMode) {
                CokluSayfaYoneticisi.splitLegacyNoteToPages(
                    docTextFieldValue.text,
                    docTextFieldValue.annotatedString.spanStyles.map { range ->
                        WordTextSpan(
                            start = range.start,
                            end = range.end,
                            bold = range.item.fontWeight?.let { it.weight >= 600 },
                            italic = range.item.fontStyle?.let { it == FontStyle.Italic },
                            underline = range.item.textDecoration?.let { it.contains(TextDecoration.Underline) },
                            fontSizeSp = range.item.fontSize.value.takeIf { it.isFinite() },
                            colorArgb = range.item.color.takeUnless { it == Color.Unspecified }?.toArgb(),
                            fontFamily = when (range.item.fontFamily) {
                                FontFamily.Serif -> DocFontFamily.SERIF
                                FontFamily.Monospace -> DocFontFamily.MONO
                                FontFamily.SansSerif -> DocFontFamily.SANS
                                else -> null
                            },
                        )
                    },
                    wordObjects.toList(),
                ).map { page ->
                    val annotatedText = buildAnnotatedString {
                        append(page.noteText)
                        page.wordTextSpans.forEach { span ->
                            if (span.end > span.start) {
                                addStyle(
                                    SpanStyle(
                                        fontWeight = span.bold?.let { if (it) FontWeight.Bold else FontWeight.Normal },
                                        fontStyle = span.italic?.let { if (it) FontStyle.Italic else FontStyle.Normal },
                                        textDecoration = span.underline?.let {
                                            if (it) TextDecoration.Underline else TextDecoration.None
                                        },
                                        fontSize = span.fontSizeSp?.sp ?: androidx.compose.ui.unit.TextUnit.Unspecified,
                                        color = span.colorArgb?.let(::Color) ?: Color.Unspecified,
                                        fontFamily = span.fontFamily?.let {
                                            when (it) {
                                                DocFontFamily.SANS -> FontFamily.SansSerif
                                                DocFontFamily.SERIF -> FontFamily.Serif
                                                DocFontFamily.MONO -> FontFamily.Monospace
                                            }
                                        },
                                    ),
                                    span.start.coerceIn(0, page.noteText.length),
                                    span.end.coerceIn(0, page.noteText.length),
                                )
                            }
                        }
                    }
                    BlankPageData(
                        id = page.id,
                        textValue = TextFieldValue(annotatedText),
                        objects = page.wordObjects,
                    )
                }
            } else {
                List(blankPageCount.coerceIn(1, CokluSayfaYoneticisi.MAX_PAGE_COUNT)) { BlankPageData() }
            }
            val elementsSnapshot = elements.toList()
            val layersSnapshot = layers.toList()
            coroutineScope.launch {
                runCatching {
                    if (isPdfDocument) {
                        PdfKaydedici.exportAnnotatedPdf(
                            context = context,
                            sourceUri = sourceUri,
                            outputUri = outputUri,
                            elements = elementsSnapshot,
                            layers = layersSnapshot,
                            coordinatePageWidth = coordinatePageWidth.takeIf { it > 0f }
                                ?: currentPageWorldBounds.width,
                        )
                    } else {
                        PdfKaydedici.exportBlankNoteToPdf(
                            context = context,
                            outputUri = outputUri,
                            title = noteTitle,
                            pages = pagesSnapshot,
                            paperStyle = paperStyle,
                            wordStyle = wordStyle,
                            elements = elementsSnapshot,
                            layers = layersSnapshot,
                            coordinatePageWidth = coordinatePageWidth.takeIf { it > 0f }
                                ?: currentPageWorldBounds.width,
                        )
                    }
                }.onSuccess {
                    if (shouldDeleteNote && !isPdfDocument) {
                        runCatching { onConvertNoteToPdf(noteId) }
                            .onSuccess { statusNotice = "Not PDF'e dönüştürüldü; yerel ve bulut kopyası silindi" }
                            .onFailure { statusNotice = "PDF kaydedildi, not silinemedi: ${it.message ?: "bulut bağlantısını kontrol edin"}" }
                    } else {
                        statusNotice = targetFormat.label + " dosyası dışa aktarıldı"
                    }
                }.onFailure {
                    statusNotice = it.message ?: "Dosya dışa aktarılamadı"
                }
            }
        } else {
            deleteNoteAfterPdfExport = false
        }
    }
    fun exportAs(format: DocumentFormat, convertAndDelete: Boolean = false) {
        if (format !in availableExportFormats) {
            statusNotice = "Bu belge türü bu biçime dışa aktarılamaz"
            return
        }
        pendingExportFormat = format
        deleteNoteAfterPdfExport = convertAndDelete
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = format.mimeType
            putExtra(Intent.EXTRA_TITLE, noteTitle + "." + format.extension)
        }
        exportLauncher.launch(intent)
    }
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
    suspend fun capturePageImage(): ByteArray? = withContext(Dispatchers.IO) {
        val bounds = currentPageWorldBounds
        if (bounds.width <= 1f || bounds.height <= 1f) return@withContext null
        val bitmap = pdfPageBitmap?.copy(Bitmap.Config.ARGB_8888, true)
            ?: Bitmap.createBitmap(
                LOGICAL_PAGE_WIDTH.roundToInt(),
                LOGICAL_A4_PAGE_HEIGHT.roundToInt(),
                Bitmap.Config.ARGB_8888,
            ).apply { eraseColor(paperStyle.backgroundColor.toArgb()) }
        try {
            val canvas = AndroidCanvas(bitmap)
            canvas.save()
            canvas.scale(bitmap.width / bounds.width, bitmap.height / bounds.height)
            canvas.translate(-bounds.left, -bounds.top)
            canvas.clipRect(bounds.left, bounds.top, bounds.right, bounds.bottom)
            PdfKaydedici.drawPageElementsToPdfCanvas(
                canvas = canvas,
                elements = elements.filter { it.pageIndex == currentPageIndex },
                scale = 1f,
                strokeRenderer = CanvasStrokeRenderer.create(sharedTextureStore),
                isDarkCanvas = paperStyle.isDark,
            )
            canvas.restore()
            ByteArrayOutputStream().use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) return@withContext null
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }
    fun addAiTextBox(text: String) {
        if (wordStyle.isDocumentMode) {
            val before = docTextFieldValue
            val updated = buildAnnotatedString {
                append(before.annotatedString)
                if (before.text.isNotBlank()) append("\n\n")
                append(text.trim().take(4_000))
            }
            docTextFieldValue = TextFieldValue(updated, TextRange(updated.length))
            noteText = updated.text
            textHistory.add(WordTextHistoryEntry(docTextFieldValue, wordObjects.toList()))
            textHistoryIndex = textHistory.lastIndex
            markEdited()
            return
        }
        val bounds = currentPageWorldBounds
        val safeText = text.trim().take(4_000)
        if (safeText.isBlank()) return
        commitElements(
            elements + CanvasElement.Text(
                id = UUID.randomUUID().toString(),
                layerId = layers.firstOrNull { it.id == 3 }?.id ?: activeLayerId,
                position = Offset(bounds.left + bounds.width * 0.06f, bounds.top + bounds.height * 0.08f),
                text = safeText,
                color = Color(0xFF172033),
                fontSize = 24f,
                maxWidth = bounds.width * 0.86f,
                pageIndex = currentPageIndex,
            ),
        )
    }
    fun applyAiDiagram(commands: List<AiCanvasCommand>) {
        val bounds = currentPageWorldBounds
        val layerId = layers.firstOrNull { it.id == 3 }?.id ?: activeLayerId
        val additions = commands.map { command ->
            val start = Offset(
                bounds.left + bounds.width * command.x1,
                bounds.top + bounds.height * command.y1,
            )
            val end = Offset(
                bounds.left + bounds.width * command.x2,
                bounds.top + bounds.height * command.y2,
            )
            if (command.type == AiCanvasCommand.Type.TEXT) {
                CanvasElement.Text(
                    id = UUID.randomUUID().toString(),
                    layerId = layerId,
                    position = start,
                    text = command.text,
                    color = command.color,
                    fontSize = (bounds.width * 0.035f).coerceIn(16f, 38f),
                    maxWidth = (end.x - start.x).coerceAtLeast(bounds.width * 0.18f),
                    pageIndex = currentPageIndex,
                )
            } else {
                val shapeKind = when (command.type) {
                    AiCanvasCommand.Type.LINE -> ShapeKind.LINE
                    AiCanvasCommand.Type.ARROW -> ShapeKind.ARROW
                    AiCanvasCommand.Type.RECTANGLE -> ShapeKind.RECTANGLE
                    AiCanvasCommand.Type.ELLIPSE -> ShapeKind.ELLIPSE
                    AiCanvasCommand.Type.TRIANGLE -> ShapeKind.TRIANGLE
                    AiCanvasCommand.Type.TEXT -> error("Metin şekil olarak işlenemez")
                }
                CanvasElement.Shape(
                    id = UUID.randomUUID().toString(),
                    layerId = layerId,
                    kind = shapeKind,
                    start = start,
                    end = end,
                    color = command.color,
                    strokeWidth = command.strokeWidth,
                    pageIndex = currentPageIndex,
                )
            }
        }
        commitElements(elements + additions)
    }
    // Load a local note or an imported Word/text document once per session.
    LaunchedEffect(sessionId, noteId, noteStore, documentUri, documentFormat) {
        noteLoaded = false
        loadError = null
        runCatching {
            noteStore.load(noteId)
        }.onSuccess { saved ->
            if (saved != null) {
                val savedRichText = buildAnnotatedString {
                    append(saved.noteText)
                    saved.wordTextSpans.forEach { span ->
                        addStyle(
                            SpanStyle(
                                fontWeight = span.bold?.let { if (it) FontWeight.Bold else FontWeight.Normal },
                                fontStyle = span.italic?.let { if (it) FontStyle.Italic else FontStyle.Normal },
                                textDecoration = span.underline?.let {
                                    if (it) TextDecoration.Underline else TextDecoration.None
                                },
                                fontSize = span.fontSizeSp?.sp ?: androidx.compose.ui.unit.TextUnit.Unspecified,
                                color = span.colorArgb?.let(::Color) ?: Color.Unspecified,
                                fontFamily = span.fontFamily?.let {
                                    when (it) {
                                        DocFontFamily.SANS -> FontFamily.SansSerif
                                        DocFontFamily.SERIF -> FontFamily.Serif
                                        DocFontFamily.MONO -> FontFamily.Monospace
                                    }
                                },
                            ),
                            span.start,
                            span.end,
                        )
                    }
                }
                val loadedText = saved.noteText
                noteTitle = saved.title
                documentDateMillis = saved.documentDateMillis
                paperStyle = saved.paperStyle
                coordinatePageWidth = saved.coordinatePageWidth
                elements = saved.elements
                blankPageCount = if (saved.wordStyle.isDocumentMode) {
                    1
                } else {
                    maxOf(saved.pages.size, (saved.elements.maxOfOrNull { it.pageIndex } ?: -1) + 1)
                        .coerceIn(1, CokluSayfaYoneticisi.MAX_PAGE_COUNT)
                }
                layers.clear()
                layers.addAll(saved.layers)
                activeLayerId = saved.activeLayerId
                noteText = loadedText
                docTextFieldValue = TextFieldValue(savedRichText, TextRange(loadedText.length))
                wordObjects = saved.wordObjects
                persistedDocumentUri = saved.documentUri ?: documentUri?.toString()
                val restoredFormat = saved.documentFormatName?.let { formatName ->
                    DocumentFormat.entries.firstOrNull { it.name == formatName }
                } ?: documentFormat
                persistedDocumentFormatName = restoredFormat?.name
                wordStyle = saved.wordStyle
                selectedTool = if (saved.wordStyle.isDocumentMode) DrawingTool.TEXT else DrawingTool.PEN
                selectedWordTab = if (saved.wordStyle.isDocumentMode && saved.noteText.isNotBlank()) {
                    WordRibbonTab.HOME
                } else {
                    WordRibbonTab.DRAW
                }
                pendingExportFormat = DocumentFormat.PDF
                if (saved.wordStyle.isDocumentMode) isWordNoteOpen = false
            } else {
                noteTitle = initialTitle
                documentDateMillis = initialDocumentDateMillis
                coordinatePageWidth = 0f
                paperStyle = initialPaperStyle
                noteText = initialContent
                docTextFieldValue = TextFieldValue(initialContent, TextRange(initialContent.length))
                wordObjects = emptyList()
                persistedDocumentUri = documentUri?.toString()
                persistedDocumentFormatName = documentFormat?.name
                wordStyle = WordDocumentStyle(isDocumentMode = startInTextMode)
                selectedTool = if (startInTextMode) DrawingTool.TEXT else DrawingTool.PEN
                selectedWordTab = if (startInTextMode && initialContent.isNotBlank()) {
                    WordRibbonTab.HOME
                } else {
                    WordRibbonTab.DRAW
                }
            }
            syncTypingWordStyle(docTextFieldValue)
            textHistory.clear()
            textHistory.add(WordTextHistoryEntry(docTextFieldValue, wordObjects.toList()))
            textHistoryIndex = 0
            pendingStrokes = emptyList()
            history.clear()
            history.add(elements.toList())
            historyIndex = 0
            editRevision = if (saved == null) 1 else 0
            savedRevision = 0
            noteLoaded = true
        }.onFailure { error ->
            loadError = error.message ?: "Belge açılamadı."
            statusNotice = loadError
        }
    }
    LaunchedEffect(
        effectiveDocumentUri,
        currentPageIndex,
        effectiveDocumentFormat,
        wordStyle.isDocumentMode,
    ) {
        val uri = effectiveDocumentUri
        val isPdf = effectiveDocumentFormat == DocumentFormat.PDF ||
            (effectiveDocumentFormat == null && uri != null && !wordStyle.isDocumentMode)
        if (uri == null || !isPdf) {
            pdfPageBitmap = null
            pdfPageCount = 1
        } else {
            val pageCacheKey = uri.toString() to currentPageIndex
            val cached = pdfPageBitmapCache[pageCacheKey]
            val renderedPage = if (cached != null) {
                Result.success(cached to pdfPageCount)
            } else {
                runCatching { renderPdfPage(context.applicationContext, uri, currentPageIndex) }
            }
            renderedPage.onSuccess { (bitmap, count) ->
                pdfPageCount = count.coerceAtLeast(1)
                if (currentPageIndex >= pdfPageCount) {
                    currentPageIndex = pdfPageCount - 1
                } else {
                        pdfPageBitmapCache.remove(pageCacheKey)
                    pdfPageBitmapCache[pageCacheKey] = bitmap
                    while (pdfPageBitmapCache.size > 3) {
                        val oldestPage = pdfPageBitmapCache.keys.firstOrNull() ?: break
                        pdfPageBitmapCache.remove(oldestPage)
                    }
                    pdfPageBitmap = bitmap
                }
            }.onFailure {
                pdfPageBitmap = null
                statusNotice = "PDF sayfası açılamadı"
            }
            if (renderedPage.isSuccess) {
                val pageCount = pdfPageCount
                for (adjacentPage in listOf(currentPageIndex - 1, currentPageIndex + 1)) {
                    if (adjacentPage !in 0 until pageCount) continue
                    val adjacentKey = uri.toString() to adjacentPage
                    if (adjacentKey in pdfPageBitmapCache) continue
                    val preloaded = runCatching {
                        renderPdfPage(context.applicationContext, uri, adjacentPage)
                    }.getOrNull() ?: continue
                    pdfPageBitmapCache[adjacentKey] = preloaded.first
                    while (pdfPageBitmapCache.size > 3) {
                        val oldestPage = pdfPageBitmapCache.keys.firstOrNull() ?: break
                        pdfPageBitmapCache.remove(oldestPage)
                    }
                }
            }
        }
    }
    LaunchedEffect(canvasScale, wordStyle.isDocumentMode, resetZoomScrollPending) {
        val oldScale = previousZoomScale
        val scaleChanged = abs(oldScale - canvasScale) > 0.001f
        if (resetZoomScrollPending || (wordStyle.isDocumentMode && scaleChanged)) {
            val verticalPosition = docScrollState.value
            val horizontalPosition = docHorizontalScrollState.value
            val factor = if (oldScale > 0f) canvasScale / oldScale else 1f
            withFrameNanos { }
            if (resetZoomScrollPending) {
                docScrollState.scrollTo(0)
                docHorizontalScrollState.scrollTo(0)
                resetZoomScrollPending = false
            } else {
                docScrollState.scrollTo((verticalPosition * factor).roundToInt())
                docHorizontalScrollState.scrollTo((horizontalPosition * factor).roundToInt())
            }
        }
        previousZoomScale = canvasScale
    }
    // Auto-clear transient status notice
    LaunchedEffect(statusNotice) {
        if (statusNotice != null) {
            delay(1_800L)
            statusNotice = null
        }
    }
    LaunchedEffect(isPageFlipping) {
        if (!isPageFlipping) {
            suppressCurrentInkGesture = false
            rejectTouchInkUntilGestureEnd = false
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
                maxHeight = textMaxHeight,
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
                    maxHeight = textMaxHeight,
                    pageIndex = currentPageIndex,
                ),
            )
        }
        editingTextElement = null
        pendingNewTextPos = null
        textMaxHeight = null
        canvasTextDraft = ""
        focusManager.clearFocus()
    }
    // Not editlerini son değişiklikten bir saniye sonra sessizce yerel veritabanına yaz.
    // noteStore.save arka plan dispatcher'ında çalışır; onNoteSaved mevcut bulut eşitlemesini tetikler.
    LaunchedEffect(
        noteLoaded,
        editRevision,
        savedRevision,
        isSavingNote,
        pendingNewTextPos,
        editingTextElement,
    ) {
        if (!noteLoaded || editRevision == savedRevision || isSavingNote) return@LaunchedEffect
        delay(1_000)
        if (editRevision != savedRevision && !isSavingNote) {
            coroutineScope.launch { persistNote(editRevision, showSuccessNotice = false) }
        }
    }
    LaunchedEffect(
        noteLoaded,
        wordStyle.isDocumentMode,
        selectedTool,
        isReadOnlyMode,
        placingFloatingTextBox,
        showFindReplace,
        shouldFocusDocumentText,
    ) {
        if (
            shouldFocusDocumentText &&
            noteLoaded &&
            wordStyle.isDocumentMode &&
            selectedTool == DrawingTool.TEXT &&
            !isReadOnlyMode &&
            !placingFloatingTextBox &&
            !showFindReplace
        ) {
            runCatching { docFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(pendingNewTextPos, editingTextElement) {
        if (pendingNewTextPos != null || editingTextElement != null) {
            runCatching { textFocusRequester.requestFocus() }
        }
    }
    BackHandler(enabled = onBack != null && !showAiConnections && !showAiAssistant) {
        if (isWordNoteOpen) {
            isWordNoteOpen = false
        } else {
            if (pendingNewTextPos != null || editingTextElement != null) commitActiveText()
            requestLeave()
        }
    }
    if (showAiConnections) {
        YapayZekaAyarEkrani(
            onBack = { showAiConnections = false },
            onConfigUpdated = { aiProviderConfig = it },
        )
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
        val nextEntry = WordTextHistoryEntry(nextValue, wordObjects.toList())
        val shouldRecord = forceRecord ||
            currentRecorded == null ||
            abs(nextValue.text.length - currentRecorded.value.text.length) >= 8 ||
            nextValue.text.endsWith(" ") ||
            nextValue.text.endsWith("\n") ||
            wordObjects != currentRecorded.objects
        if (shouldRecord && nextEntry != currentRecorded) {
            if (textHistoryIndex < textHistory.lastIndex) {
                textHistory.subList(textHistoryIndex + 1, textHistory.size).clear()
            }
            textHistory.add(nextEntry)
            if (textHistory.size > MAX_HISTORY_SIZE) textHistory.removeAt(0)
            textHistoryIndex = textHistory.lastIndex
        }
    }
    fun typingSpanStyle(style: WordDocumentStyle): SpanStyle = SpanStyle(
        fontWeight = if (style.bold) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (style.italic) FontStyle.Italic else FontStyle.Normal,
        textDecoration = if (style.underline) TextDecoration.Underline else TextDecoration.None,
        fontSize = style.fontSizeSp.sp,
        fontFamily = when (style.fontFamily) {
            DocFontFamily.SANS -> FontFamily.SansSerif
            DocFontFamily.SERIF -> FontFamily.Serif
            DocFontFamily.MONO -> FontFamily.Monospace
        },
        color = Color(style.textColorArgb),
    )
    fun styleAt(value: TextFieldValue, index: Int): WordDocumentStyle {
        var style = wordStyle
        if (index in value.text.indices) {
            value.annotatedString.spanStyles.forEach { range ->
                if (index >= range.start && index < range.end) {
                    style = style.copy(
                        fontSizeSp = range.item.fontSize.value.takeIf { it.isFinite() } ?: style.fontSizeSp,
                        bold = range.item.fontWeight?.let { it.weight >= 600 } ?: style.bold,
                        italic = range.item.fontStyle?.let { it == FontStyle.Italic } ?: style.italic,
                        underline = range.item.textDecoration?.let { it.contains(TextDecoration.Underline) } ?: style.underline,
                        fontFamily = range.item.fontFamily?.let {
                            when (it) {
                                FontFamily.Serif -> DocFontFamily.SERIF
                                FontFamily.Monospace -> DocFontFamily.MONO
                                else -> DocFontFamily.SANS
                            }
                        } ?: style.fontFamily,
                        textColorArgb = range.item.color.takeUnless { it == Color.Unspecified }?.toArgb()
                            ?: style.textColorArgb,
                    )
                }
            }
        }
        return style
    }
    fun updateWordText(
        nextValue: TextFieldValue,
        forceHistory: Boolean = false,
        applyTypingStyle: Boolean = true,
        replacementRange: TextRange? = null,
        documentObjectsOverride: List<WordDocumentObject>? = null,
    ) {
        val previous = docTextFieldValue
        val clamped = if (nextValue.text.length > 100_000) {
            nextValue.copy(text = nextValue.text.take(100_000))
        } else {
            nextValue
        }
        val textChanged = clamped.text != previous.text
        var updated = clamped
        if (textChanged) {
            val editStart = (replacementRange?.min ?: previous.selection.min).coerceIn(0, previous.text.length)
            val editEnd = (replacementRange?.max ?: previous.selection.max).coerceIn(editStart, previous.text.length)
            val replacedLength = editEnd - editStart
            val insertedLength = (clamped.text.length - (previous.text.length - replacedLength)).coerceAtLeast(0)
            val insertStart = editStart.coerceIn(0, clamped.text.length)
            val insertEnd = (insertStart + insertedLength).coerceAtMost(clamped.text.length)
            if (documentObjectsOverride != null) {
                wordObjects = documentObjectsOverride
            } else {
                val removedObjectCount = previous.text.substring(editStart, editEnd)
                    .count { it == WORD_DOCUMENT_OBJECT_MARKER }
                if (removedObjectCount > 0) {
                    val objectStart = previous.text.substring(0, editStart)
                        .count { it == WORD_DOCUMENT_OBJECT_MARKER }
                    wordObjects = wordObjects.toMutableList().apply {
                        repeat(removedObjectCount) {
                            if (objectStart < size) removeAt(objectStart)
                        }
                    }
                }
            }
            if (applyTypingStyle && insertEnd > insertStart) {
                val pendingStyle = wordStyle.copy(
                    fontSizeSp = typingFontSizeSp,
                    bold = typingBold,
                    italic = typingItalic,
                    underline = typingUnderline,
                    fontFamily = typingFontFamily,
                    textColorArgb = typingTextColorArgb,
                )
                if (styleAt(clamped, insertStart) != pendingStyle) {
                    val builder = AnnotatedString.Builder(clamped.annotatedString)
                    builder.addStyle(typingSpanStyle(pendingStyle), insertStart, insertEnd)
                    updated = clamped.copy(annotatedString = builder.toAnnotatedString())
                }
            }
        }
        val formatChanged = updated.annotatedString != previous.annotatedString
        docTextFieldValue = updated
        if (textChanged) noteText = updated.text
        if (textChanged) {
            pushTextHistory(updated, forceRecord = forceHistory)
            markEdited()
        } else if (formatChanged) {
            pushTextHistory(updated, forceRecord = true)
            markEdited()
        } else if (updated.selection != previous.selection) {
            syncTypingWordStyle(updated)
        }
    }
    fun updateTypingWordStyle(updated: WordDocumentStyle) {
        val current = docTextFieldValue
        val start = current.selection.min.coerceIn(0, current.text.length)
        val end = current.selection.max.coerceIn(start, current.text.length)
        if (end > start) {
            val builder = AnnotatedString.Builder(current.annotatedString)
            builder.addStyle(typingSpanStyle(updated), start, end)
            updateWordText(current.copy(annotatedString = builder.toAnnotatedString()), forceHistory = true)
        }
        typingFontSizeSp = updated.fontSizeSp
        typingBold = updated.bold
        typingItalic = updated.italic
        typingUnderline = updated.underline
        typingFontFamily = updated.fontFamily
        typingTextColorArgb = updated.textColorArgb
    }
    fun insertAtWordCursor(rawSnippet: String) {
        val now = Date()
        val turkishLocale = Locale.forLanguageTag("tr-TR")
        val resolved = when (rawSnippet) {
            "__DATE_SHORT__" -> SimpleDateFormat("dd.MM.yyyy", turkishLocale).format(now)
            "__DATE__" -> SimpleDateFormat("d MMMM yyyy", turkishLocale).format(now)
            "__DATE_WEEKDAY__" -> SimpleDateFormat("EEEE, d MMMM yyyy", turkishLocale).format(now)
            "__DATETIME__" -> SimpleDateFormat("d MMM yyyy, HH:mm", turkishLocale).format(now)
            "__TIME__" -> SimpleDateFormat("HH:mm", turkishLocale).format(now)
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
        val richText = buildAnnotatedString {
            append(cur.annotatedString.subSequence(0, start))
            append(toInsert)
            append(cur.annotatedString.subSequence(end, cur.text.length))
        }
        isReadOnlyMode = false
        selectedTool = DrawingTool.TEXT
        updateWordText(TextFieldValue(richText, TextRange(nextCursor)), forceHistory = true)
    }
    fun replaceWordRange(start: Int, end: Int, replacement: String) {
        val current = docTextFieldValue
        val safeStart = start.coerceIn(0, current.text.length)
        val safeEnd = end.coerceIn(safeStart, current.text.length)
        val matchStyle = styleAt(current, safeStart)
        val richText = buildAnnotatedString {
            append(current.annotatedString.subSequence(0, safeStart))
            val replacementStart = length
            append(replacement)
            if (length > replacementStart) {
                addStyle(typingSpanStyle(matchStyle), replacementStart, length)
            }
            append(current.annotatedString.subSequence(safeEnd, current.text.length))
        }
        updateWordText(
            TextFieldValue(richText, TextRange(safeStart + replacement.length)),
            forceHistory = true,
            applyTypingStyle = false,
            replacementRange = TextRange(safeStart, safeEnd),
        )
    }
    fun replaceAllWordMatches(query: String, replacement: String): Int {
        if (query.isEmpty()) return 0
        val current = docTextFieldValue
        var sourcePosition = 0
        var match = current.text.indexOf(query, sourcePosition, ignoreCase = true)
        var count = 0
        val richText = buildAnnotatedString {
            while (match >= 0) {
                append(current.annotatedString.subSequence(sourcePosition, match))
                val replacementStart = length
                append(replacement)
                if (length > replacementStart) {
                    addStyle(typingSpanStyle(styleAt(current, match)), replacementStart, length)
                }
                sourcePosition = match + query.length
                count++
                match = current.text.indexOf(query, sourcePosition, ignoreCase = true)
            }
            append(current.annotatedString.subSequence(sourcePosition, current.text.length))
        }
        updateWordText(
            TextFieldValue(richText, TextRange(richText.length)),
            forceHistory = true,
            applyTypingStyle = false,
        )
        return count
    }
    fun insertDocumentObject(documentObject: WordDocumentObject) {
        val current = docTextFieldValue
        val start = current.selection.min.coerceIn(0, current.text.length)
        val end = current.selection.max.coerceIn(start, current.text.length)
        val isTable = documentObject is WordDocumentObject.Table
        val prefix = if (isTable && start > 0 && current.text[start - 1] != '\n') "\n" else ""
        val suffix = if (isTable && end < current.text.length && current.text[end] != '\n') "\n" else ""
        val insertedText = prefix + WORD_DOCUMENT_OBJECT_MARKER + suffix
        val nextText = (current.text.substring(0, start) + insertedText + current.text.substring(end))
            .take(100_000)
        val nextCursor = (start + insertedText.length).coerceAtMost(nextText.length)
        val nextRichText = buildAnnotatedString {
            append(current.annotatedString.subSequence(0, start))
            append(insertedText)
            append(current.annotatedString.subSequence(end, current.text.length))
        }
        val objectIndex = current.text.substring(0, start).count { it == WORD_DOCUMENT_OBJECT_MARKER }
        val removedCount = current.text.substring(start, end).count { it == WORD_DOCUMENT_OBJECT_MARKER }
        val nextObjects = wordObjects.toMutableList().apply {
            repeat(removedCount) { if (objectIndex < size) removeAt(objectIndex) }
            add(objectIndex.coerceIn(0, size), documentObject)
        }
        isReadOnlyMode = false
        selectedTool = DrawingTool.TEXT
        updateWordText(
            TextFieldValue(nextRichText, TextRange(nextCursor)),
            forceHistory = true,
            applyTypingStyle = false,
            replacementRange = TextRange(start, end),
            documentObjectsOverride = nextObjects,
        )
    }
    fun updateDocumentObject(index: Int, documentObject: WordDocumentObject) {
        if (index !in wordObjects.indices) return
        wordObjects = wordObjects.toMutableList().also { it[index] = documentObject }
        pushTextHistory(docTextFieldValue, forceRecord = true)
        markEdited()
    }
    fun removeDocumentObject(index: Int) {
        val markerPosition = docTextFieldValue.text.indices
            .filter { docTextFieldValue.text[it] == WORD_DOCUMENT_OBJECT_MARKER }
            .getOrNull(index) ?: return
        replaceWordRange(markerPosition, markerPosition + 1, "")
    }
    fun goToEditorPage(pageIndex: Int) {
        val target = pageIndex.coerceIn(0, editorPageCount - 1)
        if (target == currentPageIndex) return
        if (pendingNewTextPos != null || editingTextElement != null) commitActiveText()
        fun changePage() {
            if (wordStyle.isDocumentMode) {
                val offset = wordPageStartOffsets.getOrElse(target) { docTextFieldValue.text.length }
                docTextFieldValue = docTextFieldValue.copy(selection = TextRange(offset))
                shouldFocusDocumentText = true
                coroutineScope.launch { runCatching { docFocusRequester.requestFocus() } }
            } else {
                currentPageIndex = target
            }
        }
        if (isPageFlipping) return
        if (!isFocusMode || wordStyle.isDocumentMode) {
            changePage()
            return
        }
        val direction = if (target > currentPageIndex) 1 else -1
        pageFlipDirection = direction
        coroutineScope.launch {
            isPageFlipping = true
            pageFlipRotation.snapTo(0f)
            pageFlipRotation.animateTo(
                targetValue = direction * 88f,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
            )
            if (isPdfDocument) {
                val uri = effectiveDocumentUri
                if (uri != null) {
                    val pageCacheKey = uri.toString() to target
                    val cachedPage = pdfPageBitmapCache[pageCacheKey]
                    val pageResult = if (cachedPage != null) {
                        cachedPage to pdfPageCount
                    } else {
                        runCatching { renderPdfPage(context.applicationContext, uri, target) }
                            .getOrElse {
                                statusNotice = "PDF sayfası açılamadı"
                                null
                            }
                    }
                    if (pageResult != null) {
                        val (bitmap, count) = pageResult
                        pdfPageBitmapCache[pageCacheKey] = bitmap
                        while (pdfPageBitmapCache.size > 3) {
                            val oldestPage = pdfPageBitmapCache.keys.firstOrNull() ?: break
                            pdfPageBitmapCache.remove(oldestPage)
                        }
                        pdfPageCount = count.coerceAtLeast(1)
                        pdfPageBitmap = bitmap
                    } else {
                        pageFlipRotation.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                        )
                        isPageFlipping = false
                        return@launch
                    }
                }
            }
            changePage()
            pageFlipRotation.animateTo(
                targetValue = 0f,
                animationSpec = tween(250, easing = FastOutSlowInEasing),
            )
            isPageFlipping = false
        }
    }
    fun addEditorPage() {
        if (isPdfDocument) return
        if (wordStyle.isDocumentMode) {
            if (editorPageCount >= CokluSayfaYoneticisi.MAX_PAGE_COUNT) {
                statusNotice = "Belge en fazla 2.000 sayfa olabilir"
                return
            }
            insertAtWordCursor("\n$LEGACY_PAGE_BREAK_MARKER\n")
        } else if (blankPageCount < CokluSayfaYoneticisi.MAX_PAGE_COUNT) {
            blankPageCount++
            currentPageIndex = blankPageCount - 1
            markEdited()
        }
    }
    fun updateDocumentSegment(start: Int, end: Int, incoming: TextFieldValue) {
        val text = docTextFieldValue.text
        val safeStart = start.coerceIn(0, text.length)
        val safeEnd = end.coerceIn(safeStart, text.length)
        val oldSegment = text.substring(safeStart, safeEnd)
        val newSegment = incoming.text.replace(WORD_DOCUMENT_OBJECT_MARKER.toString(), "")
        if (oldSegment != newSegment) {
            var prefixLength = 0
            while (prefixLength < oldSegment.length && prefixLength < newSegment.length &&
                oldSegment[prefixLength] == newSegment[prefixLength]
            ) prefixLength++
            var oldSuffix = oldSegment.length
            var newSuffix = newSegment.length
            while (oldSuffix > prefixLength && newSuffix > prefixLength &&
                oldSegment[oldSuffix - 1] == newSegment[newSuffix - 1]
            ) {
                oldSuffix--
                newSuffix--
            }
            replaceWordRange(
                safeStart + prefixLength,
                safeStart + oldSuffix,
                newSegment.substring(prefixLength, newSuffix),
            )
        }
        val selection = TextRange(
            (safeStart + incoming.selection.start).coerceIn(0, docTextFieldValue.text.length),
            (safeStart + incoming.selection.end).coerceIn(0, docTextFieldValue.text.length),
        )
        docTextFieldValue = docTextFieldValue.copy(selection = selection)
        syncTypingWordStyle(docTextFieldValue)
    }
    val findMatches = remember(docTextFieldValue.text, findQuery) {
        if (findQuery.isEmpty()) emptyList()
        else buildList {
            var idx = docTextFieldValue.text.indexOf(findQuery, ignoreCase = true)
            while (idx >= 0) {
                add(idx until (idx + findQuery.length))
                idx = docTextFieldValue.text.indexOf(findQuery, startIndex = idx + findQuery.length.coerceAtLeast(1), ignoreCase = true)
            }
        }
    }
    val clampedMatchIndex = if (findMatches.isEmpty()) 0 else activeMatchIndex.coerceIn(0, findMatches.lastIndex)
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
            docTextFieldValue = prev.value
            wordObjects = prev.objects
            noteText = prev.value.text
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
            docTextFieldValue = next.value
            wordObjects = next.objects
            noteText = next.value.text
            markEdited()
        } else if (historyIndex < history.lastIndex) {
            historyIndex++
            elements = history[historyIndex]
            markEdited()
        }
    }
    val ribbonWordStyle = wordStyle.copy(
        fontSizeSp = typingFontSizeSp,
        bold = typingBold,
        italic = typingItalic,
        underline = typingUnderline,
        fontFamily = typingFontFamily,
        textColorArgb = typingTextColorArgb,
    )
    if (showWordImportInfo) {
        AlertDialog(
            onDismissRequest = { showWordImportInfo = false },
            title = { Text("Word belgesi açılıyor") },
            text = {
                Text(
                    "Metin, temel yazı biçimleri ve tablolar düzenlenebilir. Görseller, üst ve alt bilgiler ile gelişmiş sayfa düzeni bu sürümde korunmaz. Kaydetmek kaynak dosyadaki bu öğeleri kaldırabilir; aslı saklamak için önce Word (.docx) olarak dışa aktarın.",
                )
            },
            confirmButton = {
                TextButton(onClick = { showWordImportInfo = false }) { Text("Anladım") }
            },
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(workspaceBgColor)
            .imePadding()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
                    when (event.key) {
                        Key.S -> {
                            if (noteLoaded && !isSavingNote) {
                                commitActiveText()
                                coroutineScope.launch { persistNote(editRevision) }
                            }
                            true
                        }
                        Key.F -> {
                            if (wordStyle.isDocumentMode) {
                                showFindReplace = !showFindReplace
                                if (!showFindReplace) findQuery = ""
                                true
                            } else false
                        }
                        Key.Z -> {
                            if (event.isShiftPressed) performRedo() else performUndo()
                            true
                        }
                        Key.Y -> { performRedo(); true }
                        Key.Enter -> {
                            if (wordStyle.isDocumentMode && selectedTool == DrawingTool.TEXT) {
                                insertAtWordCursor("\n$LEGACY_PAGE_BREAK_MARKER\n")
                                true
                            } else false
                        }
                        Key.B -> {
                            if (!wordStyle.isDocumentMode) false else {
                                updateTypingWordStyle(ribbonWordStyle.copy(bold = !typingBold))
                                true
                            }
                        }
                        Key.I -> {
                            if (!wordStyle.isDocumentMode) false else {
                                updateTypingWordStyle(ribbonWordStyle.copy(italic = !typingItalic))
                                true
                            }
                        }
                        Key.U -> {
                            if (!wordStyle.isDocumentMode) false else {
                                updateTypingWordStyle(ribbonWordStyle.copy(underline = !typingUnderline))
                                true
                            }
                        }
                        else -> false
                    }
                } else if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    when {
                        isFocusMode -> { isFocusMode = false; true }
                        showFindReplace -> { showFindReplace = false; findQuery = ""; true }
                        activeFlyout != FlyoutPanel.NONE -> { activeFlyout = FlyoutPanel.NONE; true }
                        showWordImportInfo -> { showWordImportInfo = false; true }
                        else -> false
                    }
                } else false
            },
    ) {
        if (wordStyle.isDocumentMode && !isFocusMode) {
            WordRibbonBar(
                isDirty = editRevision != savedRevision,
                isSaving = isSavingNote,
                noteLoaded = noteLoaded,
                selectedTab = selectedWordTab,
                isRibbonCollapsed = isRibbonCollapsed,
                wordStyle = ribbonWordStyle,
                paperStyle = paperStyle,
                selectedTool = selectedTool,
                selectedInkColor = selectedColor,
                brushSize = brushSize,
                canUndo = canPerformUndo,
                canRedo = canPerformRedo,
                isReadOnlyMode = isReadOnlyMode,
                canConvertNoteToPdf = !isPdfDocument,
                isAiConfigured = aiProviderConfig.isConfigured,
                showFindReplace = showFindReplace,
                findQuery = findQuery,
                replaceQuery = replaceQuery,
                matchCount = findMatches.size,
                activeMatchNumber = if (findMatches.isEmpty()) 0 else clampedMatchIndex + 1,
                wordCount = wordCount,
                charCount = docTextFieldValue.text.length,
                lineCount = lineCount,
                pageCount = editorPageCount,
                documentDateText = formatDocumentDateTime(documentDateMillis),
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
                onExportPdf = {
                    commitActiveText()
                    exportAs(DocumentFormat.PDF)
                },
                onConvertNoteToPdf = {
                    commitActiveText()
                    exportAs(DocumentFormat.PDF, convertAndDelete = true)
                },
                onOpenAi = {
                    activeFlyout = FlyoutPanel.NONE
                    showAiAssistant = true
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
                    isWordNoteOpen = false
                    selectedTool = DrawingTool.TEXT
                    selectedWordTab = WordRibbonTab.HOME
                    isReadOnlyMode = false
                    shouldFocusDocumentText = true
                },
                onSelectDrawingTool = { tool ->
                    if (pendingNewTextPos != null || editingTextElement != null) commitActiveText()
                    placingFloatingTextBox = false
                    isWordNoteOpen = false
                    selectedTool = tool
                    if (tool.isInk) lastInkTool = tool
                    shouldFocusDocumentText = false
                    selectedWordTab = WordRibbonTab.DRAW
                    isReadOnlyMode = false
                    activeFlyout = FlyoutPanel.NONE
                    focusManager.clearFocus()
                },
                onSelectInkColor = { option -> selectedColor = option },
                onBrushSizeChange = { brushSize = it },
                onStyleChange = { updated ->
                    val inlineChanged = updated.fontSizeSp != ribbonWordStyle.fontSizeSp ||
                        updated.bold != ribbonWordStyle.bold ||
                        updated.italic != ribbonWordStyle.italic ||
                        updated.underline != ribbonWordStyle.underline ||
                        updated.fontFamily != ribbonWordStyle.fontFamily ||
                        updated.textColorArgb != ribbonWordStyle.textColorArgb
                    if (inlineChanged) updateTypingWordStyle(updated)
                    val paragraphStyle = wordStyle.copy(
                        align = updated.align,
                        lineSpacingMultiplier = updated.lineSpacingMultiplier,
                        margin = updated.margin,
                        showHeaderFooter = updated.showHeaderFooter,
                    )
                    if (paragraphStyle != wordStyle) {
                        wordStyle = paragraphStyle
                        markEdited()
                    }
                },
                onApplyPreset = { preset ->
                    val presetStyle = when (preset) {
                        "h1" -> ribbonWordStyle.copy(fontSizeSp = 24f, bold = true)
                        "h2" -> ribbonWordStyle.copy(fontSizeSp = 20f, bold = true)
                        else -> ribbonWordStyle.copy(fontSizeSp = 16f, bold = false)
                    }
                    updateTypingWordStyle(presetStyle)
                },
                onInsertSnippet = { snippet -> insertAtWordCursor(snippet) },
                onInsertTable = {
                    showTableDialog = true
                },
                onInsertDateTime = {
                    showDateTimeDialog = true
                },
                onInsertPageBreak = {
                    insertAtWordCursor("\n$LEGACY_PAGE_BREAK_MARKER\n")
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
                        val nextIdx = (clampedMatchIndex + 1) % findMatches.size
                        activeMatchIndex = nextIdx
                        val range = findMatches[nextIdx]
                        val selectedValue = docTextFieldValue.copy(
                            selection = TextRange(range.first, range.last + 1),
                        )
                        docTextFieldValue = selectedValue
                        syncTypingWordStyle(selectedValue)
                    }
                },
                onReplaceCurrent = {
                    if (findMatches.isNotEmpty()) {
                        val idx = clampedMatchIndex
                        val range = findMatches[idx]
                        replaceWordRange(range.first, range.last + 1, replaceQuery)
                        activeMatchIndex = idx.coerceAtMost((findMatches.size - 2).coerceAtLeast(0))
                    }
                },
                onReplaceAll = {
                    if (findQuery.isNotEmpty() && findMatches.isNotEmpty()) {
                        val count = replaceAllWordMatches(findQuery, replaceQuery)
                        activeMatchIndex = 0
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
                .clipToBounds(),
        ) {
            val startPadDp = if (wordStyle.isDocumentMode && maxWidth < 600.dp && isRailVisible) 62.dp else 0.dp
            val endPadDp = if (wordStyle.isDocumentMode && maxWidth < 600.dp && isRailVisible) 10.dp else 0.dp
            val basePageWidthDp = if (maxWidth >= 600.dp) {
                minOf(maxWidth - 156.dp, 720.dp)
            } else {
                (maxWidth - 72.dp).coerceIn(220.dp, 560.dp)
            }
            val pageWidthDp = basePageWidthDp * canvasScale
            val pageContentWidthDp = maxOf(maxWidth, pageWidthDp + startPadDp + endPadDp)
            val pageMinHeightDp = pageWidthDp * 1.414f
            val pageTopDp = 16.dp
            val viewportWidthPx = with(density) { maxWidth.toPx() }
            val viewportHeightPx = with(density) { maxHeight.toPx() }
            val pdfFitScale = pdfPageImage?.let {
                min(viewportWidthPx / it.width, viewportHeightPx / it.height)
            }
            val pdfPageLeft = pdfPageImage?.let { (viewportWidthPx - it.width * pdfFitScale!!) / 2f }
            val pdfPageTop = pdfPageImage?.let { (viewportHeightPx - it.height * pdfFitScale!!) / 2f }
            val pdfScreenBounds = if (pdfPageImage != null) {
                val left = canvasOffsetX + (pdfPageLeft ?: 0f) * canvasScale
                val top = canvasOffsetY + (pdfPageTop ?: 0f) * canvasScale
                val width = pdfPageImage.width * (pdfFitScale ?: 1f) * canvasScale
                val height = pdfPageImage.height * (pdfFitScale ?: 1f) * canvasScale
                Rect(left, top, left + width, top + height)
            } else {
                Rect(0f, 0f, 0f, 0f)
            }
            val pageWorldBounds = when {
                wordStyle.isDocumentMode -> {
                    val width = with(density) { basePageWidthDp.toPx() }
                    Rect(0f, 0f, width, width * A4_ASPECT_RATIO)
                }
                pdfPageImage != null -> {
                    val fitScale = pdfFitScale ?: 1f
                    Rect(0f, 0f, pdfPageImage.width * fitScale, pdfPageImage.height * fitScale)
                }
                else -> {
                    val safeScale = canvasScale.coerceAtLeast(0.01f)
                    Rect(
                        -canvasOffsetX / safeScale,
                        -canvasOffsetY / safeScale,
                        (viewportWidthPx - canvasOffsetX) / safeScale,
                        (viewportHeightPx - canvasOffsetY) / safeScale,
                    )
                }
            }
            SideEffect {
                lastViewportWidthPx = viewportWidthPx
                lastViewportHeightPx = viewportHeightPx
                currentPageWorldBounds = pageWorldBounds
                if (coordinatePageWidth <= 0f && (!isPdfDocument || pdfPageImage != null)) {
                    coordinatePageWidth = pageWorldBounds.width
                }
            }
            val pageLeftPx = if (wordStyle.isDocumentMode) {
                with(density) {
                    (startPadDp + ((pageContentWidthDp - startPadDp - endPadDp - pageWidthDp) / 2f)).toPx() -
                        docHorizontalScrollState.value.toFloat()
                }
            } else {
                0f
            }
            val pageTopPx = if (wordStyle.isDocumentMode) {
                with(density) { pageTopDp.toPx() }
            } else {
                0f
            }
            val effectiveOffsetX = if (wordStyle.isDocumentMode) {
                canvasOffsetX + pageLeftPx
            } else if (pdfPageImage != null) {
                pdfScreenBounds.left
            } else {
                canvasOffsetX
            }
            val effectiveOffsetY = if (wordStyle.isDocumentMode) {
                canvasOffsetY + pageTopPx - docScrollState.value.toFloat()
            } else if (pdfPageImage != null) {
                pdfScreenBounds.top
            } else {
                canvasOffsetY
            }
            val documentScreenBounds = Rect(
                effectiveOffsetX,
                effectiveOffsetY,
                effectiveOffsetX + with(density) { pageWidthDp.toPx() },
                effectiveOffsetY + with(density) { pageMinHeightDp.toPx() },
            )
            val screenPageClipBounds = SayfaSinirlayici.screenPageBounds(
                isDocumentPage = wordStyle.isDocumentMode,
                isPdfPage = pdfPageImage != null,
                documentBounds = documentScreenBounds,
                pdfBounds = pdfScreenBounds,
                viewportBounds = Rect(0f, 0f, viewportWidthPx, viewportHeightPx),
            )
            val docWorldToScreenAndroidMatrix = remember(canvasScale, effectiveOffsetX, effectiveOffsetY) {
                AndroidMatrix().apply {
                    setValues(
                        floatArrayOf(
                            canvasScale, 0f, effectiveOffsetX,
                            0f, canvasScale, effectiveOffsetY,
                            0f, 0f, 1f,
                        ),
                    )
                }
            }
            val isPdfPageStage = pdfPageImage != null && !wordStyle.isDocumentMode
            val pageStageWorldToScreenMatrix = remember(canvasScale, isPdfPageStage) {
                AndroidMatrix().apply {
                    setValues(
                        floatArrayOf(
                            canvasScale, 0f, 0f,
                            0f, canvasScale, 0f,
                            0f, 0f, 1f,
                        ),
                    )
                }
            }
            val drawingWorldToScreenMatrix = if (isPdfPageStage) {
                pageStageWorldToScreenMatrix
            } else {
                docWorldToScreenAndroidMatrix
            }
            val drawingOffsetX = if (isPdfPageStage) 0f else effectiveOffsetX
            val drawingOffsetY = if (isPdfPageStage) 0f else effectiveOffsetY
            val drawingClipBounds = if (isPdfPageStage) {
                Rect(0f, 0f, pdfScreenBounds.width, pdfScreenBounds.height)
            } else {
                screenPageClipBounds
            }
            val pageFlipCameraDistance = maxOf(viewportWidthPx, viewportHeightPx) * 4f
            val pageFlipMaxShadow = with(density) { 24.dp.toPx() }
            val pageStageModifier = if (isPdfPageStage) {
                Modifier
                    .offset {
                        IntOffset(pdfScreenBounds.left.roundToInt(), pdfScreenBounds.top.roundToInt())
                    }
                    .size(
                        width = with(density) { pdfScreenBounds.width.coerceAtLeast(1f).toDp() },
                        height = with(density) { pdfScreenBounds.height.coerceAtLeast(1f).toDp() },
                    )
                    .graphicsLayer {
                        val angle = if (isFocusMode) pageFlipRotation.value else 0f
                        rotationY = angle
                        cameraDistance = pageFlipCameraDistance
                        shadowElevation = pageFlipMaxShadow * (abs(angle) / 90f)
                        transformOrigin = TransformOrigin(
                            pivotFractionX = if (pageFlipDirection > 0) 0f else 1f,
                            pivotFractionY = 0.5f,
                        )
                    }
            } else {
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val angle = if (isFocusMode) pageFlipRotation.value else 0f
                        rotationY = angle
                        cameraDistance = pageFlipCameraDistance
                        shadowElevation = pageFlipMaxShadow * (abs(angle) / 90f)
                        transformOrigin = TransformOrigin(
                            pivotFractionX = if (pageFlipDirection > 0) 0f else 1f,
                            pivotFractionY = 0.5f,
                        )
                    }
            }
            val pageStageGestureModifier = pageStageModifier.pointerInput(
                inkEnabled,
                allowFingerDrawing,
                isPageFlipping,
                isFocusMode,
                currentPageIndex,
                editorPageCount,
            ) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(
                        pass = PointerEventPass.Initial,
                        requireUnconsumed = false,
                    )
                    var maxTouchPointers = if (firstDown.type == PointerType.Touch) 1 else 0
                    var gestureHadStylus = firstDown.type == PointerType.Stylus ||
                        firstDown.type == PointerType.Eraser
                    val edgeWidthPx = with(density) { 24.dp.toPx() }
                    val swipeThresholdPx = with(density) { 64.dp.toPx() }
                    val startedAtPageEdge = isFocusMode && firstDown.type == PointerType.Touch &&
                        (firstDown.position.x <= edgeWidthPx || firstDown.position.x >= size.width - edgeWidthPx)
                    var edgeSwipeTriggered = false
                    var suppressGesture = isPageFlipping || (
                        inkEnabled && !allowFingerDrawing && !gestureHadStylus && !startedAtPageEdge
                    )
                    var pointersRemain: Boolean
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.filter { it.pressed }
                        val touchCount = pressed.count { it.type == PointerType.Touch }
                        val stylusIsDown = pressed.any {
                            it.type == PointerType.Stylus || it.type == PointerType.Eraser
                        }
                        gestureHadStylus = gestureHadStylus || stylusIsDown
                        maxTouchPointers = maxOf(maxTouchPointers, touchCount)

                        if (startedAtPageEdge && !edgeSwipeTriggered && !gestureHadStylus) {
                            val delta = event.changes.firstOrNull { it.id == firstDown.id }
                                ?.position?.minus(firstDown.position)
                            if (delta != null && abs(delta.x) >= swipeThresholdPx && abs(delta.x) > abs(delta.y)) {
                                edgeSwipeTriggered = true
                                suppressGesture = true
                                suppressCurrentInkGesture = true
                                event.changes.forEach { it.consume() }
                                val targetPage = currentPageIndex + if (delta.x < 0f) 1 else -1
                                if (targetPage in 0 until editorPageCount) goToEditorPage(targetPage)
                            }
                        }

                        if (isPageFlipping || (inkEnabled && !allowFingerDrawing && !gestureHadStylus)) {
                            suppressGesture = true
                        }
                        if (inkEnabled && stylusIsDown && touchCount > 0) {
                            // Stylus girişini koru, aynı anda eklenen avuç/parmak temasını iptal et.
                            rejectTouchInkUntilGestureEnd = true
                            if (!isPageFlipping) {
                                suppressGesture = false
                                suppressCurrentInkGesture = false
                            }
                            event.changes
                                .filter { it.type == PointerType.Touch }
                                .forEach { it.consume() }
                        }
                        if ((touchCount >= 2 && !gestureHadStylus) || suppressGesture) {
                            suppressCurrentInkGesture = true
                            event.changes.forEach { it.consume() }
                        }
                        pointersRemain = event.changes.any { it.pressed }
                    } while (pointersRemain)

                    if (startedAtPageEdge && !edgeSwipeTriggered && !gestureHadStylus && maxTouchPointers == 1) {
                        val targetPage = currentPageIndex + if (firstDown.position.x >= size.width / 2f) 1 else -1
                        suppressCurrentInkGesture = true
                        if (targetPage in 0 until editorPageCount) {
                            goToEditorPage(targetPage)
                        }
                    }
                    if (!gestureHadStylus) {
                        when (maxTouchPointers) {
                            2 -> performUndo()
                            3 -> performRedo()
                        }
                    }
                    // InProgressStrokes processes the final up in the main pass; clear the guard
                    // on the next frame so a cancelled palm/multi-touch path cannot be committed.
                    coroutineScope.launch {
                        withFrameNanos { }
                        suppressCurrentInkGesture = false
                        rejectTouchInkUntilGestureEnd = false
                    }
                }
            }
            fun pageScreenToWorld(screenPos: Offset): Offset {
                val screenPageBounds = when {
                    wordStyle.isDocumentMode -> documentScreenBounds
                    isPdfPageStage -> pdfScreenBounds
                    else -> Rect(0f, 0f, viewportWidthPx, viewportHeightPx)
                }
                val normalizedPoint = KalemVeKoordinat.screenToNormalized(screenPos, screenPageBounds)
                return KalemVeKoordinat.normalizedToWorld(normalizedPoint, pageWorldBounds)
            }
            // 0. Centered Word A4 Page (when in Document Mode)
            if (wordStyle.isDocumentMode) {
                val wordTextColor = effectiveWordTextColor(wordStyle, paperStyle)
                val wordTextStyle = TextStyle(
                    color = wordTextColor,
                    fontSize = (wordStyle.fontSizeSp * canvasScale).sp,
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
                    lineHeight = (wordStyle.fontSizeSp * wordStyle.lineSpacingMultiplier * canvasScale).sp,
                )
                val displayDocTextFieldValue = remember(docTextFieldValue, canvasScale) {
                    docTextFieldValue.copy(
                        annotatedString = docTextFieldValue.annotatedString.scaledFontSizes(canvasScale),
                    )
                }
                val pageMinHeightPx = with(density) { pageMinHeightDp.toPx() }
                val bodyMinHeightDp = (pageMinHeightDp - if (wordStyle.showHeaderFooter) 136.dp * canvasScale else 72.dp * canvasScale)
                    .coerceAtLeast(220.dp * canvasScale)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(
                            state = docHorizontalScrollState,
                            enabled = selectedTool == DrawingTool.TEXT && !placingFloatingTextBox,
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .width(pageContentWidthDp)
                            .verticalScroll(
                                state = docScrollState,
                                enabled = selectedTool == DrawingTool.TEXT && !placingFloatingTextBox,
                            ),
                    ) {
                    Box(
                        modifier = Modifier
                            .width(pageContentWidthDp)
                            .padding(
                                start = startPadDp,
                                end = endPadDp,
                                top = pageTopDp,
                                bottom = 56.dp * canvasScale,
                            ),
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
                                        drawDocumentPagePattern(paperStyle, pageMinHeightPx, canvasScale)
                                    }
                                    .padding(
                                        horizontal = wordStyle.margin.horizontalDp.dp * canvasScale,
                                        vertical = wordStyle.margin.verticalDp.dp * canvasScale,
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
                                            fontSize = (11f * canvasScale).sp,
                                            color = if (paperStyle.isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = paperStyle.label,
                                            fontSize = (10f * canvasScale).sp,
                                            color = if (paperStyle.isDark) Color(0xFF475569) else Color(0xFFCBD5E1),
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp * canvasScale))
                                    HorizontalDivider(
                                        color = if (paperStyle.isDark) Color(0xFF232836) else Color(0xFFF1F5F9),
                                    )
                                    Spacer(Modifier.height(14.dp * canvasScale))
                                }
                                WordDocumentBody(
                                    value = displayDocTextFieldValue,
                                    objects = wordObjects,
                                    textStyle = wordTextStyle,
                                    placeholder = if (isReadOnlyMode) {
                                        "Boş belge"
                                    } else {
                                        "Belgeye yazmaya başlayın…"
                                    },
                                    editable = selectedTool == DrawingTool.TEXT &&
                                        !isReadOnlyMode &&
                                        !placingFloatingTextBox,
                                    cursorColor = Color(0xFF185ABD),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = bodyMinHeightDp)
                                        .focusRequester(docFocusRequester),
                                    onSegmentValueChange = { start, end, incoming ->
                                        val scale = canvasScale.coerceAtLeast(0.01f)
                                        updateDocumentSegment(
                                            start = start,
                                            end = end,
                                            incoming = incoming.copy(
                                                annotatedString = incoming.annotatedString
                                                    .scaledFontSizes(1f / scale),
                                            ),
                                        )
                                    },
                                    onTableChange = { index, table ->
                                        updateDocumentObject(index, table)
                                    },
                                    onRemoveObject = { index ->
                                        removeDocumentObject(index)
                                    },
                                )
                                if (wordStyle.showHeaderFooter) {
                                    Spacer(Modifier.height(16.dp * canvasScale))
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
                                            fontSize = (10f * canvasScale).sp,
                                            color = if (paperStyle.isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                        )
                                        Text(
                                            text = "A4",
                                            fontSize = (10f * canvasScale).sp,
                                            color = if (paperStyle.isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                                        )
                                    }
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
        // PDF arka planı ve tüm içerik katmanları aynı yerel sayfa kutusunu kullanır.
        PageStage(modifier = pageStageGestureModifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val nativeCanvas = drawContext.canvas.nativeCanvas
            if (!wordStyle.isDocumentMode) {
                if (pdfPageImage == null) {
                    withTransform({
                        translate(left = drawingOffsetX, top = drawingOffsetY)
                        scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
                    }) {
                        drawPaperPattern(
                            style = paperStyle,
                            canvasScale = canvasScale,
                            offsetX = drawingOffsetX,
                            offsetY = drawingOffsetY,
                            viewportSize = size,
                        )
                    }
                } else {
                    val pdfBitmap = pdfPageBitmap
                    if (pdfBitmap != null) {
                        val pdfDestination = RectF(
                            0f,
                            0f,
                            pageWorldBounds.width,
                            pageWorldBounds.height,
                        )
                        val pdfPaint = AndroidPaint(
                            AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG,
                        )
                        nativeCanvas.withSave {
                            concat(drawingWorldToScreenMatrix)
                            drawBitmap(pdfBitmap, null, pdfDestination, pdfPaint)
                        }
                    }
                }
            }
            val layerBounds = drawContext.size.toRect()
            val drawingSaveCount = nativeCanvas.save()
            nativeCanvas.clipRect(
                drawingClipBounds.left,
                drawingClipBounds.top,
                drawingClipBounds.right,
                drawingClipBounds.bottom,
            )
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
                                clipOutEraseMasks(element.eraseMasks, drawingWorldToScreenMatrix)
                                renderer.draw(
                                    canvas = this,
                                    stroke = element.stroke,
                                    strokeToScreenTransform = drawingWorldToScreenMatrix,
                                )
                            }
                        }
                    }
                    is CanvasElement.Shape -> {
                        nativeCanvas.withSave {
                            clipOutEraseMasks(element.eraseMasks, drawingWorldToScreenMatrix)
                            withTransform({
                                translate(left = drawingOffsetX, top = drawingOffsetY)
                                scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
                            }) {
                                drawVectorShape(element)
                            }
                        }
                    }
                    is CanvasElement.Text -> {
                        withTransform({
                            translate(left = drawingOffsetX, top = drawingOffsetY)
                            scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
                        }) {
                            drawTextElement(
                                nativeCanvas = nativeCanvas,
                                element = element,
                                isDarkCanvas = paperStyle.isDark,
                                showEditOutline = selectedTool == DrawingTool.TEXT &&
                                    (!wordStyle.isDocumentMode || placingFloatingTextBox || editingTextElement != null || pendingNewTextPos != null),
                            )
                        }
                    }
                }
            }
            nativeCanvas.restoreToCount(drawingSaveCount)
            shapePreview?.let { preview ->
                withTransform({
                    translate(left = drawingOffsetX, top = drawingOffsetY)
                    scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
                }) {
                    drawVectorShape(preview)
                }
            }
        }
        // 2. Wet ink layer mounted ONLY while an ink brush is active so SurfaceView never interferes with Word typing/scrolling
        if (inkEnabled) {
            val inkFrameModifier = if (wordStyle.isDocumentMode) {
                Modifier
                    .offset {
                        IntOffset(
                            screenPageClipBounds.left.roundToInt(),
                            screenPageClipBounds.top.roundToInt(),
                        )
                    }
                    .size(
                        width = with(density) { screenPageClipBounds.width.coerceAtLeast(1f).toDp() },
                        height = with(density) { screenPageClipBounds.height.coerceAtLeast(1f).toDp() },
                    )
                    .clipToBounds()
            } else {
                Modifier.fillMaxSize().clipToBounds()
            }
            Box(
                modifier = inkFrameModifier,
            ) {
                val inkLocalScreenPageBounds = when {
                    wordStyle.isDocumentMode -> Rect(
                        documentScreenBounds.left - screenPageClipBounds.left,
                        documentScreenBounds.top - screenPageClipBounds.top,
                        documentScreenBounds.right - screenPageClipBounds.left,
                        documentScreenBounds.bottom - screenPageClipBounds.top,
                    )
                    isPdfPageStage -> Rect(0f, 0f, pdfScreenBounds.width, pdfScreenBounds.height)
                    else -> Rect(0f, 0f, viewportWidthPx, viewportHeightPx)
                }
                InProgressStrokes(
                    defaultBrush = activeBrush,
                    nextBrush = { latestBrush },
                    pointerEventToWorldTransform = KalemVeKoordinat.normalizedPointerMatrix(
                        pageWorldBounds = pageWorldBounds,
                        screenPageBounds = inkLocalScreenPageBounds,
                    ),
                    maskPath = null,
                    textureBitmapStore = sharedTextureStore,
                    onStrokesFinished = { completedStrokes ->
                        val targetLayerId = latestActiveLayerId
                        val targetPage = latestCurrentPageIndex
                        val shouldCorrect = latestSmartShape && smartShapeDwellArmed
                        smartShapeDwellArmed = false
                        smartShapePreview = null
                        if (suppressCurrentInkGesture) return@InProgressStrokes
                        val acceptedStrokes = if (rejectTouchInkUntilGestureEnd) {
                            completedStrokes.filter { it.inputs.getToolType() != InputToolType.TOUCH }
                        } else {
                            completedStrokes
                        }
                        if (acceptedStrokes.isEmpty()) return@InProgressStrokes
                        val newElements = acceptedStrokes.map { stroke ->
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
            }
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            smartShapePreview?.let { preview ->
                withTransform({
                    translate(left = drawingOffsetX, top = drawingOffsetY)
                    scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
                }) {
                    drawVectorShape(preview)
                }
            }
        }
        }
        // 3. Non-ink gesture overlay (Pan/Zoom, Eyedropper, Text, Eraser, Shapes) OR pass-through dismiss detector
        if (selectedTool == DrawingTool.PAN) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(wordStyle.isDocumentMode, viewportWidthPx, viewportHeightPx) {
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            activeFlyout = FlyoutPanel.NONE
                            val prevScale = canvasScale
                            val newScale = (prevScale * zoom).coerceIn(0.5f, 2.5f)
                            val scaleChange = newScale / prevScale
                            val nextOffsetX = centroid.x - (centroid.x - canvasOffsetX) * scaleChange + pan.x
                            val nextOffsetY = centroid.y - (centroid.y - canvasOffsetY) * scaleChange + pan.y
                            if (wordStyle.isDocumentMode) {
                                canvasOffsetX = nextOffsetX.coerceIn(-viewportWidthPx * newScale, viewportWidthPx * newScale)
                                canvasOffsetY = nextOffsetY.coerceIn(-viewportHeightPx * newScale * 2f, viewportHeightPx * newScale)
                            } else {
                                canvasOffsetX = nextOffsetX
                                canvasOffsetY = nextOffsetY
                            }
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
                            if (isPdfPageStage && !pdfScreenBounds.contains(screenPosition)) {
                                return@detectTapGestures
                            }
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
                            if (isPdfPageStage && !pdfScreenBounds.contains(screenPos)) {
                                return@detectTapGestures
                            }
                            if (pendingNewTextPos != null || editingTextElement != null) commitActiveText()
                            activeFlyout = FlyoutPanel.NONE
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
                                    val oldBounds = textElementBounds(hitText)
                                    val safePosition = MetinKutusuYoneticisi.placeWithinPage(
                                        hitText.position,
                                        currentPageWorldBounds,
                                        oldBounds.width,
                                        oldBounds.height,
                                        Offset(oldBounds.left - hitText.position.x, oldBounds.top - hitText.position.y),
                                    )
                                    val safeWidth = MetinKutusuYoneticisi.widthWithinPage(
                                        hitText.maxWidth,
                                        safePosition,
                                        currentPageWorldBounds,
                                    )
                                    val textHeight = oldBounds.height - if (hitText.hasBackground) 16f else 8f
                                    val safeHeight = hitText.maxHeight?.let {
                                        MetinKutusuYoneticisi.heightWithinPage(it, safePosition, currentPageWorldBounds)
                                    } ?: if (textHeight > currentPageWorldBounds.bottom - safePosition.y) {
                                        MetinKutusuYoneticisi.heightWithinPage(
                                            textHeight,
                                            safePosition,
                                            currentPageWorldBounds,
                                        )
                                    } else null
                                    editingTextElement = hitText.copy(
                                        position = safePosition,
                                        maxWidth = safeWidth,
                                        maxHeight = safeHeight,
                                    )
                                    pendingNewTextPos = null
                                    canvasTextDraft = hitText.text
                                    textFontSize = with(density) { hitText.fontSize.toSp().value }.coerceIn(12f, 48f)
                                    textBold = hitText.isBold
                                    textItalic = hitText.isItalic
                                    textHasBackground = hitText.hasBackground
                                    textMaxHeight = safeHeight
                                    textMaxWidth = safeWidth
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
                                textMaxHeight = null
                                val safeWidth = MetinKutusuYoneticisi.widthWithinPage(
                                    textMaxWidth,
                                    worldPos,
                                    currentPageWorldBounds,
                                )
                                textMaxWidth = safeWidth
                                pendingNewTextPos = MetinKutusuYoneticisi.placeWithinPage(
                                    worldPos,
                                    currentPageWorldBounds,
                                    safeWidth + 8f,
                                    64f,
                                )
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
            val hasFloatingTextOnPage = elements.any { it is CanvasElement.Text && it.pageIndex == currentPageIndex }
            if (activeFlyout != FlyoutPanel.NONE || hasFloatingTextOnPage) {
                // Dismiss open flyout or open existing floating text boxes on Initial pass without interfering with BasicTextField/scroll
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInputWithSiblingFallthrough {
                            awaitEachGesture {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val down = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                                if (down != null) {
                                    if (isPdfPageStage && !pdfScreenBounds.contains(down.position)) {
                                        down.consume()
                                        return@awaitEachGesture
                                    }
                                    if (activeFlyout != FlyoutPanel.NONE) activeFlyout = FlyoutPanel.NONE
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
                                            val oldBounds = textElementBounds(hitText)
                                            val safePosition = MetinKutusuYoneticisi.placeWithinPage(
                                                hitText.position,
                                                currentPageWorldBounds,
                                                oldBounds.width,
                                                oldBounds.height,
                                                Offset(oldBounds.left - hitText.position.x, oldBounds.top - hitText.position.y),
                                            )
                                            val safeWidth = MetinKutusuYoneticisi.widthWithinPage(
                                                hitText.maxWidth,
                                                safePosition,
                                                currentPageWorldBounds,
                                            )
                                            val textHeight = oldBounds.height - if (hitText.hasBackground) 16f else 8f
                                            val safeHeight = hitText.maxHeight?.let {
                                                MetinKutusuYoneticisi.heightWithinPage(
                                                    it,
                                                    safePosition,
                                                    currentPageWorldBounds,
                                                )
                                            } ?: if (textHeight > currentPageWorldBounds.bottom - safePosition.y) {
                                                MetinKutusuYoneticisi.heightWithinPage(
                                                    textHeight,
                                                    safePosition,
                                                    currentPageWorldBounds,
                                                )
                                            } else null
                                            editingTextElement = hitText.copy(
                                                position = safePosition,
                                                maxWidth = safeWidth,
                                                maxHeight = safeHeight,
                                            )
                                            pendingNewTextPos = null
                                            canvasTextDraft = hitText.text
                                            textFontSize = with(density) { hitText.fontSize.toSp().value }.coerceIn(12f, 48f)
                                            textBold = hitText.isBold
                                            textItalic = hitText.isItalic
                                            textHasBackground = hitText.hasBackground
                                            textMaxHeight = safeHeight
                                            textMaxWidth = safeWidth
                                            selectedColor = InkColorOption(hitText.color.toHexString(), hitText.color)
                                        }
                                    }
                                }
                            }
                        },
                )
            }
        } else if (!selectedTool.isInk) {
            var eraserStart: List<CanvasElement>? = null
            var eraserWorking = emptyList<CanvasElement>()
            var ignoreOutsidePageGesture = false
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
                                if (isPdfPageStage && !pdfScreenBounds.contains(startScreen)) {
                                    ignoreOutsidePageGesture = true
                                    return@detectDragGestures
                                }
                                ignoreOutsidePageGesture = false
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
                                if (ignoreOutsidePageGesture) return@detectDragGestures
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
                                if (ignoreOutsidePageGesture) {
                                    ignoreOutsidePageGesture = false
                                    return@detectDragGestures
                                }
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
                                if (ignoreOutsidePageGesture) {
                                    ignoreOutsidePageGesture = false
                                    return@detectDragGestures
                                }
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
            // Ink mode active: dismiss flyout on canvas touch WITHOUT stealing pointer from InProgressStrokes!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInputWithSiblingFallthrough {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (activeFlyout != FlyoutPanel.NONE) {
                                activeFlyout = FlyoutPanel.NONE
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
        // 4. Floating left tool dock + flyouts (open by default; collapses via bottom-left chevron)
        val countsByLayer = remember(elements, currentPageIndex) {
            elements
                .filter { it.pageIndex == currentPageIndex }
                .groupingBy { it.layerId }
                .eachCount()
        }
        if (!isFocusMode) NotebookSideDock(
            isRailVisible = isRailVisible,
            isDocumentMode = wordStyle.isDocumentMode,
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
            canUndo = canPerformUndo,
            canRedo = canPerformRedo,
            activeLayerId = activeLayerId,
            layers = layers,
            elementCountsByLayer = countsByLayer,
            paperStyle = paperStyle,
            textFontSize = textFontSize,
            textBold = textBold,
            textItalic = textItalic,
            textHasBackground = textHasBackground,
            textMaxWidth = textMaxWidth,
            isWordNoteOpen = isWordNoteOpen,
            hasWordNoteContent = noteText.isNotBlank(),
            onTextFontSizeChange = { textFontSize = it },
            onToggleTextBold = { textBold = !textBold },
            onToggleTextItalic = { textItalic = !textItalic },
            onToggleTextBackground = { textHasBackground = !textHasBackground },
            onTextMaxWidthChange = { textMaxWidth = it },
            onToggleWordNote = {
                isWordNoteOpen = !isWordNoteOpen
                activeFlyout = FlyoutPanel.NONE
            },
            onExpandRail = {
                isRailVisible = true
            },
            onCollapseRail = {
                isRailVisible = false
                activeFlyout = FlyoutPanel.NONE
            },
            onSelectTool = { tool ->
                if (pendingNewTextPos != null || editingTextElement != null) commitActiveText()
                selectedTool = tool
                if (tool.isInk) {
                    lastInkTool = tool
                    if (wordStyle.isDocumentMode) selectedWordTab = WordRibbonTab.DRAW
                }
                if (tool.isShape) {
                    lastShapeTool = tool
                    activeFlyout = FlyoutPanel.NONE
                }
                if (tool == DrawingTool.TEXT) {
                    placingFloatingTextBox = false
                    if (wordStyle.isDocumentMode) {
                        isReadOnlyMode = false
                        isWordNoteOpen = false
                    } else {
                        statusNotice = "Metin modu · Ekleme için sayfaya dokun"
                    }
                } else {
                    focusManager.clearFocus()
                }
                if (tool == DrawingTool.PAN) {
                    activeFlyout = FlyoutPanel.NONE
                    statusNotice = "Gezinme modu · İki parmakla yakınlaştır"
                }
            },
            onToggleFlyout = { panel ->
                activeFlyout = if (activeFlyout == panel) FlyoutPanel.NONE else panel
            },
            onSelectColor = { color ->
                selectedColor = color
                activeFlyout = FlyoutPanel.NONE
            },
            onCustomColorChange = { color ->
                selectedColor = color
            },
            onStartEyedropper = {
                selectedTool = DrawingTool.EYEDROPPER
                activeFlyout = FlyoutPanel.NONE
                focusManager.clearFocus()
                statusNotice = "Rengini almak istediğin yere dokun"
            },
            onBrushSizeChange = { size -> brushSize = size },
            onEraserRadiusChange = { radius -> eraserRadius = radius },
            onEraserModeChange = { mode ->
                eraserMode = mode
                statusNotice = if (mode == EraserMode.OBJECT) "Nesne silgisi seçildi" else "Alan silgisi seçildi"
            },
            onToggleSmartShape = { smartShapeEnabled = !smartShapeEnabled },
            onUndo = { performUndo() },
            onRedo = { performRedo() },
            onClearActiveLayer = {
                activeFlyout = FlyoutPanel.NONE
                showClearConfirmation = true
            },
            onSetZoom = { targetScale -> setZoom(targetScale) },
            onResetView = {
                fitPage()
                activeFlyout = FlyoutPanel.NONE
                statusNotice = "Görünüm sıfırlandı"
            },
            onSelectLayer = { layerId ->
                activeLayerId = layerId
                markEdited()
            },
            onToggleLayerVisibility = { layerId ->
                val idx = layers.indexOfFirst { it.id == layerId }
                if (idx >= 0) {
                    layers[idx] = layers[idx].copy(isVisible = !layers[idx].isVisible)
                    markEdited()
                }
            },
            onToggleLayerLock = { layerId ->
                val idx = layers.indexOfFirst { it.id == layerId }
                if (idx >= 0) {
                    layers[idx] = layers[idx].copy(isLocked = !layers[idx].isLocked)
                    markEdited()
                }
            },
            onSelectPaperStyle = { style ->
                paperStyle = style
                markEdited()
                activeFlyout = FlyoutPanel.NONE
            },
            onOpenAi = {
                activeFlyout = FlyoutPanel.NONE
                showAiAssistant = true
            },
            onInteraction = {},
        )
        // 5. Word-style side note panel
        androidx.compose.animation.AnimatedVisibility(
            visible = isWordNoteOpen && !isFocusMode,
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
        if (onBack != null && !wordStyle.isDocumentMode && !isFocusMode) {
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
                        Column(modifier = Modifier.widthIn(max = 180.dp)) {
                            Text(
                                noteTitle,
                                color = Color(0xFF243B53),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                formatDocumentDateTime(documentDateMillis),
                                color = Color(0xFF667085),
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        }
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
                            if (availableExportFormats.isNotEmpty()) {
                                HorizontalDivider()
                                availableExportFormats.forEach { format ->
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
                            if (!isPdfDocument) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("PDF'e dönüştür ve notu sil") },
                                    onClick = {
                                        showSaveMenu = false
                                        commitActiveText()
                                        exportAs(DocumentFormat.PDF, convertAndDelete = true)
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
        if (isFocusMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(8.dp)
                    .widthIn(max = 360.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 7.dp,
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = {
                        selectedTool = lastInkTool
                        if (wordStyle.isDocumentMode) selectedWordTab = WordRibbonTab.DRAW
                        focusManager.clearFocus()
                    }) { Text("Kalem", fontSize = 12.sp) }
                    TextButton(onClick = {
                        selectedTool = DrawingTool.ERASER
                        focusManager.clearFocus()
                    }) { Text("Silgi", fontSize = 12.sp) }
                    TextButton(onClick = {
                        selectedTool = DrawingTool.TEXT
                        if (wordStyle.isDocumentMode) {
                            isReadOnlyMode = false
                            shouldFocusDocumentText = true
                        }
                    }) { Text("Metin", fontSize = 12.sp) }
                    TextButton(onClick = { performUndo() }) { Text("↶", fontSize = 18.sp) }
                    TextButton(onClick = { performRedo() }) { Text("↷", fontSize = 18.sp) }
                    TextButton(
                        onClick = { goToEditorPage(currentPageIndex - 1) },
                        enabled = currentPageIndex > 0 && !isPageFlipping,
                    ) { Text("‹", fontSize = 18.sp) }
                    TextButton(
                        onClick = { goToEditorPage(currentPageIndex + 1) },
                        enabled = currentPageIndex < editorPageCount - 1 && !isPageFlipping,
                    ) { Text("›", fontSize = 18.sp) }
                    TextButton(onClick = { allowFingerDrawing = !allowFingerDrawing }) {
                        Text(if (allowFingerDrawing) "Parmak açık" else "Parmak kapalı", fontSize = 11.sp)
                    }
                    TextButton(onClick = { isFocusMode = false }) { Text("Menü", fontSize = 12.sp) }
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 3.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        isFocusMode = true
                        activeFlyout = FlyoutPanel.NONE
                        isRailVisible = false
                        focusManager.clearFocus()
                    }) { Text("Odak modu", fontSize = 12.sp) }
                    TextButton(onClick = { allowFingerDrawing = !allowFingerDrawing }) {
                        Text(if (allowFingerDrawing) "Parmak açık" else "Parmak kapalı", fontSize = 11.sp)
                    }
                }
            }
        }
        if (selectedTool == DrawingTool.TEXT && !wordStyle.isDocumentMode && !isFocusMode) {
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
                                    Text("B", fontWeight = FontWeight.Bold, color = if (textBold) Color(0xFF185ABD) else Color.DarkGray)
                                }
                                TextButton(onClick = { textItalic = !textItalic }) {
                                    Text("I", fontStyle = FontStyle.Italic, color = if (textItalic) Color(0xFF185ABD) else Color.DarkGray)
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
        // 7. PDF and notebook page navigation
        if (!isFocusMode && (editorPageCount > 1 || !isPdfDocument)) {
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
                        onClick = { goToEditorPage(currentPageIndex - 1) },
                        enabled = currentPageIndex > 0,
                    ) {
                        Text("‹ Önceki", fontSize = 12.sp)
                    }
                    Text(
                        text = "Sayfa ${currentPageIndex + 1} / $editorPageCount",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1E293B),
                    )
                    TextButton(
                        onClick = { goToEditorPage(currentPageIndex + 1) },
                        enabled = currentPageIndex < editorPageCount - 1,
                    ) {
                        Text("Sonraki ›", fontSize = 12.sp)
                    }
                    if (!isPdfDocument) {
                        TextButton(
                            onClick = { addEditorPage() },
                            enabled = editorPageCount < CokluSayfaYoneticisi.MAX_PAGE_COUNT,
                        ) {
                            Text("+ Sayfa", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        if (pendingNewTextPos != null || editingTextElement != null) {
            val textPosition = editingTextElement?.position ?: pendingNewTextPos ?: Offset.Zero
            val resizePreviewElement = editingTextElement?.copy(
                text = canvasTextDraft.ifBlank { " " },
                color = selectedColor.color,
                fontSize = with(density) { textFontSize.sp.toPx() },
                isBold = textBold,
                isItalic = textItalic,
                hasBackground = textHasBackground,
                maxWidth = textMaxWidth,
                maxHeight = textMaxHeight,
            ) ?: CanvasElement.Text(
                id = "preview-text-box",
                layerId = activeLayerId,
                position = textPosition,
                text = canvasTextDraft.ifBlank { " " },
                color = selectedColor.color,
                fontSize = with(density) { textFontSize.sp.toPx() },
                isBold = textBold,
                isItalic = textItalic,
                hasBackground = textHasBackground,
                maxWidth = textMaxWidth,
                maxHeight = textMaxHeight,
                pageIndex = currentPageIndex,
            )
            val resizePreviewBounds = textElementBounds(resizePreviewElement)
            val handleSizePx = with(density) { 24.dp.toPx() }
            val resizeVerticalPadding = if (resizePreviewElement.hasBackground) 16f else 8f
            BasicTextField(
                value = canvasTextDraft,
                onValueChange = {
                    canvasTextDraft = it.take(100_000)
                    markEdited()
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            x = (textPosition.x * canvasScale + effectiveOffsetX).roundToInt(),
                            y = (textPosition.y * canvasScale + effectiveOffsetY).roundToInt(),
                        )
                    }
                    .width(with(density) { (textMaxWidth * canvasScale).toDp().coerceAtLeast(120.dp) })
                    .height(
                        with(density) {
                            val available = (currentPageWorldBounds.bottom - textPosition.y).coerceAtLeast(1f)
                            ((textMaxHeight?.coerceAtMost(available) ?: available) * canvasScale)
                                .toDp()
                                .coerceAtMost(240.dp)
                        },
                    )
                    .focusRequester(textFocusRequester)
                    .padding(4.dp),
                textStyle = TextStyle(
                    color = selectedColor.color,
                    fontSize = (textFontSize * canvasScale).coerceIn(12f, 48f).sp,
                    fontWeight = if (textBold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (textItalic) FontStyle.Italic else FontStyle.Normal,
                ),
                cursorBrush = SolidColor(Color(0xFF185ABD)),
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
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            (resizePreviewBounds.left * canvasScale + effectiveOffsetX - handleSizePx).roundToInt(),
                            (resizePreviewBounds.top * canvasScale + effectiveOffsetY).roundToInt(),
                        )
                    }
                    .size(24.dp)
                    .background(Color(0xFF185ABD), RoundedCornerShape(7.dp))
                    .pointerInput(editingTextElement?.id, canvasScale) {
                        var movingPosition = textPosition
                        detectDragGestures(
                            onDragStart = {
                                movingPosition = editingTextElement?.position ?: pendingNewTextPos ?: textPosition
                            },
                            onDrag = { change, dragAmount ->
                                movingPosition = MetinKutusuYoneticisi.moveWithinPage(
                                    position = movingPosition,
                                    dragDeltaPx = dragAmount,
                                    zoom = canvasScale,
                                    pageBounds = currentPageWorldBounds,
                                    elementBounds = resizePreviewBounds,
                                )
                                editingTextElement = editingTextElement?.copy(position = movingPosition)
                                if (editingTextElement == null) pendingNewTextPos = movingPosition
                                change.consume()
                            },
                            onDragEnd = {
                                if (editingTextElement != null || canvasTextDraft.isNotBlank()) commitActiveText()
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("↔", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            (resizePreviewBounds.right * canvasScale + effectiveOffsetX - handleSizePx / 2f).roundToInt(),
                            (resizePreviewBounds.bottom * canvasScale + effectiveOffsetY - handleSizePx / 2f).roundToInt(),
                        )
                    }
                    .size(24.dp)
                    .background(Color(0xFF185ABD), RoundedCornerShape(7.dp))
                    .pointerInput(editingTextElement?.id, canvasScale) {
                        var draggedWidth = latestTextMaxWidth
                        var draggedHeight = textMaxHeight
                            ?: (resizePreviewBounds.height - resizeVerticalPadding).coerceAtLeast(40f)
                        detectDragGestures(
                            onDragStart = {
                                draggedWidth = latestTextMaxWidth
                                draggedHeight = textMaxHeight
                                    ?: (resizePreviewBounds.height - resizeVerticalPadding).coerceAtLeast(40f)
                            },
                            onDrag = { change, dragAmount ->
                                val textPositionForResize =
                                    editingTextElement?.position ?: pendingNewTextPos ?: textPosition
                                draggedWidth = MetinKutusuYoneticisi.resizeWidth(
                                    currentWidth = draggedWidth,
                                    dragDeltaPx = dragAmount.x,
                                    zoom = canvasScale,
                                    availablePageWidth = currentPageWorldBounds.right - textPositionForResize.x,
                                )
                                draggedHeight = MetinKutusuYoneticisi.resizeHeight(
                                    currentHeight = draggedHeight,
                                    dragDeltaPx = dragAmount.y,
                                    zoom = canvasScale,
                                    availablePageHeight = currentPageWorldBounds.bottom - textPositionForResize.y,
                                )
                                textMaxWidth = draggedWidth
                                textMaxHeight = draggedHeight
                                change.consume()
                            },
                            onDragEnd = {
                                if (editingTextElement != null || canvasTextDraft.isNotBlank()) commitActiveText()
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("↘", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (showTableDialog) {
            AlertDialog(
                onDismissRequest = { showTableDialog = false },
                title = { Text("Tablo ekle") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Satır ve sütun sayısını belirleyin. Tablo belgenize doğrudan eklenecektir.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Satır sayısı: $tableRows")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { tableRows = (tableRows - 1).coerceAtLeast(1) }) { Text("−") }
                                Text(
                                    tableRows.toString(),
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                TextButton(onClick = { tableRows = (tableRows + 1).coerceAtMost(20) }) { Text("+") }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Sütun sayısı: $tableColumns")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { tableColumns = (tableColumns - 1).coerceAtLeast(1) }) { Text("−") }
                                Text(
                                    tableColumns.toString(),
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                TextButton(onClick = { tableColumns = (tableColumns + 1).coerceAtMost(10) }) { Text("+") }
                            }
                        }
                        Text(
                            "İlk satır başlık satırı olarak biçimlendirilir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B),
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val headerRow = List(tableColumns) { "Sütun ${it + 1}" }
                        val dataRows = List((tableRows - 1).coerceAtLeast(1)) {
                            List(tableColumns) { "" }
                        }
                        insertDocumentObject(
                            WordDocumentObject.Table(
                                rows = listOf(headerRow) + dataRows,
                                firstRowIsHeader = true,
                            ),
                        )
                        showTableDialog = false
                    }) { Text("Tabloyu ekle") }
                },
                dismissButton = {
                    TextButton(onClick = { showTableDialog = false }) { Text("İptal") }
                },
            )
        }
        if (showDateTimeDialog) {
            val selectedDateFormat = WordDateFormat.entries.firstOrNull {
                it.name == selectedDateFormatName
            } ?: WordDateFormat.LONG_DATE
            AlertDialog(
                onDismissRequest = { showDateTimeDialog = false },
                title = { Text("Tarih ve saat ekle") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WordDateFormat.entries.forEach { format ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedDateFormatName = format.name },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = selectedDateFormatName == format.name,
                                    onClick = { selectedDateFormatName = format.name },
                                )
                                Column {
                                    Text(format.label)
                                    Text(
                                        text = format.format(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF64748B),
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = updateDateAutomatically,
                                onCheckedChange = { updateDateAutomatically = it },
                            )
                            Text("DOCX açıldığında otomatik güncelle")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val formattedDate = selectedDateFormat.format()
                        if (updateDateAutomatically) {
                            insertDocumentObject(
                                WordDocumentObject.DateField(
                                    format = selectedDateFormat,
                                    updateAutomatically = true,
                                    fixedValue = null,
                                ),
                            )
                        } else {
                            insertAtWordCursor(formattedDate)
                        }
                        showDateTimeDialog = false
                    }) { Text("Ekle") }
                },
                dismissButton = {
                    TextButton(onClick = { showDateTimeDialog = false }) { Text("İptal") }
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
        if (!isFocusMode && (wordStyle.isDocumentMode || effectiveDocumentFormat == DocumentFormat.PDF)) {
            WordDocumentStatusBar(
                isDocumentMode = wordStyle.isDocumentMode,
                wordCount = wordCount,
                lineCount = lineCount,
                isDirty = editRevision != savedRevision,
                isSaving = isSavingNote,
                zoom = canvasScale,
                currentPage = currentPageIndex + 1,
                pageCount = editorPageCount,
                onZoomChange = { setZoom(it) },
                onFitPage = { fitPage() },
            )
        }
        if (showAiAssistant) {
            YapayZekaPaneli(
                config = aiProviderConfig,
                isDocumentMode = wordStyle.isDocumentMode,
                isPdfMode = isPdfDocument,
                currentPageNumber = currentPageIndex + 1,
                pageCount = editorPageCount,
                documentTextProvider = {
                    if (wordStyle.isDocumentMode) {
                        flattenWordDocumentText(docTextFieldValue.text, wordObjects)
                    } else {
                        noteText.take(16_000)
                    }
                },
                capturePageImage = { capturePageImage() },
                onOpenConnections = {
                    showAiAssistant = false
                    showAiConnections = true
                },
                onInsertIntoBlankDoc = { addAiTextBox(it) },
                onReplaceBlankDocText = { replacement ->
                    if (wordStyle.isDocumentMode) {
                        val next = TextFieldValue(replacement.take(100_000), TextRange(replacement.length.coerceAtMost(100_000)))
                        docTextFieldValue = next
                        noteText = next.text
                        pushTextHistory(next, forceRecord = true)
                    } else {
                        noteText = replacement.take(100_000)
                    }
                    markEdited()
                },
                onInsertTableIntoBlankDoc = { table ->
                    if (wordStyle.isDocumentMode) {
                        insertDocumentObject(table)
                    } else {
                        addAiTextBox(table.rows.joinToString("\n") { it.joinToString("  ·  ") })
                    }
                },
                onAddFloatingNoteBox = { addAiTextBox(it) },
                onApplySuggestedTitle = { title ->
                    noteTitle = title.trim().take(120).ifBlank { noteTitle }
                    markEdited()
                },
                onApplyDiagram = { commands -> applyAiDiagram(commands) },
                onDismiss = { showAiAssistant = false },
            )
        }
    }
}
@Composable
private fun WordDocumentStatusBar(
    isDocumentMode: Boolean,
    wordCount: Int,
    lineCount: Int,
    isDirty: Boolean,
    isSaving: Boolean,
    zoom: Float,
    currentPage: Int,
    pageCount: Int,
    onZoomChange: (Float) -> Unit,
    onFitPage: () -> Unit,
) {
    Surface(color = Color.White) {
        Column {
            HorizontalDivider(color = Color(0xFFE1E6EE), thickness = 1.dp)
            BoxWithConstraints {
                val compact = maxWidth < 600.dp
                val showZoomSlider = maxWidth >= 720.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (isDocumentMode) {
                        Text("A4", color = Color(0xFF475569), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("$wordCount kelime", color = Color(0xFF475569), fontSize = 11.sp)
                        if (!compact) {
                            Text("· $lineCount satır", color = Color(0xFF64748B), fontSize = 11.sp)
                            Text(
                                when {
                                    isSaving -> "Kaydediliyor…"
                                    isDirty -> "Kaydedilmedi"
                                    else -> "Kaydedildi"
                                },
                                color = if (isDirty || isSaving) Color(0xFFB54708) else Color(0xFF188038),
                                fontSize = 11.sp,
                            )
                        }
                    } else {
                        Text(
                            "Sayfa ${currentPage.coerceAtLeast(1)} / ${pageCount.coerceAtLeast(1)}",
                            color = Color(0xFF475569),
                            fontSize = 11.sp,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = onFitPage,
                        modifier = Modifier.height(36.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    ) { Text(if (compact) "Sığdır" else "Sayfaya sığdır", fontSize = 11.sp) }
                    TextButton(
                        onClick = { onZoomChange(zoom - 0.1f) },
                        modifier = Modifier.height(36.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 5.dp, vertical = 0.dp),
                    ) { Text("−", fontSize = 17.sp) }
                    if (showZoomSlider) {
                        Slider(
                            value = zoom.coerceIn(0.5f, 2.5f),
                            onValueChange = onZoomChange,
                            valueRange = 0.5f..2.5f,
                            steps = 19,
                            modifier = Modifier.width(116.dp).height(32.dp),
                        )
                    }
                    Text(
                        "${(zoom * 100).roundToInt()}%",
                        color = Color(0xFF185ABD),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    TextButton(
                        onClick = { onZoomChange(zoom + 0.1f) },
                        modifier = Modifier.height(36.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 5.dp, vertical = 0.dp),
                    ) { Text("+", fontSize = 16.sp) }
                }
            }
        }
    }
}
private fun AnnotatedString.scaledFontSizes(scale: Float): AnnotatedString {
    if (abs(scale - 1f) < 0.0001f || spanStyles.isEmpty()) return this
    return buildAnnotatedString {
        append(text)
        spanStyles.forEach { range ->
            val originalSize = range.item.fontSize
            val scaledStyle = if (originalSize.value.isFinite()) {
                range.item.copy(fontSize = originalSize * scale)
            } else {
                range.item
            }
            if (range.start < range.end) addStyle(scaledStyle, range.start, range.end)
        }
        paragraphStyles.forEach { range ->
            if (range.start < range.end) addStyle(range.item, range.start, range.end)
        }
    }
}
private fun DrawScope.drawDocumentPagePattern(
    style: PaperStyle,
    pageMinHeightPx: Float,
    canvasScale: Float,
) {
    val strokeWidth = 1f * canvasScale
    val step = 30.dp.toPx() * canvasScale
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
    val boxWidth = max(layout.width.toFloat(), element.maxWidth)
    val contentHeight = element.maxHeight?.coerceAtMost(layout.height.toFloat()) ?: layout.height.toFloat()
    return Rect(
        left = element.position.x - padX,
        top = element.position.y - padY,
        right = element.position.x + boxWidth + padX,
        bottom = element.position.y + contentHeight + padY,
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
            color = Color(0xFF185ABD).copy(alpha = 0.55f).toArgb()
        }
        val rect = RectF(bounds.left, bounds.top, bounds.right, bounds.bottom)
        nativeCanvas.drawRoundRect(rect, 8f, 8f, outlinePaint)
        val handlePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = Color(0xFF185ABD).toArgb()
        }
        nativeCanvas.drawRoundRect(
            RectF(bounds.right - 8f, bounds.bottom - 8f, bounds.right + 8f, bounds.bottom + 8f),
            4f,
            4f,
            handlePaint,
        )
    }
    nativeCanvas.withSave {
        translate(element.position.x, element.position.y)
        element.maxHeight?.let { clipRect(0f, 0f, layout.width.toFloat(), it) }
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
        val descriptor = DocumentCache.openFileDescriptor(context, uri)
            ?: context.contentResolver.openFileDescriptor(uri, "r")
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
