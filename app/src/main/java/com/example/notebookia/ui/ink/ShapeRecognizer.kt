package com.example.notebookia.ui.ink

import androidx.compose.ui.geometry.Offset
import androidx.ink.brush.compose.composeColor
import androidx.ink.strokes.StrokeInput
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

internal data class RecognizedShape(
    val kind: ShapeKind,
    val start: Offset,
    val end: Offset,
    val vertices: List<Offset>? = null,
)

internal fun recognizeInkShape(ink: CanvasElement.Ink): CanvasElement.Shape? {
    val stroke = ink.stroke
    val batch = stroke.inputs
    if (batch.size < 8) return null

    val reusable = StrokeInput()
    val sampleStep = max(1, batch.size / 800)
    val rawPoints = ArrayList<Offset>(min(batch.size, 800) + 1)
    var index = 0
    while (index < batch.size) {
        batch.populate(index, reusable)
        rawPoints += Offset(reusable.x, reusable.y)
        index += sampleStep
    }
    if (index - sampleStep != batch.size - 1) {
        batch.populate(batch.size - 1, reusable)
        rawPoints += Offset(reusable.x, reusable.y)
    }

    val recognized = recognizeShapeFromPoints(rawPoints) ?: return null
    return CanvasElement.Shape(
        id = ink.id,
        layerId = ink.layerId,
        kind = recognized.kind,
        start = recognized.start,
        end = recognized.end,
        color = stroke.brush.composeColor,
        strokeWidth = stroke.brush.size,
        vertices = recognized.vertices,
        pageIndex = ink.pageIndex,
    )
}

