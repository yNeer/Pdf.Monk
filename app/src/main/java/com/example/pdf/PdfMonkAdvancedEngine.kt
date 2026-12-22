package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.multipdf.LayerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.PageMode
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageXYZDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs

enum class PdfTargetSize(val label: String, val rect: PDRectangle?) {
    A4("A4", PDRectangle.A4),
    LETTER("Letter", PDRectangle.LETTER),
    LEGAL("Legal", PDRectangle.LEGAL),
    A5("A5", PDRectangle.A5),
    KEEP_SOURCE("Original", null)
}

enum class CollageLayoutMode(val label: String) {
    PASSPORT_CUT_MARKS("Passport ID Grid (Cut Marks)"),
    GRID_2X2("2x2 Photo Grid"),
    GRID_3X2("3x2 Collage Grid")
}

enum class ImageTargetFormat(val ext: String, val mime: String, val label: String) {
    PNG("png", "image/png", "PNG"),
    JPG("jpg", "image/jpeg", "JPG"),
    WEBP("webp", "image/webp", "WebP")
}

data class RedactionBoxSpec(
    val pageIndex: Int,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float
)

data class BookmarkEntrySpec(
    val title: String,
    val pageOneBased: Int
)

data class PdfFormFieldInfo(
    val name: String,
    val isCheckBox: Boolean,
    val textValue: String,
    val isChecked: Boolean,
    val isReadOnly: Boolean
)

enum class NewFormFieldKind(val label: String) {
    TEXT("Text Field"),
    DATE("Date Field"),
    CHECKBOX("Checkbox")
}

data class NewFormFieldSpec(
    val name: String,
    val kind: NewFormFieldKind,
    val pageIndex: Int,
    val normX: Float,
    val normY: Float,
    val defaultValue: String = "",
    val normW: Float = if (kind == NewFormFieldKind.DATE) 0.24f else if (kind == NewFormFieldKind.CHECKBOX) 0.045f else 0.34f,
    val normH: Float = if (kind == NewFormFieldKind.CHECKBOX) 0.032f else 0.042f
)

