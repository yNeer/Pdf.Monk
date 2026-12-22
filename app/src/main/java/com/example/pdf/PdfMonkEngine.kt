package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.MonkBitmapCache
import com.example.data.support.SupportPackManager
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.googlecode.tesseract.android.TessBaseAPI
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ScanFilterMode(val label: String) {
    ORIGINAL("Original Color"),
    MAGIC_CONTRAST("Scan Contrast"),
    GRAYSCALE("Crisp Grayscale"),
    BLACK_WHITE("High-Contrast B&W"),
    WHITEBOARD("Whiteboard Glare-Free"),
    RECEIPT("Receipt Tall B&W")
}

enum class ReaderColorMode(val label: String) {
    LIGHT("Light"),
    SEPIA("Sepia"),
    SMART_DARK("Smart Dark")
}

enum class PdfColorTransformMode(val label: String, val subtitle: String) {
    STANDARD_FLAT("Standard Flatten", "Bake layers & forms in full color"),
    GRAYSCALE("Grayscale", "Clean ink-saving monochrome PDF"),
    BLACK_WHITE_1BIT("1-Bit B&W", "Sharp binary threshold for crisp text & scans"),
    INVERT_DARK_MODE("Invert (Dark PDF)", "Flip light pages into eye-friendly dark pages")
}

enum class ImageMarginMode(val label: String, val points: Float) {
    NONE("No Margin", 0f),
    NARROW("Narrow", 16f),
    WIDE("Wide", 40f)
}

