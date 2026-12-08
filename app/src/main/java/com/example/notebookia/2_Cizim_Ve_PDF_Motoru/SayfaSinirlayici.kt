package com.example.notebookia._2_Cizim_Ve_PDF_Motoru

import androidx.compose.ui.geometry.Rect

/** Ekrandaki gerçek sayfa sınırını belirler; kuru ve canlı çizim aynı sınırı kullanır. */
internal object SayfaSinirlayici {
    fun screenPageBounds(
        isDocumentPage: Boolean,
        isPdfPage: Boolean,
        documentBounds: Rect,
        pdfBounds: Rect,
        viewportBounds: Rect,
    ): Rect = when {
        isDocumentPage -> documentBounds
        isPdfPage -> pdfBounds
        else -> viewportBounds
    }
}
