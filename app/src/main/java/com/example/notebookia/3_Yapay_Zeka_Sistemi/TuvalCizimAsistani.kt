package com.example.notebookia._3_Yapay_Zeka_Sistemi

import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.parseHexColor
import androidx.compose.ui.graphics.Color
import org.json.JSONObject

/** Yapay zekâ çizim önerilerini sınırları denetlenmiş, sayfaya uygulanabilir komutlara çevirir. */
internal data class AiCanvasCommand(
    val type: Type,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val text: String = "",
    val color: Color = Color(0xFF155EEF),
    val strokeWidth: Float = 3f,
) {
    enum class Type { LINE, ARROW, RECTANGLE, ELLIPSE, TRIANGLE, TEXT }
}

internal object TuvalCizimAsistani {
    private const val MAX_ITEMS = 64
    private const val MAX_LABEL_CHARS = 160

    fun parse(response: String): List<AiCanvasCommand>? = runCatching {
        val start = response.indexOf('{')
        val end = response.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val root = JSONObject(response.substring(start, end + 1))
        if (root.optInt("version", -1) != 1) return null
        val items = root.optJSONArray("elements") ?: return null
        if (items.length() !in 1..MAX_ITEMS) return null

        buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: return null
                val type = when (item.optString("type").lowercase()) {
                    "line" -> AiCanvasCommand.Type.LINE
                    "arrow" -> AiCanvasCommand.Type.ARROW
                    "rectangle" -> AiCanvasCommand.Type.RECTANGLE
                    "ellipse" -> AiCanvasCommand.Type.ELLIPSE
                    "triangle" -> AiCanvasCommand.Type.TRIANGLE
                    "text" -> AiCanvasCommand.Type.TEXT
                    else -> return null
                }
                val x1 = item.optDouble("x1", Double.NaN).toFloat()
                val y1 = item.optDouble("y1", Double.NaN).toFloat()
                val x2 = item.optDouble("x2", Double.NaN).toFloat()
                val y2 = item.optDouble("y2", Double.NaN).toFloat()
                if (listOf(x1, y1, x2, y2).any { !it.isFinite() || it !in 0f..1f }) return null
                val label = item.optString("text", "").take(MAX_LABEL_CHARS)
                if (type == AiCanvasCommand.Type.TEXT && label.isBlank()) return null
                val color = parseHexColor(item.optString("color", "#155EEF")) ?: return null
                val width = item.optDouble("strokeWidth", 3.0).toFloat()
                if (!width.isFinite() || width !in 1f..8f) return null
                add(AiCanvasCommand(type, x1, y1, x2, y2, label, color, width))
            }
        }
    }.getOrNull()
}
