package com.example.notebookia.ui.ink

import android.content.Context
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Matrix as ComposeMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStrokeStyle
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputEventHandler
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.roundToInt

private const val SMART_SHAPE_HOLD_MS = 1_100L
private const val RAIL_AUTO_HIDE_DELAY_MS = 2_000L
private const val MAX_HISTORY_SIZE = 60
private val sharedTextureStore = TextureBitmapStore { null }

@Composable
internal fun InkPlaygroundScreen(
    initialPaperStyle: PaperStyle = PaperStyle.DOT,
    documentUri: Uri? = null,
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val credentialStore = remember(context) { AiCredentialStore(context.applicationContext) }

    // Document & undo/redo state
    var elements by remember { mutableStateOf(emptyList<CanvasElement>()) }
    var pendingStrokes by remember { mutableStateOf(emptyList<CanvasElement.Ink>()) }
    val history = remember { mutableListOf(emptyList<CanvasElement>()) }
    var historyIndex by remember { mutableIntStateOf(0) }

    // Tool & style state
    var selectedTool by rememberSaveable { mutableStateOf(DrawingTool.PEN) }
    var lastInkTool by rememberSaveable { mutableStateOf(DrawingTool.PEN) }
    var lastShapeTool by rememberSaveable { mutableStateOf(DrawingTool.LINE) }
    var selectedColor by remember { mutableStateOf(inkColors.first()) }
    var brushSize by rememberSaveable { mutableFloatStateOf(4f) }
    var eraserRadius by rememberSaveable { mutableFloatStateOf(32f) }
    var eraserMode by rememberSaveable { mutableStateOf(EraserMode.OBJECT) }
    var smartShapeEnabled by rememberSaveable { mutableStateOf(true) }
    var paperStyle by rememberSaveable(initialPaperStyle) {
        mutableStateOf(initialPaperStyle)
    }
    var pdfPageBitmap by remember(documentUri) { mutableStateOf<Bitmap?>(null) }

    // Layers
    val layers = remember { mutableStateListOf(*defaultLayers.toTypedArray()) }
    var activeLayerId by rememberSaveable { mutableIntStateOf(1) }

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
    var shapeDragStartWorld by remember { mutableStateOf<Offset?>(null) }
    var previousEraserWorld by remember { mutableStateOf<Offset?>(null) }
    var smartShapeDwellArmed by remember { mutableStateOf(false) }

    // Viewport pan & zoom
    var canvasScale by remember { mutableFloatStateOf(1f) }
    var canvasOffsetX by remember { mutableFloatStateOf(0f) }
    var canvasOffsetY by remember { mutableFloatStateOf(0f) }

    val coroutineScope = rememberCoroutineScope()
    val latestElements by rememberUpdatedState(elements)
    val latestActiveLayerId by rememberUpdatedState(activeLayerId)
    val latestSmartShape by rememberUpdatedState(smartShapeEnabled)

    val renderer = remember { CanvasStrokeRenderer.create(sharedTextureStore) }
    val multiplyPaint = remember { Paint().apply { blendMode = BlendMode.Multiply } }
    val normalPaint = remember { Paint().apply { blendMode = BlendMode.SrcOver } }

    // Check configured AI keys on launch and when returning from AI screen
    LaunchedEffect(showAiConnections) {
        if (!showAiConnections) {
            hasConfiguredAi = runCatching {
                AiProvider.entries.any { credentialStore.hasCredential(it) }
            }.getOrDefault(false)
        }
    }

    LaunchedEffect(documentUri) {
        pdfPageBitmap = null
        if (documentUri != null) {
            val renderedPage = runCatching {
                renderFirstPdfPage(context.applicationContext, documentUri)
            }
            pdfPageBitmap = renderedPage.getOrNull()
            if (renderedPage.isFailure) statusNotice = "PDF açılamadı"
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

    // Coordinate transform matrices
    val screenToWorldMatrix = remember(canvasScale, canvasOffsetX, canvasOffsetY) {
        ComposeMatrix().apply {
            scale(1f / canvasScale, 1f / canvasScale)
            translate(-canvasOffsetX, -canvasOffsetY)
        }
    }
    val worldToScreenAndroidMatrix = remember(canvasScale, canvasOffsetX, canvasOffsetY) {
        AndroidMatrix().apply {
            setScale(canvasScale, canvasScale)
            postTranslate(canvasOffsetX, canvasOffsetY)
        }
    }

    fun screenToWorld(screenPos: Offset): Offset = Offset(
        x = (screenPos.x - canvasOffsetX) / canvasScale,
        y = (screenPos.y - canvasOffsetY) / canvasScale,
    )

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

    if (showAiConnections) {
        AiConnectionsScreen { showAiConnections = false }
        return
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Katmanı temizle?") },
            text = {
                Text("\"${activeLayer?.name ?: "Aktif katman"}\" içindeki tüm çizimler silinecek.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        commitElements(elements.filter { it.layerId != activeLayerId })
                        showClearConfirmation = false
                    },
                ) { Text("Temizle", color = Color(0xFFD92D20)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) { Text("Vazgeç") }
            },
        )
    }

    // Root full-screen surface (no top bar, no margins, edge-to-edge)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(paperStyle.backgroundColor),
    ) {
        // 1. Paper template + dry strokes + shapes
        val visibleLayerIds = remember(layers.toList()) {
            layers.filter { it.isVisible }.map { it.id }.toSet()
        }
        val elementsToDraw = remember(elements, pendingStrokes) {
            if (pendingStrokes.isEmpty()) {
                elements
            } else {
                val ids = elements.mapTo(HashSet(elements.size)) { it.id }
                elements + pendingStrokes.filterNot { it.id in ids }
            }
        }

        val pdfPageImage = remember(pdfPageBitmap) { pdfPageBitmap?.asImageBitmap() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            withTransform({
                translate(left = canvasOffsetX, top = canvasOffsetY)
                scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
            }) {
                if (pdfPageImage == null) {
                    drawPaperPattern(
                        style = paperStyle,
                        canvasScale = canvasScale,
                        offsetX = canvasOffsetX,
                        offsetY = canvasOffsetY,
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
                                clipOutEraseMasks(element.eraseMasks, worldToScreenAndroidMatrix)
                                renderer.draw(
                                    canvas = this,
                                    stroke = element.stroke,
                                    strokeToScreenTransform = worldToScreenAndroidMatrix,
                                )
                            }
                        }
                    }

                    is CanvasElement.Shape -> {
                        nativeCanvas.withSave {
                            clipOutEraseMasks(element.eraseMasks, worldToScreenAndroidMatrix)
                            withTransform({
                                translate(left = canvasOffsetX, top = canvasOffsetY)
                                scale(scaleX = canvasScale, scaleY = canvasScale, pivot = Offset.Zero)
                            }) {
                                drawVectorShape(element)
                            }
                        }
                    }
                }
            }

            shapePreview?.let { preview ->
                withTransform({
                    translate(left = canvasOffsetX, top = canvasOffsetY)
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
            pointerEventToWorldTransform = screenToWorldMatrix,
            textureBitmapStore = sharedTextureStore,
            onStrokesFinished = { completedStrokes ->
                val targetLayerId = latestActiveLayerId
                val shouldCorrect = latestSmartShape && smartShapeDwellArmed
                smartShapeDwellArmed = false
                val newElements = completedStrokes.map { stroke ->
                    val inkElement = CanvasElement.Ink(
                        id = UUID.randomUUID().toString(),
                        layerId = targetLayerId,
                        stroke = stroke,
                    )
                    if (shouldCorrect) recognizeInkShape(inkElement) ?: inkElement else inkElement
                }
                pendingStrokes = pendingStrokes + newElements.filterIsInstance<CanvasElement.Ink>()
                commitElements(latestElements + newElements)
                if (newElements.any { it is CanvasElement.Shape }) {
                    statusNotice = "Şekil düzeltildi"
                }
            },
        )

        // 3. Non-ink gesture overlay (Pan/Zoom, Eraser, Shapes) OR pass-through dismiss detector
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
                    .pointerInput(selectedTool, canvasScale, canvasOffsetX, canvasOffsetY, elements, layers.toList()) {
                        detectTapGestures { screenPosition ->
                            val picked = sampleColorAtWorld(
                                worldPoint = screenToWorld(screenPosition),
                                elements = latestElements,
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
        } else if (!selectedTool.isInk) {
            var eraserStart: List<CanvasElement>? = null
            var eraserWorking = emptyList<CanvasElement>()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedTool, selectedColor, brushSize, eraserRadius, eraserMode, activeLayerId, canDrawOnActiveLayer) {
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

                                val worldStart = screenToWorld(startScreen)
                                previousEraserWorld = worldStart
                                shapeDragStartWorld = worldStart
                                if (selectedTool == DrawingTool.ERASER) {
                                    eraserStart = latestElements
                                    eraserWorking = latestElements
                                    eraserWorking = eraseAlongSegment(
                                        current = eraserWorking,
                                        targetLayerId = activeLayerId,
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
                                    )
                                }
                            },
                            onDrag = { change, _ ->
                                if (!canDrawOnActiveLayer) return@detectDragGestures
                                val worldPos = screenToWorld(change.position)
                                val prevWorld = previousEraserWorld ?: worldPos
                                if (selectedTool == DrawingTool.ERASER) {
                                    eraserWorking = eraseAlongSegment(
                                        current = eraserWorking,
                                        targetLayerId = activeLayerId,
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
                            var pointerStillDown = true
                            var hasDrawn = false
                            var lastPosition = down.position
                            var holdJob: kotlinx.coroutines.Job? = null
                            fun scheduleHoldCheck() {
                                holdJob?.cancel()
                                if (!hasDrawn || !latestSmartShape || !latestCanDrawOnActiveLayer) return
                                holdJob = coroutineScope.launch {
                                    delay(SMART_SHAPE_HOLD_MS)
                                    if (pointerStillDown) {
                                        smartShapeDwellArmed = true
                                        statusNotice = "Şekil düzeltmesi hazır · Kalemi bırak"
                                    }
                                }
                            }
                            scheduleHoldCheck()
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    pointerStillDown = false
                                    break
                                }
                                if (distPoints(change.position, lastPosition) > 2.5f) {
                                    lastPosition = change.position
                                    hasDrawn = true
                                    smartShapeDwellArmed = false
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
        val countsByLayer = remember(elements) {
            elements.groupingBy { it.layerId }.eachCount()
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
            onExpandRail = {
                isRailVisible = true
                railInteractionTick++
            },
            onTogglePin = {
                isPinned = !isPinned
                statusNotice = if (isPinned) "Araç çubuğu sabitlendi" else "Araç çubuğu 2 sn sonra gizlenecek"
            },
            onSelectTool = { tool ->
                selectedTool = tool
                if (tool.isInk) lastInkTool = tool
                if (tool.isShape) {
                    lastShapeTool = tool
                    activeFlyout = FlyoutPanel.NONE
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
                if (historyIndex > 0) {
                    historyIndex--
                    elements = history[historyIndex]
                }
            },
            onRedo = {
                if (historyIndex < history.lastIndex) {
                    historyIndex++
                    elements = history[historyIndex]
                }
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
                activeFlyout = FlyoutPanel.NONE
                statusNotice = "Görünüm sıfırlandı"
                railInteractionTick++
            },
            onSelectLayer = { layerId ->
                activeLayerId = layerId
                railInteractionTick++
            },
            onToggleLayerVisibility = { layerId ->
                val idx = layers.indexOfFirst { it.id == layerId }
                if (idx >= 0) {
                    layers[idx] = layers[idx].copy(isVisible = !layers[idx].isVisible)
                }
                railInteractionTick++
            },
            onToggleLayerLock = { layerId ->
                val idx = layers.indexOfFirst { it.id == layerId }
                if (idx >= 0) {
                    layers[idx] = layers[idx].copy(isLocked = !layers[idx].isLocked)
                }
                railInteractionTick++
            },
            onSelectPaperStyle = { style ->
                paperStyle = style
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

        if (onBack != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(14.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 5.dp,
            ) {
                TextButton(onClick = onBack) {
                    Text("‹  Ana sayfa", color = Color(0xFF243B53), fontSize = 13.sp)
                }
            }
        }

        // 5. Minimal transient toast pill (only appears briefly on actions)
        AnimatedVisibility(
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
                cx + kotlin.math.cos(angle).toFloat() * size.width * .5f * radius,
                cy + kotlin.math.sin(angle).toFloat() * size.height * .5f * radius,
            )
        }
        ShapeKind.PENTAGON, ShapeKind.HEXAGON -> {
            val sides = if (kind == ShapeKind.PENTAGON) 5 else 6
            (0 until sides).map { index ->
                val angle = -Math.PI / 2.0 + index * 2.0 * Math.PI / sides
                Offset(
                    cx + kotlin.math.cos(angle).toFloat() * size.width * .5f,
                    cy + kotlin.math.sin(angle).toFloat() * size.height * .5f,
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
    mode: EraserMode,
    worldStart: Offset,
    worldEnd: Offset,
    radius: Float,
): List<CanvasElement> {
    if (mode == EraserMode.OBJECT) {
        return current.filterNot { element ->
            element.layerId == targetLayerId && elementTouchesSegment(element, worldStart, worldEnd, radius)
        }
    }
    val mask = EraseMask(worldStart, worldEnd, radius)
    return current.map { element ->
        if (element.layerId != targetLayerId || !elementTouchesSegment(element, worldStart, worldEnd, radius)) {
            element
        } else {
            when (element) {
                is CanvasElement.Ink -> element.copy(eraseMasks = addOrExtendEraseMask(element.eraseMasks, mask))
                is CanvasElement.Shape -> element.copy(eraseMasks = addOrExtendEraseMask(element.eraseMasks, mask))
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
    }

private fun elementIsErasedAt(element: CanvasElement, point: Offset): Boolean =
    when (element) {
        is CanvasElement.Ink -> element.eraseMasks
        is CanvasElement.Shape -> element.eraseMasks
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
    visibleLayerIds: Set<Int>,
    background: Color,
): Color {
    elements.asReversed().forEach { element ->
        if (element.layerId !in visibleLayerIds || elementIsErasedAt(element, worldPoint)) return@forEach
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

private suspend fun renderFirstPdfPage(context: Context, uri: Uri): Bitmap =
    withContext(Dispatchers.IO) {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("PDF dosyası açılamadı")
        descriptor.use { fileDescriptor ->
            PdfRenderer(fileDescriptor).use { renderer ->
                check(renderer.pageCount > 0) { "PDF boş" }
                val page = renderer.openPage(0)
                try {
                    val longestSide = max(page.width, page.height).toFloat()
                    val scale = min(1f, 2048f / longestSide)
                    val width = (page.width * scale).roundToInt().coerceAtLeast(1)
                    val height = (page.height * scale).roundToInt().coerceAtLeast(1)
                    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
                        page.render(
                            bitmap,
                            null,
                            null,
                            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY,
                        )
                    }
                } finally {
                    page.close()
                }
            }
        }
    }
