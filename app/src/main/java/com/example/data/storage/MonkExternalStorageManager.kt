package com.example.data.storage

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.local.VaultEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class MonkFolderStatus(
    val name: String,
    val path: String,
    val exists: Boolean,
    val fileCount: Int
)

data class MonkFolderSyncResult(
    val rootPath: String,
    val hasAccess: Boolean,
    val rootExists: Boolean,
    val folders: List<MonkFolderStatus>,
    val copiedCount: Int = 0,
    val movedToTrashCount: Int = 0,
    val purgedFromTrashCount: Int = 0,
    val error: String? = null
)

/**
 * Manages the PDF Monk public folder hierarchy directly under internal storage:
 *   /storage/emulated/0/PDF MONK/
 *     ├── IMPORTANT (STAR MARKED)/
 *     ├── DOCUMENT/
 *     ├── WORK/
 *     ├── PDFs open in last 30 days/
 *     └── TRASH/   (items removed from 30-day folder stay here 10 days, then deleted)
 */
object MonkExternalStorageManager {

    const val ROOT_FOLDER = "PDF MONK"
    const val FOLDER_IMPORTANT = "IMPORTANT (STAR MARKED)"
    const val FOLDER_DOCUMENT = "DOCUMENT"
    const val FOLDER_WORK = "WORK"
    const val FOLDER_RECENT_30_DAYS = "PDFs open in last 30 days"
    const val FOLDER_TRASH = "TRASH"

    val ALL_SUBFOLDERS: List<String> = listOf(
        FOLDER_IMPORTANT,
        FOLDER_DOCUMENT,
        FOLDER_WORK,
        FOLDER_RECENT_30_DAYS,
        FOLDER_TRASH
    )

    const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L
    const val TEN_DAYS_MS = 10L * 24L * 60L * 60L * 1000L

