package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.pdf.FillSignElementKind
import com.example.pdf.FillSignPlacedElement
import com.example.pdf.FormFillUpdates
import com.example.pdf.PdfFormAndFillEngine
import com.example.pdf.PdfFormWidgetKind
import com.example.pdf.PdfMonkEngine
import com.example.pdf.PdfTextOverlayExtractor
import com.example.pdf.SignaturesStore
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageXYZDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDComboBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PdfMonkSearchAndFormsTest {

    private lateinit var context: Context
    private lateinit var engine: PdfMonkEngine
    private lateinit var workDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(context)
        engine = PdfMonkEngine(context)
        workDir = File(context.cacheDir, "search_forms_test_${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        workDir.deleteRecursively()
    }

    @Test
    fun `searchDocumentHits is case insensitive by default and returns accurate rects and snippets`() = runTest {
        val pdfFile = createTestTextPdf(
            "search_sample.pdf",
            listOf(
                listOf("PDF Monk Reader", "Read pdf monk offline with zero cloud.", "Another CAT and category sample."),
                listOf("Second page mentions Pdf   Monk again!")
            )
        )

        val defaultHits = PdfTextOverlayExtractor.searchDocumentHits(pdfFile, "pdf monk")
        assertEquals(3, defaultHits.size)
        assertEquals(listOf(0, 0, 1), defaultHits.map { it.pageIndex })

        defaultHits.forEach { hit ->
            assertTrue("Expected non-empty highlight rect list", hit.rects.isNotEmpty())
            hit.rects.forEach { rect ->
                assertTrue(rect.left in 0f..1f)
                assertTrue(rect.top in 0f..1f)
                assertTrue(rect.right > rect.left && rect.right <= 1f)
                assertTrue(rect.bottom > rect.top && rect.bottom <= 1f)
            }
            assertTrue(hit.contextSnippet.isNotBlank())
            assertTrue(hit.snippetMatchStart >= 0 && hit.snippetMatchEnd > hit.snippetMatchStart)
        }

        // Case-sensitive toggle narrows down strictly to exact casing
        val caseHits = PdfTextOverlayExtractor.searchDocumentHits(pdfFile, "PDF Monk", caseSensitive = true)
        assertEquals(1, caseHits.size)
        assertEquals(0, caseHits.first().pageIndex)

        // Whole-word toggle matches "CAT" only, excluding "category"
        val wholeHits = PdfTextOverlayExtractor.searchDocumentHits(pdfFile, "cat", caseSensitive = false, wholeWords = true)
        assertEquals(1, wholeHits.size)
        assertEquals("CAT", wholeHits.first().matchText)

        // engine.searchPagesForText respects case-insensitive default & whole-word flag
        assertEquals(listOf(0, 1), engine.searchPagesForText(pdfFile, "pdf monk"))
        assertEquals(listOf(0), engine.searchPagesForText(pdfFile, "PDF Monk", caseSensitive = true))
        assertEquals(emptyList<Int>(), engine.searchPagesForText(pdfFile, "categor", wholeWords = true))
    }

    @Test
    fun `reflow match ranges are case insensitive and respect whole word`() {
        val sample = "Welcome to PDF Monk. Try pdf monk or monkey mode."
        val ranges = PdfTextOverlayExtractor.findMatchRanges(sample, "monk", caseSensitive = false, wholeWords = true)
        assertEquals(2, ranges.size)
        assertEquals("Monk", sample.substring(ranges[0]))
        assertEquals("monk", sample.substring(ranges[1]))
    }

    @Test
    fun `inspectFormWidgets and applyFormUpdates support text checkbox combo reset and flatten`() = runTest {
        val formPdf = File(workDir, "sample_form.pdf")
        PDDocument().use { doc ->
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)

            val acroForm = PDAcroForm(doc)
            val resources = PDResources()
            resources.put(COSName.getPDFName("Helv"), PDType1Font.HELVETICA)
            acroForm.defaultResources = resources
            acroForm.defaultAppearance = "/Helv 11 Tf 0 0 0 rg"
            doc.documentCatalog.acroForm = acroForm

            val nameField = PDTextField(acroForm).apply {
                partialName = "full_name"
                maxLen = 30
                val w = widgets.first()
                w.rectangle = PDRectangle(72f, 700f, 220f, 26f)
                w.page = page
                page.annotations.add(w)
            }
            acroForm.fields.add(nameField)

            val agreeBox = PDCheckBox(acroForm).apply {
                partialName = "agree_terms"
                val w = PDAnnotationWidget().apply {
                    rectangle = PDRectangle(72f, 650f, 18f, 18f)
                    this.page = page
                }
                page.annotations.add(w)
                widgets = listOf(w)
            }
            acroForm.fields.add(agreeBox)

            val countryCombo = PDComboBox(acroForm).apply {
                partialName = "country"
                setOptions(listOf("India", "Japan", "Germany"))
                val w = widgets.first()
                w.rectangle = PDRectangle(72f, 600f, 180f, 24f)
                w.page = page
                page.annotations.add(w)
            }
            acroForm.fields.add(countryCombo)

            doc.save(formPdf)
        }

        val widgets = PdfFormAndFillEngine.inspectFormWidgets(formPdf)
        assertEquals(3, widgets.size)

        val nameWidget = widgets.first { it.fieldName == "full_name" }
        assertEquals(PdfFormWidgetKind.TEXT, nameWidget.kind)
        assertEquals(30, nameWidget.maxLength)
        assertTrue(nameWidget.normLeft in 0f..1f && nameWidget.normRight > nameWidget.normLeft)
        assertTrue(nameWidget.normTop in 0f..1f && nameWidget.normBottom > nameWidget.normTop)

        val agreeWidget = widgets.first { it.fieldName == "agree_terms" }
        assertEquals(PdfFormWidgetKind.CHECKBOX, agreeWidget.kind)

        val countryWidget = widgets.first { it.fieldName == "country" }
        assertEquals(PdfFormWidgetKind.COMBO, countryWidget.kind)
        assertEquals(3, countryWidget.options.size)

        // Fill fields (not flattened) and verify persisted values
        val filledPdf = File(workDir, "filled_form.pdf")
        PdfFormAndFillEngine.applyFormUpdates(
            formPdf,
            filledPdf,
            FormFillUpdates(
                textValues = mapOf("full_name" to "Aarav Sharma"),
                checkValues = mapOf("agree_terms" to true),
                choiceValues = mapOf("country" to "India"),
                flatten = false
            )
        )
        val afterFill = PdfFormAndFillEngine.inspectFormWidgets(filledPdf)
        assertEquals("Aarav Sharma", afterFill.first { it.fieldName == "full_name" }.value)
        assertTrue(afterFill.first { it.fieldName == "agree_terms" }.isChecked)
        assertEquals("India", afterFill.first { it.fieldName == "country" }.value)

        // Flatten and verify no editable fields remain
        val flatPdf = File(workDir, "flat_form.pdf")
        PdfFormAndFillEngine.applyFormUpdates(
            filledPdf,
            flatPdf,
            FormFillUpdates(flatten = true)
        )
        val afterFlat = PdfFormAndFillEngine.inspectFormWidgets(flatPdf)
        assertTrue("Flattened PDF should have no active AcroForm fields", afterFlat.isEmpty())
    }

    @Test
    fun `burnFillSignElements stamps all mark types and saved signature png cleanly`() = runTest {
        val basePdf = createTestTextPdf("fill_target.pdf", listOf(listOf("Sign and date below")))
        val sigStore = SignaturesStore(workDir)
        val sigBmp = Bitmap.createBitmap(120, 40, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(10, 79, 217))
        }
        val sigFile = sigStore.save(sigBmp, initials = false)
        assertTrue(sigStore.hasSaved(initials = false))
        assertNotNull(sigStore.load(initials = false))

        val outPdf = File(workDir, "fill_signed.pdf")
        val elements = listOf(
            FillSignPlacedElement(1L, 0, FillSignElementKind.TEXT, 0.3f, 0.3f, text = "Approved", colorArgb = Color.BLACK),
            FillSignPlacedElement(2L, 0, FillSignElementKind.CHECK, 0.2f, 0.4f, colorArgb = Color.BLUE),
            FillSignPlacedElement(3L, 0, FillSignElementKind.CROSS, 0.3f, 0.4f, colorArgb = Color.RED),
            FillSignPlacedElement(4L, 0, FillSignElementKind.DOT, 0.4f, 0.4f, colorArgb = Color.BLACK),
            FillSignPlacedElement(5L, 0, FillSignElementKind.BOX, 0.5f, 0.5f, colorArgb = Color.BLACK),
            FillSignPlacedElement(6L, 0, FillSignElementKind.LINE, 0.5f, 0.6f, colorArgb = Color.BLACK),
            FillSignPlacedElement(7L, 0, FillSignElementKind.DATE, 0.5f, 0.7f, text = "2026-12-21", colorArgb = Color.BLACK),
            FillSignPlacedElement(8L, 0, FillSignElementKind.SIGNATURE, 0.5f, 0.8f, imageFilePath = sigFile.absolutePath)
        )

        val pages = PdfFormAndFillEngine.burnFillSignElements(basePdf, outPdf, elements)
        assertEquals(1, pages)
        assertTrue(outPdf.length() > basePdf.length())
        val text = engine.extractText(outPdf)
        assertTrue(text.contains("Approved"))
        assertTrue(text.contains("2026-12-21"))

        sigStore.clear(initials = false)
        assertFalse(sigStore.hasSaved(initials = false))
    }

    @Test
    fun `extractOutlineBookmarks returns embedded table of contents entries`() = runTest {
        val pdfFile = File(workDir, "outlined.pdf")
        PDDocument().use { doc ->
            val p1 = PDPage(PDRectangle.A4)
            val p2 = PDPage(PDRectangle.A4)
            doc.addPage(p1)
            doc.addPage(p2)

            val outline = PDDocumentOutline()
            doc.documentCatalog.documentOutline = outline

            val ch1 = PDOutlineItem().apply {
                title = "Chapter 1: Intro"
                destination = PDPageXYZDestination().apply { page = p1 }
            }
            val ch2 = PDOutlineItem().apply {
                title = "Chapter 2: Forms"
                destination = PDPageXYZDestination().apply { page = p2 }
            }
            outline.addLast(ch1)
            outline.addLast(ch2)
            doc.save(pdfFile)
        }

        val items = PdfFormAndFillEngine.extractOutlineBookmarks(pdfFile)
        assertEquals(2, items.size)
        assertEquals("Chapter 1: Intro", items[0].title)
        assertEquals(0, items[0].pageIndex)
        assertEquals("Chapter 2: Forms", items[1].title)
        assertEquals(1, items[1].pageIndex)
    }

    private fun createTestTextPdf(name: String, pagesLines: List<List<String>>): File {
        val file = File(workDir, name)
        PDDocument().use { doc ->
            for (lines in pagesLines) {
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    var y = 760f
                    cs.setFont(PDType1Font.HELVETICA, 14f)
                    for (line in lines) {
                        cs.beginText()
                        cs.newLineAtOffset(60f, y)
                        cs.showText(line)
                        cs.endText()
                        y -= 28f
                    }
                }
            }
            doc.save(file)
        }
        return file
    }
}
