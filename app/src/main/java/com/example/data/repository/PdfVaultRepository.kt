package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.local.VaultDao
import com.example.data.local.VaultEntity
import com.example.pdf.DocBlock
import com.example.pdf.DocumentFormatConverter
import com.example.pdf.PdfMonkEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PdfVaultRepository(
    private val context: Context,
    private val vaultDao: VaultDao,
    val engine: PdfMonkEngine
) {
    companion object {
        val BUILTIN_FOLDERS = listOf("Quick Access", "General", "Work", "Study", "Receipts", "Personal")
    }

    val vaultDir: File = File(context.filesDir, "vault").apply { mkdirs() }
    val exportsDir: File = File(context.cacheDir, "exports").apply { mkdirs() }

    val allDocuments: Flow<List<VaultEntity>> = vaultDao.observeAll()

    suspend fun getAllDocuments(): List<VaultEntity> = vaultDao.getAllOnce()

    suspend fun getById(id: Long): VaultEntity? = vaultDao.getById(id)

    fun normalizeFolderName(raw: String): String {
        val clean = raw.trim().replace(Regex("\\s+"), " ")
        return clean.ifBlank { "General" }
    }

    fun resolveFolderDir(folderName: String): File {
        val norm = normalizeFolderName(folderName)
        if (norm.equals("General", ignoreCase = true)) return vaultDir
        val slug = norm.lowercase().replace(Regex("[^a-z0-9_-]"), "_").trim('_').ifBlank { "folder" }
        return File(vaultDir, slug).apply { mkdirs() }
    }

    fun createVaultFile(baseName: String, ext: String = "pdf", folderName: String = "General"): File {
        val clean = baseName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "document" }
        val stamp = System.currentTimeMillis() % 100000
        val dir = resolveFolderDir(folderName)
        return File(dir, "${clean}_${stamp}.$ext")
    }

    suspend fun registerOutputPdf(
        file: File,
        actionTag: String,
        isEncrypted: Boolean = false,
        folderName: String = "General",
        isFavorite: Boolean = false
    ): VaultEntity = withContext(Dispatchers.IO) {
        val normFolder = normalizeFolderName(folderName)
        val pages = if (isEncrypted) 1 else engine.getPageCount(file).coerceAtLeast(1)
        val entity = VaultEntity(
            fileName = file.name,
            filePath = file.absolutePath,
            pageCount = pages,
            sizeBytes = file.length(),
            actionTag = actionTag,
            folderName = normFolder,
            isEncrypted = isEncrypted,
            isFavorite = isFavorite || normFolder.equals("Quick Access", ignoreCase = true)
        )
        val id = vaultDao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun importPdfFromUri(
        uri: Uri,
        actionTag: String = "Imported",
        folderName: String = "General"
    ): VaultEntity = withContext(Dispatchers.IO) {
        val normFolder = normalizeFolderName(folderName)
        val originalName = queryDisplayName(uri) ?: "imported_${System.currentTimeMillis()}.pdf"
        val base = originalName.substringBeforeLast('.')
        val destFile = createVaultFile(base, "pdf", normFolder)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Unable to read selected PDF.")
        val encrypted = runCatching { engine.inspectMetadata(destFile).isEncrypted }.getOrDefault(false)
        registerOutputPdf(destFile, actionTag, encrypted, folderName = normFolder)
    }

    suspend fun readUriBytes(uri: Uri): Pair<String, ByteArray> = withContext(Dispatchers.IO) {
        val name = queryDisplayName(uri) ?: "document.txt"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to read file.")
        name to bytes
    }

    suspend fun seedSampleDocumentsIfEmpty(): List<VaultEntity> = withContext(Dispatchers.IO) {
        val sample1 = File(vaultDir, "PDF_Monk_Welcome_Guide.pdf")
        if (!sample1.exists()) {
            val blocks = listOf(
                DocBlock.Heading("PDF Monk Offline Studio", 1),
                DocBlock.Paragraph(
                    "Welcome to PDF Monk. Every merge, split, conversion, signature, OCR scan, and AES-128 lock executes 100% locally on your device without uploading files."
                ),
                DocBlock.Divider,
                DocBlock.Heading("Included Offline Capabilities", 2),
                DocBlock.Bullet("Merge multiple PDFs and visually reorder or rotate pages"),
                DocBlock.Bullet("Split by custom page ranges, fixed intervals, or burst pages"),
                DocBlock.Bullet("Convert Images, DOCX, ODT, EPUB, Markdown, HTML, CSV, and JSON to PDF"),
                DocBlock.Bullet("Export PDFs back to PNG/JPG ZIP archives, DOCX, Markdown, HTML, or TXT"),
                DocBlock.Bullet("On-device ML Kit OCR, handwritten signatures, watermarks, QR stamps, and AES-128 lock"),
                DocBlock.Divider,
                DocBlock.Heading("Page 2: Architecture Summary", 2),
                DocBlock.CodeLine("Engine: PdfBox-Android (Apache-2.0) + Android PdfRenderer + ZXing + ML Kit"),
                DocBlock.Paragraph(
                    "Use this multi-page sample document right away to test Split, Page Organizer, Watermark, Compress, Lock, Sign, and PDF Diff."
                )
            )
            // Duplicate blocks to guarantee at least 2-3 pages for split/organize demos
            val extended = blocks + listOf(
                DocBlock.Divider,
                DocBlock.Heading("Section 3: Offline Conversion Pipeline", 2),
                DocBlock.Paragraph(
                    "Pure-Kotlin XML and ZIP stream parsers convert DOCX (word/document.xml), ODT (content.xml), and EPUB archives directly into structured PDF pages."
                ),
                DocBlock.Bullet("Supports A4, US Letter, and Fit-to-Content layouts"),
                DocBlock.Bullet("Optional One-Click Support Packs provide extra Unicode fonts and templates")
            ) + (1..18).map { idx ->
                DocBlock.Paragraph("Sample checklist item #$idx: Offline integrity verified with zero cloud dependency.")
            }
            DocumentFormatConverter.renderBlocksToPdf(extended, sample1, "PDF Monk Welcome Guide")
            registerOutputPdf(sample1, "Sample")
        }

        val sample2 = File(vaultDir, "Quarterly_Report_Sample.pdf")
        if (!sample2.exists()) {
            val blocks2 = listOf(
                DocBlock.Heading("Q4 Operations & Budget Brief", 1),
                DocBlock.Paragraph("Prepared locally inside PDF Monk for instant merge and comparison testing."),
                DocBlock.Divider,
                DocBlock.TableRow(listOf("Department", "Budget", "Status")),
                DocBlock.TableRow(listOf("Design Studio", "$42,000", "Approved")),
                DocBlock.TableRow(listOf("Mobile Engineering", "$68,500", "Active")),
                DocBlock.TableRow(listOf("Offline QA", "$19,200", "Verified")),
                DocBlock.Divider,
                DocBlock.Paragraph("Compare this document against the Welcome Guide using the PDF Diff tool.")
            )
            DocumentFormatConverter.renderBlocksToPdf(blocks2, sample2, "Quarterly Report Sample")
            registerOutputPdf(sample2, "Sample")
        }

        emptyList()
    }

    suspend fun toggleFavorite(doc: VaultEntity) {
        vaultDao.setFavorite(doc.id, !doc.isFavorite)
    }

    suspend fun renameDocument(doc: VaultEntity, newBaseName: String): Boolean = withContext(Dispatchers.IO) {
        val clean = newBaseName.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim()
        if (clean.isEmpty()) return@withContext false
        val finalName = if (clean.endsWith(".pdf", ignoreCase = true)) clean else "$clean.pdf"
        val oldFile = File(doc.filePath)
        val parentDir = oldFile.parentFile ?: resolveFolderDir(doc.folderName)
        val newFile = File(parentDir, finalName)
        if (oldFile.exists() && oldFile.renameTo(newFile)) {
            vaultDao.rename(doc.id, finalName, newFile.absolutePath)
            true
        } else {
            false
        }
    }

    suspend fun moveToAppFolder(doc: VaultEntity, targetFolder: String): VaultEntity = withContext(Dispatchers.IO) {
        val normFolder = normalizeFolderName(targetFolder)
        val oldFile = File(doc.filePath)
        val destDir = resolveFolderDir(normFolder)
        var destFile = File(destDir, oldFile.name)
        if (destFile.absolutePath != oldFile.absolutePath) {
            if (destFile.exists()) {
                val base = oldFile.nameWithoutExtension
                destFile = createVaultFile(base, oldFile.extension.ifBlank { "pdf" }, normFolder)
            }
            if (oldFile.exists()) {
                oldFile.copyTo(destFile, overwrite = true)
                oldFile.delete()
            }
        }
        vaultDao.moveToFolder(doc.id, normFolder, destFile.absolutePath)
        if (normFolder.equals("Quick Access", ignoreCase = true) && !doc.isFavorite) {
            vaultDao.setFavorite(doc.id, true)
        }
        doc.copy(
            folderName = normFolder,
            filePath = destFile.absolutePath,
            isFavorite = doc.isFavorite || normFolder.equals("Quick Access", ignoreCase = true)
        )
    }

    suspend fun saveCopyToAppFolder(doc: VaultEntity, targetFolder: String): VaultEntity = withContext(Dispatchers.IO) {
        val normFolder = normalizeFolderName(targetFolder)
        val oldFile = File(doc.filePath)
        val destFile = createVaultFile(oldFile.nameWithoutExtension, oldFile.extension.ifBlank { "pdf" }, normFolder)
        if (oldFile.exists()) {
            oldFile.copyTo(destFile, overwrite = true)
        }
        registerOutputPdf(
            file = destFile,
            actionTag = doc.actionTag,
            isEncrypted = doc.isEncrypted,
            folderName = normFolder,
            isFavorite = normFolder.equals("Quick Access", ignoreCase = true)
        )
    }

    suspend fun deleteDocument(doc: VaultEntity) = withContext(Dispatchers.IO) {
        runCatching { File(doc.filePath).delete() }
        vaultDao.deleteById(doc.id)
    }

    suspend fun refreshDocumentStats(doc: VaultEntity): VaultEntity = withContext(Dispatchers.IO) {
        val file = File(doc.filePath)
        val size = file.length()
        val pages = if (doc.isEncrypted) doc.pageCount else engine.getPageCount(file).coerceAtLeast(1)
        vaultDao.updateFileStats(doc.id, size, pages)
        doc.copy(sizeBytes = size, pageCount = pages)
    }

    suspend fun saveToDownloads(file: File, mimeType: String = "application/pdf"): String = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/PDFMonk")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create file in Downloads.")
            context.contentResolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
            "Saved to Downloads/PDFMonk/${file.name}"
        } else {
            val outCopy = File(exportsDir, file.name)
            file.copyTo(outCopy, overwrite = true)
            "Exported ${file.name}"
        }
    }

    fun buildShareIntent(file: File, mimeType: String = "application/pdf"): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }
}
