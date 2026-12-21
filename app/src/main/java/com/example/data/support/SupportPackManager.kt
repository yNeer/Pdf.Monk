package com.example.data.support

import android.content.Context
import com.example.pdf.DocBlock
import com.example.pdf.DocumentFormatConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

enum class PackInstallState {
    NOT_INSTALLED,
    DOWNLOADING,
    INSTALLED,
    ERROR
}

data class SupportPackItem(
    val id: String,
    val title: String,
    val license: String,
    val sourceRepo: String,
    val description: String,
    val remoteUrls: List<Pair<String, String>>,
    val targetSubdir: String,
    val state: PackInstallState = PackInstallState.NOT_INSTALLED,
    val progress: Float = 0f,
    val installedSizeBytes: Long = 0L,
    val statusNote: String = "Ready for 1-click install"
)

class SupportPackManager(private val context: Context) {

    private val rootDir = File(context.filesDir, "support_packs").apply { mkdirs() }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    fun getInitialCatalog(): List<SupportPackItem> {
        val base = listOf(
            SupportPackItem(
                id = "unicode_fonts",
                title = "Open Unicode & Code Font Pack",
                license = "SIL OFL 1.1 / MIT-Compatible",
                sourceRepo = "github.com/JetBrains/JetBrainsMono",
                description = "Downloads JetBrainsMono-Regular.ttf & Bold.ttf for crisp code/table PDF rendering.",
                remoteUrls = listOf(
                    "JetBrainsMono-Regular.ttf" to "https://raw.githubusercontent.com/JetBrains/JetBrainsMono/master/fonts/ttf/JetBrainsMono-Regular.ttf",
                    "JetBrainsMono-Bold.ttf" to "https://raw.githubusercontent.com/JetBrains/JetBrainsMono/master/fonts/ttf/JetBrainsMono-Bold.ttf"
                ),
                targetSubdir = "fonts"
            ),
            SupportPackItem(
                id = "sample_pdfs",
                title = "Open Sample PDFs & Test Suite",
                license = "Apache-2.0 / MIT",
                sourceRepo = "github.com/mozilla/pdf.js",
                description = "Downloads real multi-page reference PDFs + generates local DOCX/MD/CSV test files.",
                remoteUrls = listOf(
                    "tracemonkey.pdf" to "https://raw.githubusercontent.com/mozilla/pdf.js/master/test/pdfs/tracemonkey.pdf",
                    "basicapi.pdf" to "https://raw.githubusercontent.com/mozilla/pdf.js/master/test/pdfs/basicapi.pdf"
                ),
                targetSubdir = "samples"
            ),
            SupportPackItem(
                id = "templates_stamps",
                title = "Document Templates & Stamp Pack",
                license = "MIT License",
                sourceRepo = "PDF Monk Local MIT Bundle",
                description = "Installs Invoice, Resume, Contract & Meeting Notes Markdown templates + stamp presets.",
                remoteUrls = emptyList(),
                targetSubdir = "templates"
            ),
            SupportPackItem(
                id = "oss_manual",
                title = "MIT / Open-Source Licenses & Guide",
                license = "MIT / Apache-2.0",
                sourceRepo = "PdfBox-Android / ZXing / ML Kit",
                description = "Generates complete offline license notices and PDF Monk pocket reference manual.",
                remoteUrls = emptyList(),
                targetSubdir = "docs"
            )
        )
        return base.map { refreshState(it) }
    }

    fun getInstalledMonoFontFile(): File? {
        val f = File(rootDir, "fonts/JetBrainsMono-Regular.ttf")
        return if (f.exists() && f.length() > 10_000L) f else null
    }

    fun getTemplatesList(): List<Pair<String, String>> {
        val dir = File(rootDir, "templates")
        if (!dir.exists()) return defaultBuiltinTemplates()
        val files = dir.listFiles()?.filter { it.extension == "md" }?.sortedBy { it.name }.orEmpty()
        return if (files.isEmpty()) defaultBuiltinTemplates() else files.map {
            it.nameWithoutExtension.replace('_', ' ') to it.readText()
        }
    }

    fun refreshState(item: SupportPackItem): SupportPackItem {
        val dir = File(rootDir, item.targetSubdir)
        val files = dir.listFiles()?.filter { it.isFile && it.length() > 0L }.orEmpty()
        val totalSize = files.sumOf { it.length() }
        return if (files.isNotEmpty() && totalSize > 100L) {
            item.copy(
                state = PackInstallState.INSTALLED,
                progress = 1f,
                installedSizeBytes = totalSize,
                statusNote = "${files.size} support file(s) ready offline"
            )
        } else {
            item.copy(
                state = PackInstallState.NOT_INSTALLED,
                progress = 0f,
                installedSizeBytes = 0L,
                statusNote = "Ready for 1-click install"
            )
        }
    }

    suspend fun installPack(
        item: SupportPackItem,
        onProgress: (Float) -> Unit
    ): SupportPackItem = withContext(Dispatchers.IO) {
        val dir = File(rootDir, item.targetSubdir).apply { mkdirs() }
        try {
            if (item.remoteUrls.isNotEmpty()) {
                item.remoteUrls.forEachIndexed { idx, (fileName, url) ->
                    val dest = File(dir, fileName)
                    downloadFile(url, dest) { filePct ->
                        val overall = (idx + filePct) / item.remoteUrls.size
                        onProgress(overall)
                    }
                }
            }

            // Generate local companion support files per pack
            when (item.id) {
                "templates_stamps" -> installLocalTemplates(dir, onProgress)
                "oss_manual" -> installLocalDocs(dir, onProgress)
                "sample_pdfs" -> installLocalSampleSourceFiles(dir)
            }

            refreshState(item)
        } catch (e: Exception) {
            // Clean partial files if failed
            item.copy(
                state = PackInstallState.ERROR,
                progress = 0f,
                statusNote = e.message ?: "Download failed. Check internet or retry."
            )
        }
    }

