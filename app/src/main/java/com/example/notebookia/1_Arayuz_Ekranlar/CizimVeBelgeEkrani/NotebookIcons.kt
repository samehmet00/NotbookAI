package com.example.notebookia._1_Arayuz_Ekranlar.CizimVeBelgeEkrani
import com.example.notebookia._1_Arayuz_Ekranlar.AyarlarEkrani.*
import com.example.notebookia._1_Arayuz_Ekranlar.Tema.*
import com.example.notebookia._1_Arayuz_Ekranlar.YapayZekaPaneli.*
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import com.example.notebookia._3_Yapay_Zeka_Sistemi.*
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
internal enum class NotebookGlyph {
    PEN,
    FINELINER,
    PENCIL,
    MARKER,
    HIGHLIGHTER,
    ERASER,
    TEXT,
    NOTE_PANEL,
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
    EYEDROPPER,
    PAN,
    UNDO,
    REDO,
    LAYERS,
    PAPER,
    AI,
    EYE_ON,
    EYE_OFF,
    LOCK_ON,
    LOCK_OFF,
    TRASH,
    PIN,
    CHEVRON_LEFT,
    CHEVRON_RIGHT,
    RESET_ZOOM,
    SMART_SHAPE,
}
@Composable
internal fun NotebookIcon(
    glyph: NotebookGlyph,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = 1.85.dp.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (glyph) {
            NotebookGlyph.PEN -> {
                val body = Path().apply {
                    moveTo(w * 0.22f, h * 0.78f)
                    lineTo(w * 0.28f, h * 0.56f)
                    lineTo(w * 0.72f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.28f)
                    lineTo(w * 0.44f, h * 0.72f)
                    close()
                }
                drawPath(body, tint, style = stroke)
                drawLine(tint, Offset(w * 0.63f, h * 0.23f), Offset(w * 0.77f, h * 0.37f), sw)
            }
            NotebookGlyph.FINELINER -> {
                drawLine(tint, Offset(w * 0.22f, h * 0.78f), Offset(w * 0.76f, h * 0.24f), sw * 1.5f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.25f, h * 0.84f), Offset(w * 0.84f, h * 0.84f), sw, StrokeCap.Round)
            }
            NotebookGlyph.PENCIL -> {
                val body = Path().apply {
                    moveTo(w * 0.18f, h * 0.72f)
                    lineTo(w * 0.64f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.34f)
                    lineTo(w * 0.36f, h * 0.86f)
                    close()
                }
                drawPath(body, tint, style = stroke)
                drawLine(tint, Offset(w * 0.29f, h * 0.60f), Offset(w * 0.48f, h * 0.76f), sw)
            }
            NotebookGlyph.MARKER -> {
                val body = Path().apply {
                    moveTo(w * 0.20f, h * 0.80f)
                    lineTo(w * 0.34f, h * 0.76f)
                    lineTo(w * 0.82f, h * 0.28f)
                    lineTo(w * 0.70f, h * 0.16f)
                    lineTo(w * 0.22f, h * 0.64f)
                    close()
                }
                drawPath(body, tint, style = stroke)
                drawLine(tint, Offset(w * 0.28f, h * 0.58f), Offset(w * 0.40f, h * 0.70f), sw * 1.2f)
            }
            NotebookGlyph.HIGHLIGHTER -> {
                val body = Path().apply {
                    moveTo(w * 0.16f, h * 0.78f)
                    lineTo(w * 0.34f, h * 0.78f)
                    lineTo(w * 0.80f, h * 0.32f)
                    lineTo(w * 0.64f, h * 0.16f)
                    lineTo(w * 0.18f, h * 0.62f)
                    close()
                }
                drawPath(body, tint, style = stroke)
                drawLine(
                    tint.copy(alpha = 0.45f),
                    Offset(w * 0.16f, h * 0.86f),
                    Offset(w * 0.84f, h * 0.86f),
                    sw * 1.7f,
                    cap = StrokeCap.Round,
                )
            }
            NotebookGlyph.ERASER -> {
                val p = Path().apply {
                    moveTo(w * 0.18f, h * 0.62f)
                    lineTo(w * 0.52f, h * 0.22f)
                    lineTo(w * 0.84f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.82f)
                    lineTo(w * 0.26f, h * 0.82f)
                    close()
                }
                drawPath(p, tint, style = stroke)
                drawLine(tint, Offset(w * 0.36f, h * 0.42f), Offset(w * 0.66f, h * 0.66f), sw)
                drawLine(tint, Offset(w * 0.48f, h * 0.82f), Offset(w * 0.84f, h * 0.82f), sw, cap = StrokeCap.Round)
            }
            NotebookGlyph.TEXT -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.22f), Offset(w * 0.80f, h * 0.22f), sw * 1.15f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.20f, h * 0.22f), Offset(w * 0.20f, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.80f, h * 0.22f), Offset(w * 0.80f, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.80f), sw * 1.15f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.80f), Offset(w * 0.62f, h * 0.80f), sw, StrokeCap.Round)
            }
            NotebookGlyph.NOTE_PANEL -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.16f),
                    size = Size(w * 0.64f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.54f, h * 0.16f), Offset(w * 0.54f, h * 0.84f), sw * 0.9f)
                drawLine(tint, Offset(w * 0.28f, h * 0.36f), Offset(w * 0.44f, h * 0.36f), sw * 0.9f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.52f), Offset(w * 0.44f, h * 0.52f), sw * 0.9f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.68f), Offset(w * 0.40f, h * 0.68f), sw * 0.9f, StrokeCap.Round)
            }
            NotebookGlyph.LINE -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.80f), Offset(w * 0.80f, h * 0.20f), sw * 1.15f, StrokeCap.Round)
                drawCircle(tint, sw * 1.1f, Offset(w * 0.20f, h * 0.80f))
                drawCircle(tint, sw * 1.1f, Offset(w * 0.80f, h * 0.20f))
            }
            NotebookGlyph.ARROW -> {
                val start = Offset(w * 0.20f, h * 0.80f)
                val end = Offset(w * 0.80f, h * 0.20f)
                drawLine(tint, start, end, sw * 1.1f, StrokeCap.Round)
                val angle = atan2(end.y - start.y, end.x - start.x)
                val headLen = w * 0.26f
                val left = Offset(
                    end.x - headLen * cos(angle - 0.55f),
                    end.y - headLen * sin(angle - 0.55f),
                )
                val right = Offset(
                    end.x - headLen * cos(angle + 0.55f),
                    end.y - headLen * sin(angle + 0.55f),
                )
                drawLine(tint, end, left, sw * 1.1f, StrokeCap.Round)
                drawLine(tint, end, right, sw * 1.1f, StrokeCap.Round)
            }
            NotebookGlyph.RECTANGLE -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.22f),
                    size = Size(w * 0.64f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke,
                )
            }
            NotebookGlyph.ELLIPSE -> {
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.22f),
                    size = Size(w * 0.68f, h * 0.56f),
                    style = stroke,
                )
            }
            NotebookGlyph.TRIANGLE -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.18f)
                    lineTo(w * 0.84f, h * 0.80f)
                    lineTo(w * 0.16f, h * 0.80f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }
            NotebookGlyph.DIAMOND,
            NotebookGlyph.PENTAGON,
            NotebookGlyph.HEXAGON,
            NotebookGlyph.PARALLELOGRAM,
            NotebookGlyph.TRAPEZOID,
            NotebookGlyph.STAR,
                -> {
                val points = when (glyph) {
                    NotebookGlyph.DIAMOND -> listOf(
                        Offset(w * .5f, h * .12f), Offset(w * .88f, h * .5f),
                        Offset(w * .5f, h * .88f), Offset(w * .12f, h * .5f),
                    )
                    NotebookGlyph.PARALLELOGRAM -> listOf(
                        Offset(w * .34f, h * .18f), Offset(w * .86f, h * .18f),
                        Offset(w * .66f, h * .82f), Offset(w * .14f, h * .82f),
                    )
                    NotebookGlyph.TRAPEZOID -> listOf(
                        Offset(w * .30f, h * .18f), Offset(w * .70f, h * .18f),
                        Offset(w * .88f, h * .82f), Offset(w * .12f, h * .82f),
                    )
                    NotebookGlyph.STAR -> (0 until 10).map { index ->
                        val radius = if (index % 2 == 0) .40f else .18f
                        val angle = -Math.PI / 2.0 + index * Math.PI / 5.0
                        Offset(
                            w * (.5f + radius * kotlin.math.cos(angle).toFloat()),
                            h * (.5f + radius * kotlin.math.sin(angle).toFloat()),
                        )
                    }
                    else -> {
                        val sides = if (glyph == NotebookGlyph.PENTAGON) 5 else 6
                        (0 until sides).map { index ->
                            val angle = -Math.PI / 2.0 + index * 2.0 * Math.PI / sides
                            Offset(
                                w * (.5f + .38f * kotlin.math.cos(angle).toFloat()),
                                h * (.5f + .38f * kotlin.math.sin(angle).toFloat()),
                            )
                        }
                    }
                }
                val p = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                    close()
                }
                drawPath(p, tint, style = stroke)
            }
            NotebookGlyph.EYEDROPPER -> {
                val p = Path().apply {
                    moveTo(w * .70f, h * .16f)
                    lineTo(w * .84f, h * .30f)
                    lineTo(w * .40f, h * .74f)
                    lineTo(w * .26f, h * .60f)
                    close()
                }
                drawPath(p, tint, style = stroke)
                drawLine(tint, Offset(w * .26f, h * .60f), Offset(w * .16f, h * .84f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * .58f, h * .28f), Offset(w * .72f, h * .42f), sw, StrokeCap.Round)
            }
            NotebookGlyph.PAN -> {
                drawLine(tint, Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f, h * 0.86f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.14f, h * 0.5f), Offset(w * 0.86f, h * 0.5f), sw, StrokeCap.Round)
                val a = w * 0.12f
                drawLine(tint, Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f - a, h * 0.14f + a), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f + a, h * 0.14f + a), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.5f, h * 0.86f), Offset(w * 0.5f - a, h * 0.86f - a), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.5f, h * 0.86f), Offset(w * 0.5f + a, h * 0.86f - a), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.14f, h * 0.5f), Offset(w * 0.14f + a, h * 0.5f - a), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.14f, h * 0.5f), Offset(w * 0.14f + a, h * 0.5f + a), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.86f, h * 0.5f), Offset(w * 0.86f - a, h * 0.5f - a), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.86f, h * 0.5f), Offset(w * 0.86f - a, h * 0.5f + a), sw, StrokeCap.Round)
            }
            NotebookGlyph.UNDO -> {
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.42f)
                    lineTo(w * 0.62f, h * 0.42f)
                    cubicTo(w * 0.82f, h * 0.42f, w * 0.82f, h * 0.76f, w * 0.56f, h * 0.76f)
                    lineTo(w * 0.34f, h * 0.76f)
                }
                drawPath(p, tint, style = stroke)
                drawLine(tint, Offset(w * 0.24f, h * 0.42f), Offset(w * 0.38f, h * 0.26f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.24f, h * 0.42f), Offset(w * 0.38f, h * 0.56f), sw, StrokeCap.Round)
            }
            NotebookGlyph.REDO -> {
                val p = Path().apply {
                    moveTo(w * 0.76f, h * 0.42f)
                    lineTo(w * 0.38f, h * 0.42f)
                    cubicTo(w * 0.18f, h * 0.42f, w * 0.18f, h * 0.76f, w * 0.44f, h * 0.76f)
                    lineTo(w * 0.66f, h * 0.76f)
                }
                drawPath(p, tint, style = stroke)
                drawLine(tint, Offset(w * 0.76f, h * 0.42f), Offset(w * 0.62f, h * 0.26f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.76f, h * 0.42f), Offset(w * 0.62f, h * 0.56f), sw, StrokeCap.Round)
            }
            NotebookGlyph.LAYERS -> {
                val top = Path().apply {
                    moveTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.34f)
                    lineTo(w * 0.50f, h * 0.52f)
                    lineTo(w * 0.16f, h * 0.34f)
                    close()
                }
                drawPath(top, tint, style = stroke)
                val mid = Path().apply {
                    moveTo(w * 0.16f, h * 0.52f)
                    lineTo(w * 0.50f, h * 0.70f)
                    lineTo(w * 0.84f, h * 0.52f)
                }
                drawPath(mid, tint, style = stroke)
                val bot = Path().apply {
                    moveTo(w * 0.16f, h * 0.68f)
                    lineTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.84f, h * 0.68f)
                }
                drawPath(bot, tint, style = stroke)
            }
            NotebookGlyph.PAPER -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.20f, h * 0.14f),
                    size = Size(w * 0.60f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.32f, h * 0.36f), Offset(w * 0.68f, h * 0.36f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.52f), Offset(w * 0.68f, h * 0.52f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.68f), Offset(w * 0.56f, h * 0.68f), sw, StrokeCap.Round)
            }
            NotebookGlyph.AI -> {
                val big = Path().apply {
                    moveTo(w * 0.46f, h * 0.14f)
                    quadraticTo(w * 0.48f, h * 0.44f, w * 0.78f, h * 0.46f)
                    quadraticTo(w * 0.48f, h * 0.48f, w * 0.46f, h * 0.78f)
                    quadraticTo(w * 0.44f, h * 0.48f, w * 0.14f, h * 0.46f)
                    quadraticTo(w * 0.44f, h * 0.44f, w * 0.46f, h * 0.14f)
                    close()
                }
                drawPath(big, tint, style = stroke)
                drawLine(tint, Offset(w * 0.78f, h * 0.68f), Offset(w * 0.78f, h * 0.88f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.78f), Offset(w * 0.88f, h * 0.78f), sw, StrokeCap.Round)
            }
            NotebookGlyph.EYE_ON -> {
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.50f)
                    quadraticTo(w * 0.50f, h * 0.20f, w * 0.88f, h * 0.50f)
                    quadraticTo(w * 0.50f, h * 0.80f, w * 0.12f, h * 0.50f)
                    close()
                }
                drawPath(p, tint, style = stroke)
                drawCircle(tint, w * 0.11f, Offset(w * 0.50f, h * 0.50f), style = stroke)
            }
            NotebookGlyph.EYE_OFF -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.50f)
                    quadraticTo(w * 0.50f, h * 0.22f, w * 0.86f, h * 0.50f)
                    quadraticTo(w * 0.50f, h * 0.78f, w * 0.14f, h * 0.50f)
                }
                drawPath(p, tint.copy(alpha = 0.55f), style = stroke)
                drawLine(tint, Offset(w * 0.20f, h * 0.80f), Offset(w * 0.80f, h * 0.20f), sw, StrokeCap.Round)
            }
            NotebookGlyph.LOCK_ON -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.24f, h * 0.44f),
                    size = Size(w * 0.52f, h * 0.40f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke,
                )
                val shackle = Path().apply {
                    moveTo(w * 0.34f, h * 0.44f)
                    lineTo(w * 0.34f, h * 0.32f)
                    cubicTo(w * 0.34f, h * 0.16f, w * 0.66f, h * 0.16f, w * 0.66f, h * 0.32f)
                    lineTo(w * 0.66f, h * 0.44f)
                }
                drawPath(shackle, tint, style = stroke)
            }
            NotebookGlyph.LOCK_OFF -> {
                drawRoundRect(
                    color = tint.copy(alpha = 0.65f),
                    topLeft = Offset(w * 0.24f, h * 0.46f),
                    size = Size(w * 0.52f, h * 0.38f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke,
                )
                val shackle = Path().apply {
                    moveTo(w * 0.34f, h * 0.46f)
                    lineTo(w * 0.34f, h * 0.30f)
                    cubicTo(w * 0.34f, h * 0.15f, w * 0.66f, h * 0.15f, w * 0.66f, h * 0.26f)
                }
                drawPath(shackle, tint.copy(alpha = 0.65f), style = stroke)
            }
            NotebookGlyph.TRASH -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.18f), Offset(w * 0.62f, h * 0.18f), sw, StrokeCap.Round)
                val bin = Path().apply {
                    moveTo(w * 0.28f, h * 0.34f)
                    lineTo(w * 0.32f, h * 0.82f)
                    lineTo(w * 0.68f, h * 0.82f)
                    lineTo(w * 0.72f, h * 0.34f)
                }
                drawPath(bin, tint, style = stroke)
            }
            NotebookGlyph.PIN -> {
                drawCircle(tint, w * 0.18f, Offset(w * 0.50f, h * 0.34f), style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.50f, h * 0.84f), sw, StrokeCap.Round)
            }
            NotebookGlyph.CHEVRON_LEFT -> {
                drawLine(tint, Offset(w * 0.64f, h * 0.22f), Offset(w * 0.34f, h * 0.50f), sw * 1.15f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.50f), Offset(w * 0.64f, h * 0.78f), sw * 1.15f, StrokeCap.Round)
            }
            NotebookGlyph.CHEVRON_RIGHT -> {
                drawLine(tint, Offset(w * 0.36f, h * 0.22f), Offset(w * 0.66f, h * 0.50f), sw * 1.15f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.50f), Offset(w * 0.36f, h * 0.78f), sw * 1.15f, StrokeCap.Round)
            }
            NotebookGlyph.RESET_ZOOM -> {
                drawCircle(tint, w * 0.28f, Offset(w * 0.48f, h * 0.48f), style = stroke)
                drawLine(tint, Offset(w * 0.68f, h * 0.68f), Offset(w * 0.86f, h * 0.86f), sw * 1.2f, StrokeCap.Round)
            }
            NotebookGlyph.SMART_SHAPE -> {
                val shape = Path().apply {
                    moveTo(w * 0.22f, h * 0.76f)
                    lineTo(w * 0.46f, h * 0.22f)
                    lineTo(w * 0.78f, h * 0.76f)
                    close()
                }
                drawPath(shape, tint, style = stroke)
                drawCircle(tint, sw * 1.1f, Offset(w * 0.78f, h * 0.24f))
            }
        }
    }
}
internal fun DrawingTool.toGlyph(): NotebookGlyph = when (this) {
    DrawingTool.PEN -> NotebookGlyph.PEN
    DrawingTool.FINELINER -> NotebookGlyph.FINELINER
    DrawingTool.PENCIL -> NotebookGlyph.PENCIL
    DrawingTool.MARKER -> NotebookGlyph.MARKER
    DrawingTool.HIGHLIGHTER -> NotebookGlyph.HIGHLIGHTER
    DrawingTool.ERASER -> NotebookGlyph.ERASER
    DrawingTool.TEXT -> NotebookGlyph.TEXT
    DrawingTool.LINE -> NotebookGlyph.LINE
    DrawingTool.ARROW -> NotebookGlyph.ARROW
    DrawingTool.RECTANGLE -> NotebookGlyph.RECTANGLE
    DrawingTool.ELLIPSE -> NotebookGlyph.ELLIPSE
    DrawingTool.TRIANGLE -> NotebookGlyph.TRIANGLE
    DrawingTool.DIAMOND -> NotebookGlyph.DIAMOND
    DrawingTool.PENTAGON -> NotebookGlyph.PENTAGON
    DrawingTool.HEXAGON -> NotebookGlyph.HEXAGON
    DrawingTool.PARALLELOGRAM -> NotebookGlyph.PARALLELOGRAM
    DrawingTool.TRAPEZOID -> NotebookGlyph.TRAPEZOID
    DrawingTool.STAR -> NotebookGlyph.STAR
    DrawingTool.EYEDROPPER -> NotebookGlyph.EYEDROPPER
    DrawingTool.PAN -> NotebookGlyph.PAN
}
