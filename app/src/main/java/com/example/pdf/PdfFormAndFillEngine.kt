package com.example.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineNode
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDChoice
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDComboBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDListBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDPushButton
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDRadioButton
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDSignatureField
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

enum class PdfFormWidgetKind(val label: String) {
    TEXT("Text"),
    CHECKBOX("Checkbox"),
    RADIO("Radio"),
    COMBO("Dropdown"),
    LIST("List"),
    SIGNATURE("Signature"),
    BUTTON("Button")
}

data class PdfChoiceOption(
    val exportValue: String,
    val displayLabel: String
)

data class PdfFormWidget(
    val fieldName: String,
    val widgetIndex: Int,
    val pageIndex: Int,
    val kind: PdfFormWidgetKind,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float,
    val value: String = "",
    val isChecked: Boolean = false,
    val isReadOnly: Boolean = false,
    val isMultiline: Boolean = false,
    val isPassword: Boolean = false,
    val maxLength: Int? = null,
    val options: List<PdfChoiceOption> = emptyList(),
    val radioExportValue: String = "",
    val isSigned: Boolean = false,
    val tooltip: String = ""
) {
    val id: String get() = "${fieldName}__p${pageIndex}_w${widgetIndex}"
}

data class PdfOutlineBookmark(
    val title: String,
    val pageIndex: Int,
    val level: Int = 0
)

enum class FillSignElementKind(val label: String) {
    TEXT("Text"),
    CROSS("Cross"),
    CHECK("Check"),
    DOT("Dot"),
    BOX("Box"),
    LINE("Line"),
    DATE("Date"),
    SIGNATURE("Signature"),
    INITIALS("Initials")
}

data class FillSignPlacedElement(
    val id: Long,
    val pageIndex: Int,
    val kind: FillSignElementKind,
    val normX: Float,
    val normY: Float,
    val text: String = "",
    val colorArgb: Int = Color.rgb(18, 22, 32),
    val scale: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val imageFilePath: String? = null
)

data class FormFillUpdates(
    val textValues: Map<String, String> = emptyMap(),
    val checkValues: Map<String, Boolean> = emptyMap(),
    val radioValues: Map<String, String> = emptyMap(),
    val choiceValues: Map<String, String> = emptyMap(),
    val signatureImages: Map<String, Bitmap> = emptyMap(),
    val resetFieldNames: Set<String> = emptySet(),
    val flatten: Boolean = false
)

/**
 * Private on-device store for reusable transparent signature and initials PNGs,
 * mirroring pdfcraft-android's Signatures helper.
 */
class SignaturesStore(baseDir: File) {
    private val root = File(baseDir, "pdf_monk_signatures").apply { mkdirs() }
    val signatureFile = File(root, "signature.png")
    val initialsFile = File(root, "initials.png")

    fun fileFor(initials: Boolean): File = if (initials) initialsFile else signatureFile

    fun hasSaved(initials: Boolean): Boolean = fileFor(initials).let { it.isFile && it.length() > 0L }

    fun save(bitmap: Bitmap, initials: Boolean): File {
        val target = fileFor(initials)
        FileOutputStream(target).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        return target
    }

    fun load(initials: Boolean): Bitmap? {
        val file = fileFor(initials)
        if (!file.isFile) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun clear(initials: Boolean) {
        runCatching { fileFor(initials).delete() }
    }
}

object PdfFormAndFillEngine {

    /**
     * Inspects every interactive AcroForm widget across all pages and maps its rectangle
     * into normalized visual coordinates (0..1, top-left origin, cropBox & rotation aware).
     * Results are sorted in natural reading order (page, top, left).
     */
    suspend fun inspectFormWidgets(sourceFile: File): List<PdfFormWidget> = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext emptyList()
        runCatching {
            PDDocument.load(sourceFile).use { doc ->
                inspectFormWidgetsFromDoc(doc)
            }
        }.getOrDefault(emptyList())
    }

