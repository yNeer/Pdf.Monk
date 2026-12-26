package com.example

import android.content.Context
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.pdf.BookmarkEntrySpec
import com.example.pdf.NewFormFieldKind
import com.example.pdf.NewFormFieldSpec
import com.example.pdf.PdfMonkAdvancedEngine
import com.example.pdf.PdfMonkEngine
import com.example.pdf.PdfTargetSize
import com.example.pdf.PdfToolRegistry
import com.example.pdf.PdfToolType
import com.example.pdf.ToolCategory
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
class PdfMonkModularSuiteTest {

    private lateinit var context: Context
    private lateinit var coreEngine: PdfMonkEngine
    private lateinit var advancedEngine: PdfMonkAdvancedEngine
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(context)
        coreEngine = PdfMonkEngine(context)
        advancedEngine = PdfMonkAdvancedEngine(context, coreEngine)
        tempDir = File(context.cacheDir, "modular_suite_test").apply {
            deleteRecursively()
            mkdirs()
        }
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun `tool registry covers all 30 modular tools across 7 categories`() {
        assertEquals(7, ToolCategory.entries.size)
        assertEquals(30, PdfToolType.entries.size)

        PdfToolType.entries.forEach { tool ->
            val desc = PdfToolRegistry.descriptorFor(tool)
            assertEquals(tool, desc.tool)
            assertTrue("Step hint must not be blank for ${tool.name}", desc.stepHint.isNotBlank())
            assertTrue(
                "Keywords must not be blank for ${tool.name}",
                PdfToolRegistry.matchesQuery(tool, tool.title.take(4))
            )
            val combined = "${tool.title} ${tool.subtitle} ${tool.badge} ${desc.stepHint} ${desc.keywords.joinToString(" ")}"
            assertTrue("Descriptor text should be clean and non-empty", combined.trim().isNotEmpty())
        }

        assertTrue(PdfToolRegistry.matchesQuery(PdfToolType.QR_STAMP, "upi"))
        assertTrue(PdfToolRegistry.matchesQuery(PdfToolType.RESIZE_NUP, "2-up"))
        assertTrue(PdfToolRegistry.matchesQuery(PdfToolType.BOOKMARKS_TOC, "outline"))
        assertTrue(PdfToolRegistry.matchesQuery(PdfToolType.VERIFY_SIGNATURE, "green tick"))
        assertTrue(PdfToolRegistry.matchesQuery(PdfToolType.CROP_PDF, "auto crop"))
    }

    @Test
    fun `splitEvenOdd extracts odd and even pages accurately`() = runBlocking {
        val src = createMultipageTextPdf("five_pages.pdf", 5)
        val oddOut = File(tempDir, "odd.pdf")
        val evenOut = File(tempDir, "even.pdf")

        val oddCount = coreEngine.splitEvenOdd(src, evenPages = false, outputFile = oddOut)
        val evenCount = coreEngine.splitEvenOdd(src, evenPages = true, outputFile = evenOut)

        assertEquals(3, oddCount)
        assertEquals(2, evenCount)
        assertTrue(coreEngine.extractText(oddOut).contains("Page 1"))
        assertTrue(coreEngine.extractText(evenOut).contains("Page 2"))
    }

    @Test
    fun `resizeAndNupPdf combines 4 pages onto 2 sheets for 2-up`() = runBlocking {
        val src = createMultipageTextPdf("four_pages.pdf", 4)
        val out = File(tempDir, "nup2.pdf")

        val sheetCount = advancedEngine.resizeAndNupPdf(
            sourceFile = src,
            outputFile = out,
            targetSize = PdfTargetSize.LETTER,
            pagesPerSheet = 2,
            landscapeSheet = true
        )

        assertEquals(2, sheetCount)
        PDDocument.load(out).use { doc ->
            assertEquals(2, doc.numberOfPages)
            val box = doc.getPage(0).mediaBox
            assertTrue("Expected landscape sheet width > height", box.width > box.height)
        }
    }

