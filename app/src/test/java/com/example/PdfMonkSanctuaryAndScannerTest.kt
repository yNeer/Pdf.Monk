package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnnotationKind
import com.example.data.local.MonkDatabase
import com.example.data.local.PdfAnnotationEntity
import com.example.data.repository.PdfVaultRepository
import com.example.pdf.DocumentEdgeDetector
import com.example.pdf.PdfMonkEngine
import com.example.pdf.PdfTextOverlayExtractor
import com.example.security.FolderSanctuaryHelper
import com.example.security.MonkVaultArchiveManager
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
class PdfMonkSanctuaryAndScannerTest {

    private lateinit var context: Context
    private lateinit var db: MonkDatabase
    private lateinit var engine: PdfMonkEngine
    private lateinit var repository: PdfVaultRepository
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(context)
        db = Room.inMemoryDatabaseBuilder(context, MonkDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = PdfMonkEngine(context)
        repository = PdfVaultRepository(context, db.vaultDao(), engine)
        tempDir = File(context.cacheDir, "sanctuary_scanner_test").apply {
            deleteRecursively()
            mkdirs()
        }
    }

    @After
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun `sanctuary PIN hashes with salt and rejects wrong PIN`() {
        val hashA = FolderSanctuaryHelper.createSaltedPinHash("4829")
        val hashB = FolderSanctuaryHelper.createSaltedPinHash("4829")
        assertTrue(hashA.contains(":"))
        assertTrue(hashA != hashB) // Unique salt each time
        assertTrue(FolderSanctuaryHelper.verifyPin("4829", hashA))
        assertFalse(FolderSanctuaryHelper.verifyPin("0000", hashA))
        assertFalse(FolderSanctuaryHelper.verifyPin("4829", "malformed"))
    }

    @Test
    fun `encrypted monkvault roundtrip restores PDFs folders and annotations`() = runBlocking {
        val samplePdf = createTextPdf("leave_request.pdf", "Application for Earned Leave")
        val registered = repository.registerOutputPdf(samplePdf, "Created", folderName = "Work", isFavorite = true)

        db.annotationDao().insert(
            PdfAnnotationEntity(
                documentId = registered.id,
                pageIndex = 0,
                kind = AnnotationKind.HIGHLIGHT,
                normLeft = 0.1f,
                normTop = 0.15f,
                normRight = 0.45f,
                normBottom = 0.22f,
                selectedText = "Earned"
            )
        )
        db.annotationDao().insert(
            PdfAnnotationEntity(
                documentId = registered.id,
                pageIndex = 0,
                kind = AnnotationKind.NOTE,
                normLeft = 0.72f,
                normTop = 0.28f,
                normRight = 0.72f,
                normBottom = 0.28f,
                noteText = "Attach travel itinerary"
            )
        )

        val baos = ByteArrayOutputStream()
        val exportSummary = MonkVaultArchiveManager.exportEncryptedArchive(
            docs = listOf(registered),
            annotations = db.annotationDao().getAllOnce(),
            protectedFolders = setOf("Work"),
            password = "zen-monk-passphrase",
            outputStream = baos
        )
        assertEquals(1, exportSummary.docCount)
        assertEquals(2, exportSummary.annotationCount)
        assertTrue(exportSummary.archiveSizeBytes > 60)

        // Wrong passphrase must fail cleanly
        var wrongPasswordFailed = false
        try {
            MonkVaultArchiveManager.decryptBytes(baos.toByteArray(), "wrong-pass")
        } catch (_: IllegalArgumentException) {
            wrongPasswordFailed = true
        }
        assertTrue(wrongPasswordFailed)

        // Clear DB and restore from .monkvault archive
        db.annotationDao().deleteForDocument(registered.id)
        db.vaultDao().clearAll()

        val restoredFolders = mutableListOf<Pair<String, Boolean>>()
        val restoreSummary = MonkVaultArchiveManager.importEncryptedArchive(
            inputStream = ByteArrayInputStream(baos.toByteArray()),
            password = "zen-monk-passphrase",
            repository = repository,
            annotationDao = db.annotationDao(),
            onFolderRestored = { folder, isProtected -> restoredFolders.add(folder to isProtected) }
        )

        assertEquals(1, restoreSummary.restoredDocs)
        assertEquals(2, restoreSummary.restoredAnnotations)
        assertTrue(restoredFolders.any { it.first == "Work" && it.second })
        val restoredDocs = db.vaultDao().getAllOnce()
        assertEquals(1, restoredDocs.size)
        val restoredAnnots = db.annotationDao().getForDocumentOnce(restoredDocs.first().id)
        assertEquals(2, restoredAnnots.size)
    }

    @Test
    fun `pdf text overlay extractor returns normalized word bounds for selectable highlights`() = runBlocking {
        val pdfFile = createTextPdf("searchable_letter.pdf", "Subject Annual Review Request")
        val runs = PdfTextOverlayExtractor.extractPageTextRuns(pdfFile, 0)
        assertTrue("Expected extracted word bounding boxes", runs.size >= 3)
        assertTrue(runs.any { it.text.contains("Annual", ignoreCase = true) })
        runs.forEach { r ->
            assertTrue(r.left in 0f..1f)
            assertTrue(r.right in r.left..1f)
            assertTrue(r.top in 0f..1f)
            assertTrue(r.bottom in r.top..1f)
        }
    }

    @Test
    fun `document edge detector finds bright sheet inside darker camera frame and crops`() {
        val frame = Bitmap.createBitmap(240, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frame)
        canvas.drawColor(Color.rgb(25, 25, 30)) // Dark desk background
        val paperPaint = android.graphics.Paint().apply { color = Color.WHITE }
        canvas.drawRect(38f, 44f, 204f, 276f, paperPaint) // White paper sheet

        val bounds = DocumentEdgeDetector.detectDocumentBounds(frame)
        assertTrue(bounds.left < 0.28f)
        assertTrue(bounds.right > 0.72f)
        assertTrue(bounds.top < 0.28f)
        assertTrue(bounds.bottom > 0.72f)

        val cropped = DocumentEdgeDetector.cropBitmap(frame, bounds)
        assertTrue(cropped.width in 100..220)
        assertTrue(cropped.height in 120..300)
        cropped.recycle()
        frame.recycle()
    }

    private fun createTextPdf(fileName: String, bodyLine: String): File {
        val file = File(tempDir, fileName)
        PDDocument().use { doc ->
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            PDPageContentStream(doc, page).use { cs ->
                cs.beginText()
                cs.setFont(PDType1Font.HELVETICA_BOLD, 16f)
                cs.newLineAtOffset(72f, 740f)
                cs.showText(bodyLine)
                cs.endText()
            }
            doc.save(file)
        }
        return file
    }
}
