package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.pdf.DocBlock
import com.example.pdf.DocumentFormatConverter
import com.example.pdf.PdfMonkEngine
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PdfMonkEngineTest {

    private lateinit var context: Context
    private lateinit var engine: PdfMonkEngine
    private lateinit var workDir: File

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(context)
        engine = PdfMonkEngine(context)
        workDir = File(context.cacheDir, "pdf_monk_test_${System.nanoTime()}").apply { mkdirs() }
    }

    @Test
    fun `markdown html csv conversion and merge split watermark lock unlock succeed offline`() = runTest {
        val mdPdf = File(workDir, "doc1.pdf")
        val mdBlocks = DocumentFormatConverter.parseToBlocks(
            "# PDF Monk Test\n\n- Item A\n- Item B\n\nSample body paragraph.".toByteArray(),
            "notes.md"
        )
        val p1 = DocumentFormatConverter.renderBlocksToPdf(mdBlocks, mdPdf, "Doc 1")
        assertTrue(p1 >= 1)
        assertTrue(mdPdf.length() > 200L)

        val csvPdf = File(workDir, "doc2.pdf")
        val csvBlocks = DocumentFormatConverter.parseToBlocks(
            "Name,Role,Status\nMonk,Offline,Active".toByteArray(),
            "table.csv"
        )
        val p2 = DocumentFormatConverter.renderBlocksToPdf(csvBlocks, csvPdf, "Doc 2")
        assertTrue(p2 >= 1)

        val mergedPdf = File(workDir, "merged.pdf")
        val mergedPages = engine.mergePdfs(listOf(mdPdf, csvPdf), mergedPdf)
        assertEquals(p1 + p2, mergedPages)

        val splitFiles = engine.splitEveryNPages(mergedPdf, 1, workDir, "split_out")
        assertEquals(mergedPages, splitFiles.size)

        val watermarked = File(workDir, "watermarked.pdf")
        engine.stampWatermark(mergedPdf, watermarked, "DRAFT", 0.3f, 40f, 48f)
        assertTrue(watermarked.exists() && watermarked.length() > 0L)

        val locked = File(workDir, "locked.pdf")
        engine.encryptPdf(mergedPdf, locked, "monk123", "owner123", true, false, false)
        assertTrue(engine.inspectMetadata(locked).isEncrypted)

        val unlocked = File(workDir, "unlocked.pdf")
        val unlockedPages = engine.unlockPdf(locked, unlocked, "monk123")
        assertEquals(mergedPages, unlockedPages)
        assertTrue(!engine.inspectMetadata(unlocked).isEncrypted)

        val extracted = engine.extractText(unlocked)
        assertTrue(extracted.contains("PDF Monk Test"))
        assertTrue(extracted.contains("Monk"))

        val docxOut = File(workDir, "exported.docx")
        DocumentFormatConverter.exportTextToDocx(extracted, "Exported", docxOut)
        assertTrue(docxOut.exists() && docxOut.length() > 300L)

        val qrBmp = engine.generateQrBitmap("https://pdfmonk.local", 128)
        assertEquals(128, qrBmp.width)
        assertEquals(128, qrBmp.height)

        val searchHits = engine.searchPagesForText(unlocked, "PDF Monk Test")
        assertTrue(searchHits.contains(0))

        val doodledPdf = File(workDir, "doodled.pdf")
        val strokes = mapOf(
            0 to listOf(
                com.example.pdf.DoodleStroke(
                    pageIndex = 0,
                    points = listOf(0.1f to 0.1f, 0.35f to 0.25f, 0.6f to 0.18f),
                    colorArgb = android.graphics.Color.rgb(249, 91, 14),
                    strokeWidthFraction = 0.01f,
                    isHighlighter = false
                ),
                com.example.pdf.DoodleStroke(
                    pageIndex = 0,
                    points = listOf(0.2f to 0.4f, 0.8f to 0.4f),
                    colorArgb = android.graphics.Color.rgb(251, 192, 45),
                    strokeWidthFraction = 0.025f,
                    isHighlighter = true
                )
            )
        )
        val doodledPages = engine.burnDoodlesToPdf(unlocked, doodledPdf, strokes)
        assertEquals(mergedPages, doodledPages)
        assertTrue(doodledPdf.exists() && doodledPdf.length() > unlocked.length())

        val studioBmp = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        studioBmp.eraseColor(android.graphics.Color.rgb(255, 106, 26))
        val studioElements = com.example.pdf.DocumentStudioTemplates.buildTemplate(
            com.example.pdf.StudioTemplateKind.LEAVE_APPLICATION
        ) + com.example.pdf.StudioElement.ImageElement(
            id = 999L,
            xFraction = 0.65f,
            yFraction = 0.72f,
            widthFraction = 0.20f,
            bitmap = studioBmp,
            roundedCorners = true,
            framedBorder = true
        )
        val studioPdf = File(workDir, "leave_application.pdf")
        val studioPages = com.example.pdf.DocumentStudioEngine.renderStudioToPdf(
            elements = studioElements,
            outputPdf = studioPdf,
            title = "Leave Application",
            pageSize = com.example.pdf.StudioPageSize.A4,
            paperStyle = com.example.pdf.StudioPaperStyle.SAFFRON_HEADER
        )
        studioBmp.recycle()
        assertEquals(1, studioPages)
        assertTrue(studioPdf.exists() && studioPdf.length() > 1000L)
        val studioText = engine.extractText(studioPdf)
        assertTrue(studioText.contains("LEAVE APPLICATION"))
    }
}
