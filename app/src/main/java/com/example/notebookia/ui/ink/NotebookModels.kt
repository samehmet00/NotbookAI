package com.example.notebookia.ui.ink

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.ink.strokes.Stroke as InkStroke
import kotlin.math.roundToInt

internal fun Color.toHexString(): String =
    "#" + listOf(red, green, blue).joinToString("") { component ->
        (component.coerceIn(0f, 1f) * 255f).roundToInt().toString(16).padStart(2, '0').uppercase()
    }

internal fun parseHexColor(value: String): Color? {
    val digits = value.trim().removePrefix("#")
    if (digits.length != 6 || digits.any { it.digitToIntOrNull(16) == null }) return null
    val rgb = digits.toLongOrNull(16) ?: return null
    return Color(0xFF000000 or rgb)
}

internal data class InkColorOption(
    val name: String,
    val color: Color,
)

internal val inkColors = listOf(
    InkColorOption("Mürekkep Siyahı", Color(0xFF17191E)),
    InkColorOption("Koyu Grafit", Color(0xFF475467)),
    InkColorOption("Açık Gri", Color(0xFF98A2B3)),
    InkColorOption("Kraliyet Mavisi", Color(0xFF155EEF)),
    InkColorOption("Kobalt", Color(0xFF0070F3)),
    InkColorOption("Turkuaz", Color(0xFF0E9384)),
    InkColorOption("Zümrüt", Color(0xFF079455)),
    InkColorOption("Fıstık", Color(0xFF669F2A)),
    InkColorOption("Altın Sarı", Color(0xFFEAAA08)),
    InkColorOption("Turuncu", Color(0xFFEF6820)),
    InkColorOption("Mercan Kırmızı", Color(0xFFD92D20)),
    InkColorOption("Gül Kurusu", Color(0xFFDD2590)),
    InkColorOption("Mor", Color(0xFF7A5AF8)),
    InkColorOption("İndigo", Color(0xFF444CE7)),
    InkColorOption("Kahverengi", Color(0xFF7A4E2D)),
    InkColorOption("Buz Beyazı", Color(0xFFF8FAFC)),
)

internal enum class DrawingTool(
    val label: String,
    val isInk: Boolean,
    val isShape: Boolean,
) {
    PEN("Dolma Kalem", isInk = true, isShape = false),
    FINELINER("Teknik Kalem", isInk = true, isShape = false),
    PENCIL("Kurşun Kalem", isInk = true, isShape = false),
    MARKER("Keçeli Kalem", isInk = true, isShape = false),
    HIGHLIGHTER("Fosforlu", isInk = true, isShape = false),
    ERASER("Silgi", isInk = false, isShape = false),
    TEXT("Metin", isInk = false, isShape = false),
    LINE("Çizgi", isInk = false, isShape = true),
    ARROW("Ok", isInk = false, isShape = true),
    RECTANGLE("Dikdörtgen", isInk = false, isShape = true),
    ELLIPSE("Elips", isInk = false, isShape = true),
    TRIANGLE("Üçgen", isInk = false, isShape = true),
    DIAMOND("Eşkenar Dörtgen", isInk = false, isShape = true),
    PENTAGON("Beşgen", isInk = false, isShape = true),
    HEXAGON("Altıgen", isInk = false, isShape = true),
    PARALLELOGRAM("Paralelkenar", isInk = false, isShape = true),
    TRAPEZOID("Yamuk", isInk = false, isShape = true),
    STAR("Yıldız", isInk = false, isShape = true),
    EYEDROPPER("Renk Seçici", isInk = false, isShape = false),
    PAN("Gezin / Yakınlaştır", isInk = false, isShape = false),
}

internal enum class EraserMode(val label: String, val description: String) {
    OBJECT("Nesne", "Dokunulan çizimin tamamını siler"),
    AREA("Alan", "Silgi ucunun geçtiği bölümü siler"),
}

internal enum class ShapeKind {
    LINE,
    ARROW,
    RECTANGLE,
    ELLIPSE,
    TRIANGLE,
    DIAMOND,
    PENTAGON,
    HEXAGON,
    PARALLELOGRAM,
    TRAPEZOID,
    STAR,
}