internal fun recognizeShapeFromPoints(rawPoints: List<Offset>): RecognizedShape? {
    if (rawPoints.size < 8) return null

    val minX = rawPoints.minOf { it.x }
    val maxX = rawPoints.maxOf { it.x }
    val minY = rawPoints.minOf { it.y }
    val maxY = rawPoints.maxOf { it.y }
    val w = maxX - minX
    val h = maxY - minY
    val diag = hypot(w, h)
    if (diag < 42f) return null

    val start = rawPoints.first()
    val end = rawPoints.last()
    val chord = distPoints(start, end)
    var pathLen = 0f
    for (i in 1 until rawPoints.size) pathLen += distPoints(rawPoints[i - 1], rawPoints[i])
    if (pathLen <= 0f) return null

    // 1. Open strokes: Line or single-stroke Arrow
    if (chord > max(26f, diag * 0.28f)) {
        // Check straight Line
        if (chord / pathLen >= 0.92f) {
            val maxDev = rawPoints.maxOf { distancePointToSegment(it, start, end) }
            if (maxDev <= max(10f, diag * 0.055f)) {
                val (snappedStart, snappedEnd) = snapAxisAlignedSegment(start, end)
                return RecognizedShape(ShapeKind.LINE, snappedStart, snappedEnd)
            }
        }

        // Check single-stroke Arrow (shaft from start -> tip, then head wings back near tip)
        detectArrow(rawPoints, start, diag)?.let { return it }
        return null
    }

    // 2. Closed shapes: Triangle, Ellipse / Circle, Rectangle / Square
    if (w < 24f || h < 24f) return null
    if (chord > max(32f, diag * 0.34f)) return null

    val resampled = resampleEquidistant(rawPoints, 64)
    val rx = w / 2f
    val ry = h / 2f
    val cx = (minX + maxX) / 2f
    val cy = (minY + maxY) / 2f

    // Normalized coordinates in [-1, 1] x [-1, 1]
    val normPts = resampled.map { Offset((it.x - cx) / rx, (it.y - cy) / ry) }

    // Shoelace polygon area ratio relative to bounding box area (w * h)
    val polyArea = abs(shoelaceArea(resampled))
    val areaRatio = polyArea / (w * h)

    recognizeRegularPolygonOrStar(resampled, diag, areaRatio)?.let { return it }

    // Score A: Ellipse fit (normalized radius should stay near 1.0)
    val radii = normPts.map { hypot(it.x, it.y) }
    val meanNormR = radii.average().toFloat()
    val ellipseDeviation = radii.map { abs(it - 1f) }.average().toFloat()
    val ellipseStdDev = sqrt(
        radii.sumOf { ((it - meanNormR) * (it - meanNormR)).toDouble() } / radii.size,
    ).toFloat()
    val ellipseError = ellipseDeviation * 0.65f + ellipseStdDev * 0.35f

    // Score B: Rectangle fit (points lie near |nx|=1 or |ny|=1, and visit corners)
    val rectEdgeDists = normPts.map { p ->
        val dx = abs(abs(p.x) - 1f)
        val dy = abs(abs(p.y) - 1f)
        min(dx, dy)
    }
    val rectError = rectEdgeDists.average().toFloat()
    val maxRectDist = rectEdgeDists.maxOrNull() ?: 1f
    val cornersVisited = countVisitedCorners(normPts)

    // Score C: Triangle fit (find 3 extremal vertices and measure distance to triangle edges)
    val triVertices = findTriangleVertices(resampled)
    val triEdgeError = if (triVertices != null) {
        val (v1, v2, v3) = triVertices
        resampled.map { p ->
            min(
                distancePointToSegment(p, v1, v2),
                min(distancePointToSegment(p, v2, v3), distancePointToSegment(p, v3, v1)),
            ) / diag
        }.average().toFloat()
    } else {
        1f
    }
    val triAreaRatio = if (triVertices != null) {
        abs(triangleArea(triVertices.first, triVertices.second, triVertices.third)) / (w * h)
    } else {
        0f
    }

    // Decision using both geometric fit errors and area ratio invariant:
    // - Triangle: areaRatio ~ 0.30..0.63, triEdgeError small
    // - Ellipse:  areaRatio ~ 0.62..0.88, ellipseError small, cornersVisited <= 2
    // - Rectangle: areaRatio ~ 0.78..1.05, rectError small, cornersVisited >= 3
    if (
        triVertices != null &&
        triAreaRatio in 0.24f..0.60f &&
        areaRatio in 0.24f..0.64f &&
        triEdgeError <= 0.075f &&
        cornersVisited <= 2
    ) {
        val (v1, v2, v3) = triVertices
        val cleanVertices = snapTriangleVertices(listOf(v1, v2, v3))
        return RecognizedShape(
            kind = ShapeKind.TRIANGLE,
            start = Offset(minX, minY),
            end = Offset(maxX, maxY),
            vertices = cleanVertices,
        )
    }

    val isRectangle = rectError <= 0.145f &&
            maxRectDist <= 0.42f &&
            cornersVisited >= 3 &&
            areaRatio >= 0.78f &&
            (rectError + 0.02f < ellipseError || areaRatio >= 0.87f)

    if (isRectangle) {
        return RecognizedShape(
            kind = ShapeKind.RECTANGLE,
            start = Offset(minX, minY),
            end = Offset(maxX, maxY),
        )
    }

    val isEllipse = ellipseError <= 0.155f &&
            ellipseStdDev <= 0.18f &&
            areaRatio in 0.60f..0.90f &&
            cornersVisited <= 2

    if (isEllipse) {
        // Snap nearly-circular strokes to exact circle if aspect is close to 1
        val aspect = min(w, h) / max(w, h)
        return if (aspect >= 0.88f) {
            val side = (w + h) / 2f
            RecognizedShape(
                kind = ShapeKind.ELLIPSE,
                start = Offset(cx - side / 2f, cy - side / 2f),
                end = Offset(cx + side / 2f, cy + side / 2f),
            )
        } else {
            RecognizedShape(
                kind = ShapeKind.ELLIPSE,
                start = Offset(minX, minY),
                end = Offset(maxX, maxY),
            )
        }
    }

    // Fallback for slightly messy triangles that still clearly form 3 edges
    if (
        triVertices != null &&
        triAreaRatio in 0.26f..0.58f &&
        areaRatio in 0.26f..0.62f &&
        triEdgeError <= 0.095f
    ) {
        val (v1, v2, v3) = triVertices
        return RecognizedShape(
            kind = ShapeKind.TRIANGLE,
            start = Offset(minX, minY),
            end = Offset(maxX, maxY),
            vertices = snapTriangleVertices(listOf(v1, v2, v3)),
        )
    }

    recognizeAdditionalPolygon(resampled, diag, areaRatio)?.let { return it }

    return null
}

