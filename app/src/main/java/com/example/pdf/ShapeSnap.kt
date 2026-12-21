package com.example.pdf

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Clean geometric shape recognised from a freehand normalized doodle stroke (0..1 page space).
 * Adapted from pdfcraft-android's ShapeSnap algorithm (Apache-2.0 / MIT).
 */
sealed class SnappedShape {
    data class Line(val from: Pair<Float, Float>, val to: Pair<Float, Float>) : SnappedShape()
    data class Rectangle(val left: Float, val top: Float, val right: Float, val bottom: Float) : SnappedShape()
    data class Oval(val left: Float, val top: Float, val right: Float, val bottom: Float) : SnappedShape()
    data class Polygon(val vertices: List<Pair<Float, Float>>) : SnappedShape()

    /**
     * Converts the recognised shape back into a dense list of normalized stroke points so both
     * Compose Canvas and PdfBox vector burning render crisp straight edges and smooth curves.
     */
    fun toPoints(): List<Pair<Float, Float>> = when (this) {
        is Line -> densify(listOf(from, to))
        is Rectangle -> densify(
            listOf(
                left to top,
                right to top,
                right to bottom,
                left to bottom,
                left to top
            )
        )
        is Oval -> (0..48).map { i ->
            val angle = i / 48.0 * 2.0 * Math.PI
            val cx = (left + right) / 2f
            val cy = (top + bottom) / 2f
            val rx = (right - left) / 2f
            val ry = (bottom - top) / 2f
            (cx + rx * cos(angle).toFloat()) to (cy + ry * sin(angle).toFloat())
        }
        is Polygon -> densify(vertices + vertices.first())
    }

    private fun densify(corners: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
        val out = mutableListOf(corners.first())
        for (i in 1 until corners.size) {
            val a = corners[i - 1]
            val b = corners[i]
            val dist = hypot(b.first - a.first, b.second - a.second)
            val steps = (dist / EDGE_STEP_NORM).toInt().coerceIn(1, 60)
            for (k in 1..steps) {
                val t = k.toFloat() / steps.toFloat()
                out.add((a.first + (b.first - a.first) * t) to (a.second + (b.second - a.second) * t))
            }
        }
        return out
    }

    private companion object {
        const val EDGE_STEP_NORM = 0.012f
    }
}

/**
 * Recognises freehand strokes in normalized (0..1) page space as a straight line, rectangle,
 * oval/circle, or 3-to-6-sided polygon — returning null if the stroke should remain freehand.
 */
object ShapeSnap {
    fun recognise(points: List<Pair<Float, Float>>): SnappedShape? {
        if (points.size < 4) return null
        val minX = points.minOf { it.first }
        val maxX = points.maxOf { it.first }
        val minY = points.minOf { it.second }
        val maxY = points.maxOf { it.second }
        val diag = hypot(maxX - minX, maxY - minY)
        // Too small to be an intentional shape (e.g. a dot or accent mark)
        if (diag < 0.045f) return null

        val length = pathLength(points)
        if (length <= 0f) return null
        val first = points.first()
        val last = points.last()
        val chord = hypot(last.first - first.first, last.second - first.second)

        // Straight line: total length close to end-to-end distance and low max deviation
        if (chord > 0.86f * length) {
            val maxDev = points.maxOf { distanceToSegment(it, first, last) }
            return if (maxDev <= max(0.008f, 0.055f * chord)) {
                SnappedShape.Line(first, last)
            } else {
                null
            }
        }

        // Closed shapes: end point lands near start point
        if (chord > 0.22f * length || length < 1.5f * diag) return null
        val w = maxX - minX
        val h = maxY - minY
        if (w < 0.025f || h < 0.025f) return null

        val pts = resample(points, 64)
        val simplified = simplify(pts + pts.first(), 0.08f * diag).dropLast(1)
        val corners = mergeClose(simplified, 0.12f * diag)

        val ovalErr = ovalError(pts, minX, minY, maxX, maxY)
        val rectErr = rectError(pts, minX, minY, maxX, maxY)

        return when {
            corners.size == 4 && rectErr < 0.055f && rectErr < ovalErr ->
                SnappedShape.Rectangle(minX, minY, maxX, maxY)
            ovalErr < 0.095f && (corners.size > 4 || corners.size < 3 || ovalErr < rectErr * 0.72f) ->
                SnappedShape.Oval(minX, minY, maxX, maxY)
            corners.size in 3..6 && polygonError(pts, corners) < 0.048f * diag ->
                SnappedShape.Polygon(corners)
            else -> null
        }
    }

