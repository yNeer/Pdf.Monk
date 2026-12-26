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
}

object DocumentEdgeDetector {

    /**
     * Detects likely document page boundaries in an image by scanning Sobel-like
     * luminance gradients and bright-paper dominance across a fast downscaled grid.
     * Falls back cleanly to a snug document margin when the sheet fills the frame.
     */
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

    fun detectDocumentBounds(bitmap: Bitmap): NormalizedCropRect {
        if (PdfMonkCoreBridge.isNativeRustAvailable) {
            val bytes = encodeSmallJpeg(bitmap)
            if (bytes != null) {
                val nativeBounds = PdfMonkCoreBridge.detectDocumentBoundsNative(bytes)
                if (nativeBounds != null) return nativeBounds
            }
        }
        val sampleW = 120
        val ratio = bitmap.height.toFloat() / bitmap.width.coerceAtLeast(1)
        val sampleH = (sampleW * ratio).toInt().coerceIn(80, 180)
        val small = Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, true)

        val luma = FloatArray(sampleW * sampleH)
        var sumLuma = 0f
        for (y in 0 until sampleH) {
            for (x in 0 until sampleW) {
                val px = small.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val yVal = 0.299f * r + 0.587f * g + 0.114f * b
                luma[y * sampleW + x] = yVal
                sumLuma += yVal
            }
        }
        small.recycle()

        val meanLuma = sumLuma / luma.size.coerceAtLeast(1)
        // Compute horizontal and vertical projection scores combining brightness & strong edges
        val rowScore = FloatArray(sampleH)
        val colScore = FloatArray(sampleW)
        for (y in 1 until sampleH - 1) {
            for (x in 1 until sampleW - 1) {
                val idx = y * sampleW + x
                val gx = abs(luma[idx + 1] - luma[idx - 1])
                val gy = abs(luma[idx + sampleW] - luma[idx - sampleW])
                val edge = gx + gy
                val bright = if (luma[idx] >= meanLuma * 0.96f) 14f else 0f
                val energy = edge * 0.7f + bright
                rowScore[y] += energy
                colScore[x] += energy
            }
        }

        val colMax = colScore.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        val rowMax = rowScore.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        val colThreshold = colMax * 0.34f
        val rowThreshold = rowMax * 0.34f

        var minX = (sampleW * 0.04f).toInt()
        var maxX = (sampleW * 0.96f).toInt()
        var minY = (sampleH * 0.04f).toInt()
        var maxY = (sampleH * 0.96f).toInt()

        for (x in 2 until sampleW / 2) {
            if (colScore[x] >= colThreshold) {
                minX = x
                break
            }
        }
        for (x in sampleW - 3 downTo sampleW / 2) {
            if (colScore[x] >= colThreshold) {
                maxX = x
                break
            }
        }
        for (y in 2 until sampleH / 2) {
            if (rowScore[y] >= rowThreshold) {
                minY = y
                break
            }
        }
        for (y in sampleH - 3 downTo sampleH / 2) {
            if (rowScore[y] >= rowThreshold) {
                maxY = y
                break
            }
        }

        val l = (minX.toFloat() / sampleW).coerceIn(0.02f, 0.38f)
        val r = (maxX.toFloat() / sampleW).coerceIn(max(l + 0.32f, 0.62f), 0.98f)
        val t = (minY.toFloat() / sampleH).coerceIn(0.02f, 0.38f)
        val b = (maxY.toFloat() / sampleH).coerceIn(max(t + 0.32f, 0.62f), 0.98f)
        return NormalizedCropRect(left = l, top = t, right = r, bottom = b)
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
}