private fun recognizeRegularPolygonOrStar(
    pointsWithClosingPoint: List<Offset>,
    diagonal: Float,
    areaRatio: Float,
): RecognizedShape? {
    val points = if (
        distPoints(pointsWithClosingPoint.first(), pointsWithClosingPoint.last()) < diagonal * .30f
    ) {
        pointsWithClosingPoint.dropLast(1)
    } else {
        pointsWithClosingPoint
    }
    if (points.size < 12) return null

    val simplified = simplifyClosedPolygon(points, diagonal * .035f)
    if (simplified.size !in 4..12) return null
    val center = Offset(
        simplified.map { it.x }.average().toFloat(),
        simplified.map { it.y }.average().toFloat(),
    )
    val radii = simplified.map { distPoints(it, center) }
    val meanRadius = radii.average().toFloat().coerceAtLeast(1f)
    val radiusVariation = radii.map { abs(it - meanRadius) }.average().toFloat() / meanRadius
    val edges = simplified.indices.map { index ->
        distPoints(simplified[index], simplified[(index + 1) % simplified.size])
    }
    val meanEdge = edges.average().toFloat().coerceAtLeast(1f)
    val edgeVariation = edges.map { abs(it - meanEdge) }.average().toFloat() / meanEdge

    if (simplified.size == 5 || simplified.size == 6) {
        if (radiusVariation < .48f && edgeVariation < .62f && areaRatio in .38f.. .82f) {
            return RecognizedShape(
                kind = if (simplified.size == 5) ShapeKind.PENTAGON else ShapeKind.HEXAGON,
                start = Offset(points.minOf { it.x }, points.minOf { it.y }),
                end = Offset(points.maxOf { it.x }, points.maxOf { it.y }),
                vertices = simplified,
            )
        }
    }

    if (simplified.size == 10) {
        val evenRadius = radii.filterIndexed { index, _ -> index % 2 == 0 }.average().toFloat()
        val oddRadius = radii.filterIndexed { index, _ -> index % 2 != 0 }.average().toFloat()
        val outerRadius = max(evenRadius, oddRadius)
        val innerRadius = min(evenRadius, oddRadius)
        if (
            innerRadius > 0f &&
            outerRadius / innerRadius > 1.18f &&
            areaRatio in .12f.. .82f
        ) {
            return RecognizedShape(
                kind = ShapeKind.STAR,
                start = Offset(points.minOf { it.x }, points.minOf { it.y }),
                end = Offset(points.maxOf { it.x }, points.maxOf { it.y }),
                vertices = simplified,
            )
        }
    }

    if (simplified.size == 5 && areaRatio < .72f) {
        val inputRadii = points.map { distPoints(it, center) }
        val maxRadius = inputRadii.maxOrNull() ?: 0f
        val minRadius = inputRadii.minOrNull() ?: maxRadius
        if (maxRadius > 0f && minRadius / maxRadius < .72f) {
            return RecognizedShape(
                kind = ShapeKind.STAR,
                start = Offset(points.minOf { it.x }, points.minOf { it.y }),
                end = Offset(points.maxOf { it.x }, points.maxOf { it.y }),
            )
        }
    }
    return null
}

private fun simplifyClosedPolygon(points: List<Offset>, tolerance: Float): List<Offset> {
    val center = Offset(
        points.map { it.x }.average().toFloat(),
        points.map { it.y }.average().toFloat(),
    )
    val anchorIndex = points.indices.maxByOrNull { distPoints(points[it], center) } ?: return points
    val rotated = points.drop(anchorIndex) + points.take(anchorIndex)
    val splitIndex = (1 until rotated.size).maxByOrNull { distPoints(rotated[0], rotated[it]) }
        ?: return points

    fun simplifyOpen(line: List<Offset>): List<Offset> {
        if (line.size <= 2) return line
        val keep = BooleanArray(line.size)
        keep[0] = true
        keep[line.lastIndex] = true
        fun split(first: Int, last: Int) {
            if (last <= first + 1) return
            var farthestIndex = -1
            var farthestDistance = 0f
            for (index in first + 1 until last) {
                val distance = distancePointToSegment(line[index], line[first], line[last])
                if (distance > farthestDistance) {
                    farthestDistance = distance
                    farthestIndex = index
                }
            }
            if (farthestDistance > tolerance && farthestIndex >= 0) {
                keep[farthestIndex] = true
                split(first, farthestIndex)
                split(farthestIndex, last)
            }
        }
        split(0, line.lastIndex)
        return line.filterIndexed { index, _ -> keep[index] }
    }

    val firstHalf = simplifyOpen(rotated.subList(0, splitIndex + 1))
    val secondHalf = simplifyOpen(rotated.subList(splitIndex, rotated.size) + rotated.first())
    val vertices = firstHalf + secondHalf.drop(1).dropLast(1)
    return vertices.fold(mutableListOf()) { result, point ->
        if (result.isEmpty() || distPoints(result.last(), point) > tolerance * .35f) result += point
        result
    }
}