    @Test
    fun `buildBookletPdf creates saddle-stitch sheet count rounded to multiples of 4`() = runBlocking {
        val src = createMultipageTextPdf("six_pages.pdf", 6)
        val out = File(tempDir, "booklet.pdf")

        val sheetCount = advancedEngine.buildBookletPdf(src, out, PDRectangle.A4)

        // 6 pages padded to 8 -> 4 folded half-sheets (front/back pairs)
        assertEquals(4, sheetCount)
        PDDocument.load(out).use { doc ->
            assertEquals(4, doc.numberOfPages)
            assertTrue(doc.getPage(0).mediaBox.width > doc.getPage(0).mediaBox.height)
        }
    }

    @Test
    fun `applyBookmarksAndToc embeds outline tree and prepends Table of Contents`() = runBlocking {
        val src = createMultipageTextPdf("manual.pdf", 3)
        val out = File(tempDir, "with_toc.pdf")

        val outCount = advancedEngine.applyBookmarksAndToc(
            sourceFile = src,
            outputFile = out,
            entries = listOf(
                BookmarkEntrySpec("Introduction", 1),
                BookmarkEntrySpec("Appendix", 3)
            ),
            prependTocPage = true
        )

        assertEquals(4, outCount)
        PDDocument.load(out).use { doc ->
            assertEquals(4, doc.numberOfPages)
            val outline = doc.documentCatalog.documentOutline
            assertNotNull(outline)
            assertEquals("Introduction", outline?.firstChild?.title)
        }
        val tocText = coreEngine.extractText(out)
        assertTrue(tocText.contains("Table of Contents"))
        assertTrue(tocText.contains("Introduction"))
    }

    @Test
    fun `forms studio adds fills and flattens AcroForm fields`() = runBlocking {
        val src = createMultipageTextPdf("blank_form.pdf", 1)
        val withFields = File(tempDir, "with_fields.pdf")
        val filled = File(tempDir, "filled_flat.pdf")

        advancedEngine.addFillableFieldsToPdf(
            sourceFile = src,
            outputFile = withFields,
            specs = listOf(
                NewFormFieldSpec("applicant_name", NewFormFieldKind.TEXT, 0, 0.25f, 0.30f),
                NewFormFieldSpec("agree_terms", NewFormFieldKind.CHECKBOX, 0, 0.25f, 0.45f)
            )
        )

        val fields = advancedEngine.inspectAcroFields(withFields)
        assertEquals(2, fields.size)
        assertTrue(fields.any { it.name == "applicant_name" && !it.isCheckBox })
        assertTrue(fields.any { it.name == "agree_terms" && it.isCheckBox })

        advancedEngine.fillOrFlattenAcroForm(
            sourceFile = withFields,
            outputFile = filled,
            textValues = mapOf("applicant_name" to "Ananda Monk"),
            checkValues = mapOf("agree_terms" to true),
            flatten = true
        )

        val remainingFields = advancedEngine.inspectAcroFields(filled)
        assertEquals(0, remainingFields.size)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `renderTypedSignatureBitmap creates crisp signature artwork`() {
        val bmp = advancedEngine.renderTypedSignatureBitmap(
            nameText = "A. Monk",
            inkColorArgb = Color.BLACK,
            serifStyle = true
        )
        assertEquals(680, bmp.width)
        assertEquals(210, bmp.height)
        // Verify non-empty ink pixels were drawn
        var nonTransparentCount = 0
        val pixels = IntArray(bmp.width * bmp.height)
        bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        for (p in pixels) {
            if (Color.alpha(p) > 0) nonTransparentCount++
        }
        assertTrue(nonTransparentCount > 150)
        bmp.recycle()
    }

    private fun createMultipageTextPdf(fileName: String, pages: Int): File {
        val file = File(tempDir, fileName)
        PDDocument().use { doc ->
            for (p in 1..pages) {
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    cs.beginText()
                    cs.setFont(PDType1Font.HELVETICA_BOLD, 16f)
                    cs.newLineAtOffset(72f, 740f)
                    cs.showText("Sample Document Page $p")
                    cs.endText()
                }
            }
            doc.save(file)
        }
        return file
    }
}