    fun rootDirectory(context: Context? = null): File {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && context != null) {
            val docsRoot = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: File(context.filesDir, "documents")
            File(docsRoot, ROOT_FOLDER)
        } else {
            File(Environment.getExternalStorageDirectory(), ROOT_FOLDER)
        }
    }

    fun subDirectory(subfolder: String, context: Context? = null): File =
        File(rootDirectory(context), subfolder)

    fun hasAllFilesAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Play-compliant scoped storage: app-scoped Documents/PDF MONK is always writable without MANAGE_EXTERNAL_STORAGE.
            true
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun buildManageAllFilesIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }

    fun buildFallbackManageAllFilesIntent(): Intent {
        return Intent(Settings.ACTION_SETTINGS)
    }

    fun inspectStatus(context: Context): MonkFolderSyncResult {
        val root = rootDirectory(context)
        val hasAccess = hasAllFilesAccess(context)
        val statuses = ALL_SUBFOLDERS.map { name ->
            val dir = File(root, name)
            val exists = dir.exists() && dir.isDirectory
            val count = if (exists) {
                runCatching { dir.listFiles { f -> f.isFile && f.extension.equals("pdf", ignoreCase = true) }?.size ?: 0 }
                    .getOrDefault(0)
            } else 0
            MonkFolderStatus(name = name, path = dir.absolutePath, exists = exists, fileCount = count)
        }
        return MonkFolderSyncResult(
            rootPath = root.absolutePath,
            hasAccess = hasAccess,
            rootExists = root.exists() && root.isDirectory,
            folders = statuses
        )
    }

    fun ensureFolders(context: Context, nowMs: Long = System.currentTimeMillis()): MonkFolderSyncResult {
        val root = rootDirectory(context)
        val hasAccess = hasAllFilesAccess(context)
        if (!hasAccess) {
            return inspectStatus(context).copy(
                error = "Grant storage permission to create folders in /storage/emulated/0/$ROOT_FOLDER"
            )
        }
        return try {
            if (!root.exists()) root.mkdirs()
            ALL_SUBFOLDERS.forEach { name ->
                val dir = File(root, name)
                if (!dir.exists()) dir.mkdirs()
            }
            val (movedToTrash, purgedFromTrash) = maintainRecentAndTrash(
                recentDir = File(root, FOLDER_RECENT_30_DAYS),
                trashDir = File(root, FOLDER_TRASH),
                nowMs = nowMs
            )
            inspectStatus(context).copy(
                movedToTrashCount = movedToTrash,
                purgedFromTrashCount = purgedFromTrash
            )
        } catch (e: Exception) {
            inspectStatus(context).copy(error = e.message ?: "Unable to create folders in internal storage.")
        }
    }

    /**
     * Enforces the two-stage retention policy:
     * 1. PDFs in `PDFs open in last 30 days` older than 30 days are moved to `TRASH`
     *    (timestamp refreshed to `nowMs` so the 10-day trash countdown begins at move time).
     * 2. PDFs in `TRASH` older than 10 days are permanently deleted.
     *
     * Returns Pair(movedToTrashCount, purgedFromTrashCount).
     */
    fun maintainRecentAndTrash(
        recentDir: File,
        trashDir: File,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<Int, Int> {
        // Safety guarantee: IMPORTANT (STAR MARKED) files are NEVER deleted automatically.
        if (recentDir.name.equals(FOLDER_IMPORTANT, ignoreCase = true) ||
            trashDir.name.equals(FOLDER_IMPORTANT, ignoreCase = true)
        ) {
            return 0 to 0
        }

        com.example.pdf.PdfMonkCoreBridge.maintainRecentAndTrashNative(
            recentDir = recentDir.absolutePath,
            trashDir = trashDir.absolutePath,
            nowMs = nowMs,
            recentMaxAgeMs = THIRTY_DAYS_MS,
            trashMaxAgeMs = TEN_DAYS_MS
        )?.let { return it }

        var movedToTrash = 0
        var purgedFromTrash = 0

        if (recentDir.exists() && recentDir.isDirectory) {
            if (!trashDir.exists()) trashDir.mkdirs()
            val recentCutoff = nowMs - THIRTY_DAYS_MS
            recentDir.listFiles { f -> f.isFile && f.extension.equals("pdf", ignoreCase = true) }
                ?.forEach { file ->
                    if (file.lastModified() < recentCutoff) {
                        val dest = resolveUniqueDest(trashDir, file.name)
                        val moved = file.renameTo(dest) || runCatching {
                            file.copyTo(dest, overwrite = true)
                            file.delete()
                        }.getOrDefault(false)
                        if (moved) {
                            dest.setLastModified(nowMs)
                            movedToTrash++
                        }
                    }
                }
        }

        if (trashDir.exists() && trashDir.isDirectory) {
            val trashCutoff = nowMs - TEN_DAYS_MS
            trashDir.listFiles { f -> f.isFile && f.extension.equals("pdf", ignoreCase = true) }
                ?.forEach { file ->
                    if (file.lastModified() < trashCutoff) {
                        if (file.delete()) purgedFromTrash++
                    }
                }
        }

        return movedToTrash to purgedFromTrash
    }

    private fun resolveUniqueDest(dir: File, name: String): File {
        val candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val base = candidate.nameWithoutExtension
        val ext = candidate.extension.ifBlank { "pdf" }
        var idx = 1
        while (true) {
            val alt = File(dir, "${base}_$idx.$ext")
            if (!alt.exists()) return alt
            idx++
        }
    }

    private fun fileSha256(file: File): String? = runCatching {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(8192)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    /**
     * Checks whether an identical PDF is already present in [targetDir]
     * (exact filename + matching byte size, OR same byte size + matching SHA-256 hash).
     */
    fun findExistingDuplicate(
        targetDir: File,
        sourceFile: File,
        displayName: String = sourceFile.name
    ): File? {
        if (!targetDir.exists() || !targetDir.isDirectory) return null
        val safeName = displayName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { sourceFile.name }
        val finalName = if (safeName.endsWith(".pdf", ignoreCase = true)) safeName else "$safeName.pdf"
        val sourceLen = sourceFile.length()

        val exact = File(targetDir, finalName)
        if (exact.exists() && exact.length() == sourceLen) {
            return exact
        }

        val sameSizeCandidates = targetDir.listFiles { f ->
            f.isFile && f.extension.equals("pdf", ignoreCase = true) && f.length() == sourceLen
        } ?: return null
        if (sameSizeCandidates.isEmpty()) return null

        val sourceHash = fileSha256(sourceFile) ?: return null
        return sameSizeCandidates.firstOrNull { candidate ->
            fileSha256(candidate) == sourceHash
        }
    }

    /**
     * Saves [sourceFile] into [subfolder] under `PDF MONK/` ONLY if not already saved there.
     * Returns Pair(destFile, wasNewlySaved). If a duplicate exists, skips copying and returns (existing, false).
     */
    fun saveToSubfolderIfMissing(
        context: Context,
        sourceFile: File,
        subfolder: String,
        displayName: String = sourceFile.name
    ): Pair<File?, Boolean> {
        if (!hasAllFilesAccess(context)) return null to false
        if (!sourceFile.exists() || !sourceFile.isFile) return null to false
        val targetDir = subDirectory(subfolder, context)
        if (!targetDir.exists() && !targetDir.mkdirs()) return null to false

        val existing = findExistingDuplicate(targetDir, sourceFile, displayName)
        if (existing != null) {
            return existing to false
        }

        val safeName = displayName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { sourceFile.name }
        val finalName = if (safeName.endsWith(".pdf", ignoreCase = true)) safeName else "$safeName.pdf"
        val dest = resolveUniqueDest(targetDir, finalName)
        return runCatching {
            sourceFile.copyTo(dest, overwrite = false)
            dest to true
        }.getOrDefault(null to false)
    }

    fun copyPdfToSubfolder(
        context: Context,
        sourceFile: File,
        subfolder: String,
        displayName: String = sourceFile.name
    ): File? = saveToSubfolderIfMissing(context, sourceFile, subfolder, displayName).first

    suspend fun syncVaultDocuments(
        context: Context,
        documents: List<VaultEntity>,
        nowMs: Long = System.currentTimeMillis()
    ): MonkFolderSyncResult = withContext(Dispatchers.IO) {
        val ensured = ensureFolders(context, nowMs = nowMs)
        if (!ensured.hasAccess || ensured.error != null) return@withContext ensured

        var copied = 0
        val cutoff = nowMs - THIRTY_DAYS_MS
        documents.forEach { doc ->
            val src = File(doc.filePath)
            if (!src.exists()) return@forEach

            if (doc.isFavorite) {
                if (saveToSubfolderIfMissing(context, src, FOLDER_IMPORTANT, doc.fileName).second) copied++
            }

            val targetSub = if (doc.folderName.equals("Work", ignoreCase = true)) FOLDER_WORK else FOLDER_DOCUMENT
            if (saveToSubfolderIfMissing(context, src, targetSub, doc.fileName).second) copied++

            if (doc.createdAt >= cutoff) {
                if (saveToSubfolderIfMissing(context, src, FOLDER_RECENT_30_DAYS, doc.fileName).second) copied++
            }
        }
        inspectStatus(context).copy(
            copiedCount = copied,
            movedToTrashCount = ensured.movedToTrashCount,
            purgedFromTrashCount = ensured.purgedFromTrashCount
        )
    }
}