private fun recognizeAdditionalPolygon(
    pointsWithClosingPoint: List<Offset>,
    diagonal: Float,
    areaRatio: Float,
): RecognizedShape? {
    if (pointsWithClosingPoint.size < 24) return null
    val points = if (distPoints(pointsWithClosingPoint.first(), pointsWithClosingPoint.last()) < diagonal * .18f) {
        pointsWithClosingPoint.dropLast(1)
    } else {
        pointsWithClosingPoint
    }
    val count = points.size
    if (count < 12) return null

    val cornerScores = FloatArray(count)
    for (index in points.indices) {
        val point = points[index]
        val previous = points[(index - 3 + count) % count]
        val next = points[(index + 3) % count]
        val ax = previous.x - point.x
        val ay = previous.y - point.y
        val bx = next.x - point.x
        val by = next.y - point.y
        val denominator = hypot(ax, ay) * hypot(bx, by)
        if (denominator <= 0f) continue
        val interiorAngle = acos(((ax * bx + ay * by) / denominator).coerceIn(-1f, 1f))
        cornerScores[index] = Math.PI.toFloat() - interiorAngle
    }

    val candidates = points.indices.filter { index ->
        val score = cornerScores[index]
        score >= .50f && (-2..2).all { offset ->
            offset == 0 || score >= cornerScores[(index + offset + count) % count]
        }
    }.sorted()
    if (candidates.isEmpty()) return null

    val groups = mutableListOf<MutableList<Int>>()
    candidates.forEach { candidate ->
        val lastGroup = groups.lastOrNull()
        if (lastGroup == null || candidate - lastGroup.last() > 6) {
            groups += mutableListOf(candidate)
        } else {
            lastGroup += candidate
        }
    }
    if (groups.size > 1 && groups.first().first() + count - groups.last().last() <= 6) {
        groups.first().addAll(groups.removeAt(groups.lastIndex))
    }
    val vertices = groups.map { group -> group.maxBy { cornerScores[it] } }
        .sorted()
        .map { points[it] }
    if (vertices.size !in 4..10) return null

    val error = points.map { point ->
        vertices.indices.minOf { index ->
            distancePointToSegment(point, vertices[index], vertices[(index + 1) % vertices.size])
        }
    }.average().toFloat() / diagonal
    if (error > .12f) return null

    val edgeLengths = vertices.indices.map { index ->
        distPoints(vertices[index], vertices[(index + 1) % vertices.size])
    }
    val meanEdge = edgeLengths.average().toFloat().coerceAtLeast(1f)
    val edgeVariation = edgeLengths.map { abs(it - meanEdge) }.average().toFloat() / meanEdge
    val cx = vertices.map { it.x }.average().toFloat()
    val cy = vertices.map { it.y }.average().toFloat()
    val radii = vertices.map { hypot(it.x - cx, it.y - cy) }
    val meanRadius = radii.average().toFloat().coerceAtLeast(1f)
    val radiusVariation = radii.map { abs(it - meanRadius) }.average().toFloat() / meanRadius

    if (vertices.size == 5 && areaRatio < .72f) {
        val inputRadii = points.map { distPoints(it, Offset(cx, cy)) }
        val maxInputRadius = inputRadii.maxOrNull() ?: 0f
        val minInputRadius = inputRadii.minOrNull() ?: maxInputRadius
        if (maxInputRadius > 0f && minInputRadius / maxInputRadius < .72f) {
            return RecognizedShape(
                kind = ShapeKind.STAR,
                start = Offset(points.minOf { it.x }, points.minOf { it.y }),
                end = Offset(points.maxOf { it.x }, points.maxOf { it.y }),
            )
        }
    }

    val kind = when (vertices.size) {
        4 -> {
            val vectors = vertices.indices.map { index ->
                val a = vertices[index]
                val b = vertices[(index + 1) % vertices.size]
                Offset(b.x - a.x, b.y - a.y)
            }
            fun parallel(first: Offset, second: Offset): Boolean {
                val cross = first.x * second.y - first.y * second.x
                val scale = hypot(first.x, first.y) * hypot(second.x, second.y)
                return scale > 0f && abs(cross) / scale < .22f
            }
            val oppositeA = parallel(vectors[0], vectors[2])
            val oppositeB = parallel(vectors[1], vectors[3])
            when {
                oppositeA && oppositeB && edgeVariation < .28f && areaRatio < .82f -> ShapeKind.DIAMOND
                oppositeA && oppositeB -> ShapeKind.PARALLELOGRAM
                oppositeA || oppositeB -> ShapeKind.TRAPEZOID
                areaRatio in .38f.. .72f -> ShapeKind.DIAMOND
                else -> null
            }
        }
        5 -> if (edgeVariation < .68f && radiusVariation < .60f) ShapeKind.PENTAGON else null
        6 -> if (edgeVariation < .68f && radiusVariation < .60f) ShapeKind.HEXAGON else null
        10 -> if (edgeVariation < .78f && radiusVariation > .08f) ShapeKind.STAR else null
        else -> null
    } ?: return null

    val minX = points.minOf { it.x }
    val maxX = points.maxOf { it.x }
    val minY = points.minOf { it.y }
    val maxY = points.maxOf { it.y }
    return RecognizedShape(
        kind = kind,
        start = Offset(minX, minY),
        end = Offset(maxX, maxY),
        vertices = vertices,
    )
}

