package com.example.notebookia._2_Cizim_Ve_PDF_Motoru

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/** Metin kutusunun taşıma ve boyutlandırma hareketlerini sayfa ölçeğine uyarlar. */
internal object MetinKutusuYoneticisi {
    private const val MIN_WIDTH = 80f
    private const val MIN_HEIGHT = 40f
    private const val EDGE_PADDING = 8f

    fun moveWithinPage(
        position: Offset,
        dragDeltaPx: Offset,
        zoom: Float,
        pageBounds: Rect,
        elementBounds: Rect,
    ): Offset {
        val safeZoom = zoom.takeIf { it.isFinite() && it > 0f } ?: 1f
        val proposed = position + Offset(dragDeltaPx.x / safeZoom, dragDeltaPx.y / safeZoom)
        val insetX = elementBounds.left - position.x
        val insetY = elementBounds.top - position.y
        return placeWithinPage(
            proposed,
            pageBounds,
            elementBounds.width,
            elementBounds.height,
            Offset(insetX, insetY),
        )
    }

    fun placeWithinPage(
        position: Offset,
        pageBounds: Rect,
        boxWidth: Float,
        boxHeight: Float,
        boxOffset: Offset = Offset(-4f, -4f),
    ): Offset {
        val minX = pageBounds.left - boxOffset.x
        val minY = pageBounds.top - boxOffset.y
        val maxX = (pageBounds.right - boxWidth - boxOffset.x).coerceAtLeast(minX)
        val maxY = (pageBounds.bottom - boxHeight - boxOffset.y).coerceAtLeast(minY)
        return Offset(position.x.coerceIn(minX, maxX), position.y.coerceIn(minY, maxY))
    }

    fun widthWithinPage(width: Float, position: Offset, pageBounds: Rect): Float {
        val available = (pageBounds.right - position.x - EDGE_PADDING).coerceAtLeast(MIN_WIDTH)
        return width.coerceAtLeast(MIN_WIDTH).coerceAtMost(available)
    }

    fun heightWithinPage(height: Float, position: Offset, pageBounds: Rect): Float {
        val available = (pageBounds.bottom - position.y - EDGE_PADDING).coerceAtLeast(MIN_HEIGHT)
        return height.coerceAtLeast(MIN_HEIGHT).coerceAtMost(available)
    }

    fun resizeWidth(
        currentWidth: Float,
        dragDeltaPx: Float,
        zoom: Float,
        availablePageWidth: Float,
    ): Float {
        val safeZoom = zoom.takeIf { it.isFinite() && it > 0f } ?: 1f
        val maximum = (availablePageWidth - EDGE_PADDING).coerceAtLeast(MIN_WIDTH)
        return (currentWidth + dragDeltaPx / safeZoom).coerceIn(MIN_WIDTH, maximum)
    }

    fun resizeHeight(
        currentHeight: Float,
        dragDeltaPx: Float,
        zoom: Float,
        availablePageHeight: Float,
    ): Float {
        val safeZoom = zoom.takeIf { it.isFinite() && it > 0f } ?: 1f
        val maximum = (availablePageHeight - EDGE_PADDING).coerceAtLeast(MIN_HEIGHT)
        return (currentHeight + dragDeltaPx / safeZoom).coerceIn(MIN_HEIGHT, maximum)
    }
}