    private fun pathLength(p: List<Pair<Float, Float>>): Float {
        var total = 0f
        for (i in 1 until p.size) {
            total += hypot(p[i].first - p[i - 1].first, p[i].second - p[i - 1].second)
        }
        return total
    }

    private fun distanceToSegment(
        p: Pair<Float, Float>,
        a: Pair<Float, Float>,
        b: Pair<Float, Float>
    ): Float {
        val dx = b.first - a.first
        val dy = b.second - a.second
        val len2 = dx * dx + dy * dy
        if (len2 == 0f) return hypot(p.first - a.first, p.second - a.second)
        val t = (((p.first - a.first) * dx + (p.second - a.second) * dy) / len2).coerceIn(0f, 1f)
        val projX = a.first + t * dx
        val projY = a.second + t * dy
        return hypot(p.first - projX, p.second - projY)
    }

    private fun resample(p: List<Pair<Float, Float>>, n: Int): List<Pair<Float, Float>> {
        val total = pathLength(p)
        if (total == 0f) return listOf(p.first())
        val step = total / (n - 1)
        val out = mutableListOf(p.first())
        var acc = 0f
        var prev = p.first()
        var i = 1
        while (i < p.size && out.size < n) {
            val cur = p[i]
            val d = hypot(cur.first - prev.first, cur.second - prev.second)
            if (acc + d >= step && d > 0f) {
                val t = (step - acc) / d
                val q = (prev.first + t * (cur.first - prev.first)) to (prev.second + t * (cur.second - prev.second))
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

    private fun simplify(p: List<Pair<Float, Float>>, tol: Float): List<Pair<Float, Float>> {
        if (p.size < 3) return p
        var maxD = 0f
        var at = 0
        val start = p.first()
        val end = p.last()
        for (i in 1 until p.size - 1) {
            val d = distanceToSegment(p[i], start, end)
            if (d > maxD) {
                maxD = d
                at = i
            }
        }
        if (hypot(start.first - end.first, start.second - end.second) < 1e-4f) {
            var far = 0f
            for (i in 1 until p.size - 1) {
                val d = hypot(p[i].first - start.first, p[i].second - start.second)
                if (d > far) {
                    far = d
                    at = i
                }
            }
            maxD = Float.MAX_VALUE
        }
        if (maxD <= tol || at == 0) return listOf(start, end)
        val left = simplify(p.subList(0, at + 1), tol)
        val right = simplify(p.subList(at, p.size), tol)
        return left.dropLast(1) + right
    }

    private fun mergeClose(p: List<Pair<Float, Float>>, d: Float): List<Pair<Float, Float>> {
        val out = mutableListOf<Pair<Float, Float>>()
        for (q in p) {
            if (out.isEmpty() || hypot(q.first - out.last().first, q.second - out.last().second) >= d) {
                out.add(q)
            }
        }
        while (out.size > 2 && hypot(out.first().first - out.last().first, out.first().second - out.last().second) < d) {
            out.removeAt(out.lastIndex)
        }
        return out
    }

    private fun rectError(p: List<Pair<Float, Float>>, l: Float, t: Float, r: Float, b: Float): Float {
        val size = max(r - l, b - t).coerceAtLeast(1e-4f)
        return p.map { minOf(abs(it.first - l), abs(it.first - r), abs(it.second - t), abs(it.second - b)) }
            .average().toFloat() / size
    }

    private fun ovalError(p: List<Pair<Float, Float>>, l: Float, t: Float, r: Float, b: Float): Float {
        val cx = (l + r) / 2f
        val cy = (t + b) / 2f
        val rx = ((r - l) / 2f).coerceAtLeast(1e-4f)
        val ry = ((b - t) / 2f).coerceAtLeast(1e-4f)
        return p.map {
            val nx = (it.first - cx) / rx
            val ny = (it.second - cy) / ry
            abs(sqrt(nx * nx + ny * ny) - 1f)
        }.average().toFloat()
    }

    private fun polygonError(p: List<Pair<Float, Float>>, v: List<Pair<Float, Float>>): Float =
        p.map { q ->
            var d = Float.MAX_VALUE
            for (i in v.indices) {
                d = min(d, distanceToSegment(q, v[i], v[(i + 1) % v.size]))
            }
            d
        }.average().toFloat()
}