private fun detectArrow(
    points: List<Offset>,
    start: Offset,
    diag: Float,
): RecognizedShape? {
    if (points.size < 10) return null

    // Find farthest point from start -> tip candidate
    var tipIdx = 0
    var maxDistFromStart = 0f
    for (i in points.indices) {
        val d = distPoints(start, points[i])
        if (d > maxDistFromStart) {
            maxDistFromStart = d
            tipIdx = i
        }
    }

    // Tip must occur after a meaningful shaft and leave room for arrowhead strokes
    if (tipIdx < points.size / 2 || tipIdx >= points.size - 3) return null
    val tip = points[tipIdx]
    val shaftLen = distPoints(start, tip)
    if (shaftLen < max(42f, diag * 0.55f)) return null

    // Shaft must be reasonably straight
    var shaftPathLen = 0f
    for (i in 1..tipIdx) shaftPathLen += distPoints(points[i - 1], points[i])
    if (shaftPathLen <= 0f || shaftLen / shaftPathLen < 0.90f) return null
    val shaftMaxDev = (0..tipIdx).maxOf { distancePointToSegment(points[it], start, tip) }
    if (shaftMaxDev > max(12f, shaftLen * 0.08f)) return null

    // Head strokes after tip must stay near the tip and bend backward along the shaft
    val headPoints = points.subList(tipIdx, points.size)
    var headPathLen = 0f
    for (i in 1 until headPoints.size) headPathLen += distPoints(headPoints[i - 1], headPoints[i])
    if (headPathLen < max(16f, shaftLen * 0.10f) || headPathLen > shaftLen * 0.85f) return null

    val maxHeadDistFromTip = headPoints.maxOf { distPoints(tip, it) }
    if (maxHeadDistFromTip > shaftLen * 0.45f || maxHeadDistFromTip < max(12f, shaftLen * 0.08f)) {
        return null
    }

    // Ensure arrowhead points actually turn back toward start (not continuing forward)
    val shaftDirX = (tip.x - start.x) / shaftLen
    val shaftDirY = (tip.y - start.y) / shaftLen
    val goesBackward = headPoints.any { p ->
        val vx = p.x - tip.x
        val vy = p.y - tip.y
        val proj = vx * shaftDirX + vy * shaftDirY
        proj < -max(8f, shaftLen * 0.06f)
    }
    if (!goesBackward) return null

    val (snappedStart, snappedTip) = snapAxisAlignedSegment(start, tip)
    return RecognizedShape(ShapeKind.ARROW, snappedStart, snappedTip)
}