    fun inspectFormWidgetsFromDoc(doc: PDDocument): List<PdfFormWidget> {
        val acroForm = doc.documentCatalog.acroForm ?: return emptyList()
        val pageIndexByCos = HashMap<Any, Int>(doc.numberOfPages)
        for (i in 0 until doc.numberOfPages) {
            pageIndexByCos[doc.getPage(i).cosObject] = i
        }

        val widgets = mutableListOf<PdfFormWidget>()
        for (field in acroForm.fieldTree) {
            val fqName = field.fullyQualifiedName ?: continue
            val tooltip = field.alternateFieldName.orEmpty()
            val fieldReadOnly = field.isReadOnly

            val kind = when (field) {
                is PDTextField -> PdfFormWidgetKind.TEXT
                is PDCheckBox -> PdfFormWidgetKind.CHECKBOX
                is PDRadioButton -> PdfFormWidgetKind.RADIO
                is PDComboBox -> PdfFormWidgetKind.COMBO
                is PDListBox -> PdfFormWidgetKind.LIST
                is PDSignatureField -> PdfFormWidgetKind.SIGNATURE
                is PDPushButton -> PdfFormWidgetKind.BUTTON
                else -> continue
            }

            val choiceOptions = if (field is PDChoice) {
                val exports = runCatching { field.optionsExportValues }.getOrDefault(emptyList())
                val displays = runCatching { field.optionsDisplayValues }.getOrDefault(emptyList())
                val fallback = runCatching { field.options }.getOrDefault(emptyList())
                val count = maxOf(exports.size, displays.size, fallback.size)
                (0 until count).map { idx ->
                    val exp = exports.getOrNull(idx) ?: fallback.getOrNull(idx) ?: ""
                    val disp = displays.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: exp
                    PdfChoiceOption(exportValue = exp, displayLabel = disp)
                }.filter { it.exportValue.isNotBlank() || it.displayLabel.isNotBlank() }
            } else {
                emptyList()
            }

            val textVal = when (field) {
                is PDTextField -> field.value.orEmpty()
                is PDChoice -> runCatching { field.value.firstOrNull().orEmpty() }.getOrDefault("")
                is PDRadioButton -> runCatching { field.value.orEmpty() }.getOrDefault("")
                else -> ""
            }
            val maxLen = if (field is PDTextField) {
                runCatching { field.maxLen }.getOrDefault(-1).takeIf { it > 0 }
            } else {
                null
            }
            val isMultiline = field is PDTextField && runCatching { field.isMultiline }.getOrDefault(false)
            val isPassword = field is PDTextField && runCatching { field.isPassword }.getOrDefault(false)
            val isSigned = field is PDSignatureField && runCatching { field.signature != null }.getOrDefault(false)

            field.widgets.forEachIndexed { wIdx, widget ->
                val pageIdx = resolveWidgetPageIndex(doc, widget, pageIndexByCos) ?: return@forEachIndexed
                val page = doc.getPage(pageIdx)
                val rect = widget.rectangle ?: return@forEachIndexed
                val (l, t, r, b) = pdfRectToNormalizedVisual(rect, page)
                if (r - l < 0.002f || b - t < 0.002f) return@forEachIndexed

                val radioExport = if (field is PDRadioButton) {
                    resolveRadioExportValue(widget, field, wIdx)
                } else {
                    ""
                }

                val isChecked = when (field) {
                    is PDCheckBox -> runCatching { field.isChecked }.getOrDefault(false)
                    is PDRadioButton -> {
                        val current = runCatching { field.value.orEmpty() }.getOrDefault("")
                        radioExport.isNotBlank() && current == radioExport
                    }
                    else -> false
                }

                widgets.add(
                    PdfFormWidget(
                        fieldName = fqName,
                        widgetIndex = wIdx,
                        pageIndex = pageIdx,
                        kind = kind,
                        normLeft = l,
                        normTop = t,
                        normRight = r,
                        normBottom = b,
                        value = textVal,
                        isChecked = isChecked,
                        isReadOnly = fieldReadOnly,
                        isMultiline = isMultiline,
                        isPassword = isPassword,
                        maxLength = maxLen,
                        options = choiceOptions,
                        radioExportValue = radioExport,
                        isSigned = isSigned,
                        tooltip = tooltip
                    )
                )
            }
        }

        return widgets.sortedWith(
            compareBy<PdfFormWidget> { it.pageIndex }
                .thenBy { (it.normTop * 50f).toInt() }
                .thenBy { it.normLeft }
        )
    }

