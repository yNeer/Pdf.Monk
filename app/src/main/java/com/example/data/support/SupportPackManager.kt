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
        .connectTimeout(18, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .build()

    fun getTessDataParentDir(): File = rootDir

    fun getTessTrainedDataFile(lang: String = "eng"): File =
        File(File(rootDir, "tessdata").apply { mkdirs() }, "$lang.traineddata")

    suspend fun ensureTesseractLanguageReady(lang: String = "eng"): File = withContext(Dispatchers.IO) {
        val file = getTessTrainedDataFile(lang)
        if (file.exists() && file.length() > 100_000L) {
            return@withContext rootDir
        }
        val url = "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/$lang.traineddata"
        val tmp = File(file.parentFile, "${lang}.traineddata.tmp")
        try {
            downloadFile(url, tmp) {}
            if (file.exists()) file.delete()
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
            rootDir
        } catch (e: Exception) {
            tmp.delete()
            throw IllegalStateException(
                "Tesseract OCR data ($lang.traineddata) is not cached yet. Install the Tesseract OCR Pack in Packs tab while online (${e.message ?: "network unavailable"})."
            )
        }
    }

    fun getInitialCatalog(): List<SupportPackItem> {
        val base = listOf(
            SupportPackItem(
                id = "tesseract_ocr_eng",
                title = "OCR Language: English",
                license = "Apache 2.0",
                sourceRepo = "github.com/tesseract-ocr/tessdata_fast",
                description = "Fast offline English OCR (eng.traineddata, ~4 MB) for searchable PDFs.",
                remoteUrls = listOf(
                    "eng.traineddata" to "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/eng.traineddata"
                ),
                targetSubdir = "tessdata"
            ),
            SupportPackItem(
                id = "tesseract_ocr_hin",
                title = "OCR Language: Hindi (हिन्दी)",
                license = "Apache 2.0",
                sourceRepo = "github.com/tesseract-ocr/tessdata_fast",
                description = "Offline Devanagari/Hindi OCR (hin.traineddata, ~1 MB) for Indian documents.",
                remoteUrls = listOf(
                    "hin.traineddata" to "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/hin.traineddata"
                ),
                targetSubdir = "tessdata"
            ),
            SupportPackItem(
                id = "tesseract_ocr_spa",
                title = "OCR Language: Spanish",
                license = "Apache 2.0",
                sourceRepo = "github.com/tesseract-ocr/tessdata_fast",
                description = "Offline Spanish OCR (spa.traineddata, ~2 MB).",
                remoteUrls = listOf(
                    "spa.traineddata" to "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/spa.traineddata"
                ),
                targetSubdir = "tessdata"
            ),
            SupportPackItem(
                id = "tesseract_ocr_fra",
                title = "OCR Language: French",
                license = "Apache 2.0",
                sourceRepo = "github.com/tesseract-ocr/tessdata_fast",
                description = "Offline French OCR (fra.traineddata, ~1 MB).",
                remoteUrls = listOf(
                    "fra.traineddata" to "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/fra.traineddata"
                ),
                targetSubdir = "tessdata"
            ),
            SupportPackItem(
                id = "tesseract_ocr_deu",
                title = "OCR Language: German",
                license = "Apache 2.0",
                sourceRepo = "github.com/tesseract-ocr/tessdata_fast",
                description = "Offline German OCR (deu.traineddata, ~2 MB).",
                remoteUrls = listOf(
                    "deu.traineddata" to "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/deu.traineddata"
                ),
                targetSubdir = "tessdata"
            ),
            SupportPackItem(
                id = "tesseract_ocr_ara",
                title = "OCR Language: Arabic",
                license = "Apache 2.0",
                sourceRepo = "github.com/tesseract-ocr/tessdata_fast",
                description = "Offline Arabic OCR (ara.traineddata, ~1.4 MB).",
                remoteUrls = listOf(
                    "ara.traineddata" to "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/ara.traineddata"
                ),
                targetSubdir = "tessdata"
            ),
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
                title = "Free-Forever Open-Source Licenses & Guide",
                license = "Apache 2.0 / BSD / MIT",
                sourceRepo = "PDFBox / Tesseract4Android / ZXing",
                description = "Generates complete permissive license notices ($0 SDK fees, zero AGPL/proprietary code) and pocket manual.",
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
        val files = dir.listFiles()?.filter { it.isFile && it.length() > 0L && !it.name.endsWith(".tmp") }.orEmpty()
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
                    val tmp = File(dir, "$fileName.tmp")
                    downloadFile(url, tmp) { filePct ->
                        val overall = (idx + filePct) / item.remoteUrls.size
                        onProgress(overall)
                    }
                    if (dest.exists()) dest.delete()
                    if (!tmp.renameTo(dest)) {
                        tmp.copyTo(dest, overwrite = true)
                        tmp.delete()
                    }
                }
            }

            when (item.id) {
                "templates_stamps" -> installLocalTemplates(dir, onProgress)
                "oss_manual" -> installLocalDocs(dir, onProgress)
            }

            refreshState(item)
        } catch (e: Exception) {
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

    private fun installLocalDocs(dir: File, onProgress: (Float) -> Unit) {
        val licenseText = """
            PDF MONK — 100% FREE-FOREVER PERMISSIVE OPEN-SOURCE STACK
            Zero proprietary OCR binaries. Zero AGPL/GPL copyleft lock-in. Zero server bills.

            1. PdfBox-Android (Apache License 2.0) - github.com/TomRoush/PdfBox-Android
            2. Tesseract4Android by adaptech-cz (Apache License 2.0) - github.com/adaptech-cz/Tesseract4Android
            3. Tesseract tessdata_fast (Apache License 2.0) - github.com/tesseract-ocr/tessdata_fast
            4. ZXing Core (Apache License 2.0) - github.com/zxing/zxing
            5. JetBrains Mono (SIL OFL 1.1) - github.com/JetBrains/JetBrainsMono
            6. AndroidX Compose, Room + FTS, WorkManager, CameraX, Biometric & Input MotionPrediction (Apache License 2.0)
            7. Android PdfRenderer, SAF, & PrintDocumentAdapter (AOSP Apache 2.0)

            All PDF & OCR processing executes 100% locally on device.
        """.trimIndent()
        File(dir, "OPEN_SOURCE_LICENSES.txt").writeText(licenseText)
        onProgress(0.5f)

        val guidePdf = File(dir, "PDF_Monk_Pocket_Manual.pdf")
        DocumentFormatConverter.renderBlocksToPdf(
            blocks = listOf(
                DocBlock.Heading("PDF Monk Offline Pocket Manual", 1),
                DocBlock.Paragraph("Complete reference for offline PDF creation, editing, security, and permissive open-source OCR."),
                DocBlock.Divider,
                DocBlock.Heading("100% Free-Forever Permissive Stack", 2),
                DocBlock.Bullet("PdfBox-Android (Apache 2.0): Merge, split, rotate, watermark, encrypt, forms & 3 Tr OCR layers"),
                DocBlock.Bullet("Tesseract4Android (Apache 2.0): Local multi-language OCR with on-demand tessdata_fast packs"),
                DocBlock.Bullet("Android PdfRenderer + PrintDocumentAdapter: Sharp page previews and raw vector printing"),
                DocBlock.Bullet("ZXing Core (Apache 2.0): Instant offline QR code and UPI stamp generation"),
                DocBlock.Bullet("Room + FTS + WorkManager (Apache 2.0): Full-text local search, reading state & reliable batch jobs")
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
