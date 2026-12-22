package com.example.pdf

import androidx.compose.runtime.mutableStateMapOf
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDSignatureField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale

data class PdfEmbeddedAttachment(
    val name: String,
    val description: String,
    val sizeBytes: Long
)

data class PdfDocumentDetails(
    val fileName: String,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val pdfVersion: String,
    val title: String,
    val author: String,
    val subject: String,
    val keywords: String,
    val creator: String,
    val producer: String,
    val creationDate: String,
    val modDate: String,
    val isEncrypted: Boolean,
    val isTagged: Boolean,
    val hasOutline: Boolean,
    val formFieldCount: Int,
    val signedCount: Int,
    val allowsPrint: Boolean,
    val allowsCopy: Boolean,
    val allowsAnnotate: Boolean,
    val allowsFillForms: Boolean,
    val allowsAssemble: Boolean,
    val attachments: List<PdfEmbeddedAttachment>,
    val sha256Short: String,
    val firstPageSizeLabel: String
)

data class UserPageBookmark(
    val name: String,
    val pageIndex: Int
)

/**
 * Per-document reader bookmarks kept privately on device using atomic temp-file replacement,
 * inspired by pdfcraft-android's UserBookmarks.kt and storytold/pdfcraft's atomic saves.
 */
class UserBookmarksStore(private val storageFile: File) {
    private val lock = Any()
    private val byDoc = mutableStateMapOf<String, List<UserPageBookmark>>()

    init {
        runCatching {
            if (storageFile.isFile) {
                val root = JSONObject(storageFile.readText())
                for (key in root.keys()) {
                    val arr = root.getJSONArray(key)
                    byDoc[key] = (0 until arr.length()).mapNotNull { i ->
                        arr.optJSONObject(i)?.let { obj ->
                            val pageIdx = obj.optInt("page", 0).coerceAtLeast(0)
                            val name = obj.optString("name", "Page ${pageIdx + 1}").ifBlank { "Page ${pageIdx + 1}" }
                            UserPageBookmark(name = name, pageIndex = pageIdx)
                        }
                    }
                }
            }
        }
    }

    fun listFor(docKey: String): List<UserPageBookmark> =
        byDoc[docKey].orEmpty().sortedBy { it.pageIndex }

    fun isBookmarked(docKey: String, pageIndex: Int): Boolean =
        byDoc[docKey].orEmpty().any { it.pageIndex == pageIndex }

    fun toggle(docKey: String, pageIndex: Int, defaultName: String = "Page ${pageIndex + 1}"): Boolean =
        synchronized(lock) {
            val current = byDoc[docKey].orEmpty()
            val existing = current.firstOrNull { it.pageIndex == pageIndex }
            if (existing != null) {
                byDoc[docKey] = current - existing
                persist()
                false
            } else {
                byDoc[docKey] = current + UserPageBookmark(defaultName, pageIndex)
                persist()
                true
            }
        }

    fun rename(docKey: String, bookmark: UserPageBookmark, newName: String) = synchronized(lock) {
        val clean = newName.trim().ifBlank { bookmark.name }
        byDoc[docKey] = byDoc[docKey].orEmpty().map { if (it == bookmark) it.copy(name = clean) else it }
        persist()
    }

    fun remove(docKey: String, bookmark: UserPageBookmark) = synchronized(lock) {
        byDoc[docKey] = byDoc[docKey].orEmpty() - bookmark
        persist()
    }

    private fun persist() {
        val root = JSONObject()
        for ((key, items) in byDoc) {
            if (items.isEmpty()) continue
            val arr = JSONArray()
            items.forEach { b ->
                arr.put(JSONObject().put("name", b.name).put("page", b.pageIndex))
            }
            root.put(key, arr)
        }
        runCatching {
            val payload = root.toString().toByteArray(Charsets.UTF_8)
            if (PdfMonkCoreBridge.atomicWriteBytes(storageFile.absolutePath, payload)) {
                return
            }
            storageFile.parentFile?.mkdirs()
            val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tmp.writeBytes(payload)
            if (!tmp.renameTo(storageFile)) {
                tmp.copyTo(storageFile, overwrite = true)
                tmp.delete()
            }
        }
    }
}

object PdfDocumentInspector {

    /**
     * Atomically replaces [target] with [temp] in the same directory so a crash mid-write
     * never corrupts the user's PDF (inspired by storytold/pdfcraft's atomic saves).
     */
    fun atomicReplaceFile(temp: File, target: File) {
        val parent = target.parentFile
        val sameDir = temp.parentFile?.canonicalPath == parent?.canonicalPath
        val staged = if (sameDir) {
            temp
        } else {
            File(parent, "${target.name}.atomic_${System.nanoTime()}").also {
                temp.copyTo(it, overwrite = true)
                temp.delete()
            }
        }
        if (!staged.renameTo(target)) {
            staged.copyTo(target, overwrite = true)
            staged.delete()
        }
    }

    /**
     * Extracts document outline entries (title + 0-based page index), preferring pure Rust `extractOutlineNativeJson`.
     */
    suspend fun readOutline(file: File): List<UserPageBookmark> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyList()
        PdfMonkCoreBridge.extractOutlineNativeJson(file.absolutePath)?.let { json ->
            val parsed = runCatching {
                val arr = JSONArray(json)
                List(arr.length()) { i ->
                    val obj = arr.getJSONObject(i)
                    UserPageBookmark(
                        name = obj.optString("title", "Section ${i + 1}").ifBlank { "Section ${i + 1}" },
                        pageIndex = obj.optInt("page_index", 0).coerceAtLeast(0)
                    )
                }
            }.getOrNull()
            if (parsed != null) return@withContext parsed
        }
        runCatching {
            PDDocument.load(file).use { doc ->
                val out = mutableListOf<UserPageBookmark>()
                var item = doc.documentCatalog.documentOutline?.firstChild
                while (item != null) {
                    val pageIdx = runCatching {
                        val page = item.findDestinationPage(doc)
                        if (page != null) doc.pages.indexOf(page).coerceAtLeast(0) else 0
                    }.getOrDefault(0)
                    out.add(UserPageBookmark(name = item.title?.ifBlank { "Section" } ?: "Section", pageIndex = pageIdx))
                    item = item.nextSibling
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Inspects rich document properties, access permissions, embedded attachments, tags,
     * outline presence, form counts, and SHA-256 fingerprint — mirroring pdfcraft-android's DocumentInfo.
     * Prefers Rust `inspectPdfBytesJson` for SHA-256, structural flags, and Info metadata when available.
     */
    suspend fun inspectDetails(file: File): PdfDocumentDetails? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        runCatching {
            val rustJson = if (PdfMonkCoreBridge.isNativeRustAvailable && file.length() in 1..64_000_000L) {
                runCatching {
                    PdfMonkCoreBridge.inspectPdfBytesJson(file.readBytes())?.let { JSONObject(it) }
                }.getOrNull()
            } else null
            val shaShort = rustJson?.optString("contentSha256")?.takeIf { it.isNotBlank() }?.take(12)
                ?: computeSha256Prefix(file)
            PDDocument.load(file).use { doc ->
                val info = doc.documentInformation
                val perm = doc.currentAccessPermission
                val catalog = doc.documentCatalog
                val acro = catalog.acroForm
                var fieldCount = 0
                var signedCount = 0
                if (acro != null) {
                    for (f in acro.fieldTree) {
                        fieldCount++
                        if (f is PDSignatureField && runCatching { f.signature != null }.getOrDefault(false)) {
                            signedCount++
                        }
                    }
                }
                val attachments = collectEmbeddedAttachments(doc)
                val firstPageLabel = if (doc.numberOfPages > 0) {
                    val box = doc.getPage(0).cropBox ?: doc.getPage(0).mediaBox
                    val mmW = (box.width * 25.4f / 72f).toInt()
                    val mmH = (box.height * 25.4f / 72f).toInt()
                    "${mmW} × ${mmH} mm"
                } else ""

                PdfDocumentDetails(
                    fileName = file.name,
                    fileSizeBytes = file.length(),
                    pageCount = rustJson?.optInt("pageCount", doc.numberOfPages) ?: doc.numberOfPages,
                    pdfVersion = "PDF ${rustJson?.optString("pdfVersion")?.ifBlank { doc.version.toString() } ?: doc.version}",
                    title = rustJson?.optString("title")?.ifBlank { info?.title.orEmpty() } ?: info?.title.orEmpty(),
                    author = rustJson?.optString("author")?.ifBlank { info?.author.orEmpty() } ?: info?.author.orEmpty(),
                    subject = rustJson?.optString("subject")?.ifBlank { info?.subject.orEmpty() } ?: info?.subject.orEmpty(),
                    keywords = rustJson?.optString("keywords")?.ifBlank { info?.keywords.orEmpty() } ?: info?.keywords.orEmpty(),
                    creator = rustJson?.optString("creator")?.ifBlank { info?.creator.orEmpty() } ?: info?.creator.orEmpty(),
                    producer = rustJson?.optString("producer")?.ifBlank { info?.producer.orEmpty() } ?: info?.producer.orEmpty(),
                    creationDate = formatPdfCalendar(info?.creationDate),
                    modDate = formatPdfCalendar(info?.modificationDate),
                    isEncrypted = rustJson?.optBoolean("isEncrypted", doc.isEncrypted) ?: doc.isEncrypted,
                    isTagged = rustJson?.optBoolean("isTagged") ?: runCatching { catalog.markInfo?.isMarked == true }.getOrDefault(false),
                    hasOutline = rustJson?.optBoolean("hasOutline") ?: (catalog.documentOutline?.firstChild != null),
                    formFieldCount = maxOf(fieldCount, rustJson?.optInt("formFieldCount", 0) ?: 0),
                    signedCount = signedCount,
                    allowsPrint = perm?.canPrint() ?: true,
                    allowsCopy = perm?.canExtractContent() ?: true,
                    allowsAnnotate = perm?.canModifyAnnotations() ?: true,
                    allowsFillForms = perm?.canFillInForm() ?: true,
                    allowsAssemble = perm?.canAssembleDocument() ?: true,
                    attachments = attachments,
                    sha256Short = shaShort,
                    firstPageSizeLabel = firstPageLabel
                )
            }
        }.getOrNull()
    }

    /**
     * Resolves display labels from the PDF's `/PageLabels` dictionary when available,
     * falling back to 1-based page numbers.
     */
    suspend fun readPageLabels(file: File, pageCount: Int): List<String> = withContext(Dispatchers.IO) {
        val fallback = (1..pageCount.coerceAtLeast(1)).map { it.toString() }
        if (!file.exists() || pageCount <= 0) return@withContext fallback
        runCatching {
            PDDocument.load(file).use { doc ->
                val labels = doc.documentCatalog.pageLabels?.labelsByPageIndices ?: return@use fallback
                (0 until doc.numberOfPages).map { idx ->
                    labels.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: (idx + 1).toString()
                }
            }
        }.getOrDefault(fallback)
    }

    /**
     * Extracts a named embedded attachment from the PDF to [outputDir] for viewing or sharing offline.
     */
    suspend fun extractAttachment(
        sourceFile: File,
        attachmentName: String,
        outputDir: File
    ): File? = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext null
        runCatching {
            PDDocument.load(sourceFile).use { doc ->
                val efTree = doc.documentCatalog.names?.embeddedFiles ?: return@use null
                val namesMap = collectEfMap(efTree.names, efTree.kids)
                val spec = namesMap[attachmentName] ?: return@use null
                val ef = spec.embeddedFile ?: spec.embeddedFileUnicode ?: return@use null
                val safeName = attachmentName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "attachment.bin" }
                outputDir.mkdirs()
                val outFile = File(outputDir, safeName)
                ef.createInputStream().use { ins ->
                    FileOutputStream(outFile).use { fos -> ins.copyTo(fos) }
                }
                outFile
            }
        }.getOrNull()
    }