    /**
     * Applies updates to an existing PDF's AcroForm (text, checkbox, radio, combo, list,
     * signature field image stamp, field resets, and optional flattening).
     */
    suspend fun applyFormUpdates(
        sourceFile: File,
        outputFile: File,
        updates: FormFillUpdates
    ): Int = withContext(Dispatchers.IO) {
        val doc = PDDocument.load(sourceFile)
        val acroForm = doc.documentCatalog.acroForm
        if (acroForm != null) {
            acroForm.needAppearances = true
            val pageIndexByCos = HashMap<Any, Int>(doc.numberOfPages)
            for (i in 0 until doc.numberOfPages) {
                pageIndexByCos[doc.getPage(i).cosObject] = i
            }

            // First stamp any signatures targeted at signature fields so they appear even if flattened
            if (updates.signatureImages.isNotEmpty()) {
                for (field in acroForm.fieldTree) {
                    if (field is PDSignatureField) {
                        val bmp = updates.signatureImages[field.fullyQualifiedName] ?: continue
                        val pdImg = LosslessFactory.createFromImage(doc, bmp)
                        field.widgets.forEach { widget ->
                            val pageIdx = resolveWidgetPageIndex(doc, widget, pageIndexByCos) ?: return@forEach
                            val rect = widget.rectangle ?: return@forEach
                            val page = doc.getPage(pageIdx)
                            val boxW = rect.width.coerceAtLeast(8f)
                            val boxH = rect.height.coerceAtLeast(8f)
                            val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                            var drawW = boxW * 0.94f
                            var drawH = drawW / aspect
                            if (drawH > boxH * 0.92f) {
                                drawH = boxH * 0.92f
                                drawW = drawH * aspect
                            }
                            val drawX = rect.lowerLeftX + (boxW - drawW) / 2f
                            val drawY = rect.lowerLeftY + (boxH - drawH) / 2f
                            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                                cs.drawImage(pdImg, drawX, drawY, drawW, drawH)
                            }
                        }
                    }
                }
            }

            for (field in acroForm.fieldTree) {
                val fqName = field.fullyQualifiedName ?: continue
                if (updates.resetFieldNames.contains(fqName)) {
                    runCatching {
                        when (field) {
                            is PDTextField -> field.setValue("")
                            is PDCheckBox -> field.unCheck()
                            is PDRadioButton -> field.setValue("Off")
                            is PDChoice -> field.setValue(emptyList<String>())
                        }
                    }
                    continue
                }
                when (field) {
                    is PDTextField -> updates.textValues[fqName]?.let { v ->
                        runCatching { field.setValue(v) }
                    }
                    is PDCheckBox -> updates.checkValues[fqName]?.let { checked ->
                        runCatching { if (checked) field.check() else field.unCheck() }
                    }
                    is PDRadioButton -> updates.radioValues[fqName]?.let { chosen ->
                        runCatching { field.setValue(chosen) }
                    }
                    is PDChoice -> updates.choiceValues[fqName]?.let { chosen ->
                        runCatching { field.setValue(chosen) }
                    }
                }
            }

            if (updates.flatten) {
                runCatching { acroForm.flatten() }
            }
        }
        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    /**
     * Permanently stamps PdfCraft-style Fill & Sign elements (text, cross, check, dot, box,
     * horizontal line, date stamp, signature/initials PNG) onto the PDF document.
     */
    suspend fun burnFillSignElements(
        sourceFile: File,
        outputFile: File,
        elements: List<FillSignPlacedElement>
    ): Int = withContext(Dispatchers.IO) {
        val doc = PDDocument.load(sourceFile)
        val byPage = elements.groupBy { it.pageIndex }
        val font = PDType1Font.HELVETICA
        val boldFont = PDType1Font.HELVETICA_BOLD

        byPage.forEach { (pageIdx, pageElements) ->
            if (pageElements.isEmpty() || pageIdx !in 0 until doc.numberOfPages) return@forEach
            val page = doc.getPage(pageIdx)
            val box = page.cropBox ?: page.mediaBox
            val rot = ((page.rotation % 360) + 360) % 360
            val visualW = if (rot == 90 || rot == 270) box.height else box.width
            val visualH = if (rot == 90 || rot == 270) box.width else box.height

            fun mapVisual(nx: Float, ny: Float): Pair<Float, Float> {
                val cx = nx.coerceIn(0f, 1f)
                val cy = ny.coerceIn(0f, 1f)
                return when (rot) {
                    90 -> (box.lowerLeftX + cy * box.width) to (box.lowerLeftY + cx * box.height)
                    180 -> (box.lowerLeftX + (1f - cx) * box.width) to (box.lowerLeftY + cy * box.height)
                    270 -> (box.lowerLeftX + (1f - cy) * box.width) to (box.lowerLeftY + (1f - cx) * box.height)
                    else -> (box.lowerLeftX + cx * box.width) to (box.lowerLeftY + (1f - cy) * box.height)
                }
            }

            // Stamp images first (signature / initials)
            pageElements.filter {
                (it.kind == FillSignElementKind.SIGNATURE || it.kind == FillSignElementKind.INITIALS) &&
                    !it.imageFilePath.isNullOrBlank()
            }.forEach { elem ->
                val imgPath = elem.imageFilePath ?: return@forEach
                val imgFile = File(imgPath)
                if (!imgFile.isFile) return@forEach
                val bmp = BitmapFactory.decodeFile(imgFile.absolutePath) ?: return@forEach
                val pdImg = LosslessFactory.createFromImage(doc, bmp)
                val baseWFrac = if (elem.kind == FillSignElementKind.INITIALS) 0.14f else 0.28f
                val drawW = (visualW * baseWFrac * elem.scale.coerceIn(0.45f, 2.6f)).coerceIn(28f, visualW * 0.72f)
                val drawH = drawW * (bmp.height.toFloat() / bmp.width.coerceAtLeast(1).toFloat())
                val (cx, cy) = mapVisual(elem.normX, elem.normY)
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    val normAngle = ((elem.rotationDegrees % 360f) + 360f) % 360f
                    if (normAngle != 0f) {
                        cs.saveGraphicsState()
                        cs.transform(Matrix.getTranslateInstance(cx, cy))
                        cs.transform(Matrix.getRotateInstance(Math.toRadians(-normAngle.toDouble()), 0f, 0f))
                        cs.drawImage(pdImg, -drawW / 2f, -drawH / 2f, drawW, drawH)
                        cs.restoreGraphicsState()
                    } else {
                        cs.drawImage(pdImg, cx - drawW / 2f, cy - drawH / 2f, drawW, drawH)
                    }
                }
                bmp.recycle()
            }

            // Stamp vector text and marks
            val vectorElements = pageElements.filter {
                it.kind != FillSignElementKind.SIGNATURE && it.kind != FillSignElementKind.INITIALS
            }
            if (vectorElements.isNotEmpty()) {
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    cs.setLineCapStyle(1)
                    cs.setLineJoinStyle(1)
                    for (elem in vectorElements) {
                        val r = Color.red(elem.colorArgb) / 255f
                        val g = Color.green(elem.colorArgb) / 255f
                        val b = Color.blue(elem.colorArgb) / 255f
                        val sc = elem.scale.coerceIn(0.5f, 2.8f)
                        val (px, py) = mapVisual(elem.normX, elem.normY)
                        val normAngle = ((elem.rotationDegrees % 360f) + 360f) % 360f
                        val rotated = normAngle != 0f
                        if (rotated) {
                            cs.saveGraphicsState()
                            cs.transform(Matrix.getTranslateInstance(px, py))
                            cs.transform(Matrix.getRotateInstance(Math.toRadians(-normAngle.toDouble()), 0f, 0f))
                            cs.transform(Matrix.getTranslateInstance(-px, -py))
                        }
                        cs.setStrokingColor(r, g, b)
                        cs.setNonStrokingColor(r, g, b)

                        when (elem.kind) {
                            FillSignElementKind.TEXT, FillSignElementKind.DATE -> {
                                val clean = sanitizeWinAnsi(elem.text.trim())
                                if (clean.isNotEmpty()) {
                                    val fSize = (12.5f * sc).coerceIn(7f, 42f)
                                    val activeFont = if (elem.kind == FillSignElementKind.DATE) boldFont else font
                                    cs.beginText()
                                    cs.setFont(activeFont, fSize)
                                    val tw = activeFont.getStringWidth(clean) / 1000f * fSize
                                    cs.newLineAtOffset((px - tw / 2f).coerceAtLeast(box.lowerLeftX + 4f), py - fSize * 0.32f)
                                    cs.showText(clean)
                                    cs.endText()
                                }
                            }
                            FillSignElementKind.CHECK -> {
                                val s = 7.5f * sc
                                cs.setLineWidth(1.8f * sc.coerceAtMost(1.8f))
                                cs.moveTo(px - s * 0.7f, py)
                                cs.lineTo(px - s * 0.15f, py - s * 0.65f)
                                cs.lineTo(px + s * 0.9f, py + s * 0.75f)
                                cs.stroke()
                            }
                            FillSignElementKind.CROSS -> {
                                val s = 6.5f * sc
                                cs.setLineWidth(1.7f * sc.coerceAtMost(1.8f))
                                cs.moveTo(px - s, py - s)
                                cs.lineTo(px + s, py + s)
                                cs.moveTo(px - s, py + s)
                                cs.lineTo(px + s, py - s)
                                cs.stroke()
                            }
                            FillSignElementKind.DOT -> {
                                val radius = 4.2f * sc
                                drawFilledCircle(cs, px, py, radius)
                            }
                            FillSignElementKind.BOX -> {
                                val hw = 28f * sc
                                val hh = 11f * sc
                                cs.setLineWidth(1.4f * sc.coerceAtMost(1.7f))
                                cs.addRect(px - hw, py - hh, hw * 2f, hh * 2f)
                                cs.stroke()
                            }
                            FillSignElementKind.LINE -> {
                                val hw = 38f * sc
                                cs.setLineWidth(1.5f * sc.coerceAtMost(1.7f))
                                cs.moveTo(px - hw, py)
                                cs.lineTo(px + hw, py)
                                cs.stroke()
                            }
                            FillSignElementKind.SIGNATURE, FillSignElementKind.INITIALS -> Unit
                        }
                        if (rotated) {
                            cs.restoreGraphicsState()
                        }
                    }
                }
            }
        }

        val count = doc.numberOfPages
        doc.save(outputFile)
        doc.close()
        count
    }

    /**
     * Reads embedded PDF outline bookmarks (Table of Contents) recursively.
     */
    suspend fun extractOutlineBookmarks(sourceFile: File): List<PdfOutlineBookmark> = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext emptyList()
        runCatching {
            PDDocument.load(sourceFile).use { doc ->
                val outline = doc.documentCatalog.documentOutline ?: return@use emptyList()
                val out = mutableListOf<PdfOutlineBookmark>()
                collectOutlineItems(doc, outline, 0, out, maxItems = 250)
                out
            }
        }.getOrDefault(emptyList())
    }

    private fun collectOutlineItems(
        doc: PDDocument,
        node: PDOutlineNode,
        level: Int,
        out: MutableList<PdfOutlineBookmark>,
        maxItems: Int
    ) {
        if (level > 5 || out.size >= maxItems) return
        var current: PDOutlineItem? = node.firstChild
        while (current != null && out.size < maxItems) {
            val title = current.title?.trim().orEmpty()
            val targetPage = runCatching { current.findDestinationPage(doc) }.getOrNull()
            val pageIdx = if (targetPage != null) doc.pages.indexOf(targetPage) else -1
            if (title.isNotEmpty() && pageIdx >= 0) {
                out.add(PdfOutlineBookmark(title = title, pageIndex = pageIdx, level = level))
            }
            if (current.hasChildren()) {
                collectOutlineItems(doc, current, level + 1, out, maxItems)
            }
            current = current.nextSibling
        }
    }

    private fun resolveWidgetPageIndex(
        doc: PDDocument,
        widget: PDAnnotationWidget,
        pageIndexByCos: Map<Any, Int>
    ): Int? {
        widget.page?.cosObject?.let { pageIndexByCos[it] }?.let { return it }
        val widgetCos = widget.cosObject
        for (i in 0 until doc.numberOfPages) {
            val pAnnots = runCatching { doc.getPage(i).annotations }.getOrDefault(emptyList())
            if (pAnnots.any { it.cosObject === widgetCos }) return i
        }
        return null
    }

    private fun resolveRadioExportValue(
        widget: PDAnnotationWidget,
        field: PDRadioButton,
        widgetIndex: Int
    ): String {
        val apNormal = widget.cosObject.getCOSDictionary(COSName.AP)?.getCOSDictionary(COSName.N)
        val apKey = apNormal?.keySet()
            ?.map { it.name }
            ?.firstOrNull { !it.equals("Off", ignoreCase = true) }
        if (!apKey.isNullOrBlank()) return apKey
        val onValues = runCatching { field.onValues.toList() }.getOrDefault(emptyList())
        return onValues.getOrNull(widgetIndex).orEmpty()
    }

    private fun pdfRectToNormalizedVisual(
        rect: PDRectangle,
        page: PDPage
    ): FloatArray {
        val box = page.cropBox ?: page.mediaBox
        val bw = box.width.coerceAtLeast(1f)
        val bh = box.height.coerceAtLeast(1f)
        val rot = ((page.rotation % 360) + 360) % 360

        fun mapCorner(x: Float, y: Float): Pair<Float, Float> {
            val rx = (x - box.lowerLeftX) / bw
            val ry = (y - box.lowerLeftY) / bh
            return when (rot) {
                90 -> ry to rx
                180 -> (1f - rx) to ry
                270 -> (1f - ry) to (1f - rx)
                else -> rx to (1f - ry)
            }
        }

        val (x1, y1) = mapCorner(rect.lowerLeftX, rect.lowerLeftY)
        val (x2, y2) = mapCorner(rect.upperRightX, rect.upperRightY)
        val l = minOf(x1, x2).coerceIn(0f, 0.995f)
        val t = minOf(y1, y2).coerceIn(0f, 0.995f)
        val r = maxOf(x1, x2).coerceIn(l + 0.002f, 1f)
        val b = maxOf(y1, y2).coerceIn(t + 0.002f, 1f)
        return floatArrayOf(l, t, r, b)
    }

    private fun drawFilledCircle(cs: PDPageContentStream, cx: Float, cy: Float, radius: Float) {
        val segments = 16
        for (i in 0 until segments) {
            val angle = (2.0 * Math.PI * i) / segments
            val x = cx + radius * cos(angle).toFloat()
            val y = cy + radius * sin(angle).toFloat()
            if (i == 0) cs.moveTo(x, y) else cs.lineTo(x, y)
        }
        cs.closePath()
        cs.fill()
    }

    private fun sanitizeWinAnsi(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            if (c.code in 0x20..0x7E || c.code in 0xA0..0xFF) sb.append(c)
            else if (c == '\u2013' || c == '\u2014') sb.append('-')
            else if (c == '\u2018' || c == '\u2019') sb.append('\'')
            else if (c == '\u201C' || c == '\u201D') sb.append('"')
            else if (c.isWhitespace()) sb.append(' ')
        }
        return sb.toString()
    }
}