internal enum class PaperStyle(
    val label: String,
    val backgroundColor: Color,
    val lineColor: Color,
    val isDark: Boolean,
) {
    DOT("Noktalı", Color(0xFFFDFDFC), Color(0xFFD0D5DD), false),
    GRID("Kareli", Color(0xFFFDFDFC), Color(0xFFE4E7EC), false),
    LINED("Çizgili", Color(0xFFFCFBF7), Color(0xFFE2E8F0), false),
    BLANK("Düz Kağıt", Color(0xFFFFFFFF), Color.Transparent, false),
    DARK_GRID("Koyu Tuval", Color(0xFF14171F), Color(0xFF232836), true),
}

internal enum class FlyoutPanel {
    NONE,
    BRUSH,
    COLOR,
    ERASER,
    TEXT,
    SHAPE,
    LAYERS,
    PAPER,
}

internal data class CanvasLayer(
    val id: Int,
    val name: String,
    val subtitle: String,
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
)

internal val defaultLayers = listOf(
    CanvasLayer(0, "PDF / Belge", "Arka plan belge katmanı"),
    CanvasLayer(1, "Ders Notları", "Ana el yazısı ve çizimler"),
    CanvasLayer(2, "AI Çizimleri", "Vektör şema ve özetler"),
    CanvasLayer(3, "Tekrar", "Sınav çalışma vurguları"),
)

internal sealed interface CanvasElement {
    val id: String
    val layerId: Int
    val pageIndex: Int

    data class Ink(
        override val id: String,
        override val layerId: Int,
        val stroke: InkStroke,
        val eraseMasks: List<EraseMask> = emptyList(),
        override val pageIndex: Int = 0,
    ) : CanvasElement

    data class Shape(
        override val id: String,
        override val layerId: Int,
        val kind: ShapeKind,
        val start: Offset,
        val end: Offset,
        val color: Color,
        val strokeWidth: Float,
        val vertices: List<Offset>? = null,
        val eraseMasks: List<EraseMask> = emptyList(),
        override val pageIndex: Int = 0,
    ) : CanvasElement

    data class Text(
        override val id: String,
        override val layerId: Int,
        val position: Offset,
        val text: String,
        val color: Color,
        val fontSize: Float = 18f,
        val isBold: Boolean = false,
        val isItalic: Boolean = false,
        val hasBackground: Boolean = false,
        val maxWidth: Float = 420f,
        override val pageIndex: Int = 0,
    ) : CanvasElement
}

/** World-space area erased from one vector element. Kept as paths so undo and save can retain edits. */
internal data class EraseMask(
    val start: Offset,
    val end: Offset,
    val radius: Float,
    val points: List<Offset> = listOf(start, end),
)

internal const val DEFAULT_WORD_TEXT_COLOR_ARGB: Int = 0xFF1B2430.toInt()

internal enum class WordRibbonTab(val label: String) {
    HOME("Giriş"),
    INSERT("Ekle"),
    LAYOUT("Düzen"),
    REVIEW("Gözden geçir"),
}

internal enum class DocAlign(val label: String) {
    LEFT("Sola"),
    CENTER("Ortala"),
    RIGHT("Sağa"),
}

internal enum class DocFontFamily(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono"),
}

internal enum class DocMargin(
    val label: String,
    val horizontalDp: Int,
    val verticalDp: Int,
) {
    NARROW("Dar", 20, 22),
    NORMAL("Normal", 36, 36),
    WIDE("Geniş", 52, 46),
}

internal data class WordDocumentStyle(
    val isDocumentMode: Boolean = false,
    val fontSizeSp: Float = 16f,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val align: DocAlign = DocAlign.LEFT,
    val fontFamily: DocFontFamily = DocFontFamily.SANS,
    val lineSpacingMultiplier: Float = 1.45f,
    val textColorArgb: Int = DEFAULT_WORD_TEXT_COLOR_ARGB,
    val margin: DocMargin = DocMargin.NORMAL,
    val showHeaderFooter: Boolean = true,
)