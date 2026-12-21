package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MonkDatabase
import com.example.data.local.MonkPreferences
import com.example.data.local.PagePreset
import com.example.data.local.UserPreferences
import com.example.data.local.VaultEntity
import com.example.data.repository.PdfVaultRepository
import com.example.data.support.PackInstallState
import com.example.data.support.SupportPackItem
import com.example.data.support.SupportPackManager
import com.example.mcp.McpBindMode
import com.example.mcp.McpClientResponse
import com.example.mcp.McpLogEntry
import com.example.mcp.McpServerState
import com.example.mcp.MonkMcpClient
import com.example.mcp.MonkMcpJsonRpc
import com.example.mcp.MonkMcpLocalServer
import com.example.pdf.DoodleStroke
import com.example.pdf.DocumentFormatConverter
import com.example.pdf.DocumentStudioEngine
import com.example.pdf.PageNumberPosition
import com.example.pdf.PdfComparisonResult
import com.example.pdf.PdfMetadataInfo
import com.example.pdf.PdfMonkEngine
import com.example.pdf.ScanFilterMode
import com.example.pdf.StudioElement
import com.example.pdf.StudioPageSize
import com.example.pdf.StudioPaperStyle
import com.example.ui.components.formatBytes
import com.example.ui.theme.ThemeMode
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class ToolUiFeedback(
    val busy: Boolean = false,
    val label: String = "",
    val progress: Float = 0f,
    val resultDoc: VaultEntity? = null,
    val resultFile: File? = null,
    val resultMimeType: String = "application/pdf",
    val summaryText: String? = null,
    val comparison: PdfComparisonResult? = null,
    val metadata: PdfMetadataInfo? = null,
    val error: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = MonkDatabase.getInstance(application)
    val prefs = MonkPreferences(application)
    val engine = PdfMonkEngine(application)
    val repository = PdfVaultRepository(application, db.vaultDao(), engine)
    val supportPackManager = SupportPackManager(application)

    val documents: StateFlow<List<VaultEntity>> = repository.allDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPreferences: StateFlow<UserPreferences> = prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val appFolders: StateFlow<List<String>> = combine(documents, userPreferences) { docs, p ->
        val ordered = LinkedHashSet<String>()
        ordered.addAll(PdfVaultRepository.BUILTIN_FOLDERS)
        p.customFolders.sorted().forEach { ordered.add(it) }
        docs.map { it.folderName }.sorted().forEach { if (it.isNotBlank()) ordered.add(it) }
        ordered.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PdfVaultRepository.BUILTIN_FOLDERS)

    private val _supportPacks = MutableStateFlow(supportPackManager.getInitialCatalog())
    val supportPacks: StateFlow<List<SupportPackItem>> = _supportPacks.asStateFlow()

    private val _downloadingAllPacks = MutableStateFlow(false)
    val downloadingAllPacks: StateFlow<Boolean> = _downloadingAllPacks.asStateFlow()

    private val _toolFeedback = MutableStateFlow(ToolUiFeedback())
    val toolFeedback: StateFlow<ToolUiFeedback> = _toolFeedback.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val mcpDispatcher = MonkMcpJsonRpc(repository, engine)
    val mcpServer = MonkMcpLocalServer(mcpDispatcher, viewModelScope)
    val mcpServerState: StateFlow<McpServerState> = mcpServer.state
    val mcpServerLogs: StateFlow<List<McpLogEntry>> = mcpServer.logs

    private val _mcpClientBusy = MutableStateFlow(false)
    val mcpClientBusy: StateFlow<Boolean> = _mcpClientBusy.asStateFlow()

    private val _mcpClientResponse = MutableStateFlow<McpClientResponse?>(null)
    val mcpClientResponse: StateFlow<McpClientResponse?> = _mcpClientResponse.asStateFlow()

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun resetToolFeedback() {
        _toolFeedback.value = ToolUiFeedback()
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setPagePreset(preset: PagePreset) = viewModelScope.launch { prefs.setDefaultPagePreset(preset) }
    fun setCompressionQuality(q: Int) = viewModelScope.launch { prefs.setCompressionQuality(q) }
    fun setReaderNightInvert(enabled: Boolean) = viewModelScope.launch { prefs.setReaderNightInvert(enabled) }

    fun importPdf(
        uri: Uri,
        folderName: String = "General",
        onImported: (VaultEntity) -> Unit = {}
    ) = viewModelScope.launch {
        runCatching {
            repository.importPdfFromUri(uri, folderName = folderName)
        }.onSuccess { doc ->
            _snackbarMessage.value = "Saved ${doc.fileName} to ${doc.folderName}"
            onImported(doc)
        }.onFailure {
            _snackbarMessage.value = it.message ?: "Failed to import PDF"
        }
    }

    fun createAppFolder(folderName: String) = viewModelScope.launch {
        val clean = repository.normalizeFolderName(folderName)
        repository.resolveFolderDir(clean)
        prefs.addCustomFolder(clean)
        _snackbarMessage.value = "Created app folder \"$clean\""
    }

    fun moveDocumentToAppFolder(doc: VaultEntity, folderName: String) = viewModelScope.launch {
        runCatching {
            val norm = repository.normalizeFolderName(folderName)
            prefs.addCustomFolder(norm)
            repository.moveToAppFolder(doc, norm)
        }.onSuccess { updated ->
            if (_toolFeedback.value.resultDoc?.id == updated.id) {
                _toolFeedback.update { it.copy(resultDoc = updated, resultFile = File(updated.filePath)) }
            }
            _snackbarMessage.value = "Moved ${updated.fileName} to ${updated.folderName}"
        }.onFailure {
            _snackbarMessage.value = it.message ?: "Could not move to folder"
        }
    }

    fun saveCopyToAppFolder(doc: VaultEntity, folderName: String) = viewModelScope.launch {
        runCatching {
            val norm = repository.normalizeFolderName(folderName)
            prefs.addCustomFolder(norm)
            repository.saveCopyToAppFolder(doc, norm)
        }.onSuccess { saved ->
            _snackbarMessage.value = "Saved in App Folder: ${saved.folderName}"
        }.onFailure {
            _snackbarMessage.value = it.message ?: "Could not save in app folder"
        }
    }

    fun toggleFavorite(doc: VaultEntity) = viewModelScope.launch {
        repository.toggleFavorite(doc)
    }

    fun renameDocument(doc: VaultEntity, newName: String) = viewModelScope.launch {
        val ok = repository.renameDocument(doc, newName)
        _snackbarMessage.value = if (ok) "Renamed document" else "Could not rename file"
    }

    fun deleteDocument(doc: VaultEntity) = viewModelScope.launch {
        repository.deleteDocument(doc)
        _snackbarMessage.value = "Removed ${doc.fileName}"
    }

    fun saveToDownloads(file: File, mimeType: String = "application/pdf") = viewModelScope.launch {
        runCatching {
            repository.saveToDownloads(file, mimeType)
        }.onSuccess {
            _snackbarMessage.value = it
        }.onFailure {
            _snackbarMessage.value = it.message ?: "Export failed"
        }
    }

    fun downloadAllSupportPacks() = viewModelScope.launch {
        if (_downloadingAllPacks.value) return@launch
        _downloadingAllPacks.value = true
        val current = _supportPacks.value
        for (pack in current) {
            if (pack.state != PackInstallState.INSTALLED) {
                installPackInternal(pack.id)
            }
        }
        _downloadingAllPacks.value = false
        _snackbarMessage.value = "One-Click Support Packs setup finished"
    }

    fun installSinglePack(packId: String) = viewModelScope.launch {
        installPackInternal(packId)
    }

    private suspend fun installPackInternal(packId: String) {
        _supportPacks.update { list ->
            list.map {
                if (it.id == packId) it.copy(state = PackInstallState.DOWNLOADING, progress = 0.05f, statusNote = "Installing...")
                else it
            }
        }
        val target = _supportPacks.value.firstOrNull { it.id == packId } ?: return
        val result = supportPackManager.installPack(target) { prog ->
            _supportPacks.update { list ->
                list.map { if (it.id == packId) it.copy(progress = prog) else it }
            }
        }
        _supportPacks.update { list ->
            list.map { if (it.id == packId) result else it }
        }
    }

    fun removeSinglePack(packId: String) = viewModelScope.launch {
        val target = _supportPacks.value.firstOrNull { it.id == packId } ?: return@launch
        val updated = supportPackManager.removePack(target)
        _supportPacks.update { list -> list.map { if (it.id == packId) updated else it } }
        _snackbarMessage.value = "Cleared ${target.title}"
    }

    // --- PDF TOOL OPERATIONS ---

    fun runMerge(docs: List<VaultEntity>, outputName: String) = viewModelScope.launch {
        runToolJob("Merging ${docs.size} PDFs...") {
            val outFile = repository.createVaultFile(outputName.ifBlank { "Merged_Monk" })
            val files = docs.map { File(it.filePath) }
            val pages = engine.mergePdfs(files, outFile) { p -> updateProgress(p) }
            val saved = repository.registerOutputPdf(outFile, "Merged")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Merged ${docs.size} files into $pages pages (${formatBytes(outFile.length())})."
            )
        }
    }

    fun runSplit(doc: VaultEntity, splitByRanges: Boolean, rangeSpec: String, everyN: Int) = viewModelScope.launch {
        runToolJob("Splitting ${doc.fileName}...") {
            val src = File(doc.filePath)
            val base = doc.fileName.substringBeforeLast('.')
            val created = if (splitByRanges) {
                engine.splitByRanges(src, rangeSpec, repository.vaultDir, base)
            } else {
                engine.splitEveryNPages(src, everyN, repository.vaultDir, base)
            }
            var firstDoc: VaultEntity? = null
            created.forEachIndexed { idx, file ->
                val reg = repository.registerOutputPdf(file, "Split")
                if (idx == 0) firstDoc = reg
            }
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = firstDoc,
                resultFile = created.firstOrNull(),
                summaryText = "Created ${created.size} split PDF(s) in your Vault."
            )
        }
    }

    fun runOrganize(
        doc: VaultEntity,
        transforms: List<PdfMonkEngine.PageTransform>,
        outputName: String
    ) = viewModelScope.launch {
        runToolJob("Rebuilding pages...") {
            val outFile = repository.createVaultFile(outputName.ifBlank { "${doc.fileName.substringBeforeLast('.')}_edited" })
            val pages = engine.organizePages(File(doc.filePath), transforms, outFile)
            val saved = repository.registerOutputPdf(outFile, "Organized")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Saved reorganized PDF with $pages pages."
            )
        }
    }

    fun runImagesToPdf(
        uris: List<Uri>,
        outputName: String,
        preset: PagePreset,
        filterMode: ScanFilterMode,
        quality: Int
    ) = viewModelScope.launch {
        runToolJob("Converting ${uris.size} image(s)...") {
            val outFile = repository.createVaultFile(outputName.ifBlank { "Scan_Document" })
            val rect = when (preset) {
                PagePreset.A4 -> PDRectangle.A4
                PagePreset.LETTER -> PDRectangle.LETTER
                PagePreset.FIT -> null
            }
            val pages = engine.imagesToPdf(uris, outFile, rect, filterMode, quality) { p -> updateProgress(p) }
            val saved = repository.registerOutputPdf(outFile, "Converted")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Created $pages-page PDF (${filterMode.label}, ${formatBytes(outFile.length())})."
            )
        }
    }

    fun runDocToPdf(uri: Uri, outputName: String, preset: PagePreset) = viewModelScope.launch {
        runToolJob("Parsing & converting document...") {
            val (origName, bytes) = repository.readUriBytes(uri)
            val blocks = DocumentFormatConverter.parseToBlocks(bytes, origName)
            val base = outputName.ifBlank { origName.substringBeforeLast('.') }
            val outFile = repository.createVaultFile(base)
            val rect = if (preset == PagePreset.LETTER) PDRectangle.LETTER else PDRectangle.A4
            val customFont = supportPackManager.getInstalledMonoFontFile()
            val pages = DocumentFormatConverter.renderBlocksToPdf(blocks, outFile, base, rect, customFont)
            val saved = repository.registerOutputPdf(outFile, "Converted")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Converted $origName into $pages-page PDF (${formatBytes(outFile.length())})."
            )
        }
    }

    fun runCreateMarkdownPdf(title: String, markdownBody: String, preset: PagePreset) = viewModelScope.launch {
        runToolJob("Generating styled PDF...") {
            val cleanTitle = title.ifBlank { "Monk_Document" }
            val blocks = DocumentFormatConverter.parseToBlocks(markdownBody.toByteArray(Charsets.UTF_8), "$cleanTitle.md")
            val outFile = repository.createVaultFile(cleanTitle)
            val rect = if (preset == PagePreset.LETTER) PDRectangle.LETTER else PDRectangle.A4
            val customFont = supportPackManager.getInstalledMonoFontFile()
            val pages = DocumentFormatConverter.renderBlocksToPdf(blocks, outFile, cleanTitle, rect, customFont)
            val saved = repository.registerOutputPdf(outFile, "Created")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Authored $pages-page PDF (${formatBytes(outFile.length())})."
            )
        }
    }

    fun runExportStudioPdf(
        elements: List<StudioElement>,
        outputName: String,
        pageSize: StudioPageSize,
        paperStyle: StudioPaperStyle
    ) = viewModelScope.launch {
        runToolJob("Designing PDF page...") {
            val cleanTitle = outputName.ifBlank { "Monk_Letter" }
            val outFile = repository.createVaultFile(cleanTitle)
            val pages = DocumentStudioEngine.renderStudioToPdf(
                elements = elements,
                outputPdf = outFile,
                title = cleanTitle,
                pageSize = pageSize,
                paperStyle = paperStyle
            )
            val saved = repository.registerOutputPdf(outFile, "Designed")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Created $pages-page styled document (${formatBytes(outFile.length())}) in your Vault."
            )
        }
    }

    fun runExportStudioDocx(
        elements: List<StudioElement>,
        outputName: String
    ) = viewModelScope.launch {
        runToolJob("Exporting Word (.docx)...") {
            val cleanTitle = outputName.ifBlank { "Monk_Letter" }
            val text = DocumentStudioEngine.exportElementsToPlainText(elements)
            val outFile = File(repository.exportsDir, "${cleanTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.docx")
            DocumentFormatConverter.exportTextToDocx(text, cleanTitle, outFile)
            _toolFeedback.value = ToolUiFeedback(
                resultFile = outFile,
                resultMimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                summaryText = "Exported ${outFile.name} (${formatBytes(outFile.length())}). Tap Save or Share below."
            )
        }
    }

    fun runPdfToImagesZip(doc: VaultEntity, asPng: Boolean, dpiWidth: Int) = viewModelScope.launch {
        runToolJob("Rendering PDF pages to ${if (asPng) "PNG" else "JPG"}...") {
            val base = doc.fileName.substringBeforeLast('.')
            val zipFile = File(repository.exportsDir, "${base}_images.zip")
            val count = engine.pdfToImagesZip(File(doc.filePath), zipFile, asPng, dpiWidth) { p -> updateProgress(p) }
            _toolFeedback.value = ToolUiFeedback(
                resultFile = zipFile,
                resultMimeType = "application/zip",
                summaryText = "Exported $count page image(s) into ${zipFile.name} (${formatBytes(zipFile.length())}). Tap Save or Share below."
            )
        }
    }

    fun runPdfToDocExport(doc: VaultEntity, formatExt: String) = viewModelScope.launch {
        runToolJob("Extracting & building .$formatExt...") {
            val src = File(doc.filePath)
            val base = doc.fileName.substringBeforeLast('.')
            val text = engine.extractText(src)
            val outFile = File(repository.exportsDir, "$base.$formatExt")
            val mime = when (formatExt) {
                "docx" -> {
                    DocumentFormatConverter.exportTextToDocx(text, base, outFile)
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                }
                "html" -> {
                    outFile.writeText(DocumentFormatConverter.exportTextToHtml(text, base))
                    "text/html"
                }
                "md" -> {
                    outFile.writeText("# $base\n\n$text")
                    "text/markdown"
                }
                else -> {
                    outFile.writeText(text)
                    "text/plain"
                }
            }
            _toolFeedback.value = ToolUiFeedback(
                resultFile = outFile,
                resultMimeType = mime,
                summaryText = "Exported ${outFile.name} (${formatBytes(outFile.length())}). Preview:\n\n${text.take(420)}"
            )
        }
    }

    fun runOcrScan(doc: VaultEntity, alsoCreateTextPdf: Boolean) = viewModelScope.launch {
        runToolJob("Running on-device OCR across ${doc.pageCount} page(s)...") {
            val ocrText = engine.runOfflineOcr(File(doc.filePath)) { p -> updateProgress(p) }
            var created: VaultEntity? = null
            var createdFile: File? = null
            if (alsoCreateTextPdf) {
                val base = "${doc.fileName.substringBeforeLast('.')}_OCR"
                val outFile = repository.createVaultFile(base)
                val blocks = DocumentFormatConverter.parseToBlocks(ocrText.toByteArray(Charsets.UTF_8), "ocr.txt")
                DocumentFormatConverter.renderBlocksToPdf(blocks, outFile, base)
                created = repository.registerOutputPdf(outFile, "OCR")
                createdFile = outFile
            }
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = created,
                resultFile = createdFile,
                summaryText = ocrText.ifBlank { "No text detected." }
            )
        }
    }

    fun runCompress(doc: VaultEntity, qualityPercent: Int, dpiWidth: Int) = viewModelScope.launch {
        runToolJob("Compressing PDF at $qualityPercent% quality...") {
            val src = File(doc.filePath)
            val before = src.length()
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_compressed")
            engine.compressPdf(src, outFile, qualityPercent, dpiWidth) { p -> updateProgress(p) }
            val after = outFile.length()
            val savedPct = if (before > 0) (((before - after).toFloat() / before) * 100f).toInt() else 0
            val saved = repository.registerOutputPdf(outFile, "Compressed")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Original: ${formatBytes(before)} -> Compressed: ${formatBytes(after)} (${if (savedPct >= 0) "$savedPct% smaller" else "repacked"})."
            )
        }
    }

    fun runFlatten(doc: VaultEntity, grayscale: Boolean) = viewModelScope.launch {
        runToolJob(if (grayscale) "Flattening to print grayscale..." else "Flattening PDF layers...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_${if (grayscale) "gray" else "flat"}")
            val pages = engine.flattenAndGrayscalePdf(File(doc.filePath), outFile, grayscale) { p -> updateProgress(p) }
            val saved = repository.registerOutputPdf(outFile, if (grayscale) "Grayscale" else "Flattened")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Flattened $pages page(s) safely (${formatBytes(outFile.length())})."
            )
        }
    }

    fun runProtect(
        doc: VaultEntity,
        userPwd: String,
        ownerPwd: String,
        allowPrint: Boolean,
        allowCopy: Boolean,
        allowModify: Boolean
    ) = viewModelScope.launch {
        runToolJob("Encrypting PDF with AES-128...") {
            require(userPwd.isNotBlank()) { "Enter a password to lock this PDF." }
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_locked")
            engine.encryptPdf(File(doc.filePath), outFile, userPwd, ownerPwd, allowPrint, allowCopy, allowModify)
            val saved = repository.registerOutputPdf(outFile, "Protected", isEncrypted = true)
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Encrypted with AES-128 password lock."
            )
        }
    }

    fun runUnlock(doc: VaultEntity, password: String) = viewModelScope.launch {
        runToolJob("Decrypting PDF...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_unlocked")
            val pages = engine.unlockPdf(File(doc.filePath), outFile, password)
            val saved = repository.registerOutputPdf(outFile, "Unlocked", isEncrypted = false)
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Unlocked $pages-page PDF successfully."
            )
        }
    }

    fun runWatermark(
        doc: VaultEntity,
        text: String,
        opacity: Float,
        angle: Float,
        fontSize: Float
    ) = viewModelScope.launch {
        runToolJob("Applying watermark stamp...") {
            require(text.isNotBlank()) { "Enter watermark text." }
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_watermarked")
            val pages = engine.stampWatermark(File(doc.filePath), outFile, text, opacity, angle, fontSize)
            val saved = repository.registerOutputPdf(outFile, "Watermarked")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Stamped \"$text\" across $pages page(s)."
            )
        }
    }

    fun runPageNumbers(
        doc: VaultEntity,
        headerText: String,
        position: PageNumberPosition
    ) = viewModelScope.launch {
        runToolJob("Stamping page numbers...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_numbered")
            val pages = engine.stampPageNumbers(File(doc.filePath), outFile, headerText, position)
            val saved = repository.registerOutputPdf(outFile, "Numbered")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Added page numbers across $pages page(s)."
            )
        }
    }

    fun runSignPdf(
        doc: VaultEntity,
        signatureBitmap: Bitmap,
        pageIndexZeroBased: Int,
        normX: Float,
        normY: Float,
        widthFraction: Float
    ) = viewModelScope.launch {
        runToolJob("Embedding signature on page ${pageIndexZeroBased + 1}...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_signed")
            engine.stampBitmapOnPage(File(doc.filePath), outFile, signatureBitmap, pageIndexZeroBased, normX, normY, widthFraction)
            val saved = repository.registerOutputPdf(outFile, "Signed")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Handwritten signature stamped on page ${pageIndexZeroBased + 1}."
            )
        }
    }

    fun runQrStamp(
        doc: VaultEntity,
        qrContent: String,
        pageIndexZeroBased: Int,
        normX: Float,
        normY: Float,
        widthFraction: Float
    ) = viewModelScope.launch {
        runToolJob("Generating & stamping QR code...") {
            require(qrContent.isNotBlank()) { "Enter URL or text for QR code." }
            val qrBmp = engine.generateQrBitmap(qrContent)
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_qr")
            engine.stampBitmapOnPage(File(doc.filePath), outFile, qrBmp, pageIndexZeroBased, normX, normY, widthFraction)
            qrBmp.recycle()
            val saved = repository.registerOutputPdf(outFile, "QR Stamped")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "ZXing QR code stamped on page ${pageIndexZeroBased + 1}."
            )
        }
    }

    fun loadMetadata(doc: VaultEntity) = viewModelScope.launch {
        runCatching { engine.inspectMetadata(File(doc.filePath)) }
            .onSuccess { info ->
                _toolFeedback.value = _toolFeedback.value.copy(metadata = info, error = null)
            }
            .onFailure {
                _toolFeedback.value = _toolFeedback.value.copy(error = it.message ?: "Failed to inspect PDF")
            }
    }

    fun runUpdateMetadata(
        doc: VaultEntity,
        title: String,
        author: String,
        subject: String,
        keywords: String
    ) = viewModelScope.launch {
        runToolJob("Updating PDF metadata...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_meta")
            engine.updateMetadata(File(doc.filePath), outFile, title, author, subject, keywords)
            val saved = repository.registerOutputPdf(outFile, "Metadata")
            val updatedInfo = engine.inspectMetadata(outFile)
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                metadata = updatedInfo,
                summaryText = "Updated PDF metadata tags."
            )
        }
    }

    fun saveDoodlesToPdf(
        doc: VaultEntity,
        strokesByPage: Map<Int, List<DoodleStroke>>,
        saveAsCopy: Boolean,
        onComplete: (VaultEntity?) -> Unit
    ) = viewModelScope.launch {
        runCatching {
            val srcFile = File(doc.filePath)
            if (saveAsCopy) {
                val base = "${doc.fileName.substringBeforeLast('.')}_doodle"
                val outFile = repository.createVaultFile(base)
                engine.burnDoodlesToPdf(srcFile, outFile, strokesByPage)
                val saved = repository.registerOutputPdf(outFile, "Doodled")
                _snackbarMessage.value = "Saved annotated copy: ${saved.fileName}"
                saved
            } else {
                val tmpFile = File(srcFile.parentFile, "${srcFile.nameWithoutExtension}_tmp_doodle.pdf")
                engine.burnDoodlesToPdf(srcFile, tmpFile, strokesByPage)
                tmpFile.copyTo(srcFile, overwrite = true)
                tmpFile.delete()
                val updated = repository.refreshDocumentStats(doc)
                _snackbarMessage.value = "Saved doodle annotations to ${doc.fileName}"
                updated
            }
        }.onSuccess { resultDoc ->
            onComplete(resultDoc)
        }.onFailure { err ->
            _snackbarMessage.value = err.message ?: "Could not save doodles"
            onComplete(null)
        }
    }

    fun runCompare(leftDoc: VaultEntity, rightDoc: VaultEntity) = viewModelScope.launch {
        runToolJob("Comparing PDFs offline...") {
            val diff = engine.comparePdfs(File(leftDoc.filePath), File(rightDoc.filePath))
            _toolFeedback.value = ToolUiFeedback(
                comparison = diff,
                summaryText = "Compared ${diff.leftName} (${diff.leftPages}p) vs ${diff.rightName} (${diff.rightPages}p)."
            )
        }
    }

    private suspend fun runToolJob(label: String, block: suspend () -> Unit) {
        _toolFeedback.value = ToolUiFeedback(busy = true, label = label, progress = 0.08f)
        try {
            block()
        } catch (e: Exception) {
            _toolFeedback.value = ToolUiFeedback(
                busy = false,
                error = e.message ?: "Operation failed"
            )
        }
    }

    private fun updateProgress(p: Float) {
        _toolFeedback.update { it.copy(progress = p.coerceIn(0f, 1f)) }
    }

    // --- ZERO-DEPENDENCY MCP CONNECTOR ---

    fun toggleMcpServer() {
        if (mcpServerState.value.isRunning) {
            mcpServer.stop()
            _snackbarMessage.value = "MCP Connector stopped"
        } else {
            mcpServer.start()
                .onSuccess { st ->
                    _snackbarMessage.value = "MCP Connector live on port ${st.port}"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Failed to start MCP Connector"
                }
        }
    }

    fun updateMcpConfig(port: Int? = null, bindMode: McpBindMode? = null, requireAuth: Boolean? = null) {
        mcpServer.updateConfig(port = port, bindMode = bindMode, requireAuth = requireAuth)
    }

    fun regenerateMcpToken() {
        mcpServer.regenerateToken()
        _snackbarMessage.value = "Generated new Bearer token"
    }

    fun clearMcpLogs() {
        mcpServer.clearLogs()
    }

    fun runMcpSelfTest() = viewModelScope.launch {
        _mcpClientBusy.value = true
        val st = mcpServerState.value
        if (!st.isRunning) {
            val started = mcpServer.start()
            if (started.isFailure) {
                _mcpClientBusy.value = false
                _snackbarMessage.value = "Could not start local MCP server for self-test"
                return@launch
            }
        }
        val active = mcpServerState.value
        val token = if (active.requireAuth) active.authToken else null
        val result = MonkMcpClient.runSelfTest(active.localEndpoint, token)
        _mcpClientResponse.value = result
        _mcpClientBusy.value = false
        _snackbarMessage.value = result.summary
    }

    fun runMcpClientAction(
        endpointUrl: String,
        bearerToken: String,
        action: String,
        toolName: String = "",
        argsJson: String = "{}"
    ) = viewModelScope.launch {
        _mcpClientBusy.value = true
        val token = bearerToken.trim().ifBlank { null }
        val res = when (action) {
            "health" -> MonkMcpClient.checkHealth(endpointUrl)
            "initialize" -> MonkMcpClient.initialize(endpointUrl, token)
            "tools/list" -> MonkMcpClient.listTools(endpointUrl, token)
            "tools/call" -> MonkMcpClient.callTool(endpointUrl, token, toolName, argsJson)
            else -> MonkMcpClient.initialize(endpointUrl, token)
        }
        _mcpClientResponse.value = res
        _mcpClientBusy.value = false
    }

    override fun onCleared() {
        mcpServer.stop()
        super.onCleared()
    }
}
