package com.example.notebookia

import androidx.compose.ui.geometry.Offset
import com.example.notebookia.ui.ink.ShapeKind
import com.example.notebookia.ui.ink.recognizeShapeFromPoints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class ShapeRecognizerTest {

    @Test
    fun recognizesLine() {
        val pts = (0..25).map { i ->
            val t = i / 25f
            Offset(100f + 300f * t, 200f + 3f * sin(t * PI.toFloat()))
        }
        val result = recognizeShapeFromPoints(pts)
        assertNotNull(result)
        assertEquals(ShapeKind.LINE, result?.kind)
    }

    @Test
    fun recognizesArrow() {
        val pts = buildList {
            for (i in 0..20) add(Offset(100f + i * 15f, 300f)) // shaft 100..400
            for (i in 1..6) add(Offset(400f - i * 8f, 300f - i * 7f)) // top wing back
            for (i in 1..6) add(Offset(352f + i * 8f, 258f + i * 7f)) // return to tip
            for (i in 1..6) add(Offset(400f - i * 8f, 300f + i * 7f)) // bottom wing back
        }
        val result = recognizeShapeFromPoints(pts)
        assertNotNull(result)
        assertEquals(ShapeKind.ARROW, result?.kind)
    }

    @Test
    fun recognizesCircleAndWideEllipse() {
        val circle = (0..48).map { i ->
            val a = (2 * PI * i / 48).toFloat()
            Offset(400f + 120f * cos(a), 400f + 120f * sin(a))
        }
        assertEquals(ShapeKind.ELLIPSE, recognizeShapeFromPoints(circle)?.kind)

        val wideEllipse = (0..48).map { i ->
            val a = (2 * PI * i / 48).toFloat()
            Offset(400f + 220f * cos(a), 400f + 90f * sin(a))
        }
        assertEquals(ShapeKind.ELLIPSE, recognizeShapeFromPoints(wideEllipse)?.kind)
    }

    @Test
    fun recognizesRectangle() {
        val pts = buildList {
            for (i in 0..12) add(Offset(100f + i * 25f, 100f))
            for (i in 1..10) add(Offset(400f, 100f + i * 18f))
            for (i in 1..12) add(Offset(400f - i * 25f, 280f))
            for (i in 1..10) add(Offset(100f, 280f - i * 18f))
        }
        val result = recognizeShapeFromPoints(pts)
        assertNotNull(result)
        assertEquals(ShapeKind.RECTANGLE, result?.kind)
    }

    @Test
    fun recognizesTriangle() {
        val a = Offset(300f, 100f)
        val b = Offset(460f, 340f)
        val c = Offset(140f, 340f)
        val pts = buildList {
            for (i in 0..15) add(lerp(a, b, i / 15f))
            for (i in 1..15) add(lerp(b, c, i / 15f))
            for (i in 1..15) add(lerp(c, a, i / 15f))
        }
        val result = recognizeShapeFromPoints(pts)
        assertNotNull(result)
        assertEquals(ShapeKind.TRIANGLE, result?.kind)
        assertEquals(3, result?.vertices?.size)
    }

    @Test
    fun ignoresFreehandWave() {
        val wave = (0..30).map { i ->
            val x = 100f + i * 14f
            val y = 300f + 70f * sin(i * 0.6f)
            Offset(x, y)
        }
        assertNull(recognizeShapeFromPoints(wave))
    }

    private fun lerp(a: Offset, b: Offset, t: Float): Offset =
        Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
}
