package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MonkDatabase
import com.example.data.repository.PdfVaultRepository
import com.example.pdf.DocumentFormatConverter
import com.example.pdf.PdfMonkEngine
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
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
class VaultFolderRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: MonkDatabase
    private lateinit var repository: PdfVaultRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(context)
        db = Room.inMemoryDatabaseBuilder(context, MonkDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val engine = PdfMonkEngine(context)
        repository = PdfVaultRepository(context, db.vaultDao(), engine)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `save copy and move document to app folder organizes file and quick access`() = runTest {
        val sampleFile = repository.createVaultFile("Study_Notes", folderName = "Study")
        val blocks = DocumentFormatConverter.parseToBlocks("# Physics Notes".toByteArray(), "notes.md")
        DocumentFormatConverter.renderBlocksToPdf(blocks, sampleFile, "Study Notes")

        val registered = repository.registerOutputPdf(sampleFile, "Created", folderName = "Study")
        assertEquals("Study", registered.folderName)
        assertTrue(File(registered.filePath).exists())

        val copyInQuickAccess = repository.saveCopyToAppFolder(registered, "Quick Access")
        assertEquals("Quick Access", copyInQuickAccess.folderName)
        assertTrue(copyInQuickAccess.isFavorite)
        assertTrue(File(copyInQuickAccess.filePath).exists())

        val movedToWork = repository.moveToAppFolder(registered, "Work")
        assertEquals("Work", movedToWork.folderName)
        assertTrue(File(movedToWork.filePath).exists())

        val allDocs = repository.allDocuments.first()
        assertEquals(2, allDocs.size)
        assertTrue(allDocs.any { it.folderName == "Work" })
        assertTrue(allDocs.any { it.folderName == "Quick Access" && it.isFavorite })
    }
}
