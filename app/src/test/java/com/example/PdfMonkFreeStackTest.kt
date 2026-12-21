package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MonkDatabase
import com.example.data.local.ReaderStateEntity
import com.example.data.repository.PdfVaultRepository
import com.example.pdf.DocumentEdgeDetector
import com.example.pdf.DocumentFormatConverter
import com.example.pdf.PdfMonkEngine
import com.example.pdf.PdfToolRegistry
import com.example.pdf.PdfToolType
import com.example.pdf.ReaderColorMode
import com.example.pdf.ScanFilterMode
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PdfMonkFreeStackTest {

    private lateinit var context: Context
    private lateinit var db: MonkDatabase
    private lateinit var engine: PdfMonkEngine
    private lateinit var repository: PdfVaultRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(context)
        db = Room.inMemoryDatabaseBuilder(context, MonkDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = PdfMonkEngine(context)
        repository = PdfVaultRepository(context, db.vaultDao(), engine, db.vaultFtsDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `reader state and FTS4 full-text search persist and match PDF contents`() = runTest {
        val pdfFile = repository.createVaultFile("Monk_Contract", folderName = "Work")
        val blocks = DocumentFormatConverter.parseToBlocks(
            "# Lease Agreement\nThis tenant clause covers quantum acoustics.".toByteArray(),
            "lease.md"
        )
        DocumentFormatConverter.renderBlocksToPdf(blocks, pdfFile, "Lease Agreement")

        val savedDoc = repository.registerOutputPdf(pdfFile, "Created", folderName = "Work")
        val sha = repository.computeSha256Hex(pdfFile)
        assertTrue(sha.length == 64)

        db.readerStateDao().upsert(
            ReaderStateEntity(
                docId = savedDoc.id,
                contentSha256 = sha,
                lastPage = 3,
                zoomScale = 1.75f,
                colorMode = ReaderColorMode.SEPIA.name,
                reflowMode = true
            )
        )
        val restored = db.readerStateDao().getBySha256(sha)
        assertNotNull(restored)
        assertEquals(3, restored?.lastPage)
        assertEquals(ReaderColorMode.SEPIA.name, restored?.colorMode)
        assertTrue(restored?.reflowMode == true)

        val ftsHits = repository.searchVaultFullText("quantum")
        assertTrue("FTS4 should locate indexed PDF content token", ftsHits.contains(savedDoc.id))
    }

    @Test
    fun `plain ZIP backup exports and restores vault PDFs cleanly`() = runTest {
        val f1 = repository.createVaultFile("Tax_Receipt", folderName = "Receipts")
        val b1 = DocumentFormatConverter.parseToBlocks("# Receipt 2026\nTotal: 42".toByteArray(), "r.md")
        DocumentFormatConverter.renderBlocksToPdf(b1, f1, "Receipt")
        repository.registerOutputPdf(f1, "Converted", folderName = "Receipts")

        val baos = ByteArrayOutputStream()
        val (exportedCount, bytesCount) = repository.exportPlainZipBackup(baos)
        assertEquals(1, exportedCount)
        assertTrue(bytesCount > 0L)

        // Wipe DB and restore from portable ZIP
        db.vaultDao().clearAll()
        val restoredCount = repository.importPlainZipBackup(ByteArrayInputStream(baos.toByteArray()))
        assertEquals(1, restoredCount)
        val allDocs = repository.getAllDocuments()
        assertEquals(1, allDocs.size)
        assertEquals("Receipts", allDocs.first().folderName)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `blur detector spine gutter and scan presets behave accurately`() {
        // Sharp high-contrast checker bitmap vs solid flat blurry bitmap
        val sharp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sharp)
        canvas.drawColor(Color.WHITE)
        val paint = Paint().apply { color = Color.BLACK; strokeWidth = 4f }
        for (i in 10..110 step 12) {
            canvas.drawLine(i.toFloat(), 10f, i.toFloat(), 110f, paint)
        }
        val flat = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        Canvas(flat).drawColor(Color.LTGRAY)

        val sharpScore = DocumentEdgeDetector.estimateBlurScore(sharp)
        val flatScore = DocumentEdgeDetector.estimateBlurScore(flat)
        assertTrue("Sharp edge image ($sharpScore) should score higher than flat ($flatScore)", sharpScore > flatScore + 20f)

        // Spine darkness in left-center ~0.42
        val bookSpread = Bitmap.createBitmap(100, 80, Bitmap.Config.ARGB_8888)
        val bookCanvas = Canvas(bookSpread)
        bookCanvas.drawColor(Color.WHITE)
        val spinePaint = Paint().apply { color = Color.DKGRAY; strokeWidth = 6f }
        bookCanvas.drawLine(42f, 0f, 42f, 80f, spinePaint)
        val gutter = DocumentEdgeDetector.detectSpineGutterFraction(bookSpread)
        assertTrue("Detected spine ($gutter) should fall near center band", gutter in 0.36f..0.52f)

        // Whiteboard & Receipt scan filters produce valid bitmaps
        val wb = engine.applyScanFilter(sharp, ScanFilterMode.WHITEBOARD)
        val rec = engine.applyScanFilter(sharp, ScanFilterMode.RECEIPT)
        assertEquals(sharp.width, wb.width)
        assertEquals(sharp.height, rec.height)

        sharp.recycle()
        flat.recycle()
        bookSpread.recycle()
        wb.recycle()
        rec.recycle()
    }

    @Test
    fun `tool registry search and permissive OCR copy contain zero legacy mentions`() {
        val desc = PdfToolRegistry.descriptorFor(PdfToolType.OCR_SCAN)
        val text = "${PdfToolType.OCR_SCAN.title} ${PdfToolType.OCR_SCAN.subtitle} ${PdfToolType.OCR_SCAN.badge} ${desc.stepHint}".lowercase()
        assertTrue(text.contains("tesseract"))
        assertTrue(!text.contains("ml kit") && !text.contains("mlkit"))
    }
}
