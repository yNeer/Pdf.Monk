package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class NormalizedCropRect(
    val left: Float = 0.06f,
    val top: Float = 0.06f,
    val right: Float = 0.94f,
    val bottom: Float = 0.94f
) {
    fun widthFraction(): Float = (right - left).coerceIn(0.15f, 1f)
    fun heightFraction(): Float = (bottom - top).coerceIn(0.15f, 1f)
    fun toQuad(): NormalizedCropQuad = NormalizedCropQuad(
        tlX = left, tlY = top,
        trX = right, trY = top,
        brX = right, brY = bottom,
        blX = left, blY = bottom
    )
}

/** Independent 4-corner normalized quadrilateral (0f..1f) for perspective document cropping. */
data class NormalizedCropQuad(
    val tlX: Float = 0.06f,
    val tlY: Float = 0.06f,
    val trX: Float = 0.94f,
    val trY: Float = 0.06f,
    val brX: Float = 0.94f,
    val brY: Float = 0.94f,
    val blX: Float = 0.06f,
    val blY: Float = 0.94f
) {
    fun isFullFrame(): Boolean =
        tlX <= 0.01f && tlY <= 0.01f &&
            trX >= 0.99f && trY <= 0.01f &&
            brX >= 0.99f && brY >= 0.99f &&
            blX <= 0.01f && blY >= 0.99f

    fun boundingRect(): NormalizedCropRect = NormalizedCropRect(
        left = minOf(tlX, blX).coerceIn(0f, 1f),
        top = minOf(tlY, trY).coerceIn(0f, 1f),
        right = maxOf(trX, brX).coerceIn(0f, 1f),
        bottom = maxOf(blY, brY).coerceIn(0f, 1f)
    )

    companion object {
        val FULL = NormalizedCropQuad(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f)
    }
}

data class LivePageDetection(
    val bounds: NormalizedCropRect,
    val detected: Boolean,
    val confidence: Float
)

object DocumentEdgeDetector {

    private fun encodeSmallJpeg(bitmap: Bitmap): ByteArray? = runCatching {
        val maxSide = 240
        val scale = (maxSide.toFloat() / max(bitmap.width, bitmap.height).coerceAtLeast(1)).coerceAtMost(1f)
        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (w < bitmap.width || h < bitmap.height) Bitmap.createScaledBitmap(bitmap, w, h, true) else bitmap
        val out = java.io.ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        if (scaled !== bitmap) scaled.recycle()
        out.toByteArray()
    }.getOrNull()

