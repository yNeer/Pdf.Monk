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
import com.example.data.local.VaultFtsDao
import com.example.data.local.VaultFtsEntity
import com.example.pdf.PdfMonkEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class PlainZipBackupDocMeta(
    val fileName: String,
    val folderName: String,
    val actionTag: String,
    val isFavorite: Boolean,
    val isEncrypted: Boolean,
    val createdAt: Long,
    val entryName: String
)

@Serializable
data class PlainZipBackupManifest(
    val formatVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val documents: List<PlainZipBackupDocMeta> = emptyList()
)

class PdfVaultRepository(
    private val context: Context,
    private val vaultDao: VaultDao,
    val engine: PdfMonkEngine,
    private val vaultFtsDao: VaultFtsDao? = null
) {
    companion object {
        val BUILTIN_FOLDERS = listOf("Quick Access", "General", "Work", "Study", "Receipts", "Personal")
        private val backupJson = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }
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

    fun computeSha256Hex(file: File): String {
        if (!file.exists()) return ""
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            var read: Int
            while (input.read(buf).also { read = it } != -1) {
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun writeSafelyToUri(sourceFile: File, destUri: Uri): Long = withContext(Dispatchers.IO) {
        require(sourceFile.exists() && sourceFile.length() > 0L) { "Source PDF is missing or empty." }
        val tmpCopy = File(context.cacheDir, "saf_stage_${System.currentTimeMillis()}.pdf")
        try {
            sourceFile.copyTo(tmpCopy, overwrite = true)
            val writtenBytes = tmpCopy.length()
            context.contentResolver.openOutputStream(destUri, "rwt")?.use { out ->
                tmpCopy.inputStream().use { input -> input.copyTo(out) }
                out.flush()
            } ?: throw IllegalStateException("Provider rejected write stream.")
            writtenBytes
        } finally {
            tmpCopy.delete()
        }
    }

    suspend fun indexDocumentForSearch(
        doc: VaultEntity,
        extractedTextOverride: String? = null
    ) = withContext(Dispatchers.IO) {
        val fts = vaultFtsDao ?: return@withContext
        val text = extractedTextOverride ?: if (doc.isEncrypted) {
            ""
        } else {
            runCatching { engine.extractText(File(doc.filePath)) }.getOrDefault("")
        }
        fts.deleteByDocId(doc.id)
        fts.insert(
            VaultFtsEntity(
                vaultDocId = doc.id,
                fileName = doc.fileName,
                folderName = doc.folderName,
                extractedText = text.take(120_000)
            )
        )
    }

    suspend fun searchVaultFullText(query: String): Set<Long> = withContext(Dispatchers.IO) {
        val fts = vaultFtsDao ?: return@withContext emptySet()
        val tokens = query.trim()
            .split(Regex("\\s+"))
            .map { it.replace(Regex("[^a-zA-Z0-9_]"), "") }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return@withContext emptySet()
        val ftsExpr = tokens.joinToString(" ") { "\"$it\"*" }
        runCatching { fts.searchDocIds(ftsExpr).toSet() }.getOrDefault(emptySet())
    }

    suspend fun exportPlainZipBackup(outputStream: OutputStream): Pair<Int, Long> = withContext(Dispatchers.IO) {
        val docs = vaultDao.getAllOnce()
        val metaList = mutableListOf<PlainZipBackupDocMeta>()
        val usedNames = HashSet<String>()
        var bytesEstimate = 0L

        ZipOutputStream(outputStream).use { zos ->
            docs.forEachIndexed { idx, doc ->
                val f = File(doc.filePath)
                if (!f.exists()) return@forEachIndexed
                var entryName = "pdfs/${doc.folderName.replace('/', '_')}/${doc.fileName}"
                if (!usedNames.add(entryName)) {
                    entryName = "pdfs/${idx}_${doc.fileName}"
                    usedNames.add(entryName)
                }
                zos.putNextEntry(ZipEntry(entryName))
                f.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
                bytesEstimate += f.length()
                metaList.add(
                    PlainZipBackupDocMeta(
                        fileName = doc.fileName,
                        folderName = doc.folderName,
                        actionTag = doc.actionTag,
                        isFavorite = doc.isFavorite,
                        isEncrypted = doc.isEncrypted,
                        createdAt = doc.createdAt,
                        entryName = entryName
                    )
                )
            }
            val manifestBytes = backupJson
                .encodeToString(PlainZipBackupManifest(documents = metaList))
                .toByteArray(Charsets.UTF_8)
            zos.putNextEntry(ZipEntry("monk_backup_manifest.json"))
            zos.write(manifestBytes)
            zos.closeEntry()
        }
        metaList.size to bytesEstimate
    }

    suspend fun importPlainZipBackup(inputStream: InputStream): Int = withContext(Dispatchers.IO) {
        val stagedFiles = mutableMapOf<String, ByteArray>()
        var manifest: PlainZipBackupManifest? = null

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val data = zis.readBytes()
                    if (entry.name == "monk_backup_manifest.json") {
                        manifest = runCatching {
                            Json.decodeFromString<PlainZipBackupManifest>(data.toString(Charsets.UTF_8))
                        }.getOrNull()
                    } else if (entry.name.endsWith(".pdf", ignoreCase = true)) {
                        stagedFiles[entry.name] = data
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        var restored = 0
        val entriesToRestore = manifest?.documents ?: stagedFiles.keys.map { path ->
            PlainZipBackupDocMeta(
                fileName = path.substringAfterLast('/'),
                folderName = "General",
                actionTag = "Restored",
                isFavorite = false,
                isEncrypted = false,
                createdAt = System.currentTimeMillis(),
                entryName = path
            )
        }

        entriesToRestore.forEach { meta ->
            val bytes = stagedFiles[meta.entryName] ?: return@forEach
            val base = meta.fileName.substringBeforeLast('.')
            val dest = createVaultFile(base, "pdf", meta.folderName)
            dest.writeBytes(bytes)
            registerOutputPdf(
                file = dest,
                actionTag = meta.actionTag.ifBlank { "Restored" },
                isEncrypted = meta.isEncrypted,
                folderName = meta.folderName,
                isFavorite = meta.isFavorite
            )
            restored++
        }
        restored
    }

    suspend fun registerOutputPdf(
        file: File,
        actionTag: String,
        isEncrypted: Boolean = false,
        folderName: String = "General",
        isFavorite: Boolean = false
    ): VaultEntity = withContext(Dispatchers.IO) {
        val eligibleForFooter = !isEncrypted && actionTag !in setOf("Imported", "Signed", "Protected", "Unzipped")
        if (eligibleForFooter) {
            val prefs = runCatching {
                com.example.data.local.MonkPreferences(context).preferencesFlow.first()
            }.getOrNull()
            if (prefs?.includeBrandFooter != false) {
                runCatching { com.example.pdf.PdfMonkBrandFooter.appendLastPageStrip(context, file) }
            }
        }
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
        val saved = entity.copy(id = id)
        runCatching { indexDocumentForSearch(saved) }
        // Mirror into PDF MONK storage folder (skips if identical file is already saved).
        runCatching {
            val targetSub = if (saved.folderName.equals("Work", ignoreCase = true)) {
                com.example.data.storage.MonkExternalStorageManager.FOLDER_WORK
            } else {
                com.example.data.storage.MonkExternalStorageManager.FOLDER_DOCUMENT
            }
            com.example.data.storage.MonkExternalStorageManager.saveToSubfolderIfMissing(
                context = context,
                sourceFile = file,
                subfolder = targetSub,
                displayName = saved.fileName
            )
            if (saved.isFavorite) {
                com.example.data.storage.MonkExternalStorageManager.saveToSubfolderIfMissing(
                    context = context,
                    sourceFile = file,
                    subfolder = com.example.data.storage.MonkExternalStorageManager.FOLDER_IMPORTANT,
                    displayName = saved.fileName
                )
            }
        }
        saved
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

    /**
     * Toggles favorite state. When starred, copies the PDF into `PDF MONK/IMPORTANT (STAR MARKED)/`
     * (skipping if already saved there). Un-starring never deletes files from IMPORTANT.
     * Returns true if newly copied to IMPORTANT, false if skipped / already existed or un-starred.
     */
    suspend fun toggleFavorite(doc: VaultEntity): Boolean = withContext(Dispatchers.IO) {
        val nextFav = !doc.isFavorite
        vaultDao.setFavorite(doc.id, nextFav)
        if (nextFav) {
            val src = File(doc.filePath)
            if (src.exists()) {
                val (_, newlySaved) = com.example.data.storage.MonkExternalStorageManager.saveToSubfolderIfMissing(
                    context = context,
                    sourceFile = src,
                    subfolder = com.example.data.storage.MonkExternalStorageManager.FOLDER_IMPORTANT,
                    displayName = doc.fileName
                )
                return@withContext newlySaved
            }
        }
        false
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
            runCatching { indexDocumentForSearch(doc.copy(fileName = finalName, filePath = newFile.absolutePath)) }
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
        val moved = doc.copy(
            folderName = normFolder,
            filePath = destFile.absolutePath,
            isFavorite = doc.isFavorite || normFolder.equals("Quick Access", ignoreCase = true)
        )
        runCatching { indexDocumentForSearch(moved) }
        moved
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
        vaultFtsDao?.deleteByDocId(doc.id)
        vaultDao.deleteById(doc.id)
    }

    suspend fun refreshDocumentStats(doc: VaultEntity): VaultEntity = withContext(Dispatchers.IO) {
        val file = File(doc.filePath)
        val size = file.length()
        val pages = if (doc.isEncrypted) doc.pageCount else engine.getPageCount(file).coerceAtLeast(1)
        vaultDao.updateFileStats(doc.id, size, pages)
        val updated = doc.copy(sizeBytes = size, pageCount = pages)
        runCatching { indexDocumentForSearch(updated) }
        updated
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
