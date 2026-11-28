package com.example.notebookia.ui.ink

import android.graphics.Matrix
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStrokeStyle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.withSave
import androidx.ink.authoring.compose.InProgressStrokes
import androidx.ink.brush.Brush
import androidx.ink.brush.StockBrushes
import androidx.ink.brush.TextureBitmapStore
import androidx.ink.brush.compose.createWithComposeColor
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import androidx.ink.strokes.Stroke as InkStroke
import androidx.ink.strokes.StrokeInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// ─── Constants ────────────────────────────────────────────────────────────────
private const val SMART_SHAPE_DELAY_MS = 900L
private const val MAX_HISTORY_SIZE = 50
private val sharedTextureStore = TextureBitmapStore { null }

// ─── Color Palette ────────────────────────────────────────────────────────────
private data class InkColorOption(val name: String, val color: Color)

private val inkColors = listOf(
    InkColorOption("Siyah",      Color(0xFF1A1A2E)),
    InkColorOption("Grafit",     Color(0xFF4A4E69)),
    InkColorOption("Kırmızı",    Color(0xFFC62828)),
    InkColorOption("Turuncu",    Color(0xFFE65100)),
    InkColorOption("Sarı",       Color(0xFFF9A825)),
    InkColorOption("Yeşil",      Color(0xFF2E7D32)),
    InkColorOption("Teal",       Color(0xFF00695C)),
    InkColorOption("Mavi",       Color(0xFF0D47A1)),
    InkColorOption("İndigo",     Color(0xFF283593)),
    InkColorOption("Mor",        Color(0xFF6A1B9A)),
    InkColorOption("Pembe",      Color(0xFFAD1457)),
    InkColorOption("Kahve",      Color(0xFF4E342E)),
)

// ─── Tool Definitions ─────────────────────────────────────────────────────────
private enum class DrawingTool(val label: String, val emoji: String, val acceptsInk: Boolean) {
    PEN(       "Kalem",      "✏️",  true),
    MARKER(    "Keçeli",     "🖊",  true),
    HIGHLIGHTER("Vurgu",    "🖌",  true),
    ERASER(    "Silgi",      "⌫",  false),
    LINE(      "Çizgi",      "╱",  false),
    RECTANGLE( "Dikdörtgen", "▭",  false),
    ELLIPSE(   "Elips",      "○",  false),
}

private enum class ShapeKind { LINE, RECTANGLE, ELLIPSE }

// ─── Layer System ─────────────────────────────────────────────────────────────
private data class CanvasLayer(
    val id: Int,
    val name: String,
    val emoji: String,
    var isVisible: Boolean = true,
    var isLocked: Boolean = false,
)

private val defaultLayers = listOf(
    CanvasLayer(0, "PDF / Belge",   "📄"),
    CanvasLayer(1, "Ders Notları",  "📝"),
    CanvasLayer(2, "AI Çizimleri", "🤖"),
    CanvasLayer(3, "Tekrar",        "🔁"),
)

// ─── Canvas Elements ──────────────────────────────────────────────────────────
private sealed interface CanvasElement {
    val id: String
    val layerId: Int

    data class Ink(
        override val id: String,
        override val layerId: Int,
        val stroke: InkStroke,
    ) : CanvasElement

    data class Shape(
        override val id: String,
        override val layerId: Int,
        val kind: ShapeKind,
        val start: Offset,
        val end: Offset,
        val color: Color,
        val strokeWidth: Float,
    ) : CanvasElement
}