    /**
     * Fast live page/paper detector working directly on a luminance grid (e.g. CameraX Y-plane).
     * Uses Otsu thresholding + contiguous main-band projection to lock cleanly onto white/light
     * paper against desks, beds, or dark cloth while ignoring stray cables or folds.
     */
    fun detectLiveFromLuma(
        luma: FloatArray,
        sampleW: Int,
        sampleH: Int
    ): LivePageDetection {
        val n = sampleW * sampleH
        if (n <= 0 || luma.size < n) {
            return LivePageDetection(NormalizedCropRect(), false, 0f)
        }

        // Build 64-bin luminance histogram for fast Otsu thresholding
        val hist = IntArray(64)
        var sum = 0.0
        var minL = 255f
        var maxL = 0f
        for (i in 0 until n) {
            val v = luma[i].coerceIn(0f, 255f)
            if (v < minL) minL = v
            if (v > maxL) maxL = v
            sum += v
            hist[(v.toInt() shr 2).coerceIn(0, 63)]++
        }

        // Reject completely flat / dark scenes
        if (maxL - minL < 38f) {
            return LivePageDetection(NormalizedCropRect(), false, 0f)
        }

        val totalMean = sum / n
        var wB = 0
        var sumB = 0.0
        var maxVar = 0.0
        var bestBin = 32
        for (b in 0 until 64) {
            wB += hist[b]
            if (wB == 0) continue
            val wF = n - wB
            if (wF == 0) break
            val binCenter = b * 4.0 + 2.0
            sumB += hist[b] * binCenter
            val mB = sumB / wB
            val mF = (sum - sumB) / wF
            val diff = mB - mF
            val between = wB.toDouble() * wF.toDouble() * diff * diff
            if (between > maxVar) {
                maxVar = between
                bestBin = b
            }
        }

        // Slight bias toward brighter foreground so shaded paper edges stay included
        val threshold = ((bestBin * 4f) * 0.90f).coerceIn(72f, 225f)
        val fg = BooleanArray(n)
        var fgCount = 0
        val rowCount = IntArray(sampleH)
        val colCount = IntArray(sampleW)
        for (y in 0 until sampleH) {
            val rowOff = y * sampleW
            for (x in 0 until sampleW) {
                val isPaper = luma[rowOff + x] >= threshold
                fg[rowOff + x] = isPaper
                if (isPaper) {
                    fgCount++
                    rowCount[y]++
                    colCount[x]++
                }
            }
        }

        val fgRatio = fgCount.toFloat() / n
        if (fgRatio < 0.08f || fgRatio > 0.94f) {
            return LivePageDetection(NormalizedCropRect(), false, 0f)
        }

        // Keep only the largest contiguous column/row run that has substantial paper coverage
        fun findMainRun(counts: IntArray, otherDim: Int, minFrac: Float): Pair<Int, Int>? {
            val cutoff = (otherDim * minFrac).toInt().coerceAtLeast(3)
            var bestStart = -1
            var bestEnd = -1
            var curStart = -1
            var gap = 0
            for (i in counts.indices) {
                if (counts[i] >= cutoff) {
                    if (curStart == -1) curStart = i
                    gap = 0
                    if (i - curStart > bestEnd - bestStart) {
                        bestStart = curStart
                        bestEnd = i
                    }
                } else if (curStart != -1) {
                    gap++
                    if (gap > 2) curStart = -1
                }
            }
            return if (bestStart >= 0 && bestEnd - bestStart >= counts.size / 6) {
                bestStart to bestEnd
            } else null
        }

        val colRun = findMainRun(colCount, sampleH, 0.20f)
            ?: return LivePageDetection(NormalizedCropRect(), false, 0f)
        val rowRun = findMainRun(rowCount, sampleW, 0.16f)
            ?: return LivePageDetection(NormalizedCropRect(), false, 0f)

        // Refine exact bounds strictly inside the opposite run so cloth/cables outside the sheet don't pull corners
        val innerRowCount = IntArray(sampleH)
        val innerColCount = IntArray(sampleW)
        for (y in rowRun.first..rowRun.second) {
            val rowOff = y * sampleW
            for (x in colRun.first..colRun.second) {
                if (fg[rowOff + x]) {
                    innerRowCount[y]++
                    innerColCount[x]++
                }
            }
        }
        val boxW = (colRun.second - colRun.first + 1).coerceAtLeast(1)
        val boxH = (rowRun.second - rowRun.first + 1).coerceAtLeast(1)
        var minX = colRun.first
        var maxX = colRun.second
        var minY = rowRun.first
        var maxY = rowRun.second
        val refineColCutoff = (boxH * 0.42f).toInt().coerceAtLeast(2)
        val refineRowCutoff = (boxW * 0.42f).toInt().coerceAtLeast(2)
        while (minX < maxX && innerColCount[minX] < refineColCutoff) minX++
        while (maxX > minX && innerColCount[maxX] < refineColCutoff) maxX--
        while (minY < maxY && innerRowCount[minY] < refineRowCutoff) minY++
        while (maxY > minY && innerRowCount[maxY] < refineRowCutoff) maxY--

        val l = (minX.toFloat() / sampleW).coerceIn(0.01f, 0.75f)
        val r = ((maxX + 1).toFloat() / sampleW).coerceIn((l + 0.18f).coerceAtMost(0.99f), 0.99f)
        val t = (minY.toFloat() / sampleH).coerceIn(0.01f, 0.75f)
        val b = ((maxY + 1).toFloat() / sampleH).coerceIn((t + 0.18f).coerceAtMost(0.99f), 0.99f)

        // Compute fill purity inside the final box (how cleanly it's a solid sheet of paper)
        var boxArea = 0
        var boxFg = 0
        for (y in minY..maxY) {
            val rowOff = y * sampleW
            for (x in minX..maxX) {
                boxArea++
                if (fg[rowOff + x]) boxFg++
            }
        }
        val fillPurity = if (boxArea > 0) boxFg.toFloat() / boxArea else 0f
        val areaFrac = boxArea.toFloat() / n
        val contrastScore = ((maxL - minL) / 140f).coerceIn(0f, 1f)
        val meanOk = totalMean > 15f
        val detected = meanOk && fillPurity >= 0.62f && areaFrac >= 0.10f && areaFrac <= 0.95f
        val confidence = if (detected) (fillPurity * 0.6f + contrastScore * 0.4f).coerceIn(0f, 1f) else 0f

        return LivePageDetection(
            bounds = NormalizedCropRect(left = l, top = t, right = r, bottom = b),
            detected = detected,
            confidence = confidence
        )
    }

