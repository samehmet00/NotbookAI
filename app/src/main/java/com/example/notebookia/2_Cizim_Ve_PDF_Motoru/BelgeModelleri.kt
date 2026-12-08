package com.example.notebookia._2_Cizim_Ve_PDF_Motoru
/**
 * Bu bölüm çizim nesnelerini, belge biçimlerini ve A4 sayfa sınırlarını tanımlar.
 */
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.TextFieldValue
import androidx.ink.strokes.Stroke as InkStroke
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
internal const val LOGICAL_PAGE_WIDTH: Float = 720f
internal const val A4_ASPECT_RATIO: Float = 1.4142135f
internal const val LOGICAL_A4_PAGE_HEIGHT: Float = LOGICAL_PAGE_WIDTH * A4_ASPECT_RATIO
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
    BLANK("Boş Kağıt", Color(0xFFFFFFFF), Color.Transparent, false),
    LINED("Çizgili", Color(0xFFFCFBF7), Color(0xFFE2E8F0), false),
    GRID("Kareli", Color(0xFFFDFDFC), Color(0xFFE4E7EC), false),
    DOT("Noktalı", Color(0xFFFDFDFC), Color(0xFFD0D5DD), false),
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
    CanvasLayer(0, "PDF / Arka Plan", "Belge arka plan katmanı"),
    CanvasLayer(1, "Notlar & Çizim", "Ana el yazısı ve çizimler"),
    CanvasLayer(2, "Vurgular", "Fosforlu ve altını çizme"),
    CanvasLayer(3, "AI Notları", "Yapay zekâ özet ve şemaları"),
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
        val maxWidth: Float = 360f,
        val maxHeight: Float? = null,
        override val pageIndex: Int = 0,
    ) : CanvasElement
}
internal data class EraseMask(
    val start: Offset,
    val end: Offset,
    val radius: Float,
    val points: List<Offset> = listOf(start, end),
)
internal const val DEFAULT_WORD_TEXT_COLOR_ARGB: Int = 0xFF1B2430.toInt()
internal fun effectiveWordTextColor(wordStyle: WordDocumentStyle, paperStyle: PaperStyle): Color {
    val raw = Color(wordStyle.textColorArgb)
    return if (paperStyle.isDark && wordStyle.textColorArgb == DEFAULT_WORD_TEXT_COLOR_ARGB) {
        Color(0xFFF1F5F9)
    } else if (!paperStyle.isDark && wordStyle.textColorArgb == 0xFFF8FAFC.toInt()) {
        Color(DEFAULT_WORD_TEXT_COLOR_ARGB)
    } else {
        raw
    }
}
internal const val LEGACY_PAGE_BREAK_MARKER = "──────── SAYFA SONU ────────"
internal enum class WordRibbonTab(val label: String) {
    HOME("Giriş"),
    INSERT("Ekle"),
    DRAW("Çizim"),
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
internal data class WordTextSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean? = null,
    val italic: Boolean? = null,
    val underline: Boolean? = null,
    val fontSizeSp: Float? = null,
    val colorArgb: Int? = null,
    val fontFamily: DocFontFamily? = null,
)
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
internal const val WORD_DOCUMENT_OBJECT_MARKER = '\uFFFC'
internal enum class WordDateFormat(
    val label: String,
    val javaPattern: String,
) {
    SHORT_DATE("Kısa tarih", "dd.MM.yyyy"),
    LONG_DATE("Uzun tarih", "d MMMM yyyy"),
    WEEKDAY_DATE("Haftanın günüyle tarih", "EEEE, d MMMM yyyy"),
    DATE_TIME("Tarih ve saat", "d MMMM yyyy HH:mm"),
    TIME("Saat", "HH:mm"),
}
internal fun WordDateFormat.format(date: Date = Date()): String =
    SimpleDateFormat(javaPattern, Locale.forLanguageTag("tr-TR")).format(date)

/** Not ve belge başlıklarında kullanılan, otomatik oluşturulma tarihini Türkçe gösterir. */
internal fun formatDocumentDateTime(timestampMillis: Long): String =
    SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR"))
        .format(Date(timestampMillis))
internal sealed interface WordDocumentObject {
    data class Table(
        val rows: List<List<String>>,
        val firstRowIsHeader: Boolean = true,
    ) : WordDocumentObject
    data class DateField(
        val format: WordDateFormat,
        val updateAutomatically: Boolean = false,
        val fixedValue: String? = null,
        val customDateMillis: Long? = null,
    ) : WordDocumentObject {
        fun resolvedText(): String = when {
            updateAutomatically -> format.format(Date())
            !fixedValue.isNullOrBlank() -> fixedValue
            customDateMillis != null -> format.format(Date(customDateMillis))
            else -> format.format(Date())
        }
    }
}
internal data class BlankPageData(
    val id: String = UUID.randomUUID().toString(),
    val textValue: TextFieldValue = TextFieldValue(""),
    val objects: List<WordDocumentObject> = emptyList(),
)
internal data class BlankPageSnapshot(
    val id: String,
    val noteText: String,
    val wordTextSpans: List<WordTextSpan>,
    val wordObjects: List<WordDocumentObject>,
)

