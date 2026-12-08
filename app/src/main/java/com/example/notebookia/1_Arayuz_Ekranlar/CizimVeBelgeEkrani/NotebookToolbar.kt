package com.example.notebookia._1_Arayuz_Ekranlar.CizimVeBelgeEkrani
import com.example.notebookia._1_Arayuz_Ekranlar.AyarlarEkrani.*
import com.example.notebookia._1_Arayuz_Ekranlar.Tema.*
import com.example.notebookia._1_Arayuz_Ekranlar.YapayZekaPaneli.*
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import com.example.notebookia._3_Yapay_Zeka_Sistemi.*
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.*
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
@Composable
internal fun NotebookSideDock(
    isRailVisible: Boolean,
    isDocumentMode: Boolean = false,
    activeFlyout: FlyoutPanel,
    selectedTool: DrawingTool,
    lastInkTool: DrawingTool,
    lastShapeTool: DrawingTool,
    selectedColor: InkColorOption,
    brushSize: Float,
    eraserRadius: Float,
    eraserMode: EraserMode,
    smartShapeEnabled: Boolean,
    canvasScale: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    activeLayerId: Int,
    layers: List<CanvasLayer>,
    elementCountsByLayer: Map<Int, Int>,
    paperStyle: PaperStyle,
    onExpandRail: () -> Unit,
    onCollapseRail: () -> Unit,
    onSelectTool: (DrawingTool) -> Unit,
    onToggleFlyout: (FlyoutPanel) -> Unit,
    onSelectColor: (InkColorOption) -> Unit,
    onCustomColorChange: (InkColorOption) -> Unit,
    onStartEyedropper: () -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onEraserRadiusChange: (Float) -> Unit,
    onEraserModeChange: (EraserMode) -> Unit,
    onToggleSmartShape: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearActiveLayer: () -> Unit,
    onSetZoom: (Float) -> Unit,
    onResetView: () -> Unit,
    onSelectLayer: (Int) -> Unit,
    onToggleLayerVisibility: (Int) -> Unit,
    onToggleLayerLock: (Int) -> Unit,
    onSelectPaperStyle: (PaperStyle) -> Unit,
    onOpenAi: () -> Unit,
    onInteraction: () -> Unit,
    modifier: Modifier = Modifier,
    textFontSize: Float = 18f,
    textBold: Boolean = false,
    textItalic: Boolean = false,
    textHasBackground: Boolean = false,
    textMaxWidth: Float = 420f,
    isWordNoteOpen: Boolean = false,
    hasWordNoteContent: Boolean = false,
    onTextFontSizeChange: (Float) -> Unit = {},
    onToggleTextBold: () -> Unit = {},
    onToggleTextItalic: () -> Unit = {},
    onToggleTextBackground: () -> Unit = {},
    onTextMaxWidthChange: (Float) -> Unit = {},
    onToggleWordNote: () -> Unit = {},
) {
    val isDarkChrome = paperStyle.isDark
    val dockSurfaceColor = if (isDarkChrome) {
        Color(0xFF1C202B).copy(alpha = 0.96f)
    } else {
        Color(0xFFFCFDFF).copy(alpha = 0.96f)
    }
    val dockBorderColor = if (isDarkChrome) Color(0xFF2E3446) else Color(0xFFE2E8F0)
    val iconPrimary = if (isDarkChrome) Color(0xFFF1F5F9) else Color(0xFF1E293B)
    val iconMuted = if (isDarkChrome) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentColor = Color(0xFF155EEF)
    val activePillBg = if (isDarkChrome) Color(0xFF1E3A8A).copy(alpha = 0.55f) else Color(0xFFEBF2FE)
    val activeIconTint = if (isDarkChrome) Color(0xFF93C5FD) else accentColor
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.CenterStart,
    ) {
        // ── Collapsed edge handle when side rail is hidden ──────────────────────
        AnimatedVisibility(
            visible = !isRailVisible,
            enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            Surface(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clickable(
                        role = Role.Button,
                        onClick = onExpandRail,
                    )
                    .semantics { contentDescription = "Araç çubuğunu aç" },
                shape = RoundedCornerShape(18.dp),
                color = dockSurfaceColor.copy(alpha = 0.85f),
                shadowElevation = 6.dp,
                tonalElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier
                        .border(1.dp, dockBorderColor, RoundedCornerShape(18.dp))
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        NotebookIcon(
                            glyph = selectedTool.toGlyph(),
                            tint = activeIconTint,
                            size = 18.dp,
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(selectedColor.color)
                                .border(0.8.dp, dockBorderColor, CircleShape),
                        )
                    }
                    NotebookIcon(
                        glyph = NotebookGlyph.CHEVRON_RIGHT,
                        tint = iconMuted,
                        size = 12.dp,
                    )
                }
            }
        }
        // ── Expanded floating side dock + flyout options ───────────────────────
        AnimatedVisibility(
            visible = isRailVisible,
            enter = slideInHorizontally(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                initialOffsetX = { -it },
            ) + fadeIn(),
            exit = slideOutHorizontally(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                targetOffsetX = { -it },
            ) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            Row(
                modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Main floating tool rail
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = dockSurfaceColor,
                    shadowElevation = 8.dp,
                    tonalElevation = 0.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .width(48.dp)
                            .heightIn(max = 680.dp)
                            .border(1.dp, dockBorderColor, RoundedCornerShape(22.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        // 1. Brush (Pen / Marker / Highlighter)
                        RailIconButton(
                            glyph = lastInkTool.toGlyph(),
                            description = "Kalem seçenekleri",
                            isSelected = selectedTool.isInk || activeFlyout == FlyoutPanel.BRUSH,
                            activeBg = activePillBg,
                            activeTint = activeIconTint,
                            inactiveTint = iconPrimary,
                            onClick = {
                                if (!selectedTool.isInk) {
                                    onSelectTool(lastInkTool)
                                }
                                onToggleFlyout(FlyoutPanel.BRUSH)
                            },
                        )
                        // 2. Color picker button
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (activeFlyout == FlyoutPanel.COLOR) activePillBg else Color.Transparent,
                                )
                                .clickable(role = Role.Button) {
                                    onToggleFlyout(FlyoutPanel.COLOR)
                                }
                                .semantics {
                                    contentDescription = "Renk: ${selectedColor.name}"
                                    selected = activeFlyout == FlyoutPanel.COLOR
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(selectedColor.color)
                                    .border(2.dp, Color.White, CircleShape)
                                    .border(1.dp, dockBorderColor, CircleShape),
                            )
                        }
                        // 3. Text tool (Tuval & PDF üzerine metin)
                        RailIconButton(
                            glyph = NotebookGlyph.TEXT,
                            description = "Metin ekle",
                            isSelected = selectedTool == DrawingTool.TEXT || activeFlyout == FlyoutPanel.TEXT,
                            activeBg = activePillBg,
                            activeTint = activeIconTint,
                            inactiveTint = iconPrimary,
                            onClick = {
                                if (selectedTool != DrawingTool.TEXT) {
                                    onSelectTool(DrawingTool.TEXT)
                                }
                                onToggleFlyout(FlyoutPanel.TEXT)
                            },
                        )
                        // 4. Eraser
                        RailIconButton(
                            glyph = NotebookGlyph.ERASER,
                            description = "Silgi seçenekleri",
                            isSelected = selectedTool == DrawingTool.ERASER || activeFlyout == FlyoutPanel.ERASER,
                            activeBg = activePillBg,
                            activeTint = activeIconTint,
                            inactiveTint = iconPrimary,
                            onClick = {
                                if (selectedTool != DrawingTool.ERASER) {
                                    onSelectTool(DrawingTool.ERASER)
                                }
                                onToggleFlyout(FlyoutPanel.ERASER)
                            },
                        )
                        // 5. Shapes
                        RailIconButton(
                            glyph = lastShapeTool.toGlyph(),
                            description = "Şekil araçları",
                            isSelected = selectedTool.isShape || activeFlyout == FlyoutPanel.SHAPE,
                            activeBg = activePillBg,
                            activeTint = activeIconTint,
                            inactiveTint = iconPrimary,
                            onClick = {
                                if (!selectedTool.isShape) {
                                    onSelectTool(lastShapeTool)
                                }
                                onToggleFlyout(FlyoutPanel.SHAPE)
                            },
                        )
                        // 6. Pan / Zoom
                        RailIconButton(
                            glyph = NotebookGlyph.PAN,
                            description = "Gezin ve yakınlaştır",
                            isSelected = selectedTool == DrawingTool.PAN,
                            activeBg = activePillBg,
                            activeTint = activeIconTint,
                            inactiveTint = iconPrimary,
                            onClick = {
                                if (selectedTool == DrawingTool.PAN) {
                                    onSelectTool(lastInkTool)
                                } else {
                                    onSelectTool(DrawingTool.PAN)
                                }
                            },
                        )
                        RailDivider(dockBorderColor)
                        // 7. Undo / Redo
                        RailIconButton(
                            glyph = NotebookGlyph.UNDO,
                            description = "Geri al",
                            enabled = canUndo,
                            activeBg = activePillBg,
                            activeTint = activeIconTint,
                            inactiveTint = iconPrimary,
                            disabledTint = iconMuted.copy(alpha = 0.35f),
                            onClick = {
                                onUndo()
                                onInteraction()
                            },
                        )
                        RailIconButton(
                            glyph = NotebookGlyph.REDO,
                            description = "İleri al",
                            enabled = canRedo,
                            activeBg = activePillBg,
                            activeTint = activeIconTint,
                            inactiveTint = iconPrimary,
                            disabledTint = iconMuted.copy(alpha = 0.35f),
                            onClick = {
                                onRedo()
                                onInteraction()
                            },
                        )
                        RailDivider(dockBorderColor)
                        // 8. Word-style side note editor (shown in canvas/PDF mode)
                        if (!isDocumentMode) {
                            RailIconButton(
                                glyph = NotebookGlyph.NOTE_PANEL,
                                description = "Word not defteri",
                                isSelected = isWordNoteOpen,
                                activeBg = activePillBg,
                                activeTint = activeIconTint,
                                inactiveTint = iconPrimary,
                                badgeDotColor = if (hasWordNoteContent && !isWordNoteOpen) accentColor else null,
                                onClick = {
                                    onToggleWordNote()
                                    onInteraction()
                                },
                            )
                        }
                        // 9. Layers
                        RailIconButton(
                            glyph = NotebookGlyph.LAYERS,
                            description = "Katmanlar",
                            isSelected = activeFlyout == FlyoutPanel.LAYERS,
                            activeBg = activePillBg,
                            activeTint = activeIconTint,
                            inactiveTint = iconPrimary,
                            onClick = { onToggleFlyout(FlyoutPanel.LAYERS) },
                        )
                        // 10. Paper template
                        RailIconButton(
                            glyph = NotebookGlyph.PAPER,
                            description = "Kağıt şablonu",
                            isSelected = activeFlyout == FlyoutPanel.PAPER,
                            activeBg = activePillBg,
                            activeTint = activeIconTint,
                            inactiveTint = iconPrimary,
                            onClick = { onToggleFlyout(FlyoutPanel.PAPER) },
                        )
                        RailIconButton(
                            glyph = NotebookGlyph.AI,
                            description = "Yapay zekâ asistanı",
                            activeBg = activePillBg,
                            activeTint = activeIconTint,
                            inactiveTint = iconPrimary,
                            onClick = onOpenAi,
                        )
                        RailDivider(dockBorderColor)
                        // 12. Collapse rail (left arrow at bottom)
                        RailIconButton(
                            glyph = NotebookGlyph.CHEVRON_LEFT,
                            description = "Kalem çubuğunu gizle",
                            isSelected = false,
                            activeBg = activePillBg,
                            activeTint = activeIconTint,
                            inactiveTint = iconMuted,
                            onClick = onCollapseRail,
                        )
                    }
                }
                // Contextual Flyout Popover
                AnimatedVisibility(
                    visible = activeFlyout != FlyoutPanel.NONE,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { -20 }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -20 }),
                ) {
                    Surface(
                        modifier = Modifier
                            .widthIn(min = 216.dp, max = 264.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onInteraction,
                            ),
                        shape = RoundedCornerShape(22.dp),
                        color = dockSurfaceColor,
                        shadowElevation = 12.dp,
                        tonalElevation = 0.dp,
                    ) {
                        Box(
                            modifier = Modifier
                                .border(1.dp, dockBorderColor, RoundedCornerShape(22.dp))
                                .padding(16.dp),
                        ) {
                            AnimatedContent(
                                targetState = activeFlyout,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "flyout_content",
                            ) { panel ->
                                when (panel) {
                                    FlyoutPanel.BRUSH -> BrushFlyoutContent(
                                        selectedTool = if (selectedTool.isInk) selectedTool else lastInkTool,
                                        brushSize = brushSize,
                                        selectedColor = selectedColor.color,
                                        smartShapeEnabled = smartShapeEnabled,
                                        isDark = isDarkChrome,
                                        primaryText = iconPrimary,
                                        mutedText = iconMuted,
                                        accentColor = activeIconTint,
                                        activeBg = activePillBg,
                                        borderColor = dockBorderColor,
                                        onSelectBrush = {
                                            onSelectTool(it)
                                            onInteraction()
                                        },
                                        onBrushSizeChange = {
                                            onBrushSizeChange(it)
                                            onInteraction()
                                        },
                                        onToggleSmartShape = {
                                            onToggleSmartShape()
                                            onInteraction()
                                        },
                                    )
                                    FlyoutPanel.COLOR -> ColorFlyoutContent(
                                        selectedColor = selectedColor,
                                        primaryText = iconPrimary,
                                        mutedText = iconMuted,
                                        borderColor = dockBorderColor,
                                        accentColor = activeIconTint,
                                        onSelectColor = {
                                            onSelectColor(it)
                                            onInteraction()
                                        },
                                        onCustomColorChange = {
                                            onCustomColorChange(it)
                                            onInteraction()
                                        },
                                        onStartEyedropper = {
                                            onStartEyedropper()
                                            onInteraction()
                                        },
                                    )
                                    FlyoutPanel.TEXT -> TextFlyoutContent(
                                        fontSize = textFontSize,
                                        isBold = textBold,
                                        isItalic = textItalic,
                                        hasBackground = textHasBackground,
                                        maxWidth = textMaxWidth,
                                        primaryText = iconPrimary,
                                        mutedText = iconMuted,
                                        accentColor = activeIconTint,
                                        activeBg = activePillBg,
                                        borderColor = dockBorderColor,
                                        onFontSizeChange = {
                                            onTextFontSizeChange(it)
                                            onInteraction()
                                        },
                                        onToggleBold = {
                                            onToggleTextBold()
                                            onInteraction()
                                        },
                                        onToggleItalic = {
                                            onToggleTextItalic()
                                            onInteraction()
                                        },
                                        onToggleBackground = {
                                            onToggleTextBackground()
                                            onInteraction()
                                        },
                                        onMaxWidthChange = {
                                            onTextMaxWidthChange(it)
                                            onInteraction()
                                        },
                                    )
                                    FlyoutPanel.ERASER -> EraserFlyoutContent(
                                        eraserRadius = eraserRadius,
                                        eraserMode = eraserMode,
                                        activeLayerName = layers.getOrNull(activeLayerId)?.name ?: "",
                                        activeLayerHasContent = (elementCountsByLayer[activeLayerId] ?: 0) > 0,
                                        primaryText = iconPrimary,
                                        mutedText = iconMuted,
                                        accentColor = activeIconTint,
                                        activeBg = activePillBg,
                                        onRadiusChange = {
                                            onEraserRadiusChange(it)
                                            onInteraction()
                                        },
                                        onModeChange = {
                                            onEraserModeChange(it)
                                            onInteraction()
                                        },
                                        onClearLayer = {
                                            onClearActiveLayer()
                                            onInteraction()
                                        },
                                    )
                                    FlyoutPanel.SHAPE -> ShapeFlyoutContent(
                                        selectedTool = if (selectedTool.isShape) selectedTool else lastShapeTool,
                                        primaryText = iconPrimary,
                                        accentColor = activeIconTint,
                                        activeBg = activePillBg,
                                        onSelectShape = {
                                            onSelectTool(it)
                                            onInteraction()
                                        },
                                    )
                                    FlyoutPanel.LAYERS -> LayersFlyoutContent(
                                        layers = layers,
                                        activeLayerId = activeLayerId,
                                        counts = elementCountsByLayer,
                                        primaryText = iconPrimary,
                                        mutedText = iconMuted,
                                        accentColor = activeIconTint,
                                        activeBg = activePillBg,
                                        onSelectLayer = {
                                            onSelectLayer(it)
                                            onInteraction()
                                        },
                                        onToggleVisibility = {
                                            onToggleLayerVisibility(it)
                                            onInteraction()
                                        },
                                        onToggleLock = {
                                            onToggleLayerLock(it)
                                            onInteraction()
                                        },
                                    )
                                    FlyoutPanel.PAPER -> PaperFlyoutContent(
                                        currentStyle = paperStyle,
                                        canvasScale = canvasScale,
                                        primaryText = iconPrimary,
                                        mutedText = iconMuted,
                                        accentColor = activeIconTint,
                                        activeBg = activePillBg,
                                        borderColor = dockBorderColor,
                                        onSelectPaper = {
                                            onSelectPaperStyle(it)
                                            onInteraction()
                                        },
                                        onSetZoom = {
                                            onSetZoom(it)
                                            onInteraction()
                                        },
                                        onResetView = {
                                            onResetView()
                                            onInteraction()
                                        },
                                    )
                                    FlyoutPanel.NONE -> Unit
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
private fun TextFlyoutContent(
    fontSize: Float,
    isBold: Boolean,
    isItalic: Boolean,
    hasBackground: Boolean,
    maxWidth: Float,
    primaryText: Color,
    mutedText: Color,
    accentColor: Color,
    activeBg: Color,
    borderColor: Color,
    onFontSizeChange: (Float) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleBackground: () -> Unit,
    onMaxWidthChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Metin Aracı",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = primaryText,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isBold) activeBg else Color.Transparent)
                    .border(1.dp, if (isBold) accentColor else borderColor, RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { onToggleBold() }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "B  Kalın",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isBold) accentColor else primaryText,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isItalic) activeBg else Color.Transparent)
                    .border(1.dp, if (isItalic) accentColor else borderColor, RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { onToggleItalic() }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "I  İtalik",
                    fontSize = 12.sp,
                    fontStyle = FontStyle.Italic,
                    color = if (isItalic) accentColor else primaryText,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Yazı boyutu", style = MaterialTheme.typography.labelMedium, color = mutedText)
                Text(
                    "${fontSize.toInt()} pt",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryText,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(14f, 18f, 24f, 32f).forEach { preset ->
                    val active = kotlin.math.abs(fontSize - preset) < 1f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) activeBg else Color.Transparent)
                            .border(1.dp, if (active) accentColor else borderColor, RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { onFontSizeChange(preset) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            preset.toInt().toString(),
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) accentColor else primaryText,
                        )
                    }
                }
            }
            Slider(
                value = fontSize,
                onValueChange = onFontSizeChange,
                valueRange = 12f..48f,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                ),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val density = LocalDensity.current
            Text("Kutu genişliği", style = MaterialTheme.typography.labelMedium, color = mutedText)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("Dar" to 220.dp, "Orta" to 320.dp, "Geniş" to 440.dp).forEach { (label, dpWidth) ->
                    val w = with(density) { dpWidth.toPx() }
                    val active = kotlin.math.abs(maxWidth - w) < with(density) { 24.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) activeBg else Color.Transparent)
                            .border(1.dp, if (active) accentColor else borderColor, RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { onMaxWidthChange(w) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) accentColor else primaryText,
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onToggleBackground() }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Arka Plan Kutusu", style = MaterialTheme.typography.labelLarge, color = primaryText)
                Text("PDF üzerinde metni öne çıkarır", fontSize = 11.sp, color = mutedText)
            }
            Switch(
                checked = hasBackground,
                onCheckedChange = { onToggleBackground() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = accentColor,
                ),
            )
        }
        Text(
            "Sayfaya dokunarak yeni metin ekle, mevcut kutuyu sürükleyerek taşı veya dokunup düzenle.",
            fontSize = 11.sp,
            color = mutedText,
            lineHeight = 14.sp,
        )
    }
}
@Composable
private fun BrushFlyoutContent(
    selectedTool: DrawingTool,
    brushSize: Float,
    selectedColor: Color,
    smartShapeEnabled: Boolean,
    isDark: Boolean,
    primaryText: Color,
    mutedText: Color,
    accentColor: Color,
    activeBg: Color,
    borderColor: Color,
    onSelectBrush: (DrawingTool) -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onToggleSmartShape: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            "Kalem ve Uç",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = primaryText,
        )
        // Brush types row
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                DrawingTool.PEN,
                DrawingTool.FINELINER,
                DrawingTool.PENCIL,
                DrawingTool.MARKER,
                DrawingTool.HIGHLIGHTER,
            ).chunked(3).forEach { tools ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tools.forEach { tool ->
                        val isSelected = tool == selectedTool
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) activeBg else Color.Transparent)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) accentColor.copy(alpha = 0.5f) else borderColor,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable(role = Role.Button) { onSelectBrush(tool) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            NotebookIcon(
                                glyph = tool.toGlyph(),
                                tint = if (isSelected) accentColor else primaryText,
                                size = 18.dp,
                            )
                            Text(
                                text = when (tool) {
                                    DrawingTool.PEN -> "Dolma"
                                    DrawingTool.FINELINER -> "Teknik"
                                    DrawingTool.PENCIL -> "Kurşun"
                                    DrawingTool.MARKER -> "Keçeli"
                                    DrawingTool.HIGHLIGHTER -> "Vurgu"
                                    else -> tool.label
                                },
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) accentColor else mutedText,
                                maxLines = 1,
                            )
                        }
                    }
                    repeat(3 - tools.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        // Live stroke preview curve
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isDark) Color(0xFF14171F) else Color(0xFFF8FAFC))
                .border(1.dp, borderColor, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                val path = Path().apply {
                    moveTo(0f, size.height * 0.65f)
                    cubicTo(
                        size.width * 0.3f,
                        size.height * 0.15f,
                        size.width * 0.7f,
                        size.height * 0.90f,
                        size.width,
                        size.height * 0.35f,
                    )
                }
                val previewAlpha = when (selectedTool) {
                    DrawingTool.HIGHLIGHTER -> 0.35f
                    DrawingTool.PENCIL -> 0.62f
                    else -> 1f
                }
                val previewWidth = when (selectedTool) {
                    DrawingTool.FINELINER -> minOf(brushSize, 2.2f)
                    else -> brushSize
                }
                drawPath(
                    path = path,
                    color = selectedColor.copy(alpha = previewAlpha),
                    style = Stroke(
                        width = previewWidth.coerceIn(1.5f, 22f),
                        cap = if (selectedTool == DrawingTool.HIGHLIGHTER) StrokeCap.Square else StrokeCap.Round,
                    ),
                )
            }
        }
        // Thickness presets + fine slider
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Kalınlık", style = MaterialTheme.typography.labelMedium, color = mutedText)
                Text(
                    "${brushSize.toInt()} px",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryText,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf(2f, 4f, 7f, 12f, 20f).forEach { preset ->
                    val active = kotlin.math.abs(brushSize - preset) < 0.8f
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (active) activeBg else Color.Transparent)
                            .border(
                                1.dp,
                                if (active) accentColor else borderColor,
                                CircleShape,
                            )
                            .clickable(role = Role.Button) { onBrushSizeChange(preset) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size((preset * 0.75f).coerceIn(4f, 16f).dp)
                                .clip(CircleShape)
                                .background(if (active) accentColor else primaryText),
                        )
                    }
                }
            }
            Slider(
                value = brushSize,
                onValueChange = onBrushSizeChange,
                valueRange = 1f..28f,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                ),
            )
        }
        // Smart shape toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onToggleSmartShape() }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                NotebookIcon(NotebookGlyph.SMART_SHAPE, tint = accentColor, size = 18.dp)
                Column {
                    Text(
                        "Akıllı Şekil",
                        style = MaterialTheme.typography.labelLarge,
                        color = primaryText,
                    )
                    Text(
                        "Çizim sonunda ucu 1 sn tut",
                        fontSize = 11.sp,
                        color = mutedText,
                    )
                }
            }
            Switch(
                checked = smartShapeEnabled,
                onCheckedChange = { onToggleSmartShape() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = accentColor,
                ),
            )
        }
    }
}
@Composable
private fun ColorFlyoutContent(
    selectedColor: InkColorOption,
    primaryText: Color,
    mutedText: Color,
    borderColor: Color,
    accentColor: Color,
    onSelectColor: (InkColorOption) -> Unit,
    onCustomColorChange: (InkColorOption) -> Unit,
    onStartEyedropper: () -> Unit,
) {
    var hexInput by remember { mutableStateOf(selectedColor.color.toHexString()) }
    LaunchedEffect(selectedColor) { hexInput = selectedColor.color.toHexString() }
    Column(
        modifier = Modifier.heightIn(max = 640.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Renk Paleti",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = primaryText,
            )
            Text(
                selectedColor.name,
                style = MaterialTheme.typography.labelSmall,
                color = mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        inkColors.chunked(4).forEach { rowColors ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                rowColors.forEach { option ->
                    val isSelected = option == selectedColor
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = if (isSelected) accentColor else Color.Transparent,
                                shape = CircleShape,
                            )
                            .clickable(role = Role.Button) { onSelectColor(option) }
                            .semantics {
                                contentDescription = option.name
                                selected = isSelected
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 28.dp else 30.dp)
                                .clip(CircleShape)
                                .background(option.color)
                                .border(1.dp, borderColor, CircleShape),
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = hexInput,
            onValueChange = { entered ->
                hexInput = entered.filter { it == '#' || it.digitToIntOrNull(16) != null }.take(7)
                parseHexColor(hexInput)?.let { color ->
                    onCustomColorChange(InkColorOption(color.toHexString(), color))
                }
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("HEX renk kodu") },
            singleLine = true,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf(
                "Kırmızı" to selectedColor.color.red,
                "Yeşil" to selectedColor.color.green,
                "Mavi" to selectedColor.color.blue,
            ).forEachIndexed { channel, (label, value) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, modifier = Modifier.width(48.dp), fontSize = 11.sp, color = mutedText)
                    Slider(
                        modifier = Modifier.weight(1f),
                        value = value * 255f,
                        onValueChange = { channelValue ->
                            val normalized = channelValue / 255f
                            val color = when (channel) {
                                0 -> selectedColor.color.copy(red = normalized)
                                1 -> selectedColor.color.copy(green = normalized)
                                else -> selectedColor.color.copy(blue = normalized)
                            }
                            onCustomColorChange(InkColorOption(color.toHexString(), color))
                        },
                        valueRange = 0f..255f,
                        steps = 254,
                        colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor),
                    )
                    Text(value.times(255f).toInt().toString(), modifier = Modifier.width(28.dp), fontSize = 10.sp, color = mutedText)
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onStartEyedropper),
            shape = RoundedCornerShape(12.dp),
            color = accentColor.copy(alpha = 0.09f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                NotebookIcon(NotebookGlyph.EYEDROPPER, tint = accentColor, size = 18.dp)
                Text("Tuvalden renk al", fontSize = 13.sp, color = primaryText)
            }
        }
    }
}
@Composable
private fun EraserFlyoutContent(
    eraserRadius: Float,
    eraserMode: EraserMode,
    activeLayerName: String,
    activeLayerHasContent: Boolean,
    primaryText: Color,
    mutedText: Color,
    accentColor: Color,
    activeBg: Color,
    onRadiusChange: (Float) -> Unit,
    onModeChange: (EraserMode) -> Unit,
    onClearLayer: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Silgi Seçenekleri",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = primaryText,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EraserMode.entries.forEach { mode ->
                val active = eraserMode == mode
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) activeBg else Color.Transparent)
                        .border(1.dp, if (active) accentColor else mutedText.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { onModeChange(mode) }
                        .padding(horizontal = 9.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        "${mode.label} silgisi",
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) accentColor else primaryText,
                    )
                    Text(mode.description, fontSize = 10.sp, color = mutedText, lineHeight = 13.sp)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Uç çapı", style = MaterialTheme.typography.labelMedium, color = mutedText)
            Text(
                "${(eraserRadius * 2f).toInt()} px",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = primaryText,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("İnce" to 16f, "Orta" to 32f, "Geniş" to 56f).forEach { (label, rad) ->
                val active = kotlin.math.abs(eraserRadius - rad) < 4f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) activeBg else Color.Transparent)
                        .border(
                            1.dp,
                            if (active) accentColor else mutedText.copy(alpha = 0.25f),
                            RoundedCornerShape(10.dp),
                        )
                        .clickable(role = Role.Button) { onRadiusChange(rad) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) accentColor else primaryText,
                    )
                }
            }
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = activeLayerHasContent, role = Role.Button) {
                    onClearLayer()
                },
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFD92D20).copy(alpha = if (activeLayerHasContent) 0.12f else 0.05f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NotebookIcon(
                    NotebookGlyph.TRASH,
                    tint = Color(0xFFD92D20).copy(alpha = if (activeLayerHasContent) 1f else 0.4f),
                    size = 18.dp,
                )
                Column {
                    Text(
                        "Katmanı Temizle",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFD92D20).copy(alpha = if (activeLayerHasContent) 1f else 0.4f),
                    )
                    Text(
                        activeLayerName,
                        fontSize = 11.sp,
                        color = mutedText,
                    )
                }
            }
        }
    }
}
@Composable
private fun ShapeFlyoutContent(
    selectedTool: DrawingTool,
    primaryText: Color,
    accentColor: Color,
    activeBg: Color,
    onSelectShape: (DrawingTool) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Vektör Şekiller",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = primaryText,
        )
        Column(
            modifier = Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            listOf(
                DrawingTool.LINE,
                DrawingTool.ARROW,
                DrawingTool.RECTANGLE,
                DrawingTool.ELLIPSE,
                DrawingTool.TRIANGLE,
                DrawingTool.DIAMOND,
                DrawingTool.PENTAGON,
                DrawingTool.HEXAGON,
                DrawingTool.PARALLELOGRAM,
                DrawingTool.TRAPEZOID,
                DrawingTool.STAR,
            ).forEach { tool ->
                val isSelected = tool == selectedTool
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) activeBg else Color.Transparent)
                        .clickable(role = Role.Button) { onSelectShape(tool) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NotebookIcon(
                        glyph = tool.toGlyph(),
                        tint = if (isSelected) accentColor else primaryText,
                        size = 18.dp,
                    )
                    Text(
                        tool.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) accentColor else primaryText,
                    )
                }
            }
        }
    }
}
@Composable
private fun LayersFlyoutContent(
    layers: List<CanvasLayer>,
    activeLayerId: Int,
    counts: Map<Int, Int>,
    primaryText: Color,
    mutedText: Color,
    accentColor: Color,
    activeBg: Color,
    onSelectLayer: (Int) -> Unit,
    onToggleVisibility: (Int) -> Unit,
    onToggleLock: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Katmanlar",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = primaryText,
        )
        layers.forEach { layer ->
            val isActive = layer.id == activeLayerId
            val itemCount = counts[layer.id] ?: 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isActive) activeBg else Color.Transparent)
                    .clickable(role = Role.Button) { onSelectLayer(layer.id) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isActive) accentColor else mutedText.copy(alpha = 0.35f)),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        layer.name,
                        fontSize = 13.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isActive) accentColor else primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "$itemCount öğe",
                        fontSize = 11.sp,
                        color = mutedText,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onToggleVisibility(layer.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    NotebookIcon(
                        glyph = if (layer.isVisible) NotebookGlyph.EYE_ON else NotebookGlyph.EYE_OFF,
                        tint = if (layer.isVisible) primaryText else mutedText,
                        size = 17.dp,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onToggleLock(layer.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    NotebookIcon(
                        glyph = if (layer.isLocked) NotebookGlyph.LOCK_ON else NotebookGlyph.LOCK_OFF,
                        tint = if (layer.isLocked) accentColor else mutedText,
                        size = 16.dp,
                    )
                }
            }
        }
    }
}
@Composable
private fun PaperFlyoutContent(
    currentStyle: PaperStyle,
    canvasScale: Float,
    primaryText: Color,
    mutedText: Color,
    accentColor: Color,
    activeBg: Color,
    borderColor: Color,
    onSelectPaper: (PaperStyle) -> Unit,
    onSetZoom: (Float) -> Unit,
    onResetView: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Kağıt ve Görünüm",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = primaryText,
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PaperStyle.entries.forEach { style ->
                val isSelected = style == currentStyle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) activeBg else Color.Transparent)
                        .clickable(role = Role.Button) { onSelectPaper(style) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(style.backgroundColor)
                            .border(1.dp, borderColor, RoundedCornerShape(6.dp)),
                    )
                    Text(
                        style.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) accentColor else primaryText,
                    )
                }
            }
        }
        RailDivider(borderColor)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Yakınlaştırma", style = MaterialTheme.typography.labelMedium, color = mutedText)
            Text(
                "${(canvasScale * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = primaryText,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(0.75f, 1f, 1.25f).forEach { z ->
                val active = kotlin.math.abs(canvasScale - z) < 0.05f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) activeBg else Color.Transparent)
                        .border(1.dp, if (active) accentColor else borderColor, RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { onSetZoom(z) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${(z * 100).toInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (active) accentColor else primaryText,
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                .clickable(role = Role.Button) { onResetView() }
                .padding(vertical = 8.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            NotebookIcon(NotebookGlyph.RESET_ZOOM, tint = primaryText, size = 15.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                "Merkeze Sıfırla",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = primaryText,
            )
        }
    }
}
@Composable
private fun RailIconButton(
    glyph: NotebookGlyph,
    description: String,
    onClick: () -> Unit,
    isSelected: Boolean = false,
    enabled: Boolean = true,
    activeBg: Color,
    activeTint: Color,
    inactiveTint: Color,
    disabledTint: Color = inactiveTint.copy(alpha = 0.35f),
    badgeDotColor: Color? = null,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) activeBg else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = description
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        NotebookIcon(
            glyph = glyph,
            tint = when {
                !enabled -> disabledTint
                isSelected -> activeTint
                else -> inactiveTint
            },
            size = 20.dp,
        )
        if (badgeDotColor != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(badgeDotColor),
            )
        }
    }
}
@Composable
private fun RailDivider(color: Color) {
    Box(
        modifier = Modifier
            .padding(vertical = 3.dp)
            .width(26.dp)
            .height(1.dp)
            .background(color),
    )
}