    fun detectDocumentBoundsWithConfidence(bitmap: Bitmap): LivePageDetection {
        val sampleW = 120
        val ratio = bitmap.height.toFloat() / bitmap.width.coerceAtLeast(1)
        val sampleH = (sampleW * ratio).toInt().coerceIn(80, 180)
        val small = Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, true)

        val luma = FloatArray(sampleW * sampleH)
        for (y in 0 until sampleH) {
            val rowOff = y * sampleW
            for (x in 0 until sampleW) {
                val px = small.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                luma[rowOff + x] = 0.299f * r + 0.587f * g + 0.114f * b
            }
        }
        small.recycle()
        return detectLiveFromLuma(luma, sampleW, sampleH)
    }

    fun detectDocumentBounds(bitmap: Bitmap): NormalizedCropRect {
        val otsu = detectDocumentBoundsWithConfidence(bitmap)
        if (otsu.detected) return otsu.bounds
        // Fallback to native Rust detector if available, else snug margin
        if (PdfMonkCoreBridge.isNativeRustAvailable) {
            val bytes = encodeSmallJpeg(bitmap)
            if (bytes != null) {
                val nativeBounds = PdfMonkCoreBridge.detectDocumentBoundsNative(bytes)
                if (nativeBounds != null) return nativeBounds
            }
        }
        return NormalizedCropRect(0.05f, 0.05f, 0.95f, 0.95f)
    }

    /**
     * Estimates focus sharpness using a fast downscaled 3x3 Laplacian variance score.
     * Scores below ~18f typically indicate motion blur or out-of-focus captures.
     */
    fun estimateBlurScore(bitmap: Bitmap): Float {
        if (PdfMonkCoreBridge.isNativeRustAvailable) {
            val bytes = encodeSmallJpeg(bitmap)
            if (bytes != null) {
                val nativeScore = PdfMonkCoreBridge.blurScoreNative(bytes)
                if (nativeScore >= 0f) return nativeScore
            }
        }
        val sampleW = 96
        val ratio = bitmap.height.toFloat() / bitmap.width.coerceAtLeast(1)
        val sampleH = (sampleW * ratio).toInt().coerceIn(64, 144)
        val small = Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, true)
        val luma = FloatArray(sampleW * sampleH)
        for (y in 0 until sampleH) {
            for (x in 0 until sampleW) {
                val px = small.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                luma[y * sampleW + x] = 0.299f * r + 0.587f * g + 0.114f * b
            }
        }
        small.recycle()

        val responses = FloatArray((sampleW - 2) * (sampleH - 2))
        var idx = 0
        var sum = 0.0
        for (y in 1 until sampleH - 1) {
            for (x in 1 until sampleW - 1) {
                val center = luma[y * sampleW + x] * 4f
                val lap = center -
                    luma[y * sampleW + (x - 1)] -
                    luma[y * sampleW + (x + 1)] -
                    luma[(y - 1) * sampleW + x] -
                    luma[(y + 1) * sampleW + x]
                responses[idx++] = lap
                sum += lap
            }
        }
        if (idx == 0) return 0f
        val mean = sum / idx
        var varianceSum = 0.0
        for (i in 0 until idx) {
            val diff = responses[i] - mean
            varianceSum += diff * diff
        }
        return (varianceSum / idx).toFloat()
    }

    /**
     * Detects the vertical book-binding spine/gutter in the middle band [0.35, 0.65]
     * by locating the minimum average column brightness.
     */
    fun detectSpineGutterFraction(bitmap: Bitmap): Float {
        val sampleW = 100
        val sampleH = 80
        val small = Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, true)
        val startX = (sampleW * 0.35f).toInt()
        val endX = (sampleW * 0.65f).toInt()
        var darkestX = sampleW / 2
        var minColSum = Float.MAX_VALUE
        for (x in startX..endX) {
            var colSum = 0f
            for (y in 0 until sampleH) {
                val px = small.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                colSum += 0.299f * r + 0.587f * g + 0.114f * b
            }
            if (colSum < minColSum) {
                minColSum = colSum
                darkestX = x
            }
        }
        small.recycle()
        return (darkestX.toFloat() / sampleW).coerceIn(0.35f, 0.65f)
    }

    fun cropBitmap(bitmap: Bitmap, crop: NormalizedCropRect): Bitmap {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        if (w <= 2 || h <= 2) return bitmap
        val x = (crop.left * w).toInt().coerceIn(0, w - 2)
        val y = (crop.top * h).toInt().coerceIn(0, h - 2)
        val cw = ((crop.right - crop.left) * w).toInt().coerceIn(2, w - x)
        val ch = ((crop.bottom - crop.top) * h).toInt().coerceIn(2, h - y)
        return Bitmap.createBitmap(bitmap, x, y, cw, ch)
    }

    fun loadBitmapOriented(file: File, maxDimensionPx: Int = 2048): Bitmap? {
        if (!file.exists() || file.length() <= 0L) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxSide / sample > maxDimensionPx && sample < 16) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull() ?: return null
        val exifOrientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val deg = when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (deg == 0f) return raw
        val matrix = Matrix().apply { postRotate(deg) }
        val rotated = runCatching { Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true) }.getOrNull()
        if (rotated != null && rotated !== raw) {
            raw.recycle()
            return rotated
        }
        return raw
    }

    suspend fun saveCroppedScanUri(
        context: Context,
        bitmap: Bitmap,
        crop: NormalizedCropRect,
        index: Int
    ): Uri = withContext(Dispatchers.IO) {
        val cropped = cropBitmap(bitmap, crop)
        val scansDir = File(context.cacheDir, "camera_scans").apply { mkdirs() }
        val outFile = File(scansDir, "scan_${System.currentTimeMillis()}_$index.jpg")
        FileOutputStream(outFile).use { fos ->
            cropped.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        if (cropped !== bitmap) cropped.recycle()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    /** Perspective-warps an arbitrary 4-corner quad into a flat, straight rectangle. */
    fun warpQuadBitmap(bitmap: Bitmap, quad: NormalizedCropQuad): Bitmap {
        if (quad.isFullFrame()) return bitmap
        val w = bitmap.width.toFloat().coerceAtLeast(1f)
        val h = bitmap.height.toFloat().coerceAtLeast(1f)
        val src = floatArrayOf(
            quad.tlX * w, quad.tlY * h,
            quad.trX * w, quad.trY * h,
            quad.brX * w, quad.brY * h,
            quad.blX * w, quad.blY * h
        )
        val topW = kotlin.math.hypot((src[2] - src[0]).toDouble(), (src[3] - src[1]).toDouble())
        val botW = kotlin.math.hypot((src[4] - src[6]).toDouble(), (src[5] - src[7]).toDouble())
        val leftH = kotlin.math.hypot((src[6] - src[0]).toDouble(), (src[7] - src[1]).toDouble())
        val rightH = kotlin.math.hypot((src[4] - src[2]).toDouble(), (src[5] - src[3]).toDouble())
        val outW = maxOf(topW, botW).toInt().coerceIn(32, bitmap.width.coerceAtLeast(32))
        val outH = maxOf(leftH, rightH).toInt().coerceIn(32, bitmap.height.coerceAtLeast(32))

        val dst = floatArrayOf(
            0f, 0f,
            outW.toFloat(), 0f,
            outW.toFloat(), outH.toFloat(),
            0f, outH.toFloat()
        )
        val matrix = Matrix()
        val ok = matrix.setPolyToPoly(src, 0, dst, 0, 4)
        if (!ok) return cropBitmap(bitmap, quad.boundingRect())
        return runCatching {
            val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(out)
            canvas.drawColor(android.graphics.Color.WHITE)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bitmap, matrix, paint)
            out
        }.getOrElse { cropBitmap(bitmap, quad.boundingRect()) }
    }

    suspend fun saveCroppedQuadScanUri(
        context: Context,
        bitmap: Bitmap,
        quad: NormalizedCropQuad,
        index: Int
    ): Uri = withContext(Dispatchers.IO) {
        val warped = warpQuadBitmap(bitmap, quad)
        val scansDir = File(context.cacheDir, "camera_scans").apply { mkdirs() }
        val outFile = File(scansDir, "scan_${System.currentTimeMillis()}_$index.jpg")
        FileOutputStream(outFile).use { fos ->
            warped.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        if (warped !== bitmap) warped.recycle()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }
}