    suspend fun removePack(item: SupportPackItem): SupportPackItem = withContext(Dispatchers.IO) {
        val dir = File(rootDir, item.targetSubdir)
        dir.deleteRecursively()
        refreshState(item)
    }

    private fun downloadFile(url: String, dest: File, onProgress: (Float) -> Unit) {
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} fetching ${dest.name}")
            val body = resp.body ?: throw IllegalStateException("Empty response body")
            val total = body.contentLength()
            body.byteStream().use { input ->
                FileOutputStream(dest).use { out ->
                    val buf = ByteArray(8192)
                    var read: Int
                    var downloaded = 0L
                    while (input.read(buf).also { read = it } != -1) {
                        out.write(buf, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            if (dest.length() == 0L) throw IllegalStateException("Downloaded empty file ${dest.name}")
            onProgress(1f)
        }
    }

    private fun installLocalTemplates(dir: File, onProgress: (Float) -> Unit) {
        defaultBuiltinTemplates().forEachIndexed { idx, (name, body) ->
            val fileName = name.replace(' ', '_') + ".md"
            File(dir, fileName).writeText(body)
            onProgress((idx + 1).toFloat() / 4f)
        }
    }

    private fun installLocalSampleSourceFiles(dir: File) {
        File(dir, "sample_notes.md").writeText(
            """
            # PDF Monk Markdown Sample
            
            Convert this offline Markdown document to a styled PDF in one tap.
            
            - Fast local rendering
            - Zero cloud dependency
            - Clean orange typography
            """.trimIndent()
        )
        File(dir, "sample_budget.csv").writeText(
            "Category,Owner,Allocated,Status\nDesign,Studio,12000,Complete\nPDF Core,Offline Engine,0,Open Source\n"
        )
    }

    private fun installLocalDocs(dir: File, onProgress: (Float) -> Unit) {
        val licenseText = """
            PDF MONK — OPEN SOURCE & OFFLINE COMPLIANCE NOTICE
            
            1. PdfBox-Android (Apache License 2.0) - github.com/TomRoush/PdfBox-Android
            2. ZXing Core (Apache License 2.0) - github.com/zxing/zxing
            3. JetBrains Mono (SIL OFL 1.1) - github.com/JetBrains/JetBrainsMono
            4. Mozilla PDF.js Samples (Apache License 2.0) - github.com/mozilla/pdf.js
            5. AndroidX Jetpack, Compose, Room & DataStore (Apache License 2.0)
            
            All PDF processing executes 100% locally on device.
        """.trimIndent()
        File(dir, "OPEN_SOURCE_LICENSES.txt").writeText(licenseText)
        onProgress(0.5f)

        val guidePdf = File(dir, "PDF_Monk_Pocket_Manual.pdf")
        DocumentFormatConverter.renderBlocksToPdf(
            blocks = listOf(
                DocBlock.Heading("PDF Monk Offline Pocket Manual", 1),
                DocBlock.Paragraph("Complete reference for offline PDF creation, editing, security, and document conversion."),
                DocBlock.Divider,
                DocBlock.Heading("Open-Source Stack", 2),
                DocBlock.Bullet("PdfBox-Android: Merge, split, rotate, watermark, encrypt, metadata"),
                DocBlock.Bullet("Android PdfRenderer: High-DPI rendering, compression & page export"),
                DocBlock.Bullet("ZXing Core: Instant offline QR code stamp generation"),
                DocBlock.Bullet("ML Kit On-Device Text Recognition: Offline OCR extraction")
            ),
            outputPdf = guidePdf,
            title = "PDF Monk Pocket Manual"
        )
        onProgress(1f)
    }

    private fun defaultBuiltinTemplates(): List<Pair<String, String>> = listOf(
        "Invoice Template" to """
            # INVOICE #2026-001
            Date: December 20, 2026
            
            ## Billed To
            Studio Client LLC
            
            ---
            
            ## Line Items
            - Document Architecture & Design: $1,800.00
            - Offline PDF Pipeline Setup: $950.00
            - Total Due: $2,750.00
            
            ---
            Thank you for your business.
        """.trimIndent(),
        "Minimal Resume" to """
            # Alex Rivera
            Senior Mobile Product Designer
            
            ## Experience
            - Designed clean glassmorphic productivity apps for Android & iOS
            - Built offline-first document workflows and vector illustration systems
            
            ## Skills
            - Jetpack Compose, Material 3, Typography, Rapid Prototyping
        """.trimIndent(),
        "Meeting Minutes" to """
            # Weekly Sprint Sync
            
            ## Decisions
            - Keep all document tools 100% offline on device
            - Ship one-click open-source support pack installer
            
            ## Action Items
            - Finalize orange glassmorphic theme
            - Verify AES-128 PDF locking & signature stamps
        """.trimIndent(),
        "NDA Cover Letter" to """
            # Mutual Confidentiality Summary
            
            This summary confirms that shared materials remain strictly private and offline.
            
            - Effective Date: Upon signature
            - Scope: Product blueprints and local test files
        """.trimIndent()
    )
}
