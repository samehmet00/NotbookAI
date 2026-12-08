package com.example.notebookia._2_Cizim_Ve_PDF_Motoru
import android.graphics.Matrix as AndroidMatrix
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Matrix as ComposeMatrix
import androidx.compose.ui.graphics.setFrom
/** Dokunma noktalarını ekrandan bağımsız sayfa koordinatlarına çevirir. */
internal object KalemVeKoordinat {
    fun screenToWorld(
        screenPoint: Offset,
        scale: Float,
        screenOrigin: Offset,
    ): Offset {
        val safeScale = scale.takeIf { it.isFinite() && it > 0f } ?: 1f
        return Offset(
            x = (screenPoint.x - screenOrigin.x) / safeScale,
            y = (screenPoint.y - screenOrigin.y) / safeScale,
        )
    }
    /** Kırpılmış viewport içinde başlayan katmanın yerel dokunmasını sayfa koordinatına taşır. */
    fun pointerToWorldMatrix(
        scale: Float,
        screenOrigin: Offset,
        localScreenOrigin: Offset = Offset.Zero,
    ): ComposeMatrix {
        val safeScale = scale.takeIf { it.isFinite() && it > 0f } ?: 1f
        val localOrigin = screenOrigin - localScreenOrigin
        val inverseScale = 1f / safeScale
        val androidMatrix = AndroidMatrix().apply {
            setValues(
                floatArrayOf(
                    inverseScale, 0f, -localOrigin.x * inverseScale,
                    0f, inverseScale, -localOrigin.y * inverseScale,
                    0f, 0f, 1f,
                ),
            )
        }
        return ComposeMatrix().apply { setFrom(androidMatrix) }
    }

    /**
     * Aynı kamera matrisiyle çizilen içeriğin dokunma dönüşümünü, matrisi tersleyerek üretir.
     * PDF ekranında olay ve Canvas aynı tam boy viewport'tadır; ters matris böylece
     * `(ekran - sayfa başlangıcı) / zoom` hesabını birebir uygular.
     */
    fun inverseCameraMatrix(worldToScreen: AndroidMatrix): ComposeMatrix {
        val screenToWorld = AndroidMatrix()
        if (!worldToScreen.invert(screenToWorld)) return ComposeMatrix()
        return ComposeMatrix().apply { setFrom(screenToWorld) }
    }
}
