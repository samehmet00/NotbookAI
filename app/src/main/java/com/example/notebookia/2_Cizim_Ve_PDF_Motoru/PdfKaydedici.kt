package com.example.notebookia._2_Cizim_Ve_PDF_Motoru
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.DocumentCache
import android.content.ContentResolver
import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.graphics.withSave
import androidx.ink.brush.StockBrushes
import androidx.ink.brush.TextureBitmapStore
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import androidx.compose.ui.text.buildAnnotatedString
import androidx.core.graphics.createBitmap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
internal enum class DocumentFormat(val extension: String, val mimeType: String, val label: String) {
    PDF("pdf", "application/pdf", "PDF");
    companion object {
        fun fromFile(name: String, mimeType: String? = null): DocumentFormat {
            val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            return when {
                ext == "pdf" || mimeType == PDF.mimeType -> PDF
                else -> throw UnsupportedOperationException("Yalnızca PDF belgeleri desteklenmektedir.")
            }
        }
    }
}
internal object PdfKaydedici {
    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842
    private val emptyTextureStore = TextureBitmapStore { null }
    fun displayName(resolver: ContentResolver, uri: Uri): String? =
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                } else null
            }
        }.getOrNull()
    suspend fun exportAnnotatedPdf(
        context: Context,
        sourceUri: Uri,
        outputUri: Uri,
        elements: List<CanvasElement>,
        layers: List<CanvasLayer>,
        coordinatePageWidth: Float = LOGICAL_PAGE_WIDTH,
    ) = withContext(Dispatchers.IO) {
        val visibleLayerIds = layers.filter { it.isVisible }.map { it.id }.toSet()
        val descriptor = DocumentCache.openFileDescriptor(context, sourceUri)
            ?: context.contentResolver.openFileDescriptor(sourceUri, "r")
            ?: throw IOException("Kaynak PDF dosyası açılamadı.")
        val output = context.contentResolver.openOutputStream(outputUri, "w")
            ?: throw IOException("PDF kaydetme hedefi açılamadı.")
        val strokeRenderer = CanvasStrokeRenderer.create(emptyTextureStore)
        val pdf = PdfDocument()
        try {
            descriptor.use { fd ->
                PdfRenderer(fd).use { pdfRenderer ->
                    val pageCount = pdfRenderer.pageCount
                    if (pageCount <= 0) throw IOException("PDF dosyası boş.")
                    for (pageIndex in 0 until pageCount) {
                        val srcPage = pdfRenderer.openPage(pageIndex)
                        try {
                            val pageW = srcPage.width.coerceAtLeast(1)
                            val pageH = srcPage.height.coerceAtLeast(1)
                            val longest = max(pageW, pageH).toFloat()
                            val renderScale = min(2.5f, 2200f / longest).coerceAtLeast(1f)
                            val bmpW = (pageW * renderScale).roundToInt().coerceAtLeast(1)
                            val bmpH = (pageH * renderScale).roundToInt().coerceAtLeast(1)
                            val bitmap = createBitmap(bmpW, bmpH)
                            bitmap.eraseColor(android.graphics.Color.WHITE)
                            srcPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val outPage = pdf.startPage(
                                PdfDocument.PageInfo.Builder(pageW, pageH, pageIndex + 1).create(),
                            )
                            val canvas = outPage.canvas
                            canvas.drawBitmap(
                                bitmap,
                                null,
                                RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()),
                                Paint(Paint.FILTER_BITMAP_FLAG),
                            )
                            bitmap.recycle()
                            val exportScale = pageW.toFloat() / coordinatePageWidth.coerceAtLeast(1f)
                            val pageElements = elements.filter {
                                it.pageIndex == pageIndex && it.layerId in visibleLayerIds
                            }
                            canvas.withSave {
                                clipRect(0f, 0f, pageW.toFloat(), pageH.toFloat())
                                drawPageElementsToPdfCanvas(
                                    canvas = this,
                                    elements = pageElements,
                                    scale = exportScale,
                                    strokeRenderer = strokeRenderer,
                                    isDarkCanvas = false,
                                )
                            }
                            pdf.finishPage(outPage)
                        } finally {
                            srcPage.close()
                        }
                    }
                }
            }
            output.use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
    }
    suspend fun exportBlankNoteToPdf(
        context: Context,
        outputUri: Uri,
        title: String,
        pages: List<BlankPageData>,
        paperStyle: PaperStyle,
        wordStyle: WordDocumentStyle,
        elements: List<CanvasElement>,
        layers: List<CanvasLayer>,
        coordinatePageWidth: Float = LOGICAL_PAGE_WIDTH,
    ) = withContext(Dispatchers.IO) {
        val visibleLayerIds = layers.filter { it.isVisible }.map { it.id }.toSet()
        val output = context.contentResolver.openOutputStream(outputUri, "w")
            ?: throw IOException("PDF kaydetme hedefi açılamadı.")
        val strokeRenderer = CanvasStrokeRenderer.create(emptyTextureStore)
        val safePages = pages.ifEmpty { listOf(BlankPageData()) }
        val exportScale = A4_WIDTH_PT.toFloat() / LOGICAL_PAGE_WIDTH
        val pdf = PdfDocument()
        try {
            safePages.forEachIndexed { pageIndex, pageData ->
                val pdfPage = pdf.startPage(
                    PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageIndex + 1).create(),
                )
                val canvas = pdfPage.canvas
                canvas.drawColor(paperStyle.backgroundColor.toArgb())
                drawPdfPaperPattern(canvas, paperStyle, A4_WIDTH_PT.toFloat(), A4_HEIGHT_PT.toFloat(), exportScale)
                val marginX = wordStyle.margin.horizontalDp * exportScale
                val marginY = wordStyle.margin.verticalDp * exportScale
                val contentWidth = (A4_WIDTH_PT - marginX * 2f).roundToInt().coerceAtLeast(100)
                var cursorY = marginY
                val mutedColor = if (paperStyle.isDark) 0xFF94A3B8.toInt() else 0xFF64748B.toInt()
                val dividerColor = if (paperStyle.isDark) 0xFF232836.toInt() else 0xFFE2E8F0.toInt()
                if (wordStyle.showHeaderFooter) {
                    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = mutedColor
                        textSize = 9.5f
                    }
                    canvas.drawText(title.take(64), marginX, cursorY + 9f, headerPaint)
                    val styleLabel = paperStyle.label
                    val labelW = headerPaint.measureText(styleLabel)
                    canvas.drawText(styleLabel, A4_WIDTH_PT - marginX - labelW, cursorY + 9f, headerPaint)
                    cursorY += 15f
                    val divPaint = Paint().apply {
                        color = dividerColor
                        strokeWidth = 0.8f
                    }
                    canvas.drawLine(marginX, cursorY, A4_WIDTH_PT - marginX, cursorY, divPaint)
                    cursorY += 12f
                }
                val bottomLimit = A4_HEIGHT_PT - marginY - if (wordStyle.showHeaderFooter) 24f else 0f
                drawRichPageContent(
                    canvas = canvas,
                    pageData = pageData,
                    wordStyle = wordStyle,
                    paperStyle = paperStyle,
                    left = marginX,
                    startY = cursorY,
                    maxBottom = bottomLimit,
                    widthPx = contentWidth,
                    scale = exportScale,
                )
                if (wordStyle.showHeaderFooter) {
                    val footerY = A4_HEIGHT_PT - marginY
                    val divPaint = Paint().apply {
                        color = dividerColor
                        strokeWidth = 0.8f
                    }
                    canvas.drawLine(marginX, footerY - 14f, A4_WIDTH_PT - marginX, footerY - 14f, divPaint)
                    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = mutedColor
                        textSize = 9f
                    }
                    val pageLabel = "Sayfa ${pageIndex + 1} / ${safePages.size}"
                    val pageW = footerPaint.measureText(pageLabel)
                    canvas.drawText(title.take(40), marginX, footerY - 2f, footerPaint)
                    canvas.drawText(pageLabel, A4_WIDTH_PT - marginX - pageW, footerY - 2f, footerPaint)
                }
                val pageElements = elements.filter {
                    it.pageIndex == pageIndex && it.layerId in visibleLayerIds
                }
                val elementExportScale = A4_WIDTH_PT.toFloat() / coordinatePageWidth.coerceAtLeast(1f)
                canvas.withSave {
                    clipRect(0f, 0f, A4_WIDTH_PT.toFloat(), A4_HEIGHT_PT.toFloat())
                    drawPageElementsToPdfCanvas(
                        canvas = this,
                        elements = pageElements,
                        scale = elementExportScale,
                        strokeRenderer = strokeRenderer,
                        isDarkCanvas = paperStyle.isDark,
                    )
                }
                pdf.finishPage(pdfPage)
            }
            output.use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
    }
    private sealed interface RichPdfBlock {
        data class InlineText(val content: AnnotatedString) : RichPdfBlock
        data class TableBlock(val table: WordDocumentObject.Table) : RichPdfBlock
    }
    private fun drawRichPageContent(
        canvas: Canvas,
        pageData: BlankPageData,
        wordStyle: WordDocumentStyle,
        paperStyle: PaperStyle,
        left: Float,
        startY: Float,
        maxBottom: Float,
        widthPx: Int,
        scale: Float,
    ) {
        val text = pageData.textValue.text
        val annotated = pageData.textValue.annotatedString
        val objects = pageData.objects
        var cursorY = startY
        val blocks = buildList<RichPdfBlock> {
            var currentBuilder = AnnotatedString.Builder()
            var objectIndex = 0
            var segmentStart = 0
            fun flushText(endIndex: Int) {
                if (endIndex > segmentStart) {
                    currentBuilder.append(annotated.subSequence(segmentStart, endIndex))
                }
            }
            text.forEachIndexed { idx, ch ->
                if (ch == WORD_DOCUMENT_OBJECT_MARKER && objectIndex < objects.size) {
                    flushText(idx)
                    when (val obj = objects[objectIndex++]) {
                        is WordDocumentObject.DateField -> {
                            currentBuilder.append(obj.resolvedText())
                        }
                        is WordDocumentObject.Table -> {
                            val built = currentBuilder.toAnnotatedString()
                            if (built.isNotEmpty()) add(RichPdfBlock.InlineText(built))
                            currentBuilder = AnnotatedString.Builder()
                            add(RichPdfBlock.TableBlock(obj))
                        }
                    }
                    segmentStart = idx + 1
                }
            }
            flushText(text.length)
            val tail = currentBuilder.toAnnotatedString()
            if (tail.isNotEmpty()) add(RichPdfBlock.InlineText(tail))
        }
        val defaultColor = effectiveWordTextColor(wordStyle, paperStyle).toArgb()
        val alignment = when (wordStyle.align) {
            DocAlign.LEFT -> Layout.Alignment.ALIGN_NORMAL
            DocAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
            DocAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }
        blocks.forEach { block ->
            if (cursorY >= maxBottom) return
            when (block) {
                is RichPdfBlock.InlineText -> {
                    val layout = buildRichStaticLayout(
                        annotated = block.content,
                        wordStyle = wordStyle,
                        defaultColor = defaultColor,
                        alignment = alignment,
                        widthPx = widthPx,
                        scale = scale,
                    )
                    canvas.withSave {
                        clipRect(left, cursorY, left + widthPx, maxBottom)
                        translate(left, cursorY)
                        layout.draw(this)
                    }
                    cursorY += layout.height + 6f * scale
                }
                is RichPdfBlock.TableBlock -> {
                    cursorY = drawPdfTable(
                        canvas = canvas,
                        table = block.table,
                        left = left,
                        top = cursorY,
                        maxBottom = maxBottom,
                        totalWidth = widthPx.toFloat(),
                        scale = scale,
                        isDark = paperStyle.isDark,
                    ) + 8f * scale
                }
            }
        }
    }
    private fun buildRichStaticLayout(
        annotated: AnnotatedString,
        wordStyle: WordDocumentStyle,
        defaultColor: Int,
        alignment: Layout.Alignment,
        widthPx: Int,
        scale: Float,
    ): StaticLayout {
        val baseTypeface = when (wordStyle.fontFamily) {
            DocFontFamily.SANS -> Typeface.SANS_SERIF
            DocFontFamily.SERIF -> Typeface.SERIF
            DocFontFamily.MONO -> Typeface.MONOSPACE
        }
        val baseStyle = when {
            wordStyle.bold && wordStyle.italic -> Typeface.BOLD_ITALIC
            wordStyle.bold -> Typeface.BOLD
            wordStyle.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val basePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = defaultColor
            textSize = (wordStyle.fontSizeSp * scale).coerceAtLeast(7f)
            typeface = Typeface.create(baseTypeface, baseStyle)
            isUnderlineText = wordStyle.underline
        }
        val spannable = SpannableStringBuilder(annotated.text)
        annotated.spanStyles.forEach { range ->
            val start = range.start.coerceIn(0, spannable.length)
            val end = range.end.coerceIn(start, spannable.length)
            if (end <= start) return@forEach
            val style = range.item
            if (style.color != Color.Unspecified) {
                spannable.setSpan(ForegroundColorSpan(style.color.toArgb()), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (style.fontSize.value.isFinite()) {
                val px = (style.fontSize.value * scale).roundToInt().coerceAtLeast(7)
                spannable.setSpan(AbsoluteSizeSpan(px, false), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            val b = style.fontWeight?.let { it.weight >= 600 } ?: wordStyle.bold
            val i = style.fontStyle?.let { it == FontStyle.Italic } ?: wordStyle.italic
            val styleFlag = when {
                b && i -> Typeface.BOLD_ITALIC
                b -> Typeface.BOLD
                i -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            spannable.setSpan(StyleSpan(styleFlag), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            style.textDecoration?.let { dec ->
                if (dec.contains(TextDecoration.Underline)) {
                    spannable.setSpan(UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            style.fontFamily?.let { ff ->
                val familyName = when (ff) {
                    FontFamily.Serif -> "serif"
                    FontFamily.Monospace -> "monospace"
                    else -> "sans-serif"
                }
                spannable.setSpan(TypefaceSpan(familyName), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return StaticLayout.Builder
            .obtain(spannable, 0, spannable.length, basePaint, widthPx)
            .setAlignment(alignment)
            .setLineSpacing(0f, wordStyle.lineSpacingMultiplier)
            .setIncludePad(false)
            .build()
    }
    private fun drawPdfTable(
        canvas: Canvas,
        table: WordDocumentObject.Table,
        left: Float,
        top: Float,
        maxBottom: Float,
        totalWidth: Float,
        scale: Float,
        isDark: Boolean,
    ): Float {
        val columnCount = table.rows.maxOfOrNull { it.size }?.coerceIn(1, 40) ?: 1
        val colWidth = totalWidth / columnCount
        val padH = 6f * scale
        val padV = 5f * scale
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = if (isDark) 0xFF334155.toInt() else 0xFFD6DCE5.toInt()
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isDark) 0xFF1E293B.toInt() else 0xFFEAF2FC.toInt()
        }
        val bodyBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isDark) 0xFF14171F.toInt() else android.graphics.Color.WHITE
        }
        var currentY = top
        table.rows.forEachIndexed { rowIndex, row ->
            if (currentY >= maxBottom) return currentY
            val isHeader = table.firstRowIsHeader && rowIndex == 0
            val cellWidthPx = (colWidth - padH * 2f).roundToInt().coerceAtLeast(24)
            val cellLayouts = (0 until columnCount).map { colIdx ->
                val cellText = row.getOrNull(colIdx).orEmpty()
                val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isDark) 0xFFF1F5F9.toInt() else 0xFF1E293B.toInt()
                    textSize = 11f * scale
                    typeface = Typeface.create(Typeface.SANS_SERIF, if (isHeader) Typeface.BOLD else Typeface.NORMAL)
                }
                StaticLayout.Builder
                    .obtain(cellText, 0, cellText.length, textPaint, cellWidthPx)
                    .setIncludePad(false)
                    .build()
            }
            val rowHeight = (cellLayouts.maxOfOrNull { it.height } ?: 14) + padV * 2f
            (0 until columnCount).forEach { colIdx ->
                val cellLeft = left + colIdx * colWidth
                val rect = RectF(cellLeft, currentY, cellLeft + colWidth, currentY + rowHeight)
                canvas.drawRect(rect, if (isHeader) headerBgPaint else bodyBgPaint)
                canvas.drawRect(rect, borderPaint)
                canvas.withSave {
                    translate(cellLeft + padH, currentY + padV)
                    cellLayouts[colIdx].draw(this)
                }
            }
            currentY += rowHeight
        }
        return currentY
    }
    private fun drawPdfPaperPattern(
        canvas: Canvas,
        style: PaperStyle,
        width: Float,
        height: Float,
        scale: Float,
    ) {
        if (style == PaperStyle.BLANK) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.lineColor.toArgb()
            strokeWidth = 0.75f * scale
        }
        val step = 28f * scale
        when (style) {
            PaperStyle.DOT -> {
                var x = step
                while (x < width - step * 0.4f) {
                    var y = step
                    while (y < height - step * 0.4f) {
                        canvas.drawCircle(x, y, 0.9f * scale, paint)
                        y += step
                    }
                    x += step
                }
            }
            PaperStyle.GRID, PaperStyle.DARK_GRID -> {
                var x = step
                while (x < width) {
                    canvas.drawLine(x, 0f, x, height, paint)
                    x += step
                }
                var y = step
                while (y < height) {
                    canvas.drawLine(0f, y, width, y, paint)
                    y += step
                }
            }
            PaperStyle.LINED -> {
                var y = 60f * scale
                while (y < height - 24f * scale) {
                    canvas.drawLine(18f * scale, y, width - 18f * scale, y, paint)
                    y += step
                }
            }
            PaperStyle.BLANK -> Unit
        }
    }
    internal fun drawPageElementsToPdfCanvas(
        canvas: Canvas,
        elements: List<CanvasElement>,
        scale: Float,
        strokeRenderer: CanvasStrokeRenderer,
        isDarkCanvas: Boolean,
    ) {
        val matrix = Matrix().apply { setScale(scale, scale) }
        val multiplyPaint = Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        }
        elements.forEach { element ->
            when (element) {
                is CanvasElement.Ink -> {
                    val isHighlighter = element.stroke.brush.family == StockBrushes.highlighter()
                    if (isHighlighter) {
                        val layer = canvas.saveLayer(null, multiplyPaint)
                        canvas.withSave {
                            clipOutEraseMasksPdf(element.eraseMasks, matrix)
                            strokeRenderer.draw(this, element.stroke, matrix)
                        }
                        canvas.restoreToCount(layer)
                    } else {
                        canvas.withSave {
                            clipOutEraseMasksPdf(element.eraseMasks, matrix)
                            strokeRenderer.draw(this, element.stroke, matrix)
                        }
                    }
                }
                is CanvasElement.Shape -> {
                    canvas.withSave {
                        clipOutEraseMasksPdf(element.eraseMasks, matrix)
                        scale(scale, scale)
                        drawShapeToPdfCanvas(this, element)
                    }
                }
                is CanvasElement.Text -> {
                    canvas.withSave {
                        scale(scale, scale)
                        drawTextToPdfCanvas(this, element, isDarkCanvas)
                    }
                }
            }
        }
    }
    private fun drawShapeToPdfCanvas(canvas: Canvas, shape: CanvasElement.Shape) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = shape.color.toArgb()
            strokeWidth = shape.strokeWidth
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val left = min(shape.start.x, shape.end.x)
        val top = min(shape.start.y, shape.end.y)
        val right = max(shape.start.x, shape.end.x).coerceAtLeast(left + 1f)
        val bottom = max(shape.start.y, shape.end.y).coerceAtLeast(top + 1f)
        when (shape.kind) {
            ShapeKind.LINE -> canvas.drawLine(shape.start.x, shape.start.y, shape.end.x, shape.end.y, paint)
            ShapeKind.ARROW -> {
                canvas.drawLine(shape.start.x, shape.start.y, shape.end.x, shape.end.y, paint)
                val len = kotlin.math.hypot(shape.end.x - shape.start.x, shape.end.y - shape.start.y)
                if (len > 4f) {
                    val angle = atan2(shape.end.y - shape.start.y, shape.end.x - shape.start.x)
                    val headLen = (len * 0.22f).coerceIn(shape.strokeWidth * 3f, 36f)
                    canvas.drawLine(
                        shape.end.x,
                        shape.end.y,
                        shape.end.x - headLen * cos(angle - 0.50f),
                        shape.end.y - headLen * sin(angle - 0.50f),
                        paint,
                    )
                    canvas.drawLine(
                        shape.end.x,
                        shape.end.y,
                        shape.end.x - headLen * cos(angle + 0.50f),
                        shape.end.y - headLen * sin(angle + 0.50f),
                        paint,
                    )
                }
            }
            ShapeKind.RECTANGLE -> canvas.drawRect(left, top, right, bottom, paint)
            ShapeKind.ELLIPSE -> canvas.drawOval(RectF(left, top, right, bottom), paint)
            else -> {
                val points = shapePolygonVertices(shape.kind, Offset(left, top), Size(right - left, bottom - top), shape.vertices)
                if (points.size >= 3) {
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                        close()
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }
    }
    private fun shapePolygonVertices(
        kind: ShapeKind,
        topLeft: Offset,
        size: Size,
        customVertices: List<Offset>?,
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
                val r = if (index % 2 == 0) 1f else .43f
                val a = -Math.PI / 2.0 + index * Math.PI / 5.0
                Offset(cx + cos(a).toFloat() * size.width * .5f * r, cy + sin(a).toFloat() * size.height * .5f * r)
            }
            ShapeKind.PENTAGON, ShapeKind.HEXAGON -> {
                val sides = if (kind == ShapeKind.PENTAGON) 5 else 6
                (0 until sides).map { index ->
                    val a = -Math.PI / 2.0 + index * 2.0 * Math.PI / sides
                    Offset(cx + cos(a).toFloat() * size.width * .5f, cy + sin(a).toFloat() * size.height * .5f)
                }
            }
            else -> emptyList()
        }
    }
    private fun drawTextToPdfCanvas(canvas: Canvas, element: CanvasElement.Text, isDarkCanvas: Boolean) {
        val style = when {
            element.isBold && element.isItalic -> Typeface.BOLD_ITALIC
            element.isBold -> Typeface.BOLD
            element.isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = element.color.toArgb()
            textSize = element.fontSize
            typeface = Typeface.create(Typeface.DEFAULT, style)
        }
        val widthPx = element.maxWidth.roundToInt().coerceAtLeast(80)
        val layout = StaticLayout.Builder
            .obtain(element.text, 0, element.text.length, paint, widthPx)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.15f)
            .setIncludePad(false)
            .build()
        val textHeight = element.maxHeight?.coerceAtMost(layout.height.toFloat()) ?: layout.height.toFloat()
        val padX = if (element.hasBackground) 10f else 4f
        val padY = if (element.hasBackground) 8f else 4f
        if (element.hasBackground) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.FILL
                color = if (isDarkCanvas) Color(0xFF1E2430).copy(alpha = 0.92f).toArgb()
                else Color.White.copy(alpha = 0.94f).toArgb()
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 1.5f
                color = element.color.copy(alpha = 0.35f).toArgb()
            }
            val rect = RectF(
                element.position.x - padX,
                element.position.y - padY,
                element.position.x + layout.width + padX,
                element.position.y + textHeight + padY,
            )
            canvas.drawRoundRect(rect, 10f, 10f, bgPaint)
            canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
        }
        canvas.withSave {
            translate(element.position.x, element.position.y)
            element.maxHeight?.let { clipRect(0f, 0f, layout.width.toFloat(), it) }
            layout.draw(this)
        }
    }
    private fun Canvas.clipOutEraseMasksPdf(masks: List<EraseMask>, worldToScreen: Matrix) {
        if (masks.isEmpty()) return
        val combinedMask = Path()
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        masks.forEach { mask ->
            val src = Path()
            val pts = mask.points
            val hasMove = pts.any { kotlin.math.hypot(pts.first().x - it.x, pts.first().y - it.y) >= .01f }
            if (!hasMove) {
                src.addCircle(mask.start.x, mask.start.y, mask.radius, Path.Direction.CW)
                combinedMask.addPath(src)
            } else {
                src.moveTo(pts.first().x, pts.first().y)
                pts.drop(1).forEach { src.lineTo(it.x, it.y) }
                val filled = Path()
                maskPaint.strokeWidth = mask.radius * 2f
                maskPaint.getFillPath(src, filled)
                combinedMask.addPath(filled)
            }
        }
        combinedMask.transform(worldToScreen)
        clipOutPath(combinedMask)
    }
}