// ─── Main Screen ──────────────────────────────────────────────────────────────
@Composable
fun InkPlaygroundScreen() {
    // ── State ──────────────────────────────────────────────────────────────────
    var elements by remember { mutableStateOf(emptyList<CanvasElement>()) }
    val history   = remember { mutableListOf(emptyList<CanvasElement>()) }
    var historyIndex by remember { mutableIntStateOf(0) }

    var selectedTool   by rememberSaveable { mutableStateOf(DrawingTool.PEN) }
    var selectedColor  by remember { mutableStateOf(inkColors.first()) }
    var brushSize      by rememberSaveable { mutableFloatStateOf(4f) }
    var activeLayerId  by rememberSaveable { mutableIntStateOf(1) }   // default: Ders Notları
    var smartShapeEnabled by rememberSaveable { mutableStateOf(true) }

    // Panels
    var showLayerPanel      by remember { mutableStateOf(false) }
    var showColorPicker     by remember { mutableStateOf(false) }
    var showSizePanel       by remember { mutableStateOf(false) }
    var showAiConnections   by remember { mutableStateOf(false) }
    var showClearConfirmation by remember { mutableStateOf(false) }

    // Notifications
    var recognitionMessage by remember { mutableStateOf<String?>(null) }

    // Shape drawing
    var shapePreview    by remember { mutableStateOf<CanvasElement.Shape?>(null) }
    var shapeDragStart  by remember { mutableStateOf<Offset?>(null) }
    var previousEraserPoint by remember { mutableStateOf<Offset?>(null) }

    // Zoom / Pan
    var canvasScale      by remember { mutableFloatStateOf(1f) }
    var canvasOffsetX    by remember { mutableFloatStateOf(0f) }
    var canvasOffsetY    by remember { mutableFloatStateOf(0f) }
    var isPanMode        by rememberSaveable { mutableStateOf(false) }

    // Layers mutable list (visibility/lock state can change)
    val layers = remember { mutableStateListOf(*defaultLayers.toTypedArray()) }

    val latestElements   = rememberUpdatedState(elements)
    val coroutineScope   = rememberCoroutineScope()
    val identityTransform = remember { Matrix() }
    val renderer          = remember { CanvasStrokeRenderer.create(sharedTextureStore) }
    val multiplyPaint     = remember { Paint().apply { blendMode = BlendMode.Multiply } }
    val normalPaint       = remember { Paint().apply { blendMode = BlendMode.SrcOver } }

    val statusBarPadding = WindowInsets.statusBars.asPaddingValues()
    val navBarPadding    = WindowInsets.navigationBars.asPaddingValues()

    // ── Brush ──────────────────────────────────────────────────────────────────
    val activeBrush = remember(selectedTool, selectedColor, brushSize) {
        if (!selectedTool.acceptsInk) null
        else {
            val family = when (selectedTool) {
                DrawingTool.MARKER      -> StockBrushes.marker()
                DrawingTool.HIGHLIGHTER -> StockBrushes.highlighter()
                else                    -> StockBrushes.pressurePen()
            }
            val color = if (selectedTool == DrawingTool.HIGHLIGHTER)
                selectedColor.color.copy(alpha = 0.35f)
            else selectedColor.color
            Brush.createWithComposeColor(
                family  = family,
                color   = color,
                size    = brushSize,
                epsilon = min(0.1f, brushSize),
            )
        }
    }

    // ── History helpers ────────────────────────────────────────────────────────
    fun commitElements(next: List<CanvasElement>) {
        val snapshot = next.toList()
        if (historyIndex < history.lastIndex) {
            history.subList(historyIndex + 1, history.size).clear()
        }
        history.add(snapshot)
        if (history.size > MAX_HISTORY_SIZE) history.removeAt(0)
        historyIndex = history.lastIndex
        elements = snapshot
    }

    fun eraseAlongSegment(start: Offset, end: Offset) {
        val remaining = latestElements.value.filterNot { el ->
            when (el) {
                is CanvasElement.Ink   -> strokeTouchesSegment(el.stroke, start, end, 32f)
                is CanvasElement.Shape -> shapeTouchesSegment(el, start, end, 32f)
            }
        }
        if (remaining.size != latestElements.value.size) commitElements(remaining)
    }

    // ── Overlay screens ───────────────────────────────────────────────────────
    if (showAiConnections) {
        AiConnectionsScreen { showAiConnections = false }
        return
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title   = { Text("Tuvali temizle?") },
            text    = { Text("Aktif katmandaki tüm çizimler silinecek.") },
            confirmButton = {
                TextButton(onClick = {
                    val kept = elements.filter { it.layerId != activeLayerId }
                    commitElements(kept)
                    showClearConfirmation = false
                }) { Text("Temizle") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) { Text("Vazgeç") }
            },
        )
    }

    // ── Root layout (edge-to-edge) ─────────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEEF2F6)),
    ) {
        // ─ CANVAS AREA ────────────────────────────────────────────────────────
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            // Zoom/Pan gesture layer (only when pan mode active)
            val canvasModifier = if (isPanMode) {
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            canvasScale = (canvasScale * zoom).coerceIn(0.3f, 5f)
                            canvasOffsetX += pan.x
                            canvasOffsetY += pan.y
                        }
                    }
            } else Modifier.fillMaxSize()

            Box(
                modifier = canvasModifier
                    .padding(
                        top    = statusBarPadding.calculateTopPadding() + 56.dp,
                        start  = 72.dp,  // side toolbar width
                        end    = 8.dp,
                        bottom = navBarPadding.calculateBottomPadding() + 8.dp,
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .shadow(2.dp, RoundedCornerShape(12.dp))
                    .background(Color.White),
            ) {
                // Zoomed/panned canvas transform
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX       = canvasScale
                            scaleY       = canvasScale
                            translationX = canvasOffsetX
                            translationY = canvasOffsetY
                        },
                ) {
                    // Grid background
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCanvasGrid(this)
                    }

                    // Committed strokes
                    val visibleLayerIds = layers.filter { it.isVisible }.map { it.id }.toSet()
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val nativeCanvas = drawContext.canvas.nativeCanvas
                        val layerBounds  = drawContext.size.toRect()
                        elements.forEach { element ->
                            if (element.layerId !in visibleLayerIds) return@forEach
                            when (element) {
                                is CanvasElement.Ink -> {
                                    val paint = if (
                                        element.stroke.brush.family == StockBrushes.highlighter()
                                    ) multiplyPaint else normalPaint
                                    drawContext.canvas.withSaveLayer(layerBounds, paint) {
                                        nativeCanvas.withSave {
                                            renderer.draw(
                                                canvas = this,
                                                stroke = element.stroke,
                                                strokeToScreenTransform = identityTransform,
                                            )
                                        }
                                    }
                                }
                                is CanvasElement.Shape -> drawVectorShape(element)
                            }
                        }
                        shapePreview?.let(::drawVectorShape)
                    }

                    // Wet ink (InProgressStrokes) – only when not panning and tool accepts ink
                    val activeLayerForInk = layers.getOrNull(activeLayerId)
                    val inkEnabled  = !isPanMode && selectedTool.acceptsInk &&
                        activeLayerForInk?.isVisible == true && activeLayerForInk.isLocked == false
                    if (inkEnabled) {
                        InProgressStrokes(
                            defaultBrush = activeBrush,
                            nextBrush    = { activeBrush },
                            textureBitmapStore = sharedTextureStore,
                            onStrokesFinished  = { completedStrokes ->
                                val newEls = completedStrokes.map {
                                    CanvasElement.Ink(UUID.randomUUID().toString(), activeLayerId, it)
                                }
                                commitElements(elements + newEls)

                                if (smartShapeEnabled) {
                                    newEls.forEach { inkEl ->
                                        coroutineScope.launch {
                                            delay(SMART_SHAPE_DELAY_MS)
                                            val corrected = withContext(Dispatchers.Default) {
                                                recognizeSimpleShape(inkEl)
                                            }
                                            if (corrected != null) {
                                                val latest = latestElements.value
                                                val idx = latest.indexOfFirst {
                                                    it.id == inkEl.id && it is CanvasElement.Ink
                                                }
                                                if (idx >= 0) {
                                                    val updated = latest.toMutableList()
                                                    updated[idx] = corrected
                                                    commitElements(updated)
                                                    recognitionMessage = when (corrected.kind) {
                                                        ShapeKind.LINE      -> "Çizgi düzeltildi ✓"
                                                        ShapeKind.RECTANGLE -> "Dikdörtgen düzeltildi ✓"
                                                        ShapeKind.ELLIPSE   -> "Elips düzeltildi ✓"
                                                    }
                                                    delay(1_800)
                                                    recognitionMessage = null
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        )
                    }

                    // Non-ink gesture overlay (eraser, shapes)
                    val nonInkActive = !isPanMode && !selectedTool.acceptsInk &&
                        activeLayerForInk?.isLocked == false
                    if (nonInkActive) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(selectedTool, selectedColor, brushSize) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            previousEraserPoint = start
                                            shapeDragStart = start
                                            if (selectedTool == DrawingTool.ERASER) {
                                                eraseAlongSegment(start, start)
                                            } else {
                                                shapePreview = createManualShape(
                                                    tool  = selectedTool,
                                                    start = start,
                                                    end   = start,
                                                    color = selectedColor.color,
                                                    width = brushSize,
                                                    layerId = activeLayerId,
                                                )
                                            }
                                        },
                                        onDrag = { change, _ ->
                                            val prev = previousEraserPoint ?: change.position
                                            if (selectedTool == DrawingTool.ERASER) {
                                                eraseAlongSegment(prev, change.position)
                                            } else {
                                                shapePreview = createManualShape(
                                                    tool  = selectedTool,
                                                    start = shapeDragStart ?: change.position,
                                                    end   = change.position,
                                                    color = selectedColor.color,
                                                    width = brushSize,
                                                    layerId = activeLayerId,
                                                )
                                            }
                                            previousEraserPoint = change.position
                                            change.consume()
                                        },
                                        onDragEnd = {
                                            val preview = shapePreview
                                            if (selectedTool != DrawingTool.ERASER && preview != null) {
                                                commitElements(elements + preview)
                                            }
                                            shapePreview        = null
                                            shapeDragStart      = null
                                            previousEraserPoint = null
                                        },
                                        onDragCancel = {
                                            shapePreview        = null
                                            shapeDragStart      = null
                                            previousEraserPoint = null
                                        },
                                    )
                                },
                        )
                    }
                }

                // ── Status snackbar (bottom of canvas) ──────────────────────
                val statusText = when {
                    recognitionMessage != null    -> recognitionMessage.orEmpty()
                    isPanMode                     -> "Kaydırma/Zoom modu · Ölçek: ${"%.0f".format(canvasScale * 100)}%"
                    layers.getOrNull(activeLayerId)?.isLocked == true  -> "Bu katman kilitli"
                    layers.getOrNull(activeLayerId)?.isVisible == false -> "Bu katman gizli"
                    selectedTool == DrawingTool.ERASER -> "Silgi aktif · Çizginin üzerinden geç"
                    selectedTool.acceptsInk && smartShapeEnabled ->
                        "Kalemi kaldır · Şekil otomatik düzelir"
                    !selectedTool.acceptsInk -> "${selectedTool.label} · Sürükle"
                    else -> "${selectedTool.label} · ${layers.getOrNull(activeLayerId)?.name ?: ""}"
                }
                AnimatedVisibility(
                    visible = statusText.isNotEmpty(),
                    modifier = Modifier.align(Alignment.BottomStart),
                    enter = fadeIn(),
                    exit  = fadeOut(),
                ) {
                    Surface(
                        modifier = Modifier.padding(12.dp),
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF1A1A2E).copy(alpha = 0.72f),
                        tonalElevation = 0.dp,
                    ) {
                        Text(
                            text     = statusText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            style    = MaterialTheme.typography.labelMedium,
                            color    = Color.White,
                        )
                    }
                }
            }
        }

        // ─ TOP BAR ────────────────────────────────────────────────────────────
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            color = Color(0xFF1A1A2E),
            shadowElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top   = statusBarPadding.calculateTopPadding(),
                        start = 80.dp,  // skip side toolbar
                    )
                    .height(statusBarPadding.calculateTopPadding() + 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 16.dp),
                ) {
                    Text(
                        text  = "NotebookIA",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(10.dp))
                    // Active layer chip
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.15f),
                    ) {
                        Text(
                            text = layers.getOrNull(activeLayerId)?.let {
                                "${it.emoji} ${it.name}"
                            } ?: "",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.90f),
                        )
                    }
                }

                Row(
                    modifier = Modifier.padding(end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Undo
                    TopBarIconButton(
                        label   = "Geri",
                        emoji   = "↶",
                        enabled = historyIndex > 0,
                        onClick = {
                            if (historyIndex > 0) {
                                historyIndex--
                                elements = history[historyIndex]
                            }
                        },
                    )
                    // Redo
                    TopBarIconButton(
                        label   = "İleri",
                        emoji   = "↷",
                        enabled = historyIndex < history.lastIndex,
                        onClick = {
                            if (historyIndex < history.lastIndex) {
                                historyIndex++
                                elements = history[historyIndex]
                            }
                        },
                    )
                    // Clear active layer
                    TopBarIconButton(
                        label   = "Temizle",
                        emoji   = "🗑",
                        enabled = elements.any { it.layerId == activeLayerId },
                        onClick = { showClearConfirmation = true },
                        tint    = Color(0xFFFF6B6B),
                    )
                    // AI
                    TopBarIconButton(
                        label   = "AI",
                        emoji   = "✨",
                        onClick = { showAiConnections = true },
                        tint    = Color(0xFFFBBC04),
                    )
                }
            }
        }

        // ─ SIDE TOOLBAR ───────────────────────────────────────────────────────
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = statusBarPadding.calculateTopPadding() + 56.dp)
                .fillMaxHeight()
                .width(64.dp)
                .padding(start = 8.dp, bottom = navBarPadding.calculateBottomPadding() + 8.dp),
            shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp, topStart = 16.dp, bottomStart = 16.dp),
            color = Color(0xFF1A1A2E),
            shadowElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // ── Drawing tools ──────────────────────────────────────────
                DrawingTool.entries.forEach { tool ->
                    SideToolButton(
                        emoji      = tool.emoji,
                        label      = tool.label,
                        isSelected = selectedTool == tool,
                        onClick    = {
                            selectedTool = tool
                            isPanMode    = false
                        },
                    )
                }

                SideToolDivider()

                // ── Color swatch ───────────────────────────────────────────
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(selectedColor.color)
                        .border(
                            width = 2.5.dp,
                            color = Color.White.copy(alpha = 0.6f),
                            shape = CircleShape,
                        )
                        .clickable(
                            onClick = {
                                showColorPicker = !showColorPicker
                                showSizePanel   = false
                                showLayerPanel  = false
                            },
                            role = Role.Button,
                        )
                        .semantics { contentDescription = "Renk seç: ${selectedColor.name}" },
                )
                Text(
                    "Renk",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 9.sp,
                )

                Spacer(Modifier.height(4.dp))

                // ── Brush size ─────────────────────────────────────────────
                SideToolButton(
                    emoji      = "●",
                    label      = "${brushSize.toInt()}pt",
                    isSelected = showSizePanel,
                    onClick    = {
                        showSizePanel   = !showSizePanel
                        showColorPicker = false
                        showLayerPanel  = false
                    },
                )

                SideToolDivider()

                // ── Smart shape ────────────────────────────────────────────
                SideToolButton(
                    emoji      = if (smartShapeEnabled) "🔮" else "🔮",
                    label      = if (smartShapeEnabled) "Şekil ✓" else "Şekil",
                    isSelected = smartShapeEnabled,
                    onClick    = { smartShapeEnabled = !smartShapeEnabled },
                )

                // ── Pan mode ───────────────────────────────────────────────
                SideToolButton(
                    emoji      = "✋",
                    label      = "Kaydır",
                    isSelected = isPanMode,
                    onClick    = { isPanMode = !isPanMode },
                )

                // ── Zoom reset ─────────────────────────────────────────────
                SideToolButton(
                    emoji  = "⟳",
                    label  = "Sıfırla",
                    onClick = {
                        canvasScale   = 1f
                        canvasOffsetX = 0f
                        canvasOffsetY = 0f
                    },
                )

                SideToolDivider()

                // ── Layer panel toggle ─────────────────────────────────────
                SideToolButton(
                    emoji      = "🗂",
                    label      = "Katman",
                    isSelected = showLayerPanel,
                    onClick    = {
                        showLayerPanel  = !showLayerPanel
                        showColorPicker = false
                        showSizePanel   = false
                    },
                )
            }
        }

        // ─ COLOR PICKER PANEL ─────────────────────────────────────────────────
        AnimatedVisibility(
            visible  = showColorPicker,
            modifier = Modifier.align(Alignment.TopStart),
            enter    = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit     = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
        ) {
            Surface(
                modifier = Modifier
                    .padding(
                        top   = statusBarPadding.calculateTopPadding() + 60.dp,
                        start = 76.dp,
                    )
                    .widthIn(max = 220.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1A1A2E),
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Renk Seç",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                    inkColors.chunked(4).forEach { rowColors ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowColors.forEach { option ->
                                Box(
                                    modifier = Modifier
                                        .size(if (option == selectedColor) 36.dp else 30.dp)
                                        .clip(CircleShape)
                                        .background(option.color)
                                        .border(
                                            width = if (option == selectedColor) 2.5.dp else 0.dp,
                                            color = Color.White,
                                            shape = CircleShape,
                                        )
                                        .clickable(role = Role.Button) {
                                            selectedColor   = option
                                            showColorPicker = false
                                        }
                                        .semantics {
                                            contentDescription = "${option.name} renk"
                                            selected = option == selectedColor
                                        },
                                )
                            }
                        }
                    }
                }
            }
        }

        // ─ BRUSH SIZE PANEL ───────────────────────────────────────────────────
        AnimatedVisibility(
            visible  = showSizePanel,
            modifier = Modifier.align(Alignment.TopStart),
            enter    = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit     = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
        ) {
            Surface(
                modifier = Modifier
                    .padding(
                        top   = statusBarPadding.calculateTopPadding() + 60.dp,
                        start = 76.dp,
                    )
                    .width(160.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1A1A2E),
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Fırça Boyutu",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                    listOf(2f, 4f, 6f, 10f, 16f, 24f).forEach { size ->
                        val selected = size == brushSize
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) Color.White.copy(alpha = 0.18f)
                                    else Color.Transparent,
                                )
                                .clickable(role = Role.Button) {
                                    brushSize     = size
                                    showSizePanel = false
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "${size.toInt()} pt",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.65f),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            Box(
                                modifier = Modifier
                                    .size(size.coerceIn(4f, 24f).dp)
                                    .clip(CircleShape)
                                    .background(selectedColor.color),
                            )
                        }
                    }
                }
            }
        }

        // ─ LAYER PANEL ────────────────────────────────────────────────────────
        AnimatedVisibility(
            visible  = showLayerPanel,
            modifier = Modifier.align(Alignment.TopStart),
            enter    = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit     = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
        ) {
            Surface(
                modifier = Modifier
                    .padding(
                        top   = statusBarPadding.calculateTopPadding() + 60.dp,
                        start = 76.dp,
                    )
                    .widthIn(max = 260.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1A1A2E),
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "Katmanlar",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                    layers.forEachIndexed { index, layer ->
                        val isActive = index == activeLayerId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isActive) Color.White.copy(alpha = 0.18f)
                                    else Color.Transparent,
                                )
                                .clickable(role = Role.Button) { activeLayerId = index }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(layer.emoji, fontSize = 18.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    layer.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isActive) Color.White
                                    else Color.White.copy(alpha = 0.65f),
                                    fontWeight = if (isActive) FontWeight.SemiBold
                                    else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            // Visibility toggle
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (layer.isVisible) Color.Transparent
                                        else Color.White.copy(alpha = 0.12f),
                                    )
                                    .clickable(role = Role.Button) {
                                        layers[index] = layer.copy(isVisible = !layer.isVisible)
                                    }
                                    .semantics { contentDescription = "Katmanı ${if (layer.isVisible) "gizle" else "göster"}" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (layer.isVisible) "👁" else "🚫",
                                    fontSize = 14.sp,
                                )
                            }
                            // Lock toggle
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (layer.isLocked) Color.White.copy(alpha = 0.12f)
                                        else Color.Transparent,
                                    )
                                    .clickable(role = Role.Button) {
                                        layers[index] = layer.copy(isLocked = !layer.isLocked)
                                    }
                                    .semantics { contentDescription = "Katmanı ${if (layer.isLocked) "kilidi aç" else "kilitle"}" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (layer.isLocked) "🔒" else "🔓",
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Helper Composables ───────────────────────────────────────────────────────

@Composable
private fun SideToolButton(
    emoji: String,
    label: String,
    isSelected: Boolean = false,
    enabled: Boolean    = true,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) Color.White.copy(alpha = 0.18f) else Color.Transparent,
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = label
                selected = isSelected
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text     = emoji,
            fontSize = 20.sp,
            color    = if (!enabled) Color.White.copy(alpha = 0.3f) else Color.Unspecified,
            maxLines = 1,
        )
        Text(
            text     = label,
            style    = MaterialTheme.typography.labelSmall,
            color    = if (isSelected) Color.White
                       else Color.White.copy(alpha = if (enabled) 0.6f else 0.3f),
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun SideToolDivider() {
    Box(
        modifier = Modifier
            .width(36.dp)
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.15f)),
    )
    Spacer(Modifier.height(2.dp))
}

