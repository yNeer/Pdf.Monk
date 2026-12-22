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

data class SearchHitRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class PdfSearchHit(
    val pageIndex: Int,
    val matchText: String,
    val rects: List<SearchHitRect>,
    val contextSnippet: String = "",
    val snippetMatchStart: Int = -1,
    val snippetMatchEnd: Int = -1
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

    suspend fun searchPageHits(
        sourceFile: File,
        pageIndexZeroBased: Int,
        query: String,
        caseSensitive: Boolean = false,
        wholeWords: Boolean = false
    ): List<PdfSearchHit> = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || query.isBlank()) return@withContext emptyList()
        runCatching {
            PDDocument.load(sourceFile).use { doc ->
                searchPageHitsFromDoc(doc, pageIndexZeroBased, query, caseSensitive, wholeWords)
            }
        }.getOrDefault(emptyList())
    }

    suspend fun searchDocumentHits(
        sourceFile: File,
        query: String,
        caseSensitive: Boolean = false,
        wholeWords: Boolean = false
    ): List<PdfSearchHit> = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || query.isBlank()) return@withContext emptyList()
        runCatching {
            PDDocument.load(sourceFile).use { doc ->
                val all = mutableListOf<PdfSearchHit>()
                for (i in 0 until doc.numberOfPages) {
                    all.addAll(searchPageHitsFromDoc(doc, i, query, caseSensitive, wholeWords))
                }
                all
            }
        }.getOrDefault(emptyList())
    }

    suspend fun extractPagePlainText(
        sourceFile: File,
        pageIndexZeroBased: Int
    ): String = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext ""
        runCatching {
            PDDocument.load(sourceFile).use { doc ->
                if (pageIndexZeroBased !in 0 until doc.numberOfPages) return@use ""
                val stripper = PDFTextStripper().apply {
                    startPage = pageIndexZeroBased + 1
                    endPage = pageIndexZeroBased + 1
                }
                stripper.getText(doc).trim()
            }
        }.getOrDefault("")
    }

    /**
     * Finds every occurrence of [query] on [pageIndexZeroBased] with merged line bounding boxes.
     * Case-insensitive by default (`caseSensitive = false`), matching Google Drive PDF search.
     */
    fun searchPageHitsFromDoc(
        doc: PDDocument,
        pageIndexZeroBased: Int,
        query: String,
        caseSensitive: Boolean = false,
        wholeWords: Boolean = false
    ): List<PdfSearchHit> {
        val normQuery = normalizeWhitespace(query.trim())
        if (normQuery.isEmpty() || pageIndexZeroBased !in 0 until doc.numberOfPages) {
            return emptyList()
        }

        val page = doc.getPage(pageIndexZeroBased)
        val box = page.cropBox ?: page.mediaBox
        val rot = ((page.rotation % 360) + 360) % 360
        val visualW = (if (rot == 90 || rot == 270) box.height else box.width).coerceAtLeast(1f)
        val visualH = (if (rot == 90 || rot == 270) box.width else box.height).coerceAtLeast(1f)

        val rawChars = StringBuilder()
        val rawPositions = mutableListOf<TextPosition?>()

        fun appendBreak() {
            if (rawChars.isNotEmpty() && !rawChars[rawChars.length - 1].isPdfSpace()) {
                rawChars.append(' ')
                rawPositions.add(null)
            }
        }

        val stripper = object : PDFTextStripper() {
            init {
                sortByPosition = true
            }

            override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                if (textPositions.isNullOrEmpty()) return
                for (pos in textPositions) {
                    val uni = pos.unicode ?: continue
                    if (uni.isEmpty()) continue
                    for (c in uni) {
                        rawChars.append(c)
                        rawPositions.add(pos)
                    }
                }
            }

            override fun writeWordSeparator() {
                appendBreak()
            }

            override fun writeLineSeparator() {
                appendBreak()
            }

            override fun writeParagraphSeparator() {
                appendBreak()
            }
        }
        stripper.startPage = pageIndexZeroBased + 1
        stripper.endPage = pageIndexZeroBased + 1
        stripper.getText(doc)

        if (rawChars.isEmpty()) return emptyList()

        // Build whitespace-collapsed string with index map back into rawChars / rawPositions
        val normChars = StringBuilder(rawChars.length)
        val normToRawStart = IntArray(rawChars.length)
        val normToRawEnd = IntArray(rawChars.length)
        var lastWasSpace = true
        for (i in 0 until rawChars.length) {
            val ch = rawChars[i]
            if (ch.isPdfSpace()) {
                if (!lastWasSpace && normChars.isNotEmpty()) {
                    val outIdx = normChars.length
                    normChars.append(' ')
                    normToRawStart[outIdx] = i
                    normToRawEnd[outIdx] = i + 1
                    lastWasSpace = true
                } else if (normChars.isNotEmpty()) {
                    normToRawEnd[normChars.length - 1] = i + 1
                }
            } else {
                val outIdx = normChars.length
                normChars.append(ch)
                normToRawStart[outIdx] = i
                normToRawEnd[outIdx] = i + 1
                lastWasSpace = false
            }
        }
        val normText = normChars.toString().trimEnd()
        if (normText.isEmpty()) return emptyList()

        val hits = mutableListOf<PdfSearchHit>()
        var searchFrom = 0
        while (searchFrom <= normText.length - normQuery.length) {
            val foundIdx = normText.indexOf(normQuery, startIndex = searchFrom, ignoreCase = !caseSensitive)
            if (foundIdx < 0) break
            val foundEnd = foundIdx + normQuery.length

            if (wholeWords && !isWholeWordBoundary(normText, foundIdx, foundEnd)) {
                searchFrom = foundIdx + 1
                continue
            }

            val rawStart = normToRawStart[foundIdx].coerceIn(0, rawPositions.lastIndex)
            val rawEndExclusive = normToRawEnd[foundEnd - 1].coerceIn(rawStart + 1, rawPositions.size)
            val spanPositions = mutableListOf<TextPosition>()
            for (r in rawStart until rawEndExclusive) {
                rawPositions[r]?.let { tp ->
                    if (!tp.unicode.isNullOrBlank()) spanPositions.add(tp)
                }
            }

            val rects = mergePositionsToLineRects(spanPositions, visualW, visualH)
            val matchText = normText.substring(foundIdx, foundEnd)
            val (snippet, relStart, relEnd) = buildContextSnippet(normText, foundIdx, foundEnd)

            hits.add(
                PdfSearchHit(
                    pageIndex = pageIndexZeroBased,
                    matchText = matchText,
                    rects = rects,
                    contextSnippet = snippet,
                    snippetMatchStart = relStart,
                    snippetMatchEnd = relEnd
                )
            )
            searchFrom = foundEnd.coerceAtLeast(foundIdx + 1)
        }
        return hits
    }

    /**
     * Pure-Kotlin helper to test whether a text contains [query] with whitespace normalization,
     * case-insensitive by default and optional whole-word matching.
     */
    fun containsNormalizedMatch(
        text: String,
        query: String,
        caseSensitive: Boolean = false,
        wholeWords: Boolean = false
    ): Boolean {
        val normQuery = normalizeWhitespace(query.trim())
        if (normQuery.isEmpty()) return false
        val normText = normalizeWhitespace(text)
        PdfMonkCoreBridge.searchTextNormalizedJson(normText, normQuery, caseSensitive, wholeWords)?.let { json ->
            runCatching {
                return org.json.JSONArray(json).length() > 0
            }
        }
        var start = 0
        while (start <= normText.length - normQuery.length) {
            val idx = normText.indexOf(normQuery, startIndex = start, ignoreCase = !caseSensitive)
            if (idx < 0) return false
            val end = idx + normQuery.length
            if (!wholeWords || isWholeWordBoundary(normText, idx, end)) return true
            start = idx + 1
        }
        return false
    }

    /**
     * Finds all normalized match ranges (startInclusive..endExclusive) inside [text], useful for
     * highlighting search hits inside Smart Text Reflow mode.
     */
    fun findMatchRanges(
        text: String,
        query: String,
        caseSensitive: Boolean = false,
        wholeWords: Boolean = false
    ): List<IntRange> {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || text.isEmpty()) return emptyList()
        PdfMonkCoreBridge.searchTextNormalizedJson(text, trimmed, caseSensitive, wholeWords)?.let { json ->
            val parsed = runCatching {
                val arr = org.json.JSONArray(json)
                List(arr.length()) { i ->
                    val pair = arr.getJSONArray(i)
                    pair.getInt(0) until pair.getInt(1)
                }
            }.getOrNull()
            if (parsed != null) return parsed
        }
        val ranges = mutableListOf<IntRange>()
        var start = 0
        while (start <= text.length - trimmed.length) {
            val idx = text.indexOf(trimmed, startIndex = start, ignoreCase = !caseSensitive)
            if (idx < 0) break
            val end = idx + trimmed.length
            if (!wholeWords || isWholeWordBoundary(text, idx, end)) {
                ranges.add(idx until end)
                start = end.coerceAtLeast(idx + 1)
            } else {
                start = idx + 1
            }
        }
        return ranges
    }

    private fun Char.isPdfSpace(): Boolean = this.isWhitespace() || this == '\u00A0'

    private fun normalizeWhitespace(input: String): String {
        val sb = StringBuilder(input.length)
        var lastSpace = false
        for (c in input) {
            if (c.isPdfSpace()) {
                if (!lastSpace && sb.isNotEmpty()) {
                    sb.append(' ')
                    lastSpace = true
                }
            } else {
                sb.append(c)
                lastSpace = false
            }
        }
        return sb.toString().trimEnd()
    }

    private fun isWholeWordBoundary(text: String, start: Int, endExclusive: Int): Boolean {
        val beforeOk = start <= 0 || !text[start - 1].isWordChar()
        val afterOk = endExclusive >= text.length || !text[endExclusive].isWordChar()
        return beforeOk && afterOk
    }

    private fun Char.isWordChar(): Boolean = this.isLetterOrDigit() || this == '_'

    private fun buildContextSnippet(
        text: String,
        matchStart: Int,
        matchEnd: Int,
        beforeChars: Int = 34,
        afterChars: Int = 46
    ): Triple<String, Int, Int> {
        val rawStart = (matchStart - beforeChars).coerceAtLeast(0)
        val rawEnd = (matchEnd + afterChars).coerceAtMost(text.length)
        val prefix = if (rawStart > 0) "…" else ""
        val suffix = if (rawEnd < text.length) "…" else ""
        val slice = text.substring(rawStart, rawEnd)
        val snippet = "$prefix$slice$suffix"
        val relStart = prefix.length + (matchStart - rawStart)
        val relEnd = relStart + (matchEnd - matchStart)
        return Triple(snippet, relStart, relEnd)
    }

    private fun mergePositionsToLineRects(
        positions: List<TextPosition>,
        visualW: Float,
        visualH: Float
    ): List<SearchHitRect> {
        if (positions.isEmpty()) return emptyList()
        data class MutableLineBox(
            var minX: Float,
            var minY: Float,
            var maxX: Float,
            var maxY: Float,
            var refBaselineY: Float,
            var refHeight: Float
        )

        val lineBoxes = mutableListOf<MutableLineBox>()
        for (pos in positions) {
            val x = pos.xDirAdj
            val baselineY = pos.yDirAdj
            val h = (pos.heightDir.takeIf { it > 0.5f } ?: pos.fontSizeInPt).coerceAtLeast(4f)
            val w = pos.widthDirAdj.coerceAtLeast(1.5f)
            val topY = baselineY - h * 0.94f
            val bottomY = baselineY + h * 0.24f
            val rightX = x + w

            val existing = lineBoxes.lastOrNull()
            val sameLine = existing != null &&
                kotlin.math.abs(baselineY - existing.refBaselineY) <= maxOf(h, existing.refHeight) * 0.55f &&
                x >= existing.minX - maxOf(h, 8f) &&
                x <= existing.maxX + maxOf(h, existing.refHeight) * 2.2f

            if (sameLine && existing != null) {
                existing.minX = minOf(existing.minX, x)
                existing.minY = minOf(existing.minY, topY)
                existing.maxX = maxOf(existing.maxX, rightX)
                existing.maxY = maxOf(existing.maxY, bottomY)
                existing.refHeight = maxOf(existing.refHeight, h)
            } else {
                lineBoxes.add(MutableLineBox(x, topY, rightX, bottomY, baselineY, h))
            }
        }

        return lineBoxes.mapNotNull { box ->
            if (box.minX >= box.maxX || box.minY >= box.maxY) return@mapNotNull null
            val padX = 1.2f
            val padY = 0.8f
            val l = ((box.minX - padX) / visualW).coerceIn(0f, 0.992f)
            val t = ((box.minY - padY) / visualH).coerceIn(0f, 0.992f)
            val r = ((box.maxX + padX) / visualW).coerceIn(l + 0.004f, 1f)
            val b = ((box.maxY + padY) / visualH).coerceIn(t + 0.004f, 1f)
            SearchHitRect(left = l, top = t, right = r, bottom = b)
        }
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