class PdfMonkAdvancedEngine(
    private val context: Context,
    private val coreEngine: PdfMonkEngine
) {

    suspend fun resizeAndNupPdf(
        sourceFile: File,
        outputFile: File,
        targetSize: PdfTargetSize,
        pagesPerSheet: Int,
        landscapeSheet: Boolean,
        onProgress: (Float) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        val nUp = when (pagesPerSheet) {
            2 -> 2
            4 -> 4
            else -> 1
        }
        val srcDoc = PDDocument.load(sourceFile)
        val outDoc = PDDocument()
        val layerUtil = LayerUtility(outDoc)
        val total = srcDoc.numberOfPages
        require(total > 0) { "Source PDF has no pages." }

        val cols = when (nUp) {
            2 -> if (landscapeSheet) 2 else 1
            4 -> 2
            else -> 1
        }
        val rows = when (nUp) {
            2 -> if (landscapeSheet) 1 else 2
            4 -> 2
            else -> 1
        }

        val groups = (0 until total).chunked(nUp)
        groups.forEachIndexed { sheetIdx, pageIndices ->
            val baseRect = targetSize.rect ?: (srcDoc.getPage(pageIndices.first()).mediaBox ?: PDRectangle.A4)
            val sheetRect = if (landscapeSheet && baseRect.width < baseRect.height) {
                PDRectangle(baseRect.height, baseRect.width)
            } else if (!landscapeSheet && nUp == 1 && baseRect.width > baseRect.height && targetSize != PdfTargetSize.KEEP_SOURCE) {
                PDRectangle(baseRect.height, baseRect.width)
            } else {
                PDRectangle(baseRect.width, baseRect.height)
            }

            val outPage = PDPage(sheetRect)
            outDoc.addPage(outPage)

            val pad = if (nUp == 1) 8f else 16f
            val cellW = (sheetRect.width - pad * (cols + 1)) / cols
            val cellH = (sheetRect.height - pad * (rows + 1)) / rows

            PDPageContentStream(outDoc, outPage).use { cs ->
                pageIndices.forEachIndexed { pos, srcIdx ->
                    val col = pos % cols
                    val row = pos / cols
                    val cellX = pad + col * (cellW + pad)
                    val cellY = sheetRect.height - pad - (row + 1) * cellH - row * pad

                    val form = layerUtil.importPageAsForm(srcDoc, srcIdx)
                    val srcBox = srcDoc.getPage(srcIdx).cropBox ?: srcDoc.getPage(srcIdx).mediaBox
                    val scale = minOf(cellW / srcBox.width.coerceAtLeast(1f), cellH / srcBox.height.coerceAtLeast(1f))
                    val drawnW = srcBox.width * scale
                    val drawnH = srcBox.height * scale
                    val tx = cellX + (cellW - drawnW) / 2f
                    val ty = cellY + (cellH - drawnH) / 2f

                    cs.saveGraphicsState()
                    val m = Matrix(scale, 0f, 0f, scale, tx, ty)
                    cs.transform(m)
                    cs.drawForm(form)
                    cs.restoreGraphicsState()
                }
            }
            onProgress((sheetIdx + 1).toFloat() / groups.size.coerceAtLeast(1))
        }

        val outCount = outDoc.numberOfPages
        outDoc.save(outputFile)
        outDoc.close()
        srcDoc.close()
        outCount
    }

    suspend fun buildBookletPdf(
        sourceFile: File,
        outputFile: File,
        baseSize: PDRectangle = PDRectangle.A4,
        onProgress: (Float) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        val srcDoc = PDDocument.load(sourceFile)
        val n = srcDoc.numberOfPages
        require(n > 0) { "Source PDF has no pages." }

        val paddedTotal = if (n % 4 == 0) n else n + (4 - (n % 4))
        // Saddle-stitch order pairs per sheet side: (last, first), (second, secondLast), ...
        val pairs = mutableListOf<Pair<Int?, Int?>>()
        var lo = 0
        var hi = paddedTotal - 1
        var flip = true
        while (lo < hi) {
            val leftIdx = if (flip) hi else lo
            val rightIdx = if (flip) lo else hi
            pairs.add(
                (leftIdx.takeIf { it < n }) to (rightIdx.takeIf { it < n })
            )
            lo++
            hi--
            flip = !flip
        }

        val landscapeRect = PDRectangle(
            maxOf(baseSize.width, baseSize.height),
            minOf(baseSize.width, baseSize.height)
        )
        val outDoc = PDDocument()
        val layerUtil = LayerUtility(outDoc)

        pairs.forEachIndexed { sheetIdx, (leftIdx, rightIdx) ->
            val outPage = PDPage(landscapeRect)
            outDoc.addPage(outPage)
            val halfW = (landscapeRect.width - 36f) / 2f
            val availH = landscapeRect.height - 24f

            PDPageContentStream(outDoc, outPage).use { cs ->
                listOf(leftIdx to 12f, rightIdx to (12f + halfW + 12f)).forEach { (idx, slotX) ->
                    if (idx != null) {
                        val form = layerUtil.importPageAsForm(srcDoc, idx)
                        val box = srcDoc.getPage(idx).mediaBox
                        val scale = minOf(halfW / box.width.coerceAtLeast(1f), availH / box.height.coerceAtLeast(1f))
                        val drawW = box.width * scale
                        val drawH = box.height * scale
                        val tx = slotX + (halfW - drawW) / 2f
                        val ty = 12f + (availH - drawH) / 2f
                        cs.saveGraphicsState()
                        cs.transform(Matrix(scale, 0f, 0f, scale, tx, ty))
                        cs.drawForm(form)
                        cs.restoreGraphicsState()
                    }
                }
            }
            onProgress((sheetIdx + 1).toFloat() / pairs.size.coerceAtLeast(1))
        }

        val outCount = outDoc.numberOfPages
        outDoc.save(outputFile)
        outDoc.close()
        srcDoc.close()
        outCount
    }

    suspend fun buildPosterTilePdf(
        sourceFile: File,
        outputFile: File,
        targetTileSize: PDRectangle = PDRectangle.A4,
        onProgress: (Float) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        val outDoc = PDDocument()
        ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val total = renderer.pageCount
                for (i in 0 until total) {
                    renderer.openPage(i).use { page ->
                        val w = 1800
                        val h = (1800f * (page.height.toFloat() / page.width.coerceAtLeast(1))).toInt().coerceIn(800, 2600)
                        val fullBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(fullBmp).drawColor(android.graphics.Color.WHITE)
                        page.render(fullBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                        val halfW = w / 2
                        val halfH = h / 2
                        val quadrants = listOf(
                            0 to 0,
                            halfW to 0,
                            0 to halfH,
                            halfW to halfH
                        )
                        quadrants.forEach { (qx, qy) ->
                            val cropW = (w - qx).coerceAtMost(halfW).coerceAtLeast(1)
                            val cropH = (h - qy).coerceAtMost(halfH).coerceAtLeast(1)
                            val tileBmp = Bitmap.createBitmap(fullBmp, qx, qy, cropW, cropH)
                            val outPage = PDPage(targetTileSize)
                            outDoc.addPage(outPage)
                            val pdImg = JPEGFactory.createFromImage(outDoc, tileBmp, 0.92f)
                            val margin = 16f
                            val availW = targetTileSize.width - margin * 2
                            val availH = targetTileSize.height - margin * 2
                            val scale = minOf(availW / cropW, availH / cropH)
                            val drawW = cropW * scale
                            val drawH = cropH * scale
                            PDPageContentStream(outDoc, outPage).use { cs ->
                                cs.drawImage(
                                    pdImg,
                                    (targetTileSize.width - drawW) / 2f,
                                    (targetTileSize.height - drawH) / 2f,
                                    drawW,
                                    drawH
                                )
                            }
                            tileBmp.recycle()
                        }
                        fullBmp.recycle()
                        onProgress((i + 1).toFloat() / total.coerceAtLeast(1))
                    }
                }
            }
        }
        val outCount = outDoc.numberOfPages
        outDoc.save(outputFile)
        outDoc.close()
        outCount
    }

    suspend fun redactPdf(
        sourceFile: File,
        outputFile: File,
        boxes: List<RedactionBoxSpec>,
        blackBox: Boolean,
        onProgress: (Float) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        require(boxes.isNotEmpty()) { "Add at least one redaction box first." }
        val boxesByPage = boxes.groupBy { it.pageIndex }
        val fillColor = if (blackBox) android.graphics.Color.BLACK else android.graphics.Color.WHITE

        val srcDoc = PDDocument.load(sourceFile)
        val outDoc = PDDocument()
        val total = srcDoc.numberOfPages

        ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until total) {
                    val pageBoxes = boxesByPage[i]
                    if (pageBoxes.isNullOrEmpty()) {
                        outDoc.importPage(srcDoc.getPage(i))
                    } else {
                        renderer.openPage(i).use { rPage ->
                            val scale = 1550f / rPage.width.coerceAtLeast(1)
                            val w = (rPage.width * scale).toInt().coerceIn(500, 2200)
                            val h = (rPage.height * scale).toInt().coerceIn(500, 2800)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bmp)
                            canvas.drawColor(android.graphics.Color.WHITE)
                            rPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                            val paint = Paint().apply {
                                style = Paint.Style.FILL
                                color = fillColor
                            }
                            pageBoxes.forEach { b ->
                                val left = (b.normLeft.coerceIn(0f, 1f) * w)
                                val top = (b.normTop.coerceIn(0f, 1f) * h)
                                val right = (b.normRight.coerceIn(0f, 1f) * w)
                                val bottom = (b.normBottom.coerceIn(0f, 1f) * h)
                                canvas.drawRect(
                                    minOf(left, right),
                                    minOf(top, bottom),
                                    maxOf(left, right),
                                    maxOf(top, bottom),
                                    paint
                                )
                            }

                            val ptW = rPage.width.toFloat()
                            val ptH = rPage.height.toFloat()
                            val newPage = PDPage(PDRectangle(ptW, ptH))
                            outDoc.addPage(newPage)
                            val pdImg = JPEGFactory.createFromImage(outDoc, bmp, 0.92f)
                            PDPageContentStream(outDoc, newPage).use { cs ->
                                cs.drawImage(pdImg, 0f, 0f, ptW, ptH)
                            }
                            bmp.recycle()
                        }
                    }
                    onProgress((i + 1).toFloat() / total.coerceAtLeast(1))
                }
            }
        }

        val count = outDoc.numberOfPages
        outDoc.save(outputFile)
        outDoc.close()
        srcDoc.close()
        count
    }

    suspend fun applyBookmarksAndToc(
        sourceFile: File,
        outputFile: File,
        entries: List<BookmarkEntrySpec>,
        prependTocPage: Boolean
    ): Int = withContext(Dispatchers.IO) {
        require(entries.isNotEmpty()) { "Add at least one bookmark entry." }
        val srcDoc = PDDocument.load(sourceFile)
        val outDoc = PDDocument()

        var tocOffset = 0
        if (prependTocPage) {
            val tocPage = PDPage(PDRectangle.A4)
            outDoc.addPage(tocPage)
            tocOffset = 1
            PDPageContentStream(outDoc, tocPage).use { cs ->
                val titleFont = PDType1Font.HELVETICA_BOLD
                val bodyFont = PDType1Font.HELVETICA
                var y = PDRectangle.A4.height - 64f
                cs.beginText()
                cs.setFont(titleFont, 20f)
                cs.setNonStrokingColor(0.88f, 0.34f, 0.05f)
                cs.newLineAtOffset(52f, y)
                cs.showText("Table of Contents")
                cs.endText()
                y -= 34f

                entries.take(32).forEach { entry ->
                    if (y < 52f) return@forEach
                    val cleanTitle = entry.title.replace(Regex("[^\\x20-\\x7E]"), "").take(56)
                    val targetPageDisplay = (entry.pageOneBased.coerceIn(1, srcDoc.numberOfPages)) + 1
                    cs.beginText()
                    cs.setFont(bodyFont, 11.5f)
                    cs.setNonStrokingColor(0.14f, 0.14f, 0.16f)
                    cs.newLineAtOffset(52f, y)
                    cs.showText(cleanTitle)
                    cs.endText()

                    val pageLabel = "p. $targetPageDisplay"
                    cs.beginText()
                    cs.setFont(titleFont, 11.5f)
                    cs.setNonStrokingColor(0.42f, 0.42f, 0.46f)
                    cs.newLineAtOffset(PDRectangle.A4.width - 96f, y)
                    cs.showText(pageLabel)
                    cs.endText()
                    y -= 22f
                }
            }
        }

        for (i in 0 until srcDoc.numberOfPages) {
            outDoc.importPage(srcDoc.getPage(i))
        }

        val outline = PDDocumentOutline()
        outDoc.documentCatalog.documentOutline = outline
        outDoc.documentCatalog.pageMode = PageMode.USE_OUTLINES

        entries.forEach { entry ->
            val targetIdx = ((entry.pageOneBased - 1).coerceIn(0, srcDoc.numberOfPages - 1)) + tocOffset
            val dest = PDPageXYZDestination().apply {
                page = outDoc.getPage(targetIdx)
            }
            val item = PDOutlineItem().apply {
                title = entry.title
                destination = dest
            }
            outline.addLast(item)
        }
        outline.openNode()

        val count = outDoc.numberOfPages
        outDoc.save(outputFile)
        outDoc.close()
        srcDoc.close()
        count
    }

    suspend fun inspectAcroFields(file: File): List<PdfFormFieldInfo> = withContext(Dispatchers.IO) {
        PdfMonkCoreBridge.inspectFormsNative(file.absolutePath)?.let { return@withContext it }

        val doc = PDDocument.load(file)
        val result = mutableListOf<PdfFormFieldInfo>()
        val acroForm = doc.documentCatalog.acroForm
        if (acroForm != null) {
            for (field in acroForm.fieldTree) {
                when (field) {
                    is PDCheckBox -> result.add(
                        PdfFormFieldInfo(
                            name = field.fullyQualifiedName,
                            isCheckBox = true,
                            textValue = field.valueAsString ?: "",
                            isChecked = field.isChecked,
                            isReadOnly = field.isReadOnly
                        )
                    )
                    is PDTextField -> result.add(
                        PdfFormFieldInfo(
                            name = field.fullyQualifiedName,
                            isCheckBox = false,
                            textValue = field.value ?: "",
                            isChecked = false,
                            isReadOnly = field.isReadOnly
                        )
                    )
                }
            }
        }
        doc.close()
        result
    }

    suspend fun fillOrFlattenAcroForm(
        sourceFile: File,
        outputFile: File,
        textValues: Map<String, String>,
        checkValues: Map<String, Boolean>,
        flatten: Boolean
    ): Int = withContext(Dispatchers.IO) {
        val rustPages = PdfMonkCoreBridge.fillOrFlattenFormNative(
            inputPath = sourceFile.absolutePath,
            outputPath = outputFile.absolutePath,
            textValues = textValues,
            checkValues = checkValues,
            flatten = flatten
        )
        if (rustPages >= 0 && outputFile.exists() && outputFile.length() > 0L) {
            return@withContext rustPages
        }

        val doc = PDDocument.load(sourceFile)
        val acroForm = doc.documentCatalog.acroForm
        if (acroForm != null) {
            acroForm.needAppearances = true
            for (field in acroForm.fieldTree) {
                val fqName = field.fullyQualifiedName
                when (field) {
                    is PDTextField -> textValues[fqName]?.let { v ->
                        runCatching { field.setValue(v) }
                    }
                    is PDCheckBox -> checkValues[fqName]?.let { checked ->
                        runCatching { if (checked) field.check() else field.unCheck() }
                    }
                }
            }
            if (flatten) {
                runCatching { acroForm.flatten() }
            }
        }
        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    suspend fun addFillableFieldsToPdf(
        sourceFile: File,
        outputFile: File,
        specs: List<NewFormFieldSpec>
    ): Int = withContext(Dispatchers.IO) {
        require(specs.isNotEmpty()) { "Add at least one fillable field first." }
        val rustPages = PdfMonkCoreBridge.addFillableFieldsNative(
            inputPath = sourceFile.absolutePath,
            outputPath = outputFile.absolutePath,
            specs = specs
        )
        if (rustPages >= 0 && outputFile.exists() && outputFile.length() > 0L) {
            return@withContext rustPages
        }

        val doc = PDDocument.load(sourceFile)
        var acroForm = doc.documentCatalog.acroForm
        if (acroForm == null) {
            acroForm = PDAcroForm(doc)
            doc.documentCatalog.acroForm = acroForm
        }
        val resources = acroForm.defaultResources ?: PDResources()
        resources.put(COSName.getPDFName("Helv"), PDType1Font.HELVETICA)
        acroForm.defaultResources = resources
        acroForm.defaultAppearance = "/Helv 11 Tf 0.1 0.1 0.12 rg"

        specs.forEachIndexed { idx, spec ->
            val pageIdx = spec.pageIndex.coerceIn(0, doc.numberOfPages - 1)
            val page = doc.getPage(pageIdx)
            val box = page.mediaBox
            val cleanName = spec.name.ifBlank { "field_${idx + 1}" }

            when (spec.kind) {
                NewFormFieldKind.TEXT, NewFormFieldKind.DATE -> {
                    val tf = PDTextField(acroForm)
                    tf.partialName = cleanName
                    val w = (spec.normW.coerceIn(0.10f, 0.90f) * box.width).coerceAtLeast(64f)
                    val h = (spec.normH.coerceIn(0.024f, 0.16f) * box.height).coerceAtLeast(20f)
                    val x = (spec.normX.coerceIn(0f, 0.95f) * box.width).coerceAtMost((box.width - w - 4f).coerceAtLeast(4f))
                    val topY = (spec.normY.coerceIn(0f, 0.95f) * box.height).coerceAtMost((box.height - h - 4f).coerceAtLeast(4f))
                    val y = (box.height - topY - h).coerceAtLeast(4f)
                    val widget = tf.widgets.firstOrNull() ?: PDAnnotationWidget().also { tf.widgets = listOf(it) }
                    widget.rectangle = PDRectangle(x, y, w, h)
                    widget.page = page
                    val border = PDBorderStyleDictionary().apply { width = 1f }
                    widget.borderStyle = border
                    page.annotations.add(widget)
                    acroForm.fields.add(tf)
                    val initial = spec.defaultValue.ifBlank {
                        if (spec.kind == NewFormFieldKind.DATE) "YYYY-MM-DD" else ""
                    }
                    if (initial.isNotBlank()) runCatching { tf.setValue(initial) }
                }
                NewFormFieldKind.CHECKBOX -> {
                    val cb = PDCheckBox(acroForm)
                    cb.partialName = cleanName
                    val size = (spec.normH.coerceIn(0.022f, 0.08f) * box.height).coerceIn(16f, 32f)
                    val x = (spec.normX.coerceIn(0f, 0.95f) * box.width).coerceAtMost((box.width - size - 4f).coerceAtLeast(4f))
                    val topY = (spec.normY.coerceIn(0f, 0.95f) * box.height).coerceAtMost((box.height - size - 4f).coerceAtLeast(4f))
                    val y = (box.height - topY - size).coerceAtLeast(4f)
                    val widget = PDAnnotationWidget()
                    widget.rectangle = PDRectangle(x, y, size, size)
                    widget.page = page
                    val border = PDBorderStyleDictionary().apply { width = 1.2f }
                    widget.borderStyle = border
                    page.annotations.add(widget)
                    cb.widgets = listOf(widget)
                    acroForm.fields.add(cb)
                }
            }
        }
        acroForm.needAppearances = true
        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    suspend fun convertImagesBatch(
        imageUris: List<Uri>,
        targetFormat: ImageTargetFormat,
        qualityPercent: Int,
        exportsDir: File,
        baseName: String,
        onProgress: (Float) -> Unit = {}
    ): Pair<File, String> = withContext(Dispatchers.IO) {
        require(imageUris.isNotEmpty()) { "Select at least one image to convert." }
        val compressFmt = when (targetFormat) {
            ImageTargetFormat.PNG -> Bitmap.CompressFormat.PNG
            ImageTargetFormat.JPG -> Bitmap.CompressFormat.JPEG
            ImageTargetFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }
        val cleanBase = baseName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "converted" }

        if (imageUris.size == 1) {
            val raw = context.contentResolver.openInputStream(imageUris.first())?.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalStateException("Could not decode selected image.")
            val outFile = File(exportsDir, "${cleanBase}.${targetFormat.ext}")
            FileOutputStream(outFile).use { fos ->
                raw.compress(compressFmt, qualityPercent.coerceIn(25, 100), fos)
            }
            raw.recycle()
            onProgress(1f)
            return@withContext outFile to targetFormat.mime
        }

        val zipFile = File(exportsDir, "${cleanBase}_${targetFormat.ext}.zip")
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            imageUris.forEachIndexed { idx, uri ->
                val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    ?: throw IllegalStateException("Could not decode image #${idx + 1}")
                val baos = ByteArrayOutputStream()
                raw.compress(compressFmt, qualityPercent.coerceIn(25, 100), baos)
                raw.recycle()
                zos.putNextEntry(ZipEntry("image_${idx + 1}.${targetFormat.ext}"))
                zos.write(baos.toByteArray())
                zos.closeEntry()
                onProgress((idx + 1).toFloat() / imageUris.size)
            }
        }
        zipFile to "application/zip"
    }

    suspend fun buildPhotoCollagePdf(
        imageUris: List<Uri>,
        outputFile: File,
        layoutMode: CollageLayoutMode,
        pageSize: PDRectangle = PDRectangle.A4,
        onProgress: (Float) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        require(imageUris.isNotEmpty()) { "Select at least one photo first." }
        val doc = PDDocument()

        if (layoutMode == CollageLayoutMode.PASSPORT_CUT_MARKS) {
            // 3x4 passport photo grid with hairline cut marks across A4/Letter
            val raw = context.contentResolver.openInputStream(imageUris.first())?.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalStateException("Could not decode selected photo.")
            val page = PDPage(pageSize)
            doc.addPage(page)
            val cols = 3
            val rows = 4
            val cellW = 100f // ~35mm in PDF points
            val cellH = 128f // ~45mm in PDF points
            val gapX = 24f
            val gapY = 22f
            val totalGridW = cols * cellW + (cols - 1) * gapX
            val totalGridH = rows * cellH + (rows - 1) * gapY
            val startX = (pageSize.width - totalGridW) / 2f
            val startY = (pageSize.height - totalGridH) / 2f

            val pdImg = JPEGFactory.createFromImage(doc, raw, 0.92f)
            raw.recycle()

            PDPageContentStream(doc, page).use { cs ->
                cs.setStrokingColor(0.55f, 0.55f, 0.58f)
                cs.setLineWidth(0.6f)
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val x = startX + c * (cellW + gapX)
                        val y = startY + r * (cellH + gapY)
                        cs.drawImage(pdImg, x, y, cellW, cellH)
                        // Cut-mark corners around each passport tile
                        val tick = 8f
                        cs.moveTo(x - tick, y); cs.lineTo(x, y)
                        cs.moveTo(x, y - tick); cs.lineTo(x, y)
                        cs.moveTo(x + cellW, y); cs.lineTo(x + cellW + tick, y)
                        cs.moveTo(x + cellW, y - tick); cs.lineTo(x + cellW, y)
                        cs.moveTo(x - tick, y + cellH); cs.lineTo(x, y + cellH)
                        cs.moveTo(x, y + cellH); cs.lineTo(x, y + cellH + tick)
                        cs.moveTo(x + cellW, y + cellH); cs.lineTo(x + cellW + tick, y + cellH)
                        cs.moveTo(x + cellW, y + cellH); cs.lineTo(x + cellW, y + cellH + tick)
                        cs.stroke()
                    }
                }
            }
            onProgress(1f)
        } else {
            val cols = 2
            val rows = if (layoutMode == CollageLayoutMode.GRID_2X2) 2 else 3
            val perPage = cols * rows
            val chunks = imageUris.chunked(perPage)
            chunks.forEachIndexed { pageIdx, uris ->
                val page = PDPage(pageSize)
                doc.addPage(page)
                val margin = 24f
                val gap = 14f
                val cellW = (pageSize.width - margin * 2 - gap * (cols - 1)) / cols
                val cellH = (pageSize.height - margin * 2 - gap * (rows - 1)) / rows
                PDPageContentStream(doc, page).use { cs ->
                    uris.forEachIndexed { pos, uri ->
                        val col = pos % cols
                        val row = pos / cols
                        val cellX = margin + col * (cellW + gap)
                        val cellY = pageSize.height - margin - (row + 1) * cellH - row * gap
                        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                        if (bmp != null) {
                            val pdImg = JPEGFactory.createFromImage(doc, bmp, 0.90f)
                            val scale = minOf(cellW / bmp.width.coerceAtLeast(1), cellH / bmp.height.coerceAtLeast(1))
                            val drawW = bmp.width * scale
                            val drawH = bmp.height * scale
                            cs.drawImage(
                                pdImg,
                                cellX + (cellW - drawW) / 2f,
                                cellY + (cellH - drawH) / 2f,
                                drawW,
                                drawH
                            )
                            bmp.recycle()
                        }
                    }
                }
                onProgress((pageIdx + 1).toFloat() / chunks.size.coerceAtLeast(1))
            }
        }

        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    suspend fun renderVisualDiffOverlay(
        leftFile: File,
        rightFile: File,
        pageIndex: Int
    ): Triple<Bitmap?, Bitmap?, Bitmap?> = withContext(Dispatchers.IO) {
        val leftBmp = coreEngine.renderPageBitmap(leftFile, pageIndex, maxWidthPx = 760)
        val rightBmp = coreEngine.renderPageBitmap(rightFile, pageIndex, maxWidthPx = 760)
        if (leftBmp == null && rightBmp == null) return@withContext Triple(null, null, null)
        if (leftBmp == null || rightBmp == null) return@withContext Triple(leftBmp, rightBmp, null)

        val w = minOf(leftBmp.width, rightBmp.width)
        val h = minOf(leftBmp.height, rightBmp.height)
        val diffBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val lPixels = IntArray(w * h)
        val rPixels = IntArray(w * h)
        val dPixels = IntArray(w * h)
        leftBmp.getPixels(lPixels, 0, w, 0, 0, w, h)
        rightBmp.getPixels(rPixels, 0, w, 0, 0, w, h)

        for (idx in lPixels.indices) {
            val lp = lPixels[idx]
            val rp = rPixels[idx]
            val lr = (lp shr 16) and 0xFF
            val lg = (lp shr 8) and 0xFF
            val lb = lp and 0xFF
            val rr = (rp shr 16) and 0xFF
            val rg = (rp shr 8) and 0xFF
            val rb = rp and 0xFF
            val delta = abs(lr - rr) + abs(lg - rg) + abs(lb - rb)
            if (delta > 65) {
                dPixels[idx] = android.graphics.Color.rgb(255, 84, 56) // High-contrast saffron-coral diff highlight
            } else {
                val lum = ((rr * 299 + rg * 587 + rb * 114) / 1000).coerceIn(0, 255)
                val muted = 200 + (lum / 5)
                dPixels[idx] = android.graphics.Color.rgb(muted, muted, muted)
            }
        }
        diffBmp.setPixels(dPixels, 0, w, 0, 0, w, h)
        Triple(leftBmp, rightBmp, diffBmp)
    }

    fun renderTypedSignatureBitmap(
        nameText: String,
        inkColorArgb: Int,
        serifStyle: Boolean
    ): Bitmap {
        val clean = nameText.trim().ifBlank { "Signature" }
        val w = 680
        val h = 210
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply {
            isAntiAlias = true
            color = inkColorArgb
            textSize = 78f
            typeface = Typeface.create(
                if (serifStyle) Typeface.SERIF else Typeface.SANS_SERIF,
                Typeface.BOLD_ITALIC
            )
        }
        val measured = paint.measureText(clean)
        if (measured > w - 40f) {
            paint.textSize = paint.textSize * ((w - 40f) / measured)
        }
        val x = ((w - paint.measureText(clean)) / 2f).coerceAtLeast(16f)
        val y = h * 0.62f
        canvas.drawText(clean, x, y, paint)
        paint.strokeWidth = 3.5f
        canvas.drawLine(x, y + 14f, x + paint.measureText(clean), y + 10f, paint)
        return bmp
    }
}