enum class ImageOrientationMode(val label: String) {
    AUTO("Auto"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

enum class PageNumberPosition(val label: String) {
    TOP_LEFT("Top Left"),
    TOP_CENTER("Top Center"),
    TOP_RIGHT("Top Right"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_CENTER("Bottom Center"),
    BOTTOM_RIGHT("Bottom Right")
}

enum class BandAlignment(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class PageNumberFormat(val label: String) {
    PAGE_X_OF_Y("Page X of Y"),
    X_SLASH_Y("X / Y"),
    PAGE_X("Page X"),
    X_ONLY("X");

    fun format(number: Int, total: Int): String = when (this) {
        PAGE_X_OF_Y -> "Page $number of $total"
        X_SLASH_Y -> "$number / $total"
        PAGE_X -> "Page $number"
        X_ONLY -> "$number"
    }
}

data class HeaderFooterOptions(
    val headerEnabled: Boolean = true,
    val headerText: String = "",
    val headerAlignment: BandAlignment = BandAlignment.LEFT,
    val showHeaderDivider: Boolean = false,
    val footerEnabled: Boolean = false,
    val footerText: String = "",
    val footerAlignment: BandAlignment = BandAlignment.LEFT,
    val showFooterDivider: Boolean = false,
    val pageNumbersEnabled: Boolean = true,
    val numberPosition: PageNumberPosition = PageNumberPosition.BOTTOM_CENTER,
    val numberFormat: PageNumberFormat = PageNumberFormat.PAGE_X_OF_Y,
    val startNumber: Int = 1,
    val skipFirstPage: Boolean = false,
    val fontSizePt: Float = 10f,
    val marginPt: Float = 24f,
    val colorRgb: Triple<Float, Float, Float> = Triple(0.28f, 0.22f, 0.18f),
    val accentRgb: Triple<Float, Float, Float> = Triple(0.85f, 0.33f, 0.06f)
)

data class PdfMetadataInfo(
    val pageCount: Int,
    val isEncrypted: Boolean,
    val pdfVersion: Float,
    val title: String,
    val author: String,
    val subject: String,
    val keywords: String,
    val creator: String,
    val fileSizeBytes: Long,
    val pageWidthPt: Float,
    val pageHeightPt: Float
)

data class PdfComparisonResult(
    val leftName: String,
    val rightName: String,
    val leftPages: Int,
    val rightPages: Int,
    val addedLines: List<String>,
    val removedLines: List<String>,
    val unchangedCount: Int
)

data class DoodleStroke(
    val pageIndex: Int,
    val points: List<Pair<Float, Float>>,
    val colorArgb: Int,
    val strokeWidthFraction: Float,
    val isHighlighter: Boolean = false
)

class PdfMonkEngine(private val context: Context) {

    private val renderMutex = Mutex()

    suspend fun getPageCount(file: File): Int = withContext(Dispatchers.IO) {
        runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }.getOrElse {
            runCatching {
                PDDocument.load(file).use { it.numberOfPages }
            }.getOrDefault(0)
        }
    }

    suspend fun renderPageBitmap(
        file: File,
        pageIndex: Int,
        maxWidthPx: Int = 1400,
        nightInvert: Boolean = false,
        colorMode: ReaderColorMode? = null
    ): Bitmap? = withContext(Dispatchers.IO) {
        val effectiveMode = colorMode ?: if (nightInvert) ReaderColorMode.SMART_DARK else ReaderColorMode.LIGHT
        val cacheKey = "${file.absolutePath}_${file.lastModified()}_${file.length()}_${pageIndex}_${maxWidthPx}_${effectiveMode.name}"
        MonkBitmapCache.get(cacheKey)?.let { return@withContext it }

        renderMutex.withLock {
            MonkBitmapCache.get(cacheKey)?.let { return@withLock it }
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex !in 0 until renderer.pageCount) return@withContext null
                        renderer.openPage(pageIndex).use { page ->
                            val scale = maxWidthPx.toFloat() / page.width.coerceAtLeast(1)
                            val w = (page.width * scale).toInt().coerceIn(120, 2400)
                            val h = (page.height * scale).toInt().coerceIn(120, 3200)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bmp)
                            canvas.drawColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val styled = when (effectiveMode) {
                                ReaderColorMode.LIGHT -> bmp
                                ReaderColorMode.SEPIA -> applySepiaFilter(bmp)
                                ReaderColorMode.SMART_DARK -> invertBitmap(bmp)
                            }
                            MonkBitmapCache.put(cacheKey, styled)
                            styled
                        }
                    }
                }
            }.getOrNull()
        }
    }

    suspend fun mergePdfs(
        sourceFiles: List<File>,
        outputFile: File,
        onProgress: (Float) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        require(sourceFiles.size >= 2) { "Select at least 2 PDF files to merge." }
        onProgress(0.25f)
        val rustCount = PdfMonkCoreBridge.mergePdfsNative(
            inputPaths = sourceFiles.map { it.absolutePath },
            outputPath = outputFile.absolutePath
        )
        if (rustCount > 0) {
            onProgress(1f)
            return@withContext rustCount
        }
        val merger = PDFMergerUtility()
        sourceFiles.forEachIndexed { idx, file ->
            merger.addSource(file)
            onProgress((idx + 1).toFloat() / (sourceFiles.size + 1))
        }
        merger.destinationFileName = outputFile.absolutePath
        merger.mergeDocuments(MemoryUsageSetting.setupMainMemoryOnly())
        onProgress(1f)
        getPageCount(outputFile)
    }

    suspend fun splitByRanges(
        sourceFile: File,
        rangeSpec: String,
        outputDir: File,
        baseName: String
    ): List<File> = withContext(Dispatchers.IO) {
        val total = getPageCount(sourceFile)
        val groups = parseRangeGroups(rangeSpec, total)
        require(groups.isNotEmpty()) { "Invalid page range. Example: 1-3, 4, 5-7" }

        if (PdfMonkCoreBridge.isNativeRustAvailable) {
            val rustCreated = mutableListOf<File>()
            var allOk = true
            groups.forEachIndexed { idx, pages ->
                val outFile = File(outputDir, "${baseName}_part${idx + 1}_p${pages.first()}-${pages.last()}.pdf")
                val spec = pages.joinToString(",")
                val count = PdfMonkCoreBridge.extractPagesNative(sourceFile.absolutePath, spec, outFile.absolutePath)
                if (count > 0) {
                    rustCreated.add(outFile)
                } else {
                    allOk = false
                }
            }
            if (allOk && rustCreated.size == groups.size) return@withContext rustCreated
        }

        val doc = PDDocument.load(sourceFile)
        val created = mutableListOf<File>()
        groups.forEachIndexed { idx, pages ->
            val outDoc = PDDocument()
            pages.forEach { oneBased ->
                outDoc.importPage(doc.getPage(oneBased - 1))
            }
            val outFile = File(outputDir, "${baseName}_part${idx + 1}_p${pages.first()}-${pages.last()}.pdf")
            outDoc.save(outFile)
            outDoc.close()
            created.add(outFile)
        }
        doc.close()
        created
    }

    suspend fun splitEveryNPages(
        sourceFile: File,
        pagesPerFile: Int,
        outputDir: File,
        baseName: String
    ): List<File> = withContext(Dispatchers.IO) {
        val n = pagesPerFile.coerceAtLeast(1)
        val rustParts = PdfMonkCoreBridge.splitEveryNNative(
            inputPath = sourceFile.absolutePath,
            chunkSize = n,
            outDir = outputDir.absolutePath
        )
        if (!rustParts.isNullOrEmpty()) {
            return@withContext rustParts.map { File(it) }
        }
        val doc = PDDocument.load(sourceFile)
        val total = doc.numberOfPages
        val created = mutableListOf<File>()
        var start = 0
        var part = 1
        while (start < total) {
            val end = (start + n).coerceAtMost(total)
            val outDoc = PDDocument()
            for (i in start until end) {
                outDoc.importPage(doc.getPage(i))
            }
            val outFile = File(outputDir, "${baseName}_split_${part}.pdf")
            outDoc.save(outFile)
            outDoc.close()
            created.add(outFile)
            start = end
            part++
        }
        doc.close()
        created
    }

    suspend fun splitEvenOdd(
        sourceFile: File,
        evenPages: Boolean,
        outputFile: File
    ): Int = withContext(Dispatchers.IO) {
        val total = getPageCount(sourceFile)
        val spec = (1..total)
            .filter { if (evenPages) it % 2 == 0 else it % 2 == 1 }
            .joinToString(",")
        if (spec.isNotEmpty()) {
            val rustCount = PdfMonkCoreBridge.extractPagesNative(
                inputPath = sourceFile.absolutePath,
                pageSpec = spec,
                outputPath = outputFile.absolutePath
            )
            if (rustCount > 0) return@withContext rustCount
        }
        val doc = PDDocument.load(sourceFile)
        val outDoc = PDDocument()
        for (i in 0 until doc.numberOfPages) {
            val oneBased = i + 1
            val keep = if (evenPages) oneBased % 2 == 0 else oneBased % 2 == 1
            if (keep) {
                outDoc.importPage(doc.getPage(i))
            }
        }
        require(outDoc.numberOfPages > 0) { "No matching ${if (evenPages) "even" else "odd"} pages found." }
        val count = outDoc.numberOfPages
        outDoc.save(outputFile)
        outDoc.close()
        doc.close()
        count
    }

    data class PageTransform(
        val originalIndex: Int,
        val extraRotationDegrees: Int = 0
    )

    suspend fun organizePages(
        sourceFile: File,
        transforms: List<PageTransform>,
        outputFile: File
    ): Int = withContext(Dispatchers.IO) {
        require(transforms.isNotEmpty()) { "At least one page must remain." }
        if (PdfMonkCoreBridge.isNativeRustAvailable) {
            val total = getPageCount(sourceFile)
            val indices = transforms.map { it.originalIndex }
            val distinctRot = transforms.map { it.extraRotationDegrees }.distinct()
            val isSameOrder = indices == (0 until total).toList()
            val isStrictlyIncreasingSubset = indices.size < total && indices.zipWithNext().all { (a, b) -> a < b }
            if (isSameOrder && distinctRot.size == 1 && distinctRot.first() != 0) {
                val r = PdfMonkCoreBridge.rotatePagesNative(
                    inputPath = sourceFile.absolutePath,
                    pageSpec = "all",
                    degrees = distinctRot.first(),
                    outputPath = outputFile.absolutePath
                )
                if (r > 0) return@withContext r
            } else if (isStrictlyIncreasingSubset && distinctRot.all { it == 0 }) {
                val keep = indices.toSet()
                val deleteSpec = (0 until total).filterNot { it in keep }.joinToString(",") { (it + 1).toString() }
                if (deleteSpec.isNotEmpty()) {
                    val d = PdfMonkCoreBridge.deletePagesNative(
                        inputPath = sourceFile.absolutePath,
                        pageSpec = deleteSpec,
                        outputPath = outputFile.absolutePath
                    )
                    if (d > 0) return@withContext d
                }
            }
        }
        val rustCount = PdfMonkCoreBridge.organizePagesNative(
            inputPath = sourceFile.absolutePath,
            outputPath = outputFile.absolutePath,
            order1Based = transforms.map { it.originalIndex + 1 },
            rotationsDeg = transforms.map { it.extraRotationDegrees }
        )
        if (rustCount > 0) return@withContext rustCount
        val src = PDDocument.load(sourceFile)
        val out = PDDocument()
        for (item in transforms) {
            val page = src.getPage(item.originalIndex)
            val imported = out.importPage(page)
            if (item.extraRotationDegrees != 0) {
                imported.rotation = (imported.rotation + item.extraRotationDegrees) % 360
            }
        }
        val count = out.numberOfPages
        out.save(outputFile)
        out.close()
        src.close()
        count
    }

    suspend fun imagesToPdf(
        imageUris: List<Uri>,
        outputFile: File,
        pageSize: PDRectangle?,
        filterMode: ScanFilterMode,
        jpegQuality: Int,
        marginMode: ImageMarginMode = ImageMarginMode.NARROW,
        orientationMode: ImageOrientationMode = ImageOrientationMode.AUTO,
        onProgress: (Float) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        require(imageUris.isNotEmpty()) { "Pick at least one image." }
        val doc = PDDocument()
        imageUris.forEachIndexed { idx, uri ->
            val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalStateException("Could not decode image #${idx + 1}")
            val processed = applyScanFilter(raw, filterMode)
            val baseRect = pageSize ?: PDRectangle(processed.width.toFloat(), processed.height.toFloat())
            val targetRect = when (orientationMode) {
                ImageOrientationMode.AUTO -> baseRect
                ImageOrientationMode.PORTRAIT -> PDRectangle(minOf(baseRect.width, baseRect.height), maxOf(baseRect.width, baseRect.height))
                ImageOrientationMode.LANDSCAPE -> PDRectangle(maxOf(baseRect.width, baseRect.height), minOf(baseRect.width, baseRect.height))
            }
            val page = PDPage(targetRect)
            doc.addPage(page)

            val pdImage = if (jpegQuality >= 98) {
                LosslessFactory.createFromImage(doc, processed)
            } else {
                JPEGFactory.createFromImage(doc, processed, jpegQuality / 100f)
            }

            val margin = if (pageSize == null && marginMode == ImageMarginMode.NARROW) 0f else marginMode.points
            val availW = (targetRect.width - margin * 2).coerceAtLeast(32f)
            val availH = (targetRect.height - margin * 2).coerceAtLeast(32f)
            val scale = minOf(availW / processed.width, availH / processed.height)
            val drawW = processed.width * scale
            val drawH = processed.height * scale
            val x = (targetRect.width - drawW) / 2f
            val y = (targetRect.height - drawH) / 2f

            PDPageContentStream(doc, page).use { cs ->
                cs.drawImage(pdImage, x, y, drawW, drawH)
            }
            if (processed !== raw) processed.recycle()
            raw.recycle()
            onProgress((idx + 1).toFloat() / imageUris.size)
        }
        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    suspend fun buildIdCardTwoUpPdf(
        frontUri: Uri,
        backUri: Uri,
        outputFile: File,
        filterMode: ScanFilterMode = ScanFilterMode.MAGIC_CONTRAST
    ): Int = withContext(Dispatchers.IO) {
        val frontRaw = context.contentResolver.openInputStream(frontUri)?.use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalStateException("Could not decode Front ID image.")
        val backRaw = context.contentResolver.openInputStream(backUri)?.use { BitmapFactory.decodeStream(it) }
            ?: run {
                frontRaw.recycle()
                throw IllegalStateException("Could not decode Back ID image.")
            }

        val frontBmp = applyScanFilter(frontRaw, filterMode)
        val backBmp = applyScanFilter(backRaw, filterMode)

        val doc = PDDocument()
        val page = PDPage(PDRectangle.A4)
        doc.addPage(page)

        val pageW = PDRectangle.A4.width
        val pageH = PDRectangle.A4.height
        val cardMaxW = pageW * 0.72f
        val cardMaxH = pageH * 0.34f

        val frontImg = JPEGFactory.createFromImage(doc, frontBmp, 0.90f)
        val backImg = JPEGFactory.createFromImage(doc, backBmp, 0.90f)

        PDPageContentStream(doc, page).use { cs ->
            val fScale = minOf(cardMaxW / frontBmp.width, cardMaxH / frontBmp.height)
            val fw = frontBmp.width * fScale
            val fh = frontBmp.height * fScale
            val fx = (pageW - fw) / 2f
            val fy = pageH * 0.56f + (cardMaxH - fh) / 2f
            cs.drawImage(frontImg, fx, fy, fw, fh)

            val bScale = minOf(cardMaxW / backBmp.width, cardMaxH / backBmp.height)
            val bw = backBmp.width * bScale
            val bh = backBmp.height * bScale
            val bx = (pageW - bw) / 2f
            val by = pageH * 0.12f + (cardMaxH - bh) / 2f
            cs.drawImage(backImg, bx, by, bw, bh)

            // Center dashed cut-line between front & back ID card
            cs.setStrokingColor(0.55f, 0.55f, 0.55f)
            cs.setLineWidth(0.75f)
            cs.setLineDashPattern(floatArrayOf(6f, 4f), 0f)
            val midY = pageH / 2f
            cs.moveTo(42f, midY)
            cs.lineTo(pageW - 42f, midY)
            cs.stroke()
        }

        if (frontBmp !== frontRaw) frontBmp.recycle()
        if (backBmp !== backRaw) backBmp.recycle()
        frontRaw.recycle()
        backRaw.recycle()

        doc.save(outputFile)
        doc.close()
        1
    }

    suspend fun pdfToImagesZip(
        sourceFile: File,
        outputZip: File,
        asPng: Boolean = true,
        dpiWidth: Int = 1400,
        grayscale: Boolean = false,
        onProgress: (Float) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        var exported = 0
        ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val total = renderer.pageCount
                ZipOutputStream(FileOutputStream(outputZip)).use { zos ->
                    for (i in 0 until total) {
                        renderer.openPage(i).use { page ->
                            val scale = dpiWidth.toFloat() / page.width.coerceAtLeast(1)
                            val w = (page.width * scale).toInt().coerceIn(200, 2400)
                            val h = (page.height * scale).toInt().coerceIn(200, 3200)
                            val raw = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            Canvas(raw).drawColor(android.graphics.Color.WHITE)
                            page.render(raw, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val finalBmp = if (grayscale) applyScanFilter(raw, ScanFilterMode.GRAYSCALE) else raw
                            val ext = if (asPng) "png" else "jpg"
                            val fmt = if (asPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                            zos.putNextEntry(ZipEntry("page_${i + 1}.$ext"))
                            val baos = ByteArrayOutputStream()
                            finalBmp.compress(fmt, 92, baos)
                            zos.write(baos.toByteArray())
                            zos.closeEntry()
                            if (finalBmp !== raw) finalBmp.recycle()
                            raw.recycle()
                            exported++
                            onProgress((i + 1).toFloat() / total)
                        }
                    }
                }
            }
        }
        exported
    }

    suspend fun extractText(sourceFile: File, password: String? = null): String = withContext(Dispatchers.IO) {
        if (password.isNullOrEmpty()) {
            val rustPages = PdfMonkCoreBridge.extractTextPagesNative(sourceFile.absolutePath)
            if (rustPages != null) {
                return@withContext rustPages.joinToString("\n\n")
            }
        }
        val doc = if (password.isNullOrEmpty()) PDDocument.load(sourceFile) else PDDocument.load(sourceFile, password)
        val text = PDFTextStripper().getText(doc)
        doc.close()
        text
    }

    suspend fun searchPagesForText(
        sourceFile: File,
        query: String,
        caseSensitive: Boolean = false,
        wholeWords: Boolean = false
    ): List<Int> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val rustJson = PdfMonkCoreBridge.searchPdfNativeJson(
            inputPath = sourceFile.absolutePath,
            query = trimmed,
            caseSensitive = caseSensitive,
            wholeWords = wholeWords
        )
        if (rustJson != null) {
            val parsed = runCatching {
                val arr = org.json.JSONArray(rustJson)
                List(arr.length()) { i -> arr.getJSONObject(i).getInt("page_index") }
            }.getOrNull()
            if (parsed != null) return@withContext parsed
        }
        val matches = mutableListOf<Int>()
        PDDocument.load(sourceFile).use { doc ->
            val stripper = PDFTextStripper()
            for (pageOneBased in 1..doc.numberOfPages) {
                stripper.startPage = pageOneBased
                stripper.endPage = pageOneBased
                val pageText = stripper.getText(doc)
                if (PdfTextOverlayExtractor.containsNormalizedMatch(pageText, trimmed, caseSensitive, wholeWords)) {
                    matches.add(pageOneBased - 1)
                }
            }
        }
        matches
    }

    suspend fun burnDoodlesToPdf(
        sourceFile: File,
        outputFile: File,
        strokesByPage: Map<Int, List<DoodleStroke>>
    ): Int = withContext(Dispatchers.IO) {
        val doc = PDDocument.load(sourceFile)
        val opaqueGs = PDExtendedGraphicsState().apply { strokingAlphaConstant = 1.0f }
        val highlighterGs = PDExtendedGraphicsState().apply { strokingAlphaConstant = 0.36f }

        strokesByPage.forEach { (pageIdx, strokes) ->
            if (strokes.isEmpty() || pageIdx !in 0 until doc.numberOfPages) return@forEach
            val page = doc.getPage(pageIdx)
            val box = page.cropBox ?: page.mediaBox
            val rot = ((page.rotation % 360) + 360) % 360
            val visualWidthPt = if (rot == 90 || rot == 270) box.height else box.width

            fun mapPoint(nx: Float, ny: Float): Pair<Float, Float> {
                val cx = nx.coerceIn(0f, 1f)
                val cy = ny.coerceIn(0f, 1f)
                return when (rot) {
                    90 -> (box.lowerLeftX + cy * box.width) to (box.lowerLeftY + cx * box.height)
                    180 -> (box.lowerLeftX + (1f - cx) * box.width) to (box.lowerLeftY + cy * box.height)
                    270 -> (box.lowerLeftX + (1f - cy) * box.width) to (box.lowerLeftY + (1f - cx) * box.height)
                    else -> (box.lowerLeftX + cx * box.width) to (box.lowerLeftY + (1f - cy) * box.height)
                }
            }

            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                cs.setLineCapStyle(1)
                cs.setLineJoinStyle(1)
                strokes.forEach { stroke ->
                    if (stroke.points.isEmpty()) return@forEach
                    cs.setGraphicsStateParameters(if (stroke.isHighlighter) highlighterGs else opaqueGs)
                    val r = android.graphics.Color.red(stroke.colorArgb) / 255f
                    val g = android.graphics.Color.green(stroke.colorArgb) / 255f
                    val b = android.graphics.Color.blue(stroke.colorArgb) / 255f
                    cs.setStrokingColor(r, g, b)
                    cs.setLineWidth((stroke.strokeWidthFraction * visualWidthPt).coerceAtLeast(0.8f))

                    val first = mapPoint(stroke.points.first().first, stroke.points.first().second)
                    cs.moveTo(first.first, first.second)
                    if (stroke.points.size == 1) {
                        cs.lineTo(first.first + 0.25f, first.second + 0.25f)
                    } else {
                        for (i in 1 until stroke.points.size) {
                            val pt = mapPoint(stroke.points[i].first, stroke.points[i].second)
                            cs.lineTo(pt.first, pt.second)
                        }
                    }
                    cs.stroke()
                }
            }
        }
        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    suspend fun compressPdf(
        sourceFile: File,
        outputFile: File,
        qualityPercent: Int,
        dpiWidth: Int,
        onProgress: (Float) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        if (qualityPercent >= 90 && dpiWidth >= 1400 && PdfMonkCoreBridge.isNativeRustAvailable) {
            onProgress(0.3f)
            val newSize = PdfMonkCoreBridge.optimizePdfNative(
                inputPath = sourceFile.absolutePath,
                outputPath = outputFile.absolutePath
            )
            if (newSize > 0L) {
                onProgress(1f)
                return@withContext getPageCount(outputFile)
            }
        }
        val outDoc = PDDocument()
        ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val total = renderer.pageCount
                for (i in 0 until total) {
                    renderer.openPage(i).use { page ->
                        val scale = dpiWidth.toFloat() / page.width.coerceAtLeast(1)
                        val w = (page.width * scale).toInt().coerceIn(320, 1800)
                        val h = (page.height * scale).toInt().coerceIn(320, 2400)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val ptW = page.width.toFloat()
                        val ptH = page.height.toFloat()
                        val pdPage = PDPage(PDRectangle(ptW, ptH))
                        outDoc.addPage(pdPage)
                        val pdImg = JPEGFactory.createFromImage(outDoc, bmp, qualityPercent.coerceIn(20, 95) / 100f)
                        PDPageContentStream(outDoc, pdPage).use { cs ->
                            cs.drawImage(pdImg, 0f, 0f, ptW, ptH)
                        }
                        bmp.recycle()
                        onProgress((i + 1).toFloat() / total)
                    }
                }
            }
        }
        val count = outDoc.numberOfPages
        outDoc.save(outputFile)
        outDoc.close()
        count
    }

    suspend fun flattenAndGrayscalePdf(
        sourceFile: File,
        outputFile: File,
        grayscale: Boolean,
        onProgress: (Float) -> Unit = {}
    ): Int = flattenWithColorMode(
        sourceFile = sourceFile,
        outputFile = outputFile,
        mode = if (grayscale) PdfColorTransformMode.GRAYSCALE else PdfColorTransformMode.STANDARD_FLAT,
        onProgress = onProgress
    )

    suspend fun flattenWithColorMode(
        sourceFile: File,
        outputFile: File,
        mode: PdfColorTransformMode,
        onProgress: (Float) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        val outDoc = PDDocument()
        ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val total = renderer.pageCount
                for (i in 0 until total) {
                    renderer.openPage(i).use { page ->
                        val scale = 1280f / page.width.coerceAtLeast(1)
                        val w = (page.width * scale).toInt().coerceIn(360, 1800)
                        val h = (page.height * scale).toInt().coerceIn(360, 2400)
                        val raw = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(raw).drawColor(android.graphics.Color.WHITE)
                        page.render(raw, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                        val finalBmp = when (mode) {
                            PdfColorTransformMode.STANDARD_FLAT -> raw
                            PdfColorTransformMode.GRAYSCALE -> applyScanFilter(raw, ScanFilterMode.GRAYSCALE)
                            PdfColorTransformMode.BLACK_WHITE_1BIT -> thresholdOneBitBitmap(raw)
                            PdfColorTransformMode.INVERT_DARK_MODE -> invertBitmapPreserve(raw)
                        }

                        val pdPage = PDPage(PDRectangle(page.width.toFloat(), page.height.toFloat()))
                        outDoc.addPage(pdPage)
                        val pdImg = JPEGFactory.createFromImage(outDoc, finalBmp, 0.88f)
                        PDPageContentStream(outDoc, pdPage).use { cs ->
                            cs.drawImage(pdImg, 0f, 0f, page.width.toFloat(), page.height.toFloat())
                        }
                        if (finalBmp !== raw) finalBmp.recycle()
                        raw.recycle()
                        onProgress((i + 1).toFloat() / total)
                    }
                }
            }
        }
        val count = outDoc.numberOfPages
        outDoc.save(outputFile)
        outDoc.close()
        count
    }

    suspend fun encryptPdf(
        sourceFile: File,
        outputFile: File,
        userPassword: String,
        ownerPassword: String,
        allowPrint: Boolean,
        allowCopy: Boolean,
        allowModify: Boolean
    ): Int = withContext(Dispatchers.IO) {
        val doc = PDDocument.load(sourceFile)
        val ap = AccessPermission().apply {
            setCanPrint(allowPrint)
            setCanExtractContent(allowCopy)
            setCanModify(allowModify)
        }
        val effectiveOwner = ownerPassword.ifBlank { userPassword }
        val policy = StandardProtectionPolicy(effectiveOwner, userPassword, ap).apply {
            encryptionKeyLength = 128
        }
        doc.protect(policy)
        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    suspend fun unlockPdf(
        sourceFile: File,
        outputFile: File,
        password: String
    ): Int = withContext(Dispatchers.IO) {
        val doc = PDDocument.load(sourceFile, password)
        doc.isAllSecurityToBeRemoved = true
        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    suspend fun stampWatermark(
        sourceFile: File,
        outputFile: File,
        text: String,
        opacity: Float,
        angleDegrees: Float,
        fontSize: Float
    ): Int = withContext(Dispatchers.IO) {
        val rustCount = PdfMonkCoreBridge.stampWatermarkNative(
            inputPath = sourceFile.absolutePath,
            outputPath = outputFile.absolutePath,
            text = text,
            opacity = opacity,
            fontSizePt = fontSize,
            rotationDeg = angleDegrees
        )
        if (rustCount > 0) return@withContext rustCount
        val doc = PDDocument.load(sourceFile)
        val font = PDType1Font.HELVETICA_BOLD
        val gs = PDExtendedGraphicsState().apply {
            nonStrokingAlphaConstant = opacity.coerceIn(0.08f, 0.95f)
        }
        for (page in doc.pages) {
            val box = page.mediaBox
            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                cs.setGraphicsStateParameters(gs)
                cs.setFont(font, fontSize)
                cs.setNonStrokingColor(0.95f, 0.35f, 0.08f)
                val textWidth = font.getStringWidth(text) / 1000f * fontSize
                val cx = box.width / 2f
                val cy = box.height / 2f
                cs.beginText()
                val rad = Math.toRadians(angleDegrees.toDouble())
                val matrix = Matrix.getRotateInstance(rad, cx - textWidth * 0.35f, cy)
                cs.setTextMatrix(matrix)
                cs.showText(text)
                cs.endText()
            }
        }
        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    suspend fun stampPageNumbers(
        sourceFile: File,
        outputFile: File,
        headerText: String,
        position: PageNumberPosition
    ): Int = stampHeaderFooterAndNumbers(
        sourceFile = sourceFile,
        outputFile = outputFile,
        options = HeaderFooterOptions(
            headerEnabled = headerText.isNotBlank(),
            headerText = headerText,
            pageNumbersEnabled = true,
            numberPosition = position
        )
    )

    /**
     * Stamps custom Header, Footer, optional hairline dividers, and formatted Page Numbers
     * across PDF pages with full alignment, start-number, skip-cover, margin, size, and color control.
     */
    suspend fun stampHeaderFooterAndNumbers(
        sourceFile: File,
        outputFile: File,
        options: HeaderFooterOptions
    ): Int = withContext(Dispatchers.IO) {
        val rustStamped = PdfMonkCoreBridge.stampHeaderFooterNative(
            inputPath = sourceFile.absolutePath,
            outputPath = outputFile.absolutePath,
            options = options
        )
        if (rustStamped >= 0 && outputFile.exists() && outputFile.length() > 0L) {
            return@withContext rustStamped
        }

        val doc = PDDocument.load(sourceFile)
        val total = doc.numberOfPages
        val font = PDType1Font.HELVETICA
        val startNum = options.startNumber.coerceAtLeast(1)
        val fontSize = options.fontSizePt.coerceIn(6f, 20f)
        val bandSize = (fontSize - 0.5f).coerceIn(6f, 18f)
        val sideMargin = options.marginPt.coerceIn(12f, 72f)
        val edgeY = options.marginPt.coerceIn(12f, 72f)
        val displayedTotal = if (options.skipFirstPage) {
            (startNum + (total - 2).coerceAtLeast(0))
        } else {
            (startNum + (total - 1).coerceAtLeast(0))
        }
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            .format(java.util.Date())
        val baseName = sourceFile.nameWithoutExtension
        val (nr, ng, nb) = options.colorRgb
        val (hr, hg, hb) = options.accentRgb

        fun resolveTokens(raw: String, pageNum: Int): String = raw
            .replace("{date}", today, ignoreCase = true)
            .replace("{file}", baseName, ignoreCase = true)
            .replace("{page}", pageNum.toString(), ignoreCase = true)
            .replace("{total}", displayedTotal.toString(), ignoreCase = true)
            .filter { it.code in 32..126 }

        var stamped = 0
        doc.pages.forEachIndexed { idx, page ->
            if (options.skipFirstPage && idx == 0) return@forEachIndexed
            stamped++
            val box = page.mediaBox
            val pageNum = startNum + (if (options.skipFirstPage) idx - 1 else idx)

            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                // 1. Optional Header divider line
                if (options.headerEnabled && options.showHeaderDivider && options.headerText.isNotBlank()) {
                    val lineY = box.height - edgeY - 6f
                    cs.setStrokingColor(0.75f, 0.70f, 0.66f)
                    cs.setLineWidth(0.6f)
                    cs.moveTo(sideMargin, lineY)
                    cs.lineTo(box.width - sideMargin, lineY)
                    cs.stroke()
                }

                // 2. Optional Footer divider line
                if (options.footerEnabled && options.showFooterDivider && options.footerText.isNotBlank()) {
                    val lineY = edgeY + bandSize + 4f
                    cs.setStrokingColor(0.75f, 0.70f, 0.66f)
                    cs.setLineWidth(0.6f)
                    cs.moveTo(sideMargin, lineY)
                    cs.lineTo(box.width - sideMargin, lineY)
                    cs.stroke()
                }

                // 3. Header Text
                if (options.headerEnabled && options.headerText.isNotBlank()) {
                    val cleanHeader = resolveTokens(options.headerText, pageNum)
                    if (cleanHeader.isNotBlank()) {
                        val hw = font.getStringWidth(cleanHeader) / 1000f * bandSize
                        val hx = when (options.headerAlignment) {
                            BandAlignment.LEFT -> sideMargin
                            BandAlignment.CENTER -> (box.width - hw) / 2f
                            BandAlignment.RIGHT -> (box.width - hw - sideMargin).coerceAtLeast(sideMargin)
                        }
                        cs.beginText()
                        cs.setFont(font, bandSize)
                        cs.setNonStrokingColor(hr, hg, hb)
                        cs.newLineAtOffset(hx, box.height - edgeY)
                        cs.showText(cleanHeader)
                        cs.endText()
                    }
                }

                // 4. Footer Text
                if (options.footerEnabled && options.footerText.isNotBlank()) {
                    val cleanFooter = resolveTokens(options.footerText, pageNum)
                    if (cleanFooter.isNotBlank()) {
                        val fw = font.getStringWidth(cleanFooter) / 1000f * bandSize
                        val fx = when (options.footerAlignment) {
                            BandAlignment.LEFT -> sideMargin
                            BandAlignment.CENTER -> (box.width - fw) / 2f
                            BandAlignment.RIGHT -> (box.width - fw - sideMargin).coerceAtLeast(sideMargin)
                        }
                        cs.beginText()
                        cs.setFont(font, bandSize)
                        cs.setNonStrokingColor(nr, ng, nb)
                        cs.newLineAtOffset(fx, edgeY)
                        cs.showText(cleanFooter)
                        cs.endText()
                    }
                }

                // 5. Page Numbers
                if (options.pageNumbersEnabled) {
                    val label = options.numberFormat.format(pageNum, displayedTotal)
                    val lw = font.getStringWidth(label) / 1000f * fontSize
                    val (px, py) = when (options.numberPosition) {
                        PageNumberPosition.TOP_LEFT -> sideMargin to (box.height - edgeY)
                        PageNumberPosition.TOP_CENTER -> (box.width - lw) / 2f to (box.height - edgeY)
                        PageNumberPosition.TOP_RIGHT -> (box.width - lw - sideMargin).coerceAtLeast(sideMargin) to (box.height - edgeY)
                        PageNumberPosition.BOTTOM_LEFT -> sideMargin to edgeY
                        PageNumberPosition.BOTTOM_CENTER -> (box.width - lw) / 2f to edgeY
                        PageNumberPosition.BOTTOM_RIGHT -> (box.width - lw - sideMargin).coerceAtLeast(sideMargin) to edgeY
                    }
                    cs.beginText()
                    cs.setFont(font, fontSize)
                    cs.setNonStrokingColor(nr, ng, nb)
                    cs.newLineAtOffset(px, py)
                    cs.showText(label)
                    cs.endText()
                }
            }
        }
        doc.save(outputFile)
        doc.close()
        stamped
    }

    suspend fun stampBitmapOnPage(
        sourceFile: File,
        outputFile: File,
        bitmap: Bitmap,
        pageIndexZeroBased: Int,
        normalizedX: Float,
        normalizedY: Float,
        widthFraction: Float
    ): Int = stampBitmapOnPages(
        sourceFile = sourceFile,
        outputFile = outputFile,
        bitmap = bitmap,
        pageIndicesZeroBased = listOf(pageIndexZeroBased),
        normalizedX = normalizedX,
        normalizedY = normalizedY,
        widthFraction = widthFraction
    )

    suspend fun stampBitmapOnPages(
        sourceFile: File,
        outputFile: File,
        bitmap: Bitmap,
        pageIndicesZeroBased: List<Int>,
        normalizedX: Float,
        normalizedY: Float,
        widthFraction: Float
    ): Int = withContext(Dispatchers.IO) {
        val doc = PDDocument.load(sourceFile)
        val targets = pageIndicesZeroBased
            .map { it.coerceIn(0, doc.numberOfPages - 1) }
            .distinct()
        val pdImg = LosslessFactory.createFromImage(doc, bitmap)
        targets.forEach { safeIdx ->
            val page = doc.getPage(safeIdx)
            val box = page.mediaBox
            val drawW = box.width * widthFraction.coerceIn(0.10f, 0.65f)
            val drawH = drawW * (bitmap.height.toFloat() / bitmap.width.coerceAtLeast(1))
            val x = (box.width - drawW) * normalizedX.coerceIn(0f, 1f)
            val y = (box.height - drawH) * (1f - normalizedY.coerceIn(0f, 1f))
            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                cs.drawImage(pdImg, x, y, drawW, drawH)
            }
        }
        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
        return bmp
    }

    suspend fun runOfflineOcr(
        sourceFile: File,
        lang: String = "eng",
        onProgress: (Float) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {
        val tessParentDir = SupportPackManager(context).ensureTesseractLanguageReady(lang)
        val tess = TessBaseAPI()
        val initialized = tess.init(tessParentDir.absolutePath, lang)
        if (!initialized) {
            tess.recycle()
            throw IllegalStateException("Failed to initialize Tesseract4Android ($lang) engine.")
        }
        val sb = StringBuilder()
        try {
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val total = renderer.pageCount
                    for (i in 0 until total) {
                        renderer.openPage(i).use { page ->
                            val scale = 1400f / page.width.coerceAtLeast(1)
                            val w = (page.width * scale).toInt().coerceIn(400, 2000)
                            val h = (page.height * scale).toInt().coerceIn(400, 2800)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            tess.setImage(bmp)
                            val recognized = tess.utF8Text.orEmpty().trim()
                            tess.clear()
                            bmp.recycle()

                            sb.appendLine("=== Page ${i + 1} ===")
                            sb.appendLine(recognized.ifBlank { "(No text detected on this page)" })
                            sb.appendLine()
                            onProgress((i + 1).toFloat() / total.coerceAtLeast(1))
                        }
                    }
                }
            }
        } finally {
            tess.recycle()
        }
        sb.toString().trim()
    }

    suspend fun createSearchableOcrPdf(
        sourceFile: File,
        outputFile: File,
        lang: String = "eng",
        onProgress: (Float) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {
        val tessParentDir = SupportPackManager(context).ensureTesseractLanguageReady(lang)
        val tess = TessBaseAPI()
        val initialized = tess.init(tessParentDir.absolutePath, lang)
        if (!initialized) {
            tess.recycle()
            throw IllegalStateException("Failed to initialize Tesseract4Android ($lang) engine.")
        }
        val sb = StringBuilder()
        val outDoc = PDDocument()
        val font = PDType1Font.HELVETICA
        try {
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val total = renderer.pageCount
                    for (i in 0 until total) {
                        renderer.openPage(i).use { page ->
                            val scale = 1400f / page.width.coerceAtLeast(1)
                            val w = (page.width * scale).toInt().coerceIn(400, 2000)
                            val h = (page.height * scale).toInt().coerceIn(400, 2800)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            tess.setImage(bmp)
                            val pageText = tess.utF8Text.orEmpty().trim()
                            val words = mutableListOf<Pair<String, android.graphics.Rect>>()
                            val iter = tess.resultIterator
                            if (iter != null) {
                                iter.begin()
                                do {
                                    val word = iter.getUTF8Text(TessBaseAPI.PageIteratorLevel.RIL_WORD)
                                    val box = iter.getBoundingRect(TessBaseAPI.PageIteratorLevel.RIL_WORD)
                                    if (!word.isNullOrBlank() && box != null) {
                                        words.add(word to box)
                                    }
                                } while (iter.next(TessBaseAPI.PageIteratorLevel.RIL_WORD))
                                iter.delete()
                            }
                            tess.clear()

                            val ptW = page.width.toFloat()
                            val ptH = page.height.toFloat()
                            val outPage = PDPage(PDRectangle(ptW, ptH))
                            outDoc.addPage(outPage)
                            val pdImg = JPEGFactory.createFromImage(outDoc, bmp, 0.88f)

                            PDPageContentStream(outDoc, outPage).use { cs ->
                                cs.drawImage(pdImg, 0f, 0f, ptW, ptH)
                                // Standard PDF 3 Tr invisible text rendering mode so OCR words remain searchable/selectable
                                cs.setRenderingMode(RenderingMode.NEITHER)
                                words.forEach { (rawWord, box) ->
                                    val clean = rawWord.replace(Regex("[^\\x20-\\x7E]"), " ").trim()
                                    if (clean.isNotEmpty()) {
                                        val pdfX = (box.left.toFloat() / w) * ptW
                                        val pdfY = ptH - ((box.bottom.toFloat() / h) * ptH)
                                        val fontSize = ((box.height().toFloat() / h) * ptH * 0.78f).coerceIn(6f, 28f)
                                        cs.beginText()
                                        cs.setFont(font, fontSize)
                                        cs.newLineAtOffset(pdfX.coerceIn(4f, ptW - 20f), pdfY.coerceIn(6f, ptH - 12f))
                                        cs.showText(clean)
                                        cs.endText()
                                    }
                                }
                                cs.setRenderingMode(RenderingMode.FILL)
                            }
                            bmp.recycle()
                            sb.appendLine("=== Page ${i + 1} ===")
                            sb.appendLine(pageText.ifBlank { "(No text detected on this page)" })
                            sb.appendLine()
                            onProgress((i + 1).toFloat() / total.coerceAtLeast(1))
                        }
                    }
                }
            }
            outDoc.save(outputFile)
        } finally {
            outDoc.close()
            tess.recycle()
        }
        sb.toString().trim()
    }

    /**
     * Creates a clean text PDF, preferring pure Rust `createTextPdfNative` via JNI.
     */
    suspend fun createTextPdf(
        title: String,
        bodyText: String,
        outputFile: File
    ): Long = withContext(Dispatchers.IO) {
        val rustSize = PdfMonkCoreBridge.createTextPdfNative(title, bodyText, outputFile.absolutePath)
        if (rustSize > 0L) return@withContext rustSize
        val doc = PDDocument()
        val font = PDType1Font.HELVETICA
        val lines = bodyText.lines().ifEmpty { listOf("") }
        lines.chunked(42).forEach { chunk ->
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            PDPageContentStream(doc, page).use { cs ->
                cs.beginText()
                cs.setFont(font, 11f)
                cs.newLineAtOffset(48f, PDRectangle.A4.height - 54f)
                chunk.forEachIndexed { idx, line ->
                    if (idx > 0) cs.newLineAtOffset(0f, -16f)
                    val safe = line.filter { it.code in 32..126 }
                    cs.showText(safe)
                }
                cs.endText()
            }
        }
        doc.documentInformation.title = title
        doc.save(outputFile)
        doc.close()
        outputFile.length()
    }

    suspend fun inspectMetadata(file: File): PdfMetadataInfo = withContext(Dispatchers.IO) {
        if (PdfMonkCoreBridge.isNativeRustAvailable && file.exists() && file.length() in 1..64_000_000L) {
            val rustObj = runCatching {
                PdfMonkCoreBridge.inspectPdfBytesJson(file.readBytes())?.let { org.json.JSONObject(it) }
            }.getOrNull()
            if (rustObj != null) {
                return@withContext PdfMetadataInfo(
                    pageCount = rustObj.optInt("pageCount", 0),
                    isEncrypted = rustObj.optBoolean("isEncrypted", false),
                    pdfVersion = rustObj.optString("pdfVersion", "1.4").toFloatOrNull() ?: 1.4f,
                    title = rustObj.optString("title", ""),
                    author = rustObj.optString("author", ""),
                    subject = rustObj.optString("subject", ""),
                    keywords = rustObj.optString("keywords", ""),
                    creator = rustObj.optString("creator", ""),
                    fileSizeBytes = file.length(),
                    pageWidthPt = PDRectangle.A4.width,
                    pageHeightPt = PDRectangle.A4.height
                )
            }
        }
        try {
            val doc = PDDocument.load(file)
            val info = doc.documentInformation
            val firstBox = if (doc.numberOfPages > 0) doc.getPage(0).mediaBox else PDRectangle.A4
            val result = PdfMetadataInfo(
                pageCount = doc.numberOfPages,
                isEncrypted = doc.isEncrypted,
                pdfVersion = doc.version,
                title = info.title ?: "",
                author = info.author ?: "",
                subject = info.subject ?: "",
                keywords = info.keywords ?: "",
                creator = info.creator ?: "",
                fileSizeBytes = file.length(),
                pageWidthPt = firstBox.width,
                pageHeightPt = firstBox.height
            )
            doc.close()
            result
        } catch (_: com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException) {
            PdfMetadataInfo(
                pageCount = 0,
                isEncrypted = true,
                pdfVersion = 1.4f,
                title = "Encrypted PDF",
                author = "",
                subject = "Unlock required to inspect metadata",
                keywords = "",
                creator = "",
                fileSizeBytes = file.length(),
                pageWidthPt = PDRectangle.A4.width,
                pageHeightPt = PDRectangle.A4.height
            )
        }
    }

    suspend fun updateMetadata(
        sourceFile: File,
        outputFile: File,
        title: String,
        author: String,
        subject: String,
        keywords: String
    ): Int = withContext(Dispatchers.IO) {
        if (PdfMonkCoreBridge.setMetadataNative(
                inputPath = sourceFile.absolutePath,
                outputPath = outputFile.absolutePath,
                title = title,
                author = author,
                subject = subject,
                keywords = keywords,
                creator = "PDF Monk Studio"
            )
        ) {
            return@withContext getPageCount(outputFile)
        }
        val doc = PDDocument.load(sourceFile)
        doc.documentInformation.apply {
            this.title = title
            this.author = author
            this.subject = subject
            this.keywords = keywords
            this.creator = "PDF Monk Studio"
        }
        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    suspend fun comparePdfs(leftFile: File, rightFile: File): PdfComparisonResult = withContext(Dispatchers.IO) {
        val leftText = extractText(leftFile)
        val rightText = extractText(rightFile)
        val leftLines = leftText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val rightLines = rightText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val leftSet = leftLines.toSet()
        val rightSet = rightLines.toSet()
        PdfComparisonResult(
            leftName = leftFile.name,
            rightName = rightFile.name,
            leftPages = getPageCount(leftFile),
            rightPages = getPageCount(rightFile),
            addedLines = rightLines.filter { it !in leftSet }.take(60),
            removedLines = leftLines.filter { it !in rightSet }.take(60),
            unchangedCount = leftLines.count { it in rightSet }
        )
    }

    private fun parseRangeGroups(spec: String, maxPage: Int): List<List<Int>> {
        val groups = mutableListOf<List<Int>>()
        for (token in spec.split(",")) {
            val part = token.trim()
            if (part.isEmpty()) continue
            if ("-" in part) {
                val bounds = part.split("-").mapNotNull { it.trim().toIntOrNull() }
                if (bounds.size == 2) {
                    val start = bounds[0].coerceIn(1, maxPage)
                    val end = bounds[1].coerceIn(1, maxPage)
                    if (start <= end) groups.add((start..end).toList())
                }
            } else {
                part.toIntOrNull()?.let { single ->
                    if (single in 1..maxPage) groups.add(listOf(single))
                }
            }
        }
        return groups
    }

    fun applyScanFilter(src: Bitmap, mode: ScanFilterMode): Bitmap {
        if (mode == ScanFilterMode.ORIGINAL) return src
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        val matrix = ColorMatrix()
        when (mode) {
            ScanFilterMode.MAGIC_CONTRAST -> {
                val contrast = 1.35f
                val translate = (-0.5f * contrast + 0.5f) * 255f
                matrix.set(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, translate,
                        0f, contrast, 0f, 0f, translate,
                        0f, 0f, contrast, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ScanFilterMode.GRAYSCALE -> matrix.setSaturation(0f)
            ScanFilterMode.BLACK_WHITE -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                val c = 2.4f
                val t = (-0.5f * c + 0.5f) * 255f
                val boost = ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                matrix.postConcat(gray)
                matrix.postConcat(boost)
            }
            ScanFilterMode.WHITEBOARD -> {
                // Boost paper/board brightness while preserving colored dry-erase marker strokes
                val sat = ColorMatrix().apply { setSaturation(1.22f) }
                val c = 1.48f
                val lift = 28f
                val t = (-0.5f * c + 0.5f) * 255f + lift
                val boost = ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                matrix.postConcat(sat)
                matrix.postConcat(boost)
            }
            ScanFilterMode.RECEIPT -> {
                // High-contrast monochrome lift tuned for faint thermal receipt ink
                val gray = ColorMatrix().apply { setSaturation(0f) }
                val c = 2.75f
                val t = (-0.5f * c + 0.5f) * 255f + 16f
                val boost = ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                matrix.postConcat(gray)
                matrix.postConcat(boost)
            }
            ScanFilterMode.ORIGINAL -> Unit
        }
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun applySepiaFilter(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        val sepia = ColorMatrix(
            floatArrayOf(
                0.96f, 0.04f, 0.02f, 0f, -4f,
                0.03f, 0.90f, 0.02f, 0f, -10f,
                0.02f, 0.02f, 0.76f, 0f, -18f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        paint.colorFilter = ColorMatrixColorFilter(sepia)
        canvas.drawBitmap(src, 0f, 0f, paint)
        src.recycle()
        return out
    }

    private fun invertBitmap(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        val invert = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        paint.colorFilter = ColorMatrixColorFilter(invert)
        canvas.drawBitmap(src, 0f, 0f, paint)
        src.recycle()
        return out
    }

    private fun invertBitmapPreserve(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint()
        val invert = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        paint.colorFilter = ColorMatrixColorFilter(invert)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun thresholdOneBitBitmap(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (idx in pixels.indices) {
            val c = pixels[idx]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val lum = (r * 299 + g * 587 + b * 114) / 1000
            pixels[idx] = if (lum < 142) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }
}
