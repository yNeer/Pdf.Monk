package com.example.pdf

import android.util.Xml
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

sealed class DocBlock {
    data class Heading(val text: String, val level: Int) : DocBlock()
    data class Paragraph(val text: String) : DocBlock()
    data class Bullet(val text: String) : DocBlock()
    data class CodeLine(val text: String) : DocBlock()
    data class TableRow(val cells: List<String>) : DocBlock()
    data object Divider : DocBlock()
}

object DocumentFormatConverter {

    fun parseToBlocks(rawBytes: ByteArray, fileName: String): List<DocBlock> {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "docx" -> parseDocx(ByteArrayInputStream(rawBytes))
            "odt" -> parseOdt(ByteArrayInputStream(rawBytes))
            "epub" -> parseEpub(ByteArrayInputStream(rawBytes))
            "html", "htm" -> parseHtml(rawBytes.toString(Charsets.UTF_8))
            "md", "markdown" -> parseMarkdown(rawBytes.toString(Charsets.UTF_8))
            "csv" -> parseCsv(rawBytes.toString(Charsets.UTF_8))
            "json" -> parseJson(rawBytes.toString(Charsets.UTF_8))
            else -> parsePlainText(rawBytes.toString(Charsets.UTF_8))
        }
    }

    fun renderBlocksToPdf(
        blocks: List<DocBlock>,
        outputPdf: File,
        title: String,
        pageRect: PDRectangle = PDRectangle.A4,
        customMonoFontFile: File? = null
    ): Int {
        val doc = PDDocument()
        doc.documentInformation.title = title
        doc.documentInformation.creator = "PDF Monk Offline Converter"

        val regularFont: PDFont = PDType1Font.HELVETICA
        val boldFont: PDFont = PDType1Font.HELVETICA_BOLD
        val monoFont: PDFont = try {
            if (customMonoFontFile != null && customMonoFontFile.exists() && customMonoFontFile.length() > 1024L) {
                PDType0Font.load(doc, customMonoFontFile)
            } else {
                PDType1Font.COURIER
            }
        } catch (_: Exception) {
            PDType1Font.COURIER
        }

        val margin = 48f
        val maxWidth = pageRect.width - margin * 2
        var page = PDPage(pageRect)
        doc.addPage(page)
        var cs = PDPageContentStream(doc, page)
        var y = pageRect.height - margin

        fun newPage() {
            cs.close()
            page = PDPage(pageRect)
            doc.addPage(page)
            cs = PDPageContentStream(doc, page)
            y = pageRect.height - margin
        }

        fun ensureSpace(needed: Float) {
            if (y - needed < margin) {
                newPage()
            }
        }

        fun sanitizeForType1(text: String, font: PDFont): String {
            if (font is PDType0Font) return text.replace("\t", "    ")
            return buildString {
                for (ch in text.replace("\t", "    ")) {
                    when {
                        ch.code in 32..126 || ch.code in 160..255 -> append(ch)
                        ch == '\u2013' || ch == '\u2014' -> append('-')
                        ch == '\u2018' || ch == '\u2019' -> append('\'')
                        ch == '\u201C' || ch == '\u201D' -> append('"')
                        ch == '\u2022' -> append('*')
                        else -> append(' ')
                    }
                }
            }
        }

        fun wrapText(text: String, font: PDFont, fontSize: Float, availableWidth: Float): List<String> {
            val clean = sanitizeForType1(text, font)
            if (clean.isBlank()) return listOf("")
            val words = clean.split(Regex("\\s+"))
            val lines = mutableListOf<String>()
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                val w = runCatching { font.getStringWidth(candidate) / 1000f * fontSize }
                    .getOrDefault(candidate.length * fontSize * 0.52f)
                if (w > availableWidth && current.isNotEmpty()) {
                    lines.add(current.toString())
                    current = StringBuilder(word)
                } else {
                    current = StringBuilder(candidate)
                }
            }
            if (current.isNotEmpty()) lines.add(current.toString())
            return lines
        }

        fun drawLine(text: String, font: PDFont, fontSize: Float, x: Float, lineHeight: Float, r: Float, g: Float, b: Float) {
            ensureSpace(lineHeight)
            cs.beginText()
            cs.setFont(font, fontSize)
            cs.setNonStrokingColor(r, g, b)
            cs.newLineAtOffset(x, y)
            cs.showText(text)
            cs.endText()
            y -= lineHeight
        }

        for (block in blocks) {
            when (block) {
                is DocBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> 20f
                        2 -> 16f
                        else -> 13.5f
                    }
                    val lh = size * 1.45f
                    y -= 6f
                    val lines = wrapText(block.text, boldFont, size, maxWidth)
                    for (line in lines) {
                        drawLine(line, boldFont, size, margin, lh, 0.85f, 0.28f, 0.04f)
                    }
                    y -= 4f
                }

                is DocBlock.Paragraph -> {
                    val size = 11.5f
                    val lh = 16.5f
                    val lines = wrapText(block.text, regularFont, size, maxWidth)
                    for (line in lines) {
                        drawLine(line, regularFont, size, margin, lh, 0.14f, 0.11f, 0.09f)
                    }
                    y -= 5f
                }

                is DocBlock.Bullet -> {
                    val size = 11.5f
                    val lh = 16.5f
                    val lines = wrapText("* ${block.text}", regularFont, size, maxWidth - 14f)
                    lines.forEachIndexed { idx, line ->
                        val indent = if (idx == 0) margin + 10f else margin + 20f
                        drawLine(line, regularFont, size, indent, lh, 0.16f, 0.13f, 0.11f)
                    }
                    y -= 2f
                }

                is DocBlock.CodeLine -> {
                    val size = 9.5f
                    val lh = 13.5f
                    val lines = wrapText(block.text, monoFont, size, maxWidth - 16f)
                    for (line in lines) {
                        ensureSpace(lh + 2f)
                        cs.setNonStrokingColor(0.97f, 0.94f, 0.92f)
                        cs.addRect(margin, y - 3f, maxWidth, lh)
                        cs.fill()
                        drawLine(line, monoFont, size, margin + 8f, lh, 0.22f, 0.16f, 0.12f)
                    }
                }

                is DocBlock.TableRow -> {
                    val size = 9.5f
                    val lh = 14f
                    val cellText = block.cells.joinToString("  |  ")
                    val lines = wrapText(cellText, monoFont, size, maxWidth - 8f)
                    for (line in lines) {
                        drawLine(line, monoFont, size, margin + 4f, lh, 0.18f, 0.14f, 0.11f)
                    }
                }

                DocBlock.Divider -> {
                    ensureSpace(14f)
                    y -= 4f
                    cs.setStrokingColor(0.92f, 0.72f, 0.60f)
                    cs.setLineWidth(0.8f)
                    cs.moveTo(margin, y)
                    cs.lineTo(margin + maxWidth, y)
                    cs.stroke()
                    y -= 10f
                }
            }
        }

        cs.close()
        val count = doc.numberOfPages
        doc.save(outputPdf)
        doc.close()
        return count
    }

    fun exportTextToDocx(text: String, title: String, outputDocx: File) {
        val escapedParagraphs = text.lines().joinToString("\n") { line ->
            val safe = line
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
            """<w:p><w:r><w:t xml:space="preserve">$safe</w:t></w:r></w:p>"""
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val safeTitle = title.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    <w:p><w:r><w:rPr><w:b/><w:sz w:val="32"/></w:rPr><w:t>$safeTitle</w:t></w:r></w:p>
    $escapedParagraphs
    <w:sectPr/>
  </w:body>
</w:document>"""

        ZipOutputStream(FileOutputStream(outputDocx)).use { zos ->
            fun addEntry(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypes)
            addEntry("_rels/.rels", rels)
            addEntry("word/document.xml", documentXml)
        }
    }

    fun exportTextToHtml(text: String, title: String): String {
        val body = text.lines().joinToString("\n") { line ->
            val safe = line.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            if (safe.isBlank()) "<br/>" else "<p>$safe</p>"
        }
        return """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8"/>
<title>$title</title>
<style>
  body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; max-width: 780px; margin: 40px auto; padding: 0 20px; line-height: 1.65; color: #1f1611; background: #fffaf7; }
  h1 { color: #ff5e14; border-bottom: 2px solid #ffd8c4; padding-bottom: 8px; }
  p { margin: 0.6em 0; }
</style>
</head>
<body>
<h1>$title</h1>
$body
</body>
</html>"""
    }

    /** Export plain text / extracted PDF text to Rich Text Format (.rtf) completely offline. */
    fun exportTextToRtf(text: String, title: String, outputRtf: File) {
        fun escRtf(s: String): String = buildString {
            for (ch in s) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '{' -> append("\\{")
                    '}' -> append("\\}")
                    '\t' -> append("\\tab ")
                    '\n', '\r' -> {}
                    else -> if (ch.code < 128) append(ch) else append("\\u${ch.code}?")
                }
            }
        }
        val sb = StringBuilder()
        sb.append("{\\rtf1\\ansi\\deff0{\\fonttbl{\\f0 Calibri;}}\\fs24\n")
        if (title.isNotBlank()) {
            sb.append("{\\b\\fs32 ").append(escRtf(title)).append("\\par}\\par\n")
        }
        text.lines().forEach { line ->
            sb.append(escRtf(line)).append("\\par\n")
        }
        sb.append("}")
        outputRtf.writeText(sb.toString(), Charsets.UTF_8)
    }

    /** Export extracted PDF text/rows to an Excel workbook (.xlsx) using pure-Kotlin OpenXML. */
    fun exportTextToXlsx(text: String, title: String, outputXlsx: File) {
        fun xmlEsc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
        val rows = buildString {
            val allLines = listOf(title.ifBlank { "Export" }) + text.lines()
            allLines.forEachIndexed { rowIdx, rawLine ->
                val r = rowIdx + 1
                val cells = if (rawLine.contains('\t')) rawLine.split('\t')
                else if (rawLine.contains(',') && rawLine.count { it == ',' } >= 2) rawLine.split(',')
                else listOf(rawLine)
                append("""<row r="$r">""")
                cells.forEachIndexed { colIdx, cell ->
                    val colLetter = ('A'.code + (colIdx % 26)).toChar()
                    append("""<c r="$colLetter$r" t="inlineStr"><is><t xml:space="preserve">${xmlEsc(cell.trim())}</t></is></c>""")
                }
                append("</row>\n")
            }
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""

        val sheetXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>
    $rows
  </sheetData>
</worksheet>"""

        ZipOutputStream(FileOutputStream(outputXlsx)).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("[Content_Types].xml", contentTypes)
            add("_rels/.rels", rels)
            add("xl/workbook.xml", workbookXml)
            add("xl/_rels/workbook.xml.rels", workbookRels)
            add("xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    /** Export extracted PDF text/pages to a PowerPoint presentation (.pptx) using pure-Kotlin OpenXML. */
    fun exportTextToPptx(text: String, title: String, outputPptx: File) {
        fun xmlEsc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val chunks = text.split(Regex("\n{2,}"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .chunked(4)
            .map { it.joinToString("\n\n") }
            .ifEmpty { listOf(title) }

        val slideCount = chunks.size
        val contentTypes = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            append("""<Default Extension="xml" ContentType="application/xml"/>""")
            append("""<Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>""")
            for (i in 1..slideCount) {
                append("""<Override PartName="/ppt/slides/slide$i.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""")
            }
            append("""</Types>""")
        }

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
</Relationships>"""

        val presRels = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
            for (i in 1..slideCount) {
                append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide$i.xml"/>""")
            }
            append("""</Relationships>""")
        }

        val sldIds = (1..slideCount).joinToString("") { i ->
            """<p:sldId id="${255 + i}" r:id="rId$i"/>"""
        }
        val presentationXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:sldIdLst>$sldIds</p:sldIdLst>
  <p:sldSz cx="9144000" cy="6858000" type="screen4x3"/>
  <p:notesSz cx="6858000" cy="9144000"/>
</p:presentation>"""

        ZipOutputStream(FileOutputStream(outputPptx)).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("[Content_Types].xml", contentTypes)
            add("_rels/.rels", rels)
            add("ppt/presentation.xml", presentationXml)
            add("ppt/_rels/presentation.xml.rels", presRels)
            chunks.forEachIndexed { idx, body ->
                val i = idx + 1
                val paragraphs = body.lines().joinToString("") { line ->
                    """<a:p><a:r><a:rPr lang="en-US" sz="1800"/><a:t>${xmlEsc(line)}</a:t></a:r></a:p>"""
                }
                val slideTitle = if (idx == 0) title else "$title ($i/$slideCount)"
                val slideXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld><p:spTree>
    <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
    <p:grpSpPr/>
    <p:sp>
      <p:nvSpPr><p:cNvPr id="2" name="Title"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
      <p:spPr><a:xfrm><a:off x="457200" y="274638"/><a:ext cx="8229600" cy="700000"/></a:xfrm></p:spPr>
      <p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:r><a:rPr lang="en-US" sz="2800" b="1"/><a:t>${xmlEsc(slideTitle)}</a:t></a:r></a:p></p:txBody>
    </p:sp>
    <p:sp>
      <p:nvSpPr><p:cNvPr id="3" name="Content"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
      <p:spPr><a:xfrm><a:off x="457200" y="1100000"/><a:ext cx="8229600" cy="5200000"/></a:xfrm></p:spPr>
      <p:txBody><a:bodyPr wrap="square"/><a:lstStyle/>$paragraphs</p:txBody>
    </p:sp>
  </p:spTree></p:cSld>
</p:sld>"""
                add("ppt/slides/slide$i.xml", slideXml)
            }
        }
    }

    private fun parseDocx(stream: InputStream): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val xmlBytes = zis.readBytes()
                    val parser = Xml.newPullParser()
                    parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
                    var event = parser.eventType
                    var currentParagraph = StringBuilder()
                    var isHeading = false
                    while (event != XmlPullParser.END_DOCUMENT) {
                        when (event) {
                            XmlPullParser.START_TAG -> {
                                val name = parser.name
                                if (name == "w:p" || name == "p") {
                                    currentParagraph = StringBuilder()
                                    isHeading = false
                                } else if (name == "w:pStyle" || name == "pStyle") {
                                    val style = parser.getAttributeValue(null, "w:val")
                                        ?: parser.getAttributeValue(null, "val") ?: ""
                                    if (style.contains("Heading", ignoreCase = true) || style.contains("Title", ignoreCase = true)) {
                                        isHeading = true
                                    }
                                } else if (name == "w:t" || name == "t") {
                                    currentParagraph.append(parser.nextText())
                                }
                            }
                            XmlPullParser.END_TAG -> {
                                val name = parser.name
                                if (name == "w:p" || name == "p") {
                                    val text = currentParagraph.toString().trim()
                                    if (text.isNotEmpty()) {
                                        if (isHeading) blocks.add(DocBlock.Heading(text, 2))
                                        else blocks.add(DocBlock.Paragraph(text))
                                    }
                                }
                            }
                        }
                        event = parser.next()
                    }
                    break
                }
                entry = zis.nextEntry
            }
        }
        return if (blocks.isEmpty()) listOf(DocBlock.Paragraph("Empty DOCX document")) else blocks
    }

    private fun parseOdt(stream: InputStream): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "content.xml") {
                    val xmlBytes = zis.readBytes()
                    val parser = Xml.newPullParser()
                    parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT) {
                        if (event == XmlPullParser.START_TAG) {
                            when (parser.name) {
                                "text:h", "h" -> {
                                    val txt = readAllTagText(parser).trim()
                                    if (txt.isNotEmpty()) blocks.add(DocBlock.Heading(txt, 2))
                                }
                                "text:p", "p" -> {
                                    val txt = readAllTagText(parser).trim()
                                    if (txt.isNotEmpty()) blocks.add(DocBlock.Paragraph(txt))
                                }
                            }
                        }
                        event = parser.next()
                    }
                    break
                }
                entry = zis.nextEntry
            }
        }
        return if (blocks.isEmpty()) listOf(DocBlock.Paragraph("Empty ODT document")) else blocks
    }

    private fun readAllTagText(parser: XmlPullParser): String {
        val tagName = parser.name
        val sb = StringBuilder()
        var depth = 1
        while (depth > 0) {
            when (parser.next()) {
                XmlPullParser.TEXT -> sb.append(parser.text)
                XmlPullParser.START_TAG -> depth++
                XmlPullParser.END_TAG -> {
                    if (parser.name == tagName && depth == 1) depth = 0 else depth--
                }
                XmlPullParser.END_DOCUMENT -> break
            }
        }
        return sb.toString()
    }

    private fun parseEpub(stream: InputStream): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val lower = entry.name.lowercase()
                if (lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")) {
                    val html = zis.readBytes().toString(Charsets.UTF_8)
                    blocks.addAll(parseHtml(html))
                    blocks.add(DocBlock.Divider)
                }
                entry = zis.nextEntry
            }
        }
        return if (blocks.isEmpty()) listOf(DocBlock.Paragraph("Empty EPUB archive")) else blocks
    }

    private fun parseHtml(html: String): List<DocBlock> {
        val cleaned = html
            .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<h1[^>]*>(.*?)</h1>", RegexOption.IGNORE_CASE)) { "\n# ${stripTags(it.groupValues[1])}\n" }
            .replace(Regex("<h2[^>]*>(.*?)</h2>", RegexOption.IGNORE_CASE)) { "\n## ${stripTags(it.groupValues[1])}\n" }
            .replace(Regex("<h3[^>]*>(.*?)</h3>", RegexOption.IGNORE_CASE)) { "\n### ${stripTags(it.groupValues[1])}\n" }
            .replace(Regex("<li[^>]*>(.*?)</li>", RegexOption.IGNORE_CASE)) { "\n- ${stripTags(it.groupValues[1])}\n" }
            .replace(Regex("<(p|div|br|tr)[^>]*>", RegexOption.IGNORE_CASE), "\n")
        return parseMarkdown(stripTags(cleaned))
    }

    private fun stripTags(input: String): String {
        return input.replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
    }

    private fun parseMarkdown(md: String): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        var inCode = false
        for (rawLine in md.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("```")) {
                inCode = !inCode
                continue
            }
            if (inCode) {
                blocks.add(DocBlock.CodeLine(rawLine))
                continue
            }
            when {
                trimmed.isEmpty() -> Unit
                trimmed == "---" || trimmed == "***" -> blocks.add(DocBlock.Divider)
                trimmed.startsWith("### ") -> blocks.add(DocBlock.Heading(trimmed.removePrefix("### ").trim(), 3))
                trimmed.startsWith("## ") -> blocks.add(DocBlock.Heading(trimmed.removePrefix("## ").trim(), 2))
                trimmed.startsWith("# ") -> blocks.add(DocBlock.Heading(trimmed.removePrefix("# ").trim(), 1))
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    blocks.add(DocBlock.Bullet(trimmed.drop(2).replace("**", "").trim()))
                }
                else -> blocks.add(DocBlock.Paragraph(trimmed.replace("**", "").replace("`", "")))
            }
        }
        return if (blocks.isEmpty()) listOf(DocBlock.Paragraph("Empty document")) else blocks
    }

    private fun parseCsv(csv: String): List<DocBlock> {
        val lines = csv.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return listOf(DocBlock.Paragraph("Empty CSV file"))
        val blocks = mutableListOf<DocBlock>()
        lines.forEachIndexed { idx, line ->
            val cells = line.split(",").map { it.trim().trim('"') }
            blocks.add(DocBlock.TableRow(cells))
            if (idx == 0) blocks.add(DocBlock.Divider)
        }
        return blocks
    }

    private fun parseJson(json: String): List<DocBlock> {
        return json.lines().map { DocBlock.CodeLine(it) }
    }

    private fun parsePlainText(text: String): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        for (line in text.lines()) {
            val trimmed = line.trim()
            if (trimmed.isNotEmpty()) {
                blocks.add(DocBlock.Paragraph(trimmed))
            }
        }
        return if (blocks.isEmpty()) listOf(DocBlock.Paragraph("Empty text file")) else blocks
    }
}
