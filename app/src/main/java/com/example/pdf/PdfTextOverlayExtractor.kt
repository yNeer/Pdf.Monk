package com.example.pdf

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class NormalizedTextRun(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

object PdfTextOverlayExtractor {

    suspend fun extractPageTextRuns(
        sourceFile: File,
        pageIndexZeroBased: Int
    ): List<NormalizedTextRun> = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext emptyList()
        runCatching {
            PDDocument.load(sourceFile).use { doc ->
                extractPageTextRunsFromDoc(doc, pageIndexZeroBased)
            }
        }.getOrDefault(emptyList())
    }

    fun extractPageTextRunsFromDoc(
        doc: PDDocument,
        pageIndexZeroBased: Int
    ): List<NormalizedTextRun> {
        if (pageIndexZeroBased !in 0 until doc.numberOfPages) return emptyList()
        val page = doc.getPage(pageIndexZeroBased)
        val box = page.cropBox ?: page.mediaBox
        val rot = ((page.rotation % 360) + 360) % 360
        val visualW = (if (rot == 90 || rot == 270) box.height else box.width).coerceAtLeast(1f)
        val visualH = (if (rot == 90 || rot == 270) box.width else box.height).coerceAtLeast(1f)

        val collected = mutableListOf<NormalizedTextRun>()
        val stripper = object : PDFTextStripper() {
            override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                if (text.isNullOrBlank() || textPositions.isNullOrEmpty()) return
                // Split into word tokens so users can tap individual words or phrases cleanly
                var wordStart = -1
                for (i in 0..textPositions.size) {
                    val isSpace = i == textPositions.size || textPositions[i].unicode.isBlank()
                    if (!isSpace && wordStart == -1) {
                        wordStart = i
                    } else if (isSpace && wordStart != -1) {
                        val slice = textPositions.subList(wordStart, i)
                        buildRun(slice, visualW, visualH)?.let { collected.add(it) }
                        wordStart = -1
                    }
                }
            }
        }
        stripper.startPage = pageIndexZeroBased + 1
        stripper.endPage = pageIndexZeroBased + 1
        stripper.getText(doc)
        return collected
    }

    private fun buildRun(
        positions: List<TextPosition>,
        visualW: Float,
        visualH: Float
    ): NormalizedTextRun? {
        val sb = StringBuilder()
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = 0f
        var maxY = 0f

        positions.forEach { pos ->
            val ch = pos.unicode ?: ""
            sb.append(ch)
            val x = pos.xDirAdj
            val baselineY = pos.yDirAdj
            val h = (pos.heightDir.takeIf { it > 0.5f } ?: pos.fontSizeInPt).coerceAtLeast(4f)
            val w = pos.widthDirAdj.coerceAtLeast(2f)
            val topY = baselineY - h * 0.92f
            val bottomY = baselineY + h * 0.22f

            if (x < minX) minX = x
            if (topY < minY) minY = topY
            if (x + w > maxX) maxX = x + w
            if (bottomY > maxY) maxY = bottomY
        }

        val word = sb.toString().trim()
        if (word.isEmpty() || minX >= maxX || minY >= maxY) return null

        val l = (minX / visualW).coerceIn(0f, 0.99f)
        val t = (minY / visualH).coerceIn(0f, 0.99f)
        val r = (maxX / visualW).coerceIn(l + 0.005f, 1f)
        val b = (maxY / visualH).coerceIn(t + 0.005f, 1f)
        return NormalizedTextRun(word, l, t, r, b)
    }
}