private fun resampleEquidistant(points: List<Offset>, count: Int): List<Offset> {
    if (points.size <= 1 || count <= 1) return points
    var totalLen = 0f
    for (i in 1 until points.size) totalLen += distPoints(points[i - 1], points[i])
    if (totalLen <= 0f) return List(count) { points.first() }

    val step = totalLen / (count - 1)
    val result = ArrayList<Offset>(count)
    result += points.first()

    var accumulated = 0f
    var prev = points.first()
    var i = 1
    while (i < points.size && result.size < count) {
        val curr = points[i]
        val segLen = distPoints(prev, curr)
        if (accumulated + segLen >= step) {
            val t = ((step - accumulated) / segLen).coerceIn(0f, 1f)
            val interpolated = Offset(
                x = prev.x + t * (curr.x - prev.x),
                y = prev.y + t * (curr.y - prev.y),
            )
            result += interpolated
            prev = interpolated
            accumulated = 0f
        } else {
            accumulated += segLen
            prev = curr
            i++
        }
    }
    while (result.size < count) {
        result += points.last()
    }
    return result
}

private fun countVisitedCorners(normPts: List<Offset>): Int {
    val threshold = 0.72f
    var tl = false
    var tr = false
    var bl = false
    var br = false
    for (p in normPts) {
        if (p.x <= -threshold && p.y <= -threshold) tl = true
        if (p.x >= threshold && p.y <= -threshold) tr = true
        if (p.x <= -threshold && p.y >= threshold) bl = true
        if (p.x >= threshold && p.y >= threshold) br = true
    }
    return listOf(tl, tr, bl, br).count { it }
}

private fun findTriangleVertices(points: List<Offset>): Triple<Offset, Offset, Offset>? {
    if (points.size < 6) return null
    val cx = points.map { it.x }.average().toFloat()
    val cy = points.map { it.y }.average().toFloat()
    val centroid = Offset(cx, cy)

    val v1 = points.maxByOrNull { distPoints(it, centroid) } ?: return null
    val v2 = points.maxByOrNull { distPoints(it, v1) } ?: return null
    val v3 = points.maxByOrNull { distancePointToSegment(it, v1, v2) } ?: return null

    if (distPoints(v1, v2) < 12f || distPoints(v2, v3) < 12f || distPoints(v3, v1) < 12f) {
        return null
    }
    return Triple(v1, v2, v3)
}

private fun snapTriangleVertices(vertices: List<Offset>): List<Offset> {
    if (vertices.size != 3) return vertices
    val out = vertices.toMutableList()
    // Snap nearly horizontal base/top edges within 6 degrees
    for (i in 0 until 3) {
        val j = (i + 1) % 3
        val dy = abs(out[j].y - out[i].y)
        val dx = abs(out[j].x - out[i].x)
        if (dx > 20f && dy / dx < 0.105f) {
            val avgY = (out[i].y + out[j].y) / 2f
            out[i] = out[i].copy(y = avgY)
            out[j] = out[j].copy(y = avgY)
        } else if (dy > 20f && dx / dy < 0.105f) {
            val avgX = (out[i].x + out[j].x) / 2f
            out[i] = out[i].copy(x = avgX)
            out[j] = out[j].copy(x = avgX)
        }
    }
    return out
}

private fun snapAxisAlignedSegment(start: Offset, end: Offset): Pair<Offset, Offset> {
    val angle = abs(atan2(end.y - start.y, end.x - start.x))
    val deg = Math.toDegrees(angle.toDouble())
    return when {
        deg < 5.0 || deg > 175.0 -> {
            val midY = (start.y + end.y) / 2f
            start.copy(y = midY) to end.copy(y = midY)
        }
        abs(deg - 90.0) < 5.0 -> {
            val midX = (start.x + end.x) / 2f
            start.copy(x = midX) to end.copy(x = midX)
        }
        else -> start to end
    }
}

private fun shoelaceArea(points: List<Offset>): Float {
    if (points.size < 3) return 0f
    var sum = 0f
    for (i in points.indices) {
        val p1 = points[i]
        val p2 = points[(i + 1) % points.size]
        sum += (p1.x * p2.y - p2.x * p1.y)
    }
    return sum * 0.5f
}

private fun triangleArea(a: Offset, b: Offset, c: Offset): Float =
    0.5f * ((b.x - a.x) * (c.y - a.y) - (c.x - a.x) * (b.y - a.y))

internal fun distPoints(a: Offset, b: Offset): Float = hypot(a.x - b.x, a.y - b.y)

internal fun distancePointToSegment(point: Offset, start: Offset, end: Offset): Float {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val lenSq = dx * dx + dy * dy
    if (lenSq == 0f) return distPoints(point, start)
    val t = (((point.x - start.x) * dx + (point.y - start.y) * dy) / lenSq).coerceIn(0f, 1f)
    return distPoints(point, Offset(start.x + t * dx, start.y + t * dy))
}