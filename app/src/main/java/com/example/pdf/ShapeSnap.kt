package com.example.pdf

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Clean geometric shape recognized from a freehand stroke.
 * Adapted from bearcraft-studios/pdfcraft-android (Apache-2.0).
 */
sealed class SnappedShape {
    data class Line(val from: Offset, val to: Offset) : SnappedShape()
    data class Rectangle(val left: Float, val top: Float, val right: Float, val bottom: Float) : SnappedShape()
    data class Oval(val left: Float, val top: Float, val right: Float, val bottom: Float) : SnappedShape()
    data class Polygon(val vertices: List<Offset>) : SnappedShape()

    /** Returns densified normalized outline points so smooth-curve ink renderers keep straight edges crisp. */
    fun outline(edgeStep: Float = 0.008f): List<Offset> = when (this) {
        is Line -> densify(listOf(from, to), edgeStep)
        is Rectangle -> densify(
            listOf(
                Offset(left, top),
                Offset(right, top),
                Offset(right, bottom),
                Offset(left, bottom),
                Offset(left, top)
            ),
            edgeStep
        )
        is Oval -> (0..48).map { i ->
            val a = i / 48.0 * 2.0 * Math.PI
            Offset(
                ((left + right) / 2f + (right - left) / 2f * cos(a)).toFloat(),
                ((top + bottom) / 2f + (bottom - top) / 2f * sin(a)).toFloat()
            )
        }
        is Polygon -> densify(vertices + vertices.first(), edgeStep)
    }

    private fun densify(corners: List<Offset>, edgeStep: Float): List<Offset> {
        val out = mutableListOf(corners.first())
        for (i in 1 until corners.size) {
            val a = corners[i - 1]
            val b = corners[i]
            val n = ((b - a).getDistance() / edgeStep).toInt().coerceIn(1, 256)
            for (k in 1..n) {
                val t = k.toFloat() / n
                out.add(Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
            }
        }
        return out
    }
}

/**
 * Recognizes freehand strokes (normalized 0..1 page coordinates) as a straight line,
 * rectangle, oval, or polygon (triangle–hexagon), or returns null to keep freehand.
 *
 * Adapted from bearcraft-studios/pdfcraft-android (Apache-2.0).
 */
object ShapeSnap {
    fun recogniseNormalized(points: List<Offset>): SnappedShape? {
        if (points.size < 3) return null
        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        val diag = hypot(maxX - minX, maxY - minY)
        if (diag < 0.025f) return null

        val length = pathLength(points)
        if (length <= 0.001f) return null
        val first = points.first()
        val last = points.last()
        val chord = (last - first).getDistance()

        // Straight line
        if (chord > 0.85f * length) {
            val dev = points.maxOf { distanceToSegment(it, first, last) }
            return if (dev <= max(0.012f, 0.06f * chord)) SnappedShape.Line(first, last) else null
        }

        // Closed shape
        if ((last - first).getDistance() > 0.22f * length || length < 1.5f * diag) return null
        val pts = resample(points, 64)
        val w = maxX - minX
        val h = maxY - minY
        if (w < 0.015f || h < 0.015f) return null

        val simplified = simplify(pts + pts.first(), 0.08f * diag).dropLast(1)
        val corners = mergeClose(simplified, 0.12f * diag)

        val ovalErr = ovalError(pts, minX, minY, maxX, maxY)
        val rectErr = rectError(pts, minX, minY, maxX, maxY)
        return when {
            corners.size == 4 && rectErr < 0.055f && rectErr < ovalErr ->
                SnappedShape.Rectangle(minX, minY, maxX, maxY)
            ovalErr < 0.095f && (corners.size > 4 || corners.size < 3 || ovalErr < rectErr * 0.7f) ->
                SnappedShape.Oval(minX, minY, maxX, maxY)
            corners.size in 3..6 && polygonError(pts, corners) < 0.05f * diag ->
                SnappedShape.Polygon(corners)
            else -> null
        }
    }

    private fun pathLength(p: List<Offset>): Float {
        var l = 0f
        for (i in 1 until p.size) l += (p[i] - p[i - 1]).getDistance()
        return l
    }

    private fun distanceToSegment(p: Offset, a: Offset, b: Offset): Float {
        val ab = b - a
        val len2 = ab.x * ab.x + ab.y * ab.y
        if (len2 == 0f) return (p - a).getDistance()
        val t = (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / len2).coerceIn(0f, 1f)
        return (p - Offset(a.x + t * ab.x, a.y + t * ab.y)).getDistance()
    }

    private fun resample(p: List<Offset>, n: Int): List<Offset> {
        val total = pathLength(p)
        if (total == 0f) return listOf(p.first())
        val step = total / (n - 1)
        val out = mutableListOf(p.first())
        var acc = 0f
        var prev = p.first()
        var i = 1
        while (i < p.size && out.size < n) {
            val cur = p[i]
            val d = (cur - prev).getDistance()
            if (acc + d >= step && d > 0f) {
                val t = (step - acc) / d
                val q = Offset(prev.x + t * (cur.x - prev.x), prev.y + t * (cur.y - prev.y))
                out.add(q)
                prev = q
                acc = 0f
            } else {
                acc += d
                prev = cur
                i++
            }
        }
        while (out.size < n) out.add(p.last())
        return out
    }

    private fun simplify(p: List<Offset>, tol: Float): List<Offset> {
        if (p.size < 3) return p
        var maxD = 0f
        var at = 0
        for (i in 1 until p.size - 1) {
            val d = distanceToSegment(p[i], p.first(), p.last())
            if (d > maxD) {
                maxD = d
                at = i
            }
        }
        if (p.first() == p.last() || (p.first() - p.last()).getDistance() < 1e-4f) {
            var far = 0f
            for (i in 1 until p.size - 1) {
                val d = (p[i] - p.first()).getDistance()
                if (d > far) {
                    far = d
                    at = i
                }
            }
            maxD = Float.MAX_VALUE
        }
        if (maxD <= tol || at == 0) return listOf(p.first(), p.last())
        val a = simplify(p.subList(0, at + 1), tol)
        val b = simplify(p.subList(at, p.size), tol)
        return a.dropLast(1) + b
    }

    private fun mergeClose(p: List<Offset>, d: Float): List<Offset> {
        if (p.isEmpty()) return p
        val out = mutableListOf(p.first())
        for (i in 1 until p.size) {
            if ((p[i] - out.last()).getDistance() >= d) out.add(p[i])
        }
        if (out.size > 1 && (out.last() - out.first()).getDistance() < d) out.removeAt(out.lastIndex)
        return out
    }

    private fun ovalError(pts: List<Offset>, minX: Float, minY: Float, maxX: Float, maxY: Float): Float {
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        val rx = ((maxX - minX) / 2f).coerceAtLeast(1e-4f)
        val ry = ((maxY - minY) / 2f).coerceAtLeast(1e-4f)
        return pts.map { p ->
            val dx = (p.x - cx) / rx
            val dy = (p.y - cy) / ry
            abs(hypot(dx, dy) - 1f)
        }.average().toFloat()
    }

    private fun rectError(pts: List<Offset>, minX: Float, minY: Float, maxX: Float, maxY: Float): Float {
        val scale = max(maxX - minX, maxY - minY).coerceAtLeast(1e-4f)
        return pts.map { p ->
            val d = min(
                min(abs(p.x - minX), abs(maxX - p.x)),
                min(abs(p.y - minY), abs(maxY - p.y))
            )
            d / scale
        }.average().toFloat()
    }

    private fun polygonError(pts: List<Offset>, corners: List<Offset>): Float {
        if (corners.size < 3) return Float.MAX_VALUE
        return pts.map { p ->
            var best = Float.MAX_VALUE
            for (i in corners.indices) {
                val a = corners[i]
                val b = corners[(i + 1) % corners.size]
                best = min(best, distanceToSegment(p, a, b))
            }
            best
        }.average().toFloat()
    }
}