    private fun collectEmbeddedAttachments(doc: PDDocument): List<PdfEmbeddedAttachment> {
        return runCatching {
            val efTree = doc.documentCatalog.names?.embeddedFiles ?: return@runCatching emptyList()
            val namesMap = collectEfMap(efTree.names, efTree.kids)
            namesMap.map { (name, spec) ->
                val ef = spec.embeddedFile ?: spec.embeddedFileUnicode
                PdfEmbeddedAttachment(
                    name = spec.filename.takeIf { !it.isNullOrBlank() } ?: name,
                    description = spec.fileDescription.orEmpty(),
                    sizeBytes = ef?.size?.toLong()?.coerceAtLeast(0L) ?: 0L
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun collectEfMap(
        names: Map<String, PDComplexFileSpecification>?,
        kids: List<com.tom_roush.pdfbox.pdmodel.common.PDNameTreeNode<PDComplexFileSpecification>>?
    ): Map<String, PDComplexFileSpecification> {
        val out = linkedMapOf<String, PDComplexFileSpecification>()
        names?.let { out.putAll(it) }
        kids?.forEach { kid ->
            out.putAll(collectEfMap(runCatching { kid.names }.getOrNull(), runCatching { kid.kids }.getOrNull()))
        }
        return out
    }

    private fun formatPdfCalendar(cal: java.util.Calendar?): String {
        if (cal == null) return ""
        return runCatching {
            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(cal.time)
        }.getOrDefault("")
    }

    private fun computeSha256Prefix(file: File): String = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { ins ->
            val buf = ByteArray(16 * 1024)
            var n: Int
            while (ins.read(buf).also { n = it } > 0) {
                md.update(buf, 0, n)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }.take(16)
    }.getOrDefault("")
}