@Composable
private fun TopBarIconButton(
    emoji: String,
    label: String,
    enabled: Boolean = true,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text     = emoji,
            fontSize = 20.sp,
            color    = if (enabled) tint else Color.White.copy(alpha = 0.3f),
        )
    }
}

// ─── Canvas Helpers ───────────────────────────────────────────────────────────

private fun drawCanvasGrid(scope: DrawScope) {
    val gridSpacing = 24.dp.value * scope.density
    val gridColor   = Color(0xFFE8ECF0)
    var x = 0f
    while (x < scope.size.width) {
        scope.drawLine(
            color  = gridColor,
            start  = Offset(x, 0f),
            end    = Offset(x, scope.size.height),
            strokeWidth = 1f,
        )
        x += gridSpacing
    }
    var y = 0f
    while (y < scope.size.height) {
        scope.drawLine(
            color  = gridColor,
            start  = Offset(0f, y),
            end    = Offset(scope.size.width, y),
            strokeWidth = 1f,
        )
        y += gridSpacing
    }
}

private fun createManualShape(
    tool: DrawingTool,
    start: Offset,
    end: Offset,
    color: Color,
    width: Float,
    layerId: Int,
): CanvasElement.Shape? {
    val kind = when (tool) {
        DrawingTool.LINE      -> ShapeKind.LINE
        DrawingTool.RECTANGLE -> ShapeKind.RECTANGLE
        DrawingTool.ELLIPSE   -> ShapeKind.ELLIPSE
        else -> return null
    }
    return CanvasElement.Shape(
        UUID.randomUUID().toString(), layerId, kind, start, end, color, width,
    )
}

private fun DrawScope.drawVectorShape(shape: CanvasElement.Shape) {
    val topLeft   = Offset(min(shape.start.x, shape.end.x), min(shape.start.y, shape.end.y))
    val shapeSize = Size(
        width  = abs(shape.end.x - shape.start.x).coerceAtLeast(1f),
        height = abs(shape.end.y - shape.start.y).coerceAtLeast(1f),
    )
    val style = ComposeStrokeStyle(width = shape.strokeWidth, cap = StrokeCap.Round)

    when (shape.kind) {
        ShapeKind.LINE ->
            drawLine(shape.color, shape.start, shape.end, shape.strokeWidth, cap = StrokeCap.Round)
        ShapeKind.RECTANGLE ->
            drawRect(shape.color, topLeft, shapeSize, style = style)
        ShapeKind.ELLIPSE ->
            drawOval(shape.color, topLeft, shapeSize, style = style)
    }
}

// ─── Shape Recognition ────────────────────────────────────────────────────────

private fun recognizeSimpleShape(ink: CanvasElement.Ink): CanvasElement.Shape? {
    val stroke = ink.stroke
    val batch  = stroke.inputs
    if (batch.size < 8) return null

    val reusable   = StrokeInput()
    val sampleStep = max(1, batch.size / 800)
    val points     = ArrayList<Offset>(min(batch.size, 800) + 1)
    var index = 0
    while (index < batch.size) {
        batch.populate(index, reusable)
        points += Offset(reusable.x, reusable.y)
        index += sampleStep
    }
    if (index - sampleStep != batch.size - 1) {
        batch.populate(batch.size - 1, reusable)
        points += Offset(reusable.x, reusable.y)
    }
    if (points.size < 8) return null

    val minX = points.minOf { it.x }
    val maxX = points.maxOf { it.x }
    val minY = points.minOf { it.y }
    val maxY = points.maxOf { it.y }
    val w    = maxX - minX
    val h    = maxY - minY
    val diag = hypot(w, h)
    if (diag < 42f) return null

    val start = points.first()
    val end   = points.last()
    val chord = distPts(start, end)
    var pathLen = 0f
    for (i in 1 until points.size) pathLen += distPts(points[i - 1], points[i])

    if (chord > 30f && pathLen > 0f && chord / pathLen > 0.94f) {
        val maxDev = points.maxOf { distToSeg(it, start, end) }
        if (maxDev <= max(7f, diag * 0.035f)) {
            return CanvasElement.Shape(
                ink.id, ink.layerId, ShapeKind.LINE, start, end,
                Color(stroke.brush.colorLong), stroke.brush.size,
            )
        }
    }

    if (chord > max(18f, diag * 0.16f) || w < 30f || h < 30f) return null

    val edgeTol  = min(w, h) * 0.12f + 3f
    val topCount = points.count { abs(it.y - minY) <= edgeTol }
    val botCount = points.count { abs(it.y - maxY) <= edgeTol }
    val lftCount = points.count { abs(it.x - minX) <= edgeTol }
    val rgtCount = points.count { abs(it.x - maxX) <= edgeTol }
    val coverage = points.count {
        min(min(abs(it.x - minX), abs(it.x - maxX)), min(abs(it.y - minY), abs(it.y - maxY))) <= edgeTol
    }.toFloat() / points.size

    val kind = if (coverage >= 0.68f && min(min(topCount, botCount), min(lftCount, rgtCount)) >= 2) {
        ShapeKind.RECTANGLE
    } else {
        val aspect = min(w, h) / max(w, h)
        if (aspect < 0.62f) return null
        val center     = Offset((minX + maxX) / 2f, (minY + maxY) / 2f)
        val radii      = points.map { distPts(it, center) }
        val meanRadius = radii.average().toFloat()
        if (meanRadius <= 0f) return null
        val variance = radii.sumOf { ((it - meanRadius) * (it - meanRadius)).toDouble() } / radii.size
        if (sqrt(variance).toFloat() / meanRadius > 0.22f) return null
        ShapeKind.ELLIPSE
    }

    return CanvasElement.Shape(
        ink.id, ink.layerId, kind,
        Offset(minX, minY), Offset(maxX, maxY),
        Color(stroke.brush.colorLong), stroke.brush.size,
    )
}

// ─── Geometry Helpers ─────────────────────────────────────────────────────────

private fun strokeTouchesSegment(
    stroke: InkStroke, segStart: Offset, segEnd: Offset, radius: Float,
): Boolean {
    val batch = stroke.inputs
    if (batch.isEmpty()) return false
    val input = StrokeInput()
    val step  = max(1, batch.size / 500)
    var i = 0
    while (i < batch.size) {
        batch.populate(i, input)
        if (distToSeg(Offset(input.x, input.y), segStart, segEnd) <= radius) return true
        i += step
    }
    batch.populate(batch.size - 1, input)
    return distToSeg(Offset(input.x, input.y), segStart, segEnd) <= radius
}

private fun shapeTouchesSegment(
    shape: CanvasElement.Shape, segStart: Offset, segEnd: Offset, radius: Float,
): Boolean {
    if (distToSeg(shape.start, segStart, segEnd) <= radius) return true
    if (distToSeg(shape.end,   segStart, segEnd) <= radius) return true
    val l = min(shape.start.x, shape.end.x) - radius
    val r = max(shape.start.x, shape.end.x) + radius
    val t = min(shape.start.y, shape.end.y) - radius
    val b = max(shape.start.y, shape.end.y) + radius
    val sl = min(segStart.x, segEnd.x); val sr = max(segStart.x, segEnd.x)
    val st = min(segStart.y, segEnd.y); val sb = max(segStart.y, segEnd.y)
    return sl <= r && sr >= l && st <= b && sb >= t
}

private fun distPts(a: Offset, b: Offset): Float = hypot(a.x - b.x, a.y - b.y)

private fun distToSeg(point: Offset, start: Offset, end: Offset): Float {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val lenSq = dx * dx + dy * dy
    if (lenSq == 0f) return distPts(point, start)
    val t = (((point.x - start.x) * dx + (point.y - start.y) * dy) / lenSq).coerceIn(0f, 1f)
    return distPts(point, Offset(start.x + t * dx, start.y + t * dy))
}
