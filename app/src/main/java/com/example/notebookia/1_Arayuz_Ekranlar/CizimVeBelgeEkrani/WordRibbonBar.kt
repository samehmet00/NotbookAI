package com.example.notebookia._1_Arayuz_Ekranlar.CizimVeBelgeEkrani
import com.example.notebookia._1_Arayuz_Ekranlar.AyarlarEkrani.*
import com.example.notebookia._1_Arayuz_Ekranlar.Tema.*
import com.example.notebookia._1_Arayuz_Ekranlar.YapayZekaPaneli.*
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import com.example.notebookia._3_Yapay_Zeka_Sistemi.*
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
private val WordBlue = Color(0xFF185ABD)
private val WordBlueTint = Color(0xFFEBF2FC)
private val RibbonBg = Color(0xFFF6F8FB)
private val RibbonBorder = Color(0xFFE1E6EE)
private val RibbonTextPrimary = Color(0xFF1E293B)
private val RibbonTextMuted = Color(0xFF64748B)
@Composable
internal fun WordRibbonBar(
    isDirty: Boolean,
    isSaving: Boolean,
    noteLoaded: Boolean,
    selectedTab: WordRibbonTab,
    isRibbonCollapsed: Boolean,
    wordStyle: WordDocumentStyle,
    paperStyle: PaperStyle,
    selectedTool: DrawingTool,
    selectedInkColor: InkColorOption,
    brushSize: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    isReadOnlyMode: Boolean,
    canConvertNoteToPdf: Boolean,
    isAiConfigured: Boolean,
    showFindReplace: Boolean,
    findQuery: String,
    replaceQuery: String,
    matchCount: Int,
    activeMatchNumber: Int,
    wordCount: Int,
    charCount: Int,
    lineCount: Int,
    pageCount: Int,
    documentDateText: String,
    onBack: (() -> Unit)?,
    onEditTitle: () -> Unit,
    onSaveNote: () -> Unit,
    onExportPdf: () -> Unit,
    onConvertNoteToPdf: () -> Unit,
    onOpenAi: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSelectTab: (WordRibbonTab) -> Unit,
    onToggleCollapse: () -> Unit,
    onSwitchToTextMode: () -> Unit,
    onSelectDrawingTool: (DrawingTool) -> Unit,
    onSelectInkColor: (InkColorOption) -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onStyleChange: (WordDocumentStyle) -> Unit,
    onApplyPreset: (String) -> Unit,
    onInsertSnippet: (String) -> Unit,
    onInsertTable: () -> Unit,
    onInsertDateTime: () -> Unit,
    onInsertPageBreak: () -> Unit,
    onInsertFloatingTextBox: () -> Unit,
    onCopyDocumentText: () -> Unit,
    onSelectPaperStyle: (PaperStyle) -> Unit,
    onToggleReadOnly: () -> Unit,
    onToggleFindReplace: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onReplaceQueryChange: (String) -> Unit,
    onFindNext: () -> Unit,
    onReplaceCurrent: () -> Unit,
    onReplaceAll: () -> Unit,
) {
    var showSaveMenu by remember { mutableStateOf(false) }
    var showColorMenu by remember { mutableStateOf(false) }
    Surface(
        color = Color.White,
        shadowElevation = 3.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Word Üst Sekme Çubuğu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (onBack != null) {
                    TopActionChip(
                        onClick = onBack,
                        contentDescription = "Geri dön",
                    ) {
                        Text(
                            text = "‹",
                            color = RibbonTextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WordRibbonTab.entries.forEach { tab ->
                        val active = tab == selectedTab && !isRibbonCollapsed
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) WordBlueTint.copy(alpha = 0.65f) else Color.Transparent)
                                .clickable(role = Role.Tab) { onSelectTab(tab) }
                                .padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = tab.label,
                                color = if (active) WordBlue else RibbonTextPrimary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .width(26.dp)
                                    .height(2.5.dp)
                                    .background(
                                        color = if (active) WordBlue else Color.Transparent,
                                        shape = RoundedCornerShape(2.dp),
                                    ),
                            )
                        }
                    }
                }
                // AI Asistan Hızlı Düğmesi
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onOpenAi),
                    shape = RoundedCornerShape(8.dp),
                    color = if (isAiConfigured) WordBlueTint else Color(0xFFF1F5F9),
                    border = BorderStroke(
                        1.dp,
                        if (isAiConfigured) WordBlue.copy(alpha = 0.35f) else RibbonBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        NotebookIcon(
                            NotebookGlyph.AI,
                            tint = if (isAiConfigured) WordBlue else RibbonTextPrimary,
                            size = 14.dp,
                        )
                        Text(
                            text = "AI",
                            color = if (isAiConfigured) WordBlue else RibbonTextPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                TopActionChip(
                    onClick = onUndo,
                    enabled = canUndo,
                    contentDescription = "Geri al",
                ) {
                    Text(
                        text = "↶",
                        color = RibbonTextPrimary.copy(alpha = if (canUndo) 1f else 0.30f),
                        fontSize = 16.sp,
                    )
                }
                TopActionChip(
                    onClick = onRedo,
                    enabled = canRedo,
                    contentDescription = "İleri al",
                ) {
                    Text(
                        text = "↷",
                        color = RibbonTextPrimary.copy(alpha = if (canRedo) 1f else 0.30f),
                        fontSize = 16.sp,
                    )
                }
                // Kaydet / PDF Dışa Aktar menüsü
                Box {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                enabled = noteLoaded && !isSaving,
                                role = Role.Button,
                                onClick = { showSaveMenu = true },
                            ),
                        shape = RoundedCornerShape(8.dp),
                        color = WordBlue,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isDirty) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFDE047)),
                                )
                            }
                            Text(
                                text = if (isSaving) "Kaydediliyor" else "Kaydet ▾",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showSaveMenu,
                        onDismissRequest = { showSaveMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Çalışmayı kaydet") },
                            onClick = {
                                showSaveMenu = false
                                onSaveNote()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("PDF olarak dışa aktar") },
                            onClick = {
                                showSaveMenu = false
                                onExportPdf()
                            },
                        )
                        if (!isReadOnlyMode && canConvertNoteToPdf) {
                            DropdownMenuItem(
                                text = { Text("PDF'e dönüştür ve notu sil") },
                                onClick = {
                                    showSaveMenu = false
                                    onConvertNoteToPdf()
                                },
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Belge adını düzenle") },
                            onClick = {
                                showSaveMenu = false
                                onEditTitle()
                            },
                        )
                    }
                }
                TopActionChip(
                    onClick = onToggleCollapse,
                    contentDescription = if (isRibbonCollapsed) "Şeridi aç" else "Şeridi daralt",
                ) {
                    Text(
                        text = if (isRibbonCollapsed) "⌄" else "⌃",
                        color = RibbonTextMuted,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            HorizontalDivider(color = RibbonBorder, thickness = 1.dp)
            Text(
                text = "Oluşturulma · $documentDateText",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                color = RibbonTextMuted,
                fontSize = 10.sp,
                maxLines = 1,
            )
            // 2. Aktif Sekme Komut Şeridi
            AnimatedVisibility(
                visible = !isRibbonCollapsed,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RibbonBg)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (selectedTool != DrawingTool.TEXT) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button, onClick = onSwitchToTextMode),
                                shape = RoundedCornerShape(8.dp),
                                color = WordBlue,
                            ) {
                                Text(
                                    text = "Yazıya dön",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            RibbonGroupDivider()
                        } else if (isReadOnlyMode) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button, onClick = onToggleReadOnly),
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFEF3C7),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = "Okuma modu · Düzenle",
                                    color = Color(0xFF92400E),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            RibbonGroupDivider()
                        }
                        when (selectedTab) {
                            WordRibbonTab.HOME -> {
                                RibbonChip("Normal", active = !wordStyle.bold && wordStyle.fontSizeSp <= 17f) {
                                    onApplyPreset("normal")
                                }
                                RibbonChip("Başlık 1", active = wordStyle.bold && wordStyle.fontSizeSp >= 22f) {
                                    onApplyPreset("h1")
                                }
                                RibbonChip("Başlık 2", active = wordStyle.bold && wordStyle.fontSizeSp in 18f..21f) {
                                    onApplyPreset("h2")
                                }
                                RibbonGroupDivider()
                                RibbonButton(
                                    label = wordStyle.fontFamily.label,
                                    active = wordStyle.fontFamily != DocFontFamily.SANS,
                                    fontFamily = when (wordStyle.fontFamily) {
                                        DocFontFamily.SANS -> FontFamily.SansSerif
                                        DocFontFamily.SERIF -> FontFamily.Serif
                                        DocFontFamily.MONO -> FontFamily.Monospace
                                    },
                                ) {
                                    val entries = DocFontFamily.entries
                                    val next = entries[(entries.indexOf(wordStyle.fontFamily) + 1) % entries.size]
                                    onStyleChange(wordStyle.copy(fontFamily = next))
                                }
                                RibbonButton(label = "A−") {
                                    onStyleChange(
                                        wordStyle.copy(fontSizeSp = (wordStyle.fontSizeSp - 2f).coerceAtLeast(11f)),
                                    )
                                }
                                Text(
                                    text = "${wordStyle.fontSizeSp.toInt()}",
                                    color = RibbonTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 2.dp),
                                )
                                RibbonButton(label = "A+") {
                                    onStyleChange(
                                        wordStyle.copy(fontSizeSp = (wordStyle.fontSizeSp + 2f).coerceAtMost(36f)),
                                    )
                                }
                                RibbonButton(
                                    label = "B",
                                    active = wordStyle.bold,
                                    fontWeight = FontWeight.Bold,
                                ) {
                                    onStyleChange(wordStyle.copy(bold = !wordStyle.bold))
                                }
                                RibbonButton(
                                    label = "I",
                                    active = wordStyle.italic,
                                    fontStyle = FontStyle.Italic,
                                ) {
                                    onStyleChange(wordStyle.copy(italic = !wordStyle.italic))
                                }
                                RibbonButton(
                                    label = "U",
                                    active = wordStyle.underline,
                                    textDecoration = TextDecoration.Underline,
                                ) {
                                    onStyleChange(wordStyle.copy(underline = !wordStyle.underline))
                                }
                                Box {
                                    val displayTextColor = effectiveWordTextColor(wordStyle, paperStyle)
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White)
                                            .border(1.dp, RibbonBorder, RoundedCornerShape(8.dp))
                                            .clickable(role = Role.Button) { showColorMenu = true }
                                            .padding(horizontal = 9.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = "A",
                                            color = RibbonTextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(14.dp)
                                                .height(3.dp)
                                                .background(displayTextColor, RoundedCornerShape(2.dp)),
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showColorMenu,
                                        onDismissRequest = { showColorMenu = false },
                                    ) {
                                        inkColors.chunked(4).forEach { rowColors ->
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                rowColors.forEach { opt ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(opt.color)
                                                            .border(1.dp, RibbonBorder, CircleShape)
                                                            .clickable {
                                                                onStyleChange(wordStyle.copy(textColorArgb = opt.color.toArgb()))
                                                                showColorMenu = false
                                                            },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                RibbonGroupDivider()
                                DocAlign.entries.forEach { align ->
                                    val active = wordStyle.align == align
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (active) WordBlueTint else Color.White)
                                            .border(
                                                1.dp,
                                                if (active) WordBlue.copy(alpha = 0.45f) else RibbonBorder,
                                                RoundedCornerShape(8.dp),
                                            )
                                            .clickable(role = Role.Button) {
                                                onStyleChange(wordStyle.copy(align = align))
                                            }
                                            .padding(horizontal = 8.dp, vertical = 7.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AlignGlyph(
                                            align = align,
                                            tint = if (active) WordBlue else RibbonTextPrimary,
                                        )
                                    }
                                }
                                RibbonChip(
                                    label = "↕ ${String.format(Locale.US, "%.2f", wordStyle.lineSpacingMultiplier)}×",
                                    active = wordStyle.lineSpacingMultiplier > 1.5f,
                                ) {
                                    val next = when {
                                        wordStyle.lineSpacingMultiplier < 1.3f -> 1.45f
                                        wordStyle.lineSpacingMultiplier < 1.65f -> 1.8f
                                        else -> 1.15f
                                    }
                                    onStyleChange(wordStyle.copy(lineSpacingMultiplier = next))
                                }
                                RibbonChip("• Liste") { onInsertSnippet("• ") }
                                RibbonChip("☐ Görev") { onInsertSnippet("☐ ") }
                                RibbonGroupDivider()
                                RibbonChip("Bul", active = showFindReplace, onClick = onToggleFindReplace)
                                RibbonChip("Kopyala", onClick = onCopyDocumentText)
                            }
                            WordRibbonTab.INSERT -> {
                                RibbonChip("⊞ Tablo ekle", onClick = onInsertTable)
                                RibbonChip("📅 Tarih ve saat…", onClick = onInsertDateTime)
                                RibbonChip("📄 Yeni sayfa", onClick = onInsertPageBreak)
                                RibbonChip("Metin kutusu", onClick = onInsertFloatingTextBox)
                                RibbonGroupDivider()
                                RibbonChip("• Madde işareti") { onInsertSnippet("• ") }
                                RibbonChip("1. Numaralı liste") { onInsertSnippet("1. ") }
                                RibbonChip("☐ Onay kutusu") { onInsertSnippet("☐ ") }
                                RibbonGroupDivider()
                                RibbonChip("✎ İmza satırı") {
                                    onInsertSnippet("\n\n_________________________________\nİmza / Tarih\n")
                                }
                                RibbonChip("── Yatay çizgi") {
                                    onInsertSnippet("\n────────────────────────────────\n")
                                }
                            }
                            WordRibbonTab.LAYOUT -> {
                                PaperStyle.entries.forEach { style ->
                                    val active = style == paperStyle
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (active) WordBlueTint else Color.White)
                                            .border(
                                                1.dp,
                                                if (active) WordBlue.copy(alpha = 0.45f) else RibbonBorder,
                                                RoundedCornerShape(8.dp),
                                            )
                                            .clickable(role = Role.Button) { onSelectPaperStyle(style) }
                                            .padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(style.backgroundColor)
                                                .border(1.dp, RibbonBorder, RoundedCornerShape(3.dp)),
                                        )
                                        Text(
                                            text = style.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active) WordBlue else RibbonTextPrimary,
                                        )
                                    }
                                }
                                RibbonGroupDivider()
                                DocMargin.entries.forEach { margin ->
                                    RibbonChip(
                                        label = "Kenar: ${margin.label}",
                                        active = wordStyle.margin == margin,
                                    ) {
                                        onStyleChange(wordStyle.copy(margin = margin))
                                    }
                                }
                                RibbonChip(
                                    label = "Üst/Alt bilgi",
                                    active = wordStyle.showHeaderFooter,
                                ) {
                                    onStyleChange(wordStyle.copy(showHeaderFooter = !wordStyle.showHeaderFooter))
                                }
                            }
                            WordRibbonTab.DRAW -> {
                                listOf(
                                    DrawingTool.PEN,
                                    DrawingTool.FINELINER,
                                    DrawingTool.PENCIL,
                                    DrawingTool.MARKER,
                                    DrawingTool.HIGHLIGHTER,
                                ).forEach { tool ->
                                    RibbonChip(
                                        label = tool.label,
                                        active = selectedTool == tool,
                                    ) { onSelectDrawingTool(tool) }
                                }
                                RibbonGroupDivider()
                                Text("Renk", color = RibbonTextMuted, fontSize = 11.sp)
                                inkColors.take(8).forEach { option ->
                                    val isSelectedColor = selectedInkColor == option
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(option.color)
                                            .border(
                                                width = if (isSelectedColor) 2.dp else 1.dp,
                                                color = if (isSelectedColor) WordBlue else RibbonBorder,
                                                shape = CircleShape,
                                            )
                                            .clickable { onSelectInkColor(option) }
                                            .semantics {
                                                contentDescription = "Kalem rengi ${option.name}"
                                                selected = isSelectedColor
                                            },
                                    )
                                }
                                RibbonGroupDivider()
                                Text("Uç", color = RibbonTextMuted, fontSize = 11.sp)
                                RibbonChip("−") { onBrushSizeChange((brushSize - 1f).coerceAtLeast(1f)) }
                                Text(
                                    "${brushSize.toInt()} px",
                                    color = RibbonTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                RibbonChip("+") { onBrushSizeChange((brushSize + 1f).coerceAtMost(24f)) }
                                RibbonGroupDivider()
                                RibbonChip(
                                    label = "Silgi",
                                    active = selectedTool == DrawingTool.ERASER,
                                ) { onSelectDrawingTool(DrawingTool.ERASER) }
                            }
                            WordRibbonTab.REVIEW -> {
                                val readingMins = ((wordCount + 179) / 180).coerceAtLeast(if (wordCount > 0) 1 else 0)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, RibbonBorder),
                                ) {
                                    Text(
                                        text = "$pageCount sayfa · $wordCount kelime · $charCount karakter · $lineCount satır" +
                                            if (readingMins > 0) " · ~$readingMins dk" else "",
                                        color = RibbonTextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                RibbonGroupDivider()
                                RibbonChip("✨ AI Asistan", active = isAiConfigured, onClick = onOpenAi)
                                RibbonChip(
                                    label = "Bul ve Değiştir",
                                    active = showFindReplace,
                                    onClick = onToggleFindReplace,
                                )
                                RibbonChip(
                                    label = if (isReadOnlyMode) "Okuma modu: Açık" else "Okuma modu",
                                    active = isReadOnlyMode,
                                    onClick = onToggleReadOnly,
                                )
                                RibbonChip("PDF dışa aktar", onClick = onExportPdf)
                            }
                        }
                    }
                    HorizontalDivider(color = RibbonBorder, thickness = 1.dp)
                }
            }
            // 3. Bul ve Değiştir Alt Çubuğu
            AnimatedVisibility(
                visible = showFindReplace,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CompactFindField(
                            value = findQuery,
                            onValueChange = onFindQueryChange,
                            placeholder = "Belgede ara…",
                            modifier = Modifier.widthIn(min = 130.dp, max = 180.dp),
                        )
                        Text(
                            text = if (findQuery.isEmpty()) "0" else if (matchCount == 0) "0/0" else "$activeMatchNumber/$matchCount",
                            color = if (matchCount > 0) WordBlue else RibbonTextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        RibbonChip("Sonraki", onClick = onFindNext)
                        CompactFindField(
                            value = replaceQuery,
                            onValueChange = onReplaceQueryChange,
                            placeholder = "Yeni metin…",
                            modifier = Modifier.widthIn(min = 120.dp, max = 160.dp),
                        )
                        RibbonChip("Değiştir", onClick = onReplaceCurrent)
                        RibbonChip("Tümü", onClick = onReplaceAll)
                        RibbonChip("Kapat", onClick = onToggleFindReplace)
                    }
                    HorizontalDivider(color = RibbonBorder, thickness = 1.dp)
                }
            }
        }
    }
}
@Composable
private fun TopActionChip(
    onClick: () -> Unit,
    contentDescription: String,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFF1F5F9))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
@Composable
private fun RibbonButton(
    label: String,
    active: Boolean = false,
    fontWeight: FontWeight = FontWeight.Medium,
    fontStyle: FontStyle = FontStyle.Normal,
    fontFamily: FontFamily = FontFamily.Default,
    textDecoration: TextDecoration? = null,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (active) WordBlueTint else Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) WordBlue.copy(alpha = 0.45f) else RibbonBorder,
        ),
    ) {
        Text(
            text = label,
            color = if (active) WordBlue else RibbonTextPrimary,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else fontWeight,
            fontStyle = fontStyle,
            fontFamily = fontFamily,
            textDecoration = textDecoration,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}
@Composable
private fun RibbonChip(
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (active) WordBlueTint else Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) WordBlue.copy(alpha = 0.45f) else RibbonBorder,
        ),
    ) {
        Text(
            text = label,
            color = if (active) WordBlue else RibbonTextPrimary,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}
@Composable
private fun RibbonGroupDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .width(1.dp)
            .height(22.dp)
            .background(RibbonBorder),
    )
}
@Composable
private fun AlignGlyph(align: DocAlign, tint: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.6.dp.toPx()
        val ys = listOf(h * 0.22f, h * 0.50f, h * 0.78f)
        val widths = listOf(0.88f, 0.58f, 0.78f)
        ys.forEachIndexed { idx, y ->
            val len = w * widths[idx]
            val startX = when (align) {
                DocAlign.LEFT -> w * 0.06f
                DocAlign.CENTER -> (w - len) / 2f
                DocAlign.RIGHT -> w * 0.94f - len
            }
            drawLine(
                color = tint,
                start = Offset(startX, y),
                end = Offset(startX + len, y),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }
    }
}
@Composable
private fun CompactFindField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = RibbonBg,
        border = BorderStroke(1.dp, RibbonBorder),
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            if (value.isEmpty()) {
                Text(placeholder, color = RibbonTextMuted, fontSize = 12.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = RibbonTextPrimary, fontSize = 12.sp),
                cursorBrush = SolidColor(WordBlue),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
