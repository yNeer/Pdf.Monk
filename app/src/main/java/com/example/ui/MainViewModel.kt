package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.MonkBitmapCache
import com.example.data.local.AnnotationKind
import com.example.data.local.MonkDatabase
import com.example.data.local.MonkPreferences
import com.example.data.local.PagePreset
import com.example.data.local.PdfAnnotationEntity
import com.example.data.local.ReaderStateEntity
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
import com.example.pdf.BookmarkEntrySpec
import com.example.pdf.CollageLayoutMode
import com.example.pdf.DoodleStroke
import com.example.pdf.DocumentFormatConverter
import com.example.pdf.DocumentStudioEngine
import com.example.pdf.ImageMarginMode
import com.example.pdf.ImageOrientationMode
import com.example.pdf.ImageTargetFormat
import com.example.pdf.NewFormFieldSpec
import com.example.pdf.HeaderFooterOptions
import com.example.pdf.PageNumberPosition
import com.example.pdf.FillSignPlacedElement
import com.example.pdf.FormFillUpdates
import com.example.pdf.PdfColorTransformMode
import com.example.pdf.PdfComparisonResult
import com.example.pdf.PdfFormAndFillEngine
import com.example.pdf.PdfFormFieldInfo
import com.example.pdf.PdfFormWidget
import com.example.pdf.PdfMetadataInfo
import com.example.pdf.PdfMonkAdvancedEngine
import com.example.pdf.PdfMonkEngine
import com.example.pdf.PdfOutlineBookmark
import com.example.pdf.PdfTargetSize
import com.example.pdf.PdfToolType
import com.example.pdf.ReaderColorMode
import com.example.pdf.RedactionBoxSpec
import com.example.pdf.ScanFilterMode
import com.example.pdf.SignaturesStore
import com.example.pdf.StudioElement
import com.example.pdf.StudioPageSize
import com.example.pdf.StudioPaperStyle
import com.example.security.FolderSanctuaryHelper
import com.example.security.MonkVaultArchiveManager
import com.example.ui.components.formatBytes
import com.example.ui.theme.ThemeMode
import com.example.work.PdfBatchWorker
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class BatchFolderAction(val label: String) {
    COMPRESS("Compress PDFs"),
    WATERMARK("Watermark PDFs"),
    ENCRYPT("Encrypt AES-128")
}

data class BatchWorkflowProgress(
    val busy: Boolean = false,
    val label: String = "",
    val current: Int = 0,
    val total: Int = 0
)

data class PipelineChainStep(
    val tool: PdfToolType,
    val outputName: String,
    val docId: Long
)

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
    val advancedEngine = PdfMonkAdvancedEngine(application, engine)
    val repository = PdfVaultRepository(application, db.vaultDao(), engine, db.vaultFtsDao())
    val annotationDao = db.annotationDao()
    val readerStateDao = db.readerStateDao()
    val supportPackManager = SupportPackManager(application)

    private val _unlockedFolders = MutableStateFlow<Set<String>>(emptySet())
    val unlockedFolders: StateFlow<Set<String>> = _unlockedFolders.asStateFlow()

    private val _batchProgress = MutableStateFlow(BatchWorkflowProgress())
    val batchProgress: StateFlow<BatchWorkflowProgress> = _batchProgress.asStateFlow()

    private val _pipelineHistory = MutableStateFlow<List<PipelineChainStep>>(emptyList())
    val pipelineHistory: StateFlow<List<PipelineChainStep>> = _pipelineHistory.asStateFlow()

    private val _documentsLoaded = MutableStateFlow(false)
    val documentsLoaded: StateFlow<Boolean> = _documentsLoaded.asStateFlow()

    private val _optimisticFavorites = MutableStateFlow<Map<Long, Boolean>>(emptyMap())
    private val _optimisticHiddenIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _optimisticRenames = MutableStateFlow<Map<Long, String>>(emptyMap())
    private val _optimisticFolders = MutableStateFlow<Map<Long, String>>(emptyMap())

    val documents: StateFlow<List<VaultEntity>> = combine(
        repository.allDocuments,
        _optimisticFavorites,
        _optimisticHiddenIds,
        _optimisticRenames,
        _optimisticFolders
    ) { docs, favs, hidden, renames, folders ->
        _documentsLoaded.value = true
        docs
            .asSequence()
            .filterNot { it.id in hidden }
            .map { doc ->
                val fav = favs[doc.id] ?: doc.isFavorite
                val name = renames[doc.id] ?: doc.fileName
                val folder = folders[doc.id] ?: doc.folderName
                if (fav != doc.isFavorite || name != doc.fileName || folder != doc.folderName) {
                    doc.copy(isFavorite = fav, fileName = name, folderName = folder)
                } else {
                    doc
                }
            }
            .toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    private val _ocrProcessingDocIds = MutableStateFlow<Set<Long>>(emptySet())
    val ocrProcessingDocIds: StateFlow<Set<Long>> = _ocrProcessingDocIds.asStateFlow()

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

    fun recordPipelineChainStep(sourceTool: PdfToolType, doc: VaultEntity) {
        _pipelineHistory.update { current ->
            (current + PipelineChainStep(sourceTool, doc.fileName, doc.id)).takeLast(6)
        }
    }

    fun clearPipelineHistory() {
        _pipelineHistory.value = emptyList()
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setThemeSkin(skin: com.example.ui.theme.ThemeSkin) = viewModelScope.launch { prefs.setThemeSkin(skin) }
    fun setPagePreset(preset: PagePreset) = viewModelScope.launch { prefs.setDefaultPagePreset(preset) }
    fun setCompressionQuality(q: Int) = viewModelScope.launch { prefs.setCompressionQuality(q) }
    fun setReaderNightInvert(enabled: Boolean) = viewModelScope.launch { prefs.setReaderNightInvert(enabled) }
    fun setReaderColorMode(mode: ReaderColorMode) = viewModelScope.launch { prefs.setReaderColorMode(mode) }
    fun setStylusOnlyInk(enabled: Boolean) = viewModelScope.launch { prefs.setStylusOnlyInk(enabled) }
    fun setBiometricUnlockEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setBiometricUnlockEnabled(enabled) }
    fun setIncludeBrandFooter(enabled: Boolean) = viewModelScope.launch { prefs.setIncludeBrandFooter(enabled) }

    suspend fun loadReaderState(doc: VaultEntity): ReaderStateEntity? {
        readerStateDao.getForDoc(doc.id)?.let { return it }
        val sha = runCatching { repository.computeSha256Hex(File(doc.filePath)) }.getOrDefault("")
        return if (sha.isNotBlank()) readerStateDao.getBySha256(sha) else null
    }

    fun saveReaderState(
        doc: VaultEntity,
        page: Int,
        zoom: Float,
        colorMode: ReaderColorMode,
        reflow: Boolean
    ) = viewModelScope.launch {
        val sha = runCatching { repository.computeSha256Hex(File(doc.filePath)) }.getOrDefault("")
        readerStateDao.upsert(
            ReaderStateEntity(
                docId = doc.id,
                contentSha256 = sha,
                lastPage = page.coerceAtLeast(0),
                zoomScale = zoom.coerceIn(1f, 3.6f),
                colorMode = colorMode.name,
                reflowMode = reflow,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun searchVaultWithFullText(query: String): Set<Long> =
        repository.searchVaultFullText(query)

    // --- BIOMETRIC FOLDER SANCTUARY ---

    fun setSanctuaryPin(pin: String) = viewModelScope.launch {
        runCatching {
            val hash = FolderSanctuaryHelper.createSaltedPinHash(pin)
            prefs.setFolderPinHash(hash)
        }.onSuccess {
            _snackbarMessage.value = "Folder Sanctuary PIN saved"
        }.onFailure {
            _snackbarMessage.value = it.message ?: "PIN must be at least 4 digits"
        }
    }

    fun toggleFolderProtected(folderName: String, protect: Boolean) = viewModelScope.launch {
        prefs.setFolderProtected(folderName, protect)
        if (!protect) {
            _unlockedFolders.update { it - folderName }
        } else {
            _unlockedFolders.update { it + folderName }
        }
        _snackbarMessage.value = if (protect) {
            "Locked \"$folderName\" inside Folder Sanctuary"
        } else {
            "Removed Sanctuary lock from \"$folderName\""
        }
    }

    fun markFolderUnlocked(folderName: String) {
        _unlockedFolders.update { it + folderName }
    }

    fun verifyFolderPinAndUnlock(folderName: String, pin: String): Boolean {
        val stored = userPreferences.value.folderPinHash
        val ok = FolderSanctuaryHelper.verifyPin(pin, stored)
        if (ok) {
            _unlockedFolders.update { it + folderName }
            _snackbarMessage.value = "Unlocked \"$folderName\""
        }
        return ok
    }

    fun lockAllSanctuaryFolders() {
        _unlockedFolders.value = emptySet()
        _snackbarMessage.value = "Protected App Folders locked"
    }

    // --- SELECTABLE TEXT & ANCHORED STICKY NOTES ---

    fun observeAnnotationsForDoc(docId: Long): Flow<List<PdfAnnotationEntity>> =
        annotationDao.observeForDocument(docId)

    fun addHighlightAnnotation(
        docId: Long,
        pageIndex: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        selectedText: String,
        colorArgb: Int
    ) = viewModelScope.launch {
        annotationDao.insert(
            PdfAnnotationEntity(
                documentId = docId,
                pageIndex = pageIndex,
                kind = AnnotationKind.HIGHLIGHT,
                normLeft = left,
                normTop = top,
                normRight = right,
                normBottom = bottom,
                selectedText = selectedText,
                colorArgb = colorArgb
            )
        )
        _snackbarMessage.value = "Highlighted \"${selectedText.take(28)}\""
    }

    fun addStickyNote(
        docId: Long,
        pageIndex: Int,
        normX: Float,
        normY: Float,
        noteText: String,
        colorArgb: Int
    ) = viewModelScope.launch {
        val clean = noteText.trim()
        if (clean.isEmpty()) return@launch
        annotationDao.insert(
            PdfAnnotationEntity(
                documentId = docId,
                pageIndex = pageIndex,
                kind = AnnotationKind.NOTE,
                normLeft = normX.coerceIn(0.05f, 0.92f),
                normTop = normY.coerceIn(0.05f, 0.92f),
                normRight = normX,
                normBottom = normY,
                noteText = clean,
                colorArgb = colorArgb
            )
        )
        _snackbarMessage.value = "Pinned sticky note on page ${pageIndex + 1}"
    }

    fun updateStickyNote(annotationId: Long, noteText: String, colorArgb: Int) = viewModelScope.launch {
        val clean = noteText.trim()
        if (clean.isEmpty()) return@launch
        annotationDao.updateNote(annotationId, clean, colorArgb)
        _snackbarMessage.value = "Updated sticky note"
    }

    fun deleteAnnotation(annotationId: Long) = viewModelScope.launch {
        annotationDao.deleteById(annotationId)
        _snackbarMessage.value = "Removed annotation"
    }

    // --- FOLDER BATCH WORKFLOWS ---

    fun runBatchFolderWorkflow(
        folderName: String,
        action: BatchFolderAction,
        compressQuality: Int = 72,
        watermarkText: String = "CONFIDENTIAL",
        encryptPassword: String = ""
    ) = viewModelScope.launch {
        if (_batchProgress.value.busy) return@launch
        val allDocs = repository.getAllDocuments()
        val targets = allDocs.filter { doc ->
            val inFolder = if (folderName.equals("Quick Access", ignoreCase = true)) {
                doc.isFavorite || doc.folderName.equals("Quick Access", ignoreCase = true)
            } else {
                doc.folderName.equals(folderName, ignoreCase = true)
            }
            inFolder && !doc.isEncrypted
        }
        if (targets.isEmpty()) {
            _snackbarMessage.value = "No unlocked PDFs in \"$folderName\" to process"
            return@launch
        }
        if (action == BatchFolderAction.WATERMARK && watermarkText.isBlank()) {
            _snackbarMessage.value = "Enter watermark text first"
            return@launch
        }
        if (action == BatchFolderAction.ENCRYPT && encryptPassword.length < 2) {
            _snackbarMessage.value = "Enter an encryption password first"
            return@launch
        }

        _batchProgress.value = BatchWorkflowProgress(
            busy = true,
            label = "${action.label} in $folderName",
            current = 0,
            total = targets.size
        )

        var succeeded = 0
        runCatching {
            targets.forEachIndexed { idx, doc ->
                _batchProgress.update { it.copy(current = idx + 1, label = "${action.label}: ${doc.fileName}") }
                val base = doc.fileName.substringBeforeLast('.')
                val src = File(doc.filePath)
                when (action) {
                    BatchFolderAction.COMPRESS -> {
                        val outFile = repository.createVaultFile("${base}_cmp", "pdf", doc.folderName)
                        engine.compressPdf(src, outFile, compressQuality, 1150)
                        repository.registerOutputPdf(outFile, "Compressed", folderName = doc.folderName)
                        succeeded++
                    }
                    BatchFolderAction.WATERMARK -> {
                        val outFile = repository.createVaultFile("${base}_wm", "pdf", doc.folderName)
                        engine.stampWatermark(src, outFile, watermarkText.trim(), 0.28f, 38f, 44f)
                        repository.registerOutputPdf(outFile, "Watermarked", folderName = doc.folderName)
                        succeeded++
                    }
                    BatchFolderAction.ENCRYPT -> {
                        val outFile = repository.createVaultFile("${base}_lock", "pdf", doc.folderName)
                        engine.encryptPdf(src, outFile, encryptPassword, encryptPassword, true, true, false)
                        repository.registerOutputPdf(outFile, "Protected", isEncrypted = true, folderName = doc.folderName)
                        succeeded++
                    }
                }
            }
        }.onSuccess {
            _snackbarMessage.value = "Batch complete: processed $succeeded PDF(s) in $folderName"
        }.onFailure { err ->
            _snackbarMessage.value = err.message ?: "Batch workflow failed"
        }

        _batchProgress.value = BatchWorkflowProgress(busy = false)
    }

    // --- ENCRYPTED .MONKVAULT ARCHIVE ---

    fun exportMonkVaultArchive(destUri: Uri, password: String) = viewModelScope.launch {
        _batchProgress.value = BatchWorkflowProgress(busy = true, label = "Encrypting .monkvault archive...", current = 1, total = 1)
        runCatching {
            val docs = repository.getAllDocuments()
            val annotations = annotationDao.getAllOnce()
            val protected = userPreferences.value.protectedFolders
            getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                MonkVaultArchiveManager.exportEncryptedArchive(docs, annotations, protected, password, out)
            } ?: throw IllegalStateException("Cannot write selected destination file.")
        }.onSuccess { summary ->
            _snackbarMessage.value = "Exported ${summary.docCount} PDFs & ${summary.annotationCount} notes (${formatBytes(summary.archiveSizeBytes)})"
        }.onFailure { err ->
            _snackbarMessage.value = err.message ?: "Archive export failed"
        }
        _batchProgress.value = BatchWorkflowProgress(busy = false)
    }

    fun importMonkVaultArchive(srcUri: Uri, password: String) = viewModelScope.launch {
        _batchProgress.value = BatchWorkflowProgress(busy = true, label = "Decrypting .monkvault archive...", current = 1, total = 1)
        runCatching {
            getApplication<Application>().contentResolver.openInputStream(srcUri)?.use { input ->
                MonkVaultArchiveManager.importEncryptedArchive(
                    inputStream = input,
                    password = password,
                    repository = repository,
                    annotationDao = annotationDao,
                    onFolderRestored = { folder, isProtected ->
                        prefs.addCustomFolder(folder)
                        if (isProtected) prefs.setFolderProtected(folder, true)
                    }
                )
            } ?: throw IllegalStateException("Cannot open selected .monkvault file.")
        }.onSuccess { summary ->
            _snackbarMessage.value = "Restored ${summary.restoredDocs} PDFs & ${summary.restoredAnnotations} notes across ${summary.foldersTouched} folder(s)"
        }.onFailure { err ->
            _snackbarMessage.value = err.message ?: "Archive restore failed"
        }
        _batchProgress.value = BatchWorkflowProgress(busy = false)
    }

    fun enqueueBackgroundBatchWork(
        folderName: String,
        action: BatchFolderAction,
        compressQuality: Int = 72,
        watermarkText: String = "CONFIDENTIAL",
        encryptPassword: String = ""
    ) {
        val req = OneTimeWorkRequestBuilder<PdfBatchWorker>()
            .setInputData(
                workDataOf(
                    PdfBatchWorker.KEY_FOLDER to folderName,
                    PdfBatchWorker.KEY_ACTION to action.name,
                    PdfBatchWorker.KEY_QUALITY to compressQuality,
                    PdfBatchWorker.KEY_WATERMARK to watermarkText,
                    PdfBatchWorker.KEY_PASSWORD to encryptPassword
                )
            )
            .build()
        WorkManager.getInstance(getApplication()).enqueue(req)
        _snackbarMessage.value = "Queued ${action.label} in WorkManager for $folderName"
    }

    fun exportPlainZipBackup(destUri: Uri) = viewModelScope.launch {
        _batchProgress.value = BatchWorkflowProgress(busy = true, label = "Creating standard ZIP backup...", current = 1, total = 1)
        runCatching {
            getApplication<Application>().contentResolver.openOutputStream(destUri, "rwt")?.use { out ->
                repository.exportPlainZipBackup(out)
            } ?: throw IllegalStateException("Cannot write selected ZIP destination.")
        }.onSuccess { (count, bytes) ->
            _snackbarMessage.value = "Exported plain ZIP backup: $count PDFs (${formatBytes(bytes)})"
        }.onFailure { err ->
            _snackbarMessage.value = err.message ?: "ZIP backup failed"
        }
        _batchProgress.value = BatchWorkflowProgress(busy = false)
    }

    fun importPlainZipBackup(srcUri: Uri) = viewModelScope.launch {
        _batchProgress.value = BatchWorkflowProgress(busy = true, label = "Restoring plain ZIP backup...", current = 1, total = 1)
        runCatching {
            getApplication<Application>().contentResolver.openInputStream(srcUri)?.use { input ->
                repository.importPlainZipBackup(input)
            } ?: throw IllegalStateException("Cannot open selected ZIP archive.")
        }.onSuccess { count ->
            _snackbarMessage.value = "Restored $count PDF(s) from standard ZIP"
        }.onFailure { err ->
            _snackbarMessage.value = err.message ?: "ZIP restore failed"
        }
        _batchProgress.value = BatchWorkflowProgress(busy = false)
    }

    private val _pendingExternalPdfUri = MutableStateFlow<Uri?>(null)
    val pendingExternalPdfUri: StateFlow<Uri?> = _pendingExternalPdfUri.asStateFlow()

    private val _lastOpenedDoc = MutableStateFlow<VaultEntity?>(null)
    val lastOpenedDoc: StateFlow<VaultEntity?> = _lastOpenedDoc.asStateFlow()

    fun queueExternalPdfOpen(uri: Uri) {
        _pendingExternalPdfUri.value = uri
    }

    fun consumeExternalPdfOpen(): Uri? {
        val current = _pendingExternalPdfUri.value
        _pendingExternalPdfUri.value = null
        return current
    }

    fun importPdf(
        uri: Uri,
        folderName: String = "General",
        onImported: (VaultEntity) -> Unit = {}
    ) = viewModelScope.launch {
        runCatching {
            repository.importPdfFromUri(uri, folderName = folderName)
        }.onSuccess { doc ->
            _lastOpenedDoc.value = doc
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
        val norm = repository.normalizeFolderName(folderName)
        _optimisticFolders.update { it + (doc.id to norm) }
        runCatching {
            prefs.addCustomFolder(norm)
            repository.moveToAppFolder(doc, norm)
        }.onSuccess { updated ->
            _optimisticFolders.update { it - doc.id }
            if (_toolFeedback.value.resultDoc?.id == updated.id) {
                _toolFeedback.update { it.copy(resultDoc = updated, resultFile = File(updated.filePath)) }
            }
            _snackbarMessage.value = "Moved ${updated.fileName} to ${updated.folderName}"
        }.onFailure {
            _optimisticFolders.update { it - doc.id }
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
        val nextFav = !doc.isFavorite
        _optimisticFavorites.update { it + (doc.id to nextFav) }
        runCatching {
            val savedToImportant = repository.toggleFavorite(doc)
            if (nextFav) {
                _snackbarMessage.value = if (savedToImportant) {
                    "Saved to PDF MONK / IMPORTANT"
                } else {
                    "Already saved in IMPORTANT"
                }
            }
        }.onFailure {
            _snackbarMessage.value = it.message ?: "Could not update favorite"
        }
        _optimisticFavorites.update { it - doc.id }
    }

    fun renameDocument(doc: VaultEntity, newName: String) = viewModelScope.launch {
        val clean = newName.trim().let {
            if (it.isNotEmpty() && !it.endsWith(".pdf", ignoreCase = true)) "$it.pdf" else it
        }
        if (clean.isNotEmpty()) {
            _optimisticRenames.update { it + (doc.id to clean) }
        }
        val ok = runCatching { repository.renameDocument(doc, newName) }.getOrDefault(false)
        _optimisticRenames.update { it - doc.id }
        _snackbarMessage.value = if (ok) "Renamed document" else "Could not rename file"
    }

    fun deleteDocument(doc: VaultEntity) = viewModelScope.launch {
        _optimisticHiddenIds.update { it + doc.id }
        runCatching {
            repository.deleteDocument(doc)
        }.onSuccess {
            _snackbarMessage.value = "Removed ${doc.fileName}"
        }.onFailure {
            _optimisticHiddenIds.update { it - doc.id }
            _snackbarMessage.value = it.message ?: "Could not remove ${doc.fileName}"
        }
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

    fun runSplit(
        doc: VaultEntity,
        splitByRanges: Boolean,
        rangeSpec: String,
        everyN: Int,
        evenOddMode: Boolean? = null
    ) = viewModelScope.launch {
        runToolJob("Splitting ${doc.fileName}...") {
            val src = File(doc.filePath)
            val base = doc.fileName.substringBeforeLast('.')
            if (evenOddMode != null) {
                val outFile = repository.createVaultFile("${base}_${if (evenOddMode) "even" else "odd"}")
                val pages = engine.splitEvenOdd(src, evenOddMode, outFile)
                val reg = repository.registerOutputPdf(outFile, "Split")
                _toolFeedback.value = ToolUiFeedback(
                    resultDoc = reg,
                    resultFile = outFile,
                    summaryText = "Extracted $pages ${if (evenOddMode) "even" else "odd"} page(s) into Vault."
                )
            } else {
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
        quality: Int,
        marginMode: ImageMarginMode = ImageMarginMode.NARROW,
        orientationMode: ImageOrientationMode = ImageOrientationMode.AUTO
    ) = viewModelScope.launch {
        runToolJob("Converting ${uris.size} image(s)...") {
            val outFile = repository.createVaultFile(outputName.ifBlank { "Scan_Document" })
            val rect = when (preset) {
                PagePreset.A4 -> PDRectangle.A4
                PagePreset.LETTER -> PDRectangle.LETTER
                PagePreset.FIT -> null
            }
            val pages = engine.imagesToPdf(uris, outFile, rect, filterMode, quality, marginMode, orientationMode) { p -> updateProgress(p) }
            val saved = repository.registerOutputPdf(outFile, "Converted")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Created $pages-page PDF (${filterMode.label}, ${marginMode.label}, ${formatBytes(outFile.length())})."
            )
        }
    }

    /**
     * Adobe Scan-style save pipeline: builds the multi-page PDF from scanned images and
     * automatically embeds an invisible searchable OCR text layer when [autoOcr] is true.
     * Falls back gracefully to the clean image PDF if OCR language data is not cached offline.
     */
    fun runImagesToPdfWithAutoOcr(
        uris: List<Uri>,
        outputName: String,
        preset: PagePreset,
        filterMode: ScanFilterMode,
        quality: Int,
        autoOcr: Boolean = true,
        marginMode: ImageMarginMode = ImageMarginMode.NARROW,
        orientationMode: ImageOrientationMode = ImageOrientationMode.AUTO,
        onCompleted: ((VaultEntity) -> Unit)? = null
    ) = viewModelScope.launch {
        runToolJob("Saving ${uris.size}-page scan...") {
            val cleanBase = outputName.ifBlank { "Scan_Document" }
            val rawOutFile = repository.createVaultFile(cleanBase)
            val rect = when (preset) {
                PagePreset.A4 -> PDRectangle.A4
                PagePreset.LETTER -> PDRectangle.LETTER
                PagePreset.FIT -> null
            }
            val pages = engine.imagesToPdf(uris, rawOutFile, rect, filterMode, quality, marginMode, orientationMode) { p ->
                updateProgress(p)
            }

            // 1. Save & register PDF immediately so the user never waits for OCR
            val saved = repository.registerOutputPdf(rawOutFile, "Scanned")
            val ocrNote = if (autoOcr) " · OCR running in background..." else ""
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = rawOutFile,
                summaryText = "Saved $pages-page PDF (${filterMode.label}, ${formatBytes(rawOutFile.length())})$ocrNote"
            )
            onCompleted?.invoke(saved)

            // 2. Run OCR AFTER the PDF is saved & opened
            if (autoOcr) {
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    _ocrProcessingDocIds.value = _ocrProcessingDocIds.value + saved.id
                    try {
                        val ocrTmpFile = File(rawOutFile.parentFile, "${rawOutFile.nameWithoutExtension}_ocr_tmp.pdf")
                        val ocrResult = runCatching {
                            engine.createSearchableOcrPdf(rawOutFile, ocrTmpFile) { }
                        }
                        if (ocrResult.isSuccess && ocrTmpFile.exists() && ocrTmpFile.length() > 0L) {
                            if (!ocrTmpFile.renameTo(rawOutFile)) {
                                ocrTmpFile.copyTo(rawOutFile, overwrite = true)
                                ocrTmpFile.delete()
                            }
                            val charCount = ocrResult.getOrNull()?.trim()?.length ?: 0
                            val msg = if (charCount > 0) {
                                "OCR complete · $charCount searchable chars added"
                            } else {
                                "OCR complete for ${saved.fileName}"
                            }
                            postMessage(msg)
                        } else {
                            ocrTmpFile.delete()
                            postMessage("PDF saved · Install OCR language in Settings → OCR Languages")
                        }
                    } finally {
                        _ocrProcessingDocIds.value = _ocrProcessingDocIds.value - saved.id
                    }
                }
            }
        }
    }

    fun runIdCardTwoUpPdf(
        frontUri: Uri,
        backUri: Uri,
        outputName: String,
        filterMode: ScanFilterMode,
        label: String = "ID Card",
        onCompleted: ((VaultEntity) -> Unit)? = null
    ) = viewModelScope.launch {
        runToolJob("Combining Front & Back $label on 1 page...") {
            val outFile = repository.createVaultFile(outputName.ifBlank { "${label.replace(' ', '_')}_2Up" })
            engine.buildIdCardTwoUpPdf(frontUri, backUri, outFile, filterMode)
            val saved = repository.registerOutputPdf(outFile, if (label.contains("Business", ignoreCase = true)) "Card 2-Up" else "ID 2-Up")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Combined Front & Back $label onto 1 A4 page (${formatBytes(outFile.length())})."
            )
            onCompleted?.invoke(saved)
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

    fun runPdfToImagesZip(doc: VaultEntity, asPng: Boolean, dpiWidth: Int, grayscale: Boolean = false) = viewModelScope.launch {
        runToolJob("Rendering PDF pages to ${if (asPng) "PNG" else "JPG"}...") {
            val base = doc.fileName.substringBeforeLast('.')
            val zipFile = File(repository.exportsDir, "${base}_images.zip")
            val count = engine.pdfToImagesZip(File(doc.filePath), zipFile, asPng, dpiWidth, grayscale) { p -> updateProgress(p) }
            _toolFeedback.value = ToolUiFeedback(
                resultFile = zipFile,
                resultMimeType = "application/zip",
                summaryText = "Exported $count ${if (grayscale) "grayscale " else ""}page image(s) into ${zipFile.name} (${formatBytes(zipFile.length())})."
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
                "rtf" -> {
                    DocumentFormatConverter.exportTextToRtf(text, base, outFile)
                    "application/rtf"
                }
                "xlsx" -> {
                    DocumentFormatConverter.exportTextToXlsx(text, base, outFile)
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                }
                "pptx" -> {
                    DocumentFormatConverter.exportTextToPptx(text, base, outFile)
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                }
                "html" -> {
                    outFile.writeText(DocumentFormatConverter.exportTextToHtml(text, base))
                    "text/html"
                }
                "md" -> {
                    outFile.writeText("# $base\n\n$text")
                    "text/markdown"
                }
                "csv" -> {
                    val lines = text.lines().mapIndexed { idx, line ->
                        val escaped = line.trim().replace("\"", "\"\"")
                        "${idx + 1},\"$escaped\""
                    }.joinToString("\n")
                    outFile.writeText("line,content\n$lines")
                    "text/csv"
                }
                "json" -> {
                    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val payload = Json.encodeToString(mapOf("fileName" to doc.fileName, "lineCount" to lines.size.toString(), "text" to text))
                    outFile.writeText(payload)
                    "application/json"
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
            var created: VaultEntity? = null
            var createdFile: File? = null
            val ocrText = if (alsoCreateTextPdf) {
                val base = "${doc.fileName.substringBeforeLast('.')}_OCR_Searchable"
                val outFile = repository.createVaultFile(base)
                val extracted = engine.createSearchableOcrPdf(File(doc.filePath), outFile) { p -> updateProgress(p) }
                created = repository.registerOutputPdf(outFile, "OCR Searchable")
                createdFile = outFile
                extracted
            } else {
                engine.runOfflineOcr(File(doc.filePath)) { p -> updateProgress(p) }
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

    fun runFlattenWithMode(doc: VaultEntity, mode: PdfColorTransformMode) = viewModelScope.launch {
        runToolJob("Applying ${mode.label}...") {
            val suffix = when (mode) {
                PdfColorTransformMode.STANDARD_FLAT -> "flat"
                PdfColorTransformMode.GRAYSCALE -> "gray"
                PdfColorTransformMode.BLACK_WHITE_1BIT -> "bw1bit"
                PdfColorTransformMode.INVERT_DARK_MODE -> "darkinvert"
            }
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_$suffix")
            val pages = engine.flattenWithColorMode(File(doc.filePath), outFile, mode) { p -> updateProgress(p) }
            val saved = repository.registerOutputPdf(outFile, mode.label)
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Processed $pages page(s) in ${mode.label} (${formatBytes(outFile.length())})."
            )
        }
    }

    fun runFlatten(doc: VaultEntity, grayscale: Boolean) = runFlattenWithMode(
        doc,
        if (grayscale) PdfColorTransformMode.GRAYSCALE else PdfColorTransformMode.STANDARD_FLAT
    )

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
        fontSize: Float,
        colorRgb: Triple<Float, Float, Float> = Triple(0.85f, 0.33f, 0.06f),
        borderStyle: com.example.pdf.WatermarkBorderStyle = com.example.pdf.WatermarkBorderStyle.NONE
    ) = viewModelScope.launch {
        runToolJob("Applying watermark stamp...") {
            require(text.isNotBlank()) { "Enter watermark text." }
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_watermarked")
            val pages = if (borderStyle == com.example.pdf.WatermarkBorderStyle.NONE) {
                engine.stampWatermark(File(doc.filePath), outFile, text, opacity, angle, fontSize, colorRgb)
            } else {
                val temp = File(getApplication<Application>().cacheDir, "wm_stage_${System.currentTimeMillis()}.pdf")
                try {
                    engine.stampWatermark(File(doc.filePath), temp, text, opacity, angle, fontSize, colorRgb)
                    engine.applyPageBorder(temp, outFile, borderStyle, colorRgb)
                } finally {
                    temp.delete()
                }
            }
            val saved = repository.registerOutputPdf(outFile, "Watermarked")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Stamped \"$text\" across $pages page(s)."
            )
        }
    }

    fun runImageWatermark(
        doc: VaultEntity,
        imageUri: Uri,
        opacity: Float,
        angle: Float,
        scaleFraction: Float,
        tiled: Boolean,
        captionText: String,
        borderStyle: com.example.pdf.WatermarkBorderStyle,
        colorRgb: Triple<Float, Float, Float> = Triple(0.85f, 0.33f, 0.06f)
    ) = viewModelScope.launch {
        runToolJob("Applying image watermark...") {
            val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val resolver = getApplication<Application>().contentResolver
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(imageUri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxSide / sample > 1400 && sample < 16) sample *= 2
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                resolver.openInputStream(imageUri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
            } ?: error("Could not decode the selected watermark image.")

            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_img_watermarked")
            val pages = try {
                engine.stampImageWatermark(
                    sourceFile = File(doc.filePath),
                    outputFile = outFile,
                    imageBitmap = bmp,
                    opacity = opacity,
                    angleDegrees = angle,
                    scaleFraction = scaleFraction,
                    tiled = tiled,
                    captionText = captionText,
                    borderStyle = borderStyle,
                    colorRgb = colorRgb
                )
            } finally {
                bmp.recycle()
            }
            val saved = repository.registerOutputPdf(outFile, "Watermarked")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Stamped image watermark across $pages page(s)."
            )
        }
    }

    fun runPageNumbers(
        doc: VaultEntity,
        headerText: String,
        position: PageNumberPosition
    ) = runHeaderFooterAndNumbers(
        doc = doc,
        options = HeaderFooterOptions(
            headerEnabled = headerText.isNotBlank(),
            headerText = headerText,
            pageNumbersEnabled = true,
            numberPosition = position
        )
    )

    fun runHeaderFooterAndNumbers(
        doc: VaultEntity,
        options: HeaderFooterOptions
    ) = viewModelScope.launch {
        runToolJob("Stamping header, footer & page numbers...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_numbered")
            val pages = engine.stampHeaderFooterAndNumbers(File(doc.filePath), outFile, options)
            val saved = repository.registerOutputPdf(outFile, "Numbered")
            val parts = buildList {
                if (options.headerEnabled && options.headerText.isNotBlank()) add("header")
                if (options.footerEnabled && options.footerText.isNotBlank()) add("footer")
                if (options.pageNumbersEnabled) add("page numbers")
            }.joinToString(", ").ifBlank { "layout" }
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Stamped $parts across $pages page(s)."
            )
        }
    }

    fun runSignPdf(
        doc: VaultEntity,
        signatureBitmap: Bitmap,
        pageIndexZeroBased: Int,
        normX: Float,
        normY: Float,
        widthFraction: Float,
        applyToAllPages: Boolean = false
    ) = viewModelScope.launch {
        runToolJob(if (applyToAllPages) "Signing all ${doc.pageCount} page(s)..." else "Embedding signature on page ${pageIndexZeroBased + 1}...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_signed")
            val targetPages = if (applyToAllPages) (0 until doc.pageCount.coerceAtLeast(1)).toList() else listOf(pageIndexZeroBased)
            engine.stampBitmapOnPages(File(doc.filePath), outFile, signatureBitmap, targetPages, normX, normY, widthFraction)
            val saved = repository.registerOutputPdf(outFile, "Signed")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = if (applyToAllPages) {
                    "Signature stamped across all ${targetPages.size} page(s)."
                } else {
                    "Signature stamped on page ${pageIndexZeroBased + 1}."
                }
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

    fun runExportQrPng(qrContent: String, name: String) = viewModelScope.launch {
        runToolJob("Generating standalone QR PNG...") {
            require(qrContent.isNotBlank()) { "Enter URL, text, or UPI link first." }
            val qrBmp = engine.generateQrBitmap(qrContent, 720)
            val clean = name.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "Monk_QR" }
            val outFile = File(repository.exportsDir, "$clean.png")
            java.io.FileOutputStream(outFile).use { fos ->
                qrBmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            qrBmp.recycle()
            _toolFeedback.value = ToolUiFeedback(
                resultFile = outFile,
                resultMimeType = "image/png",
                summaryText = "Saved standalone QR image (${outFile.name}, ${formatBytes(outFile.length())})."
            )
        }
    }

    // --- 7 NEW MODULAR PDF OPERATIONS ---

    fun runResizeAndNup(
        doc: VaultEntity,
        targetSize: PdfTargetSize,
        pagesPerSheet: Int,
        landscapeSheet: Boolean
    ) = viewModelScope.launch {
        runToolJob("Resizing & arranging ${pagesPerSheet}-up sheets...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_${targetSize.name.lowercase()}_${pagesPerSheet}up")
            val sheets = advancedEngine.resizeAndNupPdf(File(doc.filePath), outFile, targetSize, pagesPerSheet, landscapeSheet) { p -> updateProgress(p) }
            val saved = repository.registerOutputPdf(outFile, "${pagesPerSheet}-Up")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Built $sheets sheet(s) (${targetSize.label}, ${pagesPerSheet}-up, ${formatBytes(outFile.length())})."
            )
        }
    }

    fun runBookletOrPoster(
        doc: VaultEntity,
        bookletMode: Boolean
    ) = viewModelScope.launch {
        runToolJob(if (bookletMode) "Building saddle-stitch booklet..." else "Generating 2x2 poster print tiles...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_${if (bookletMode) "booklet" else "poster2x2"}")
            val pages = if (bookletMode) {
                advancedEngine.buildBookletPdf(File(doc.filePath), outFile) { p -> updateProgress(p) }
            } else {
                advancedEngine.buildPosterTilePdf(File(doc.filePath), outFile) { p -> updateProgress(p) }
            }
            val saved = repository.registerOutputPdf(outFile, if (bookletMode) "Booklet" else "Poster")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Created $pages ${if (bookletMode) "booklet spread(s)" else "2x2 poster tile(s)"} (${formatBytes(outFile.length())})."
            )
        }
    }

    fun runRedactPdf(
        doc: VaultEntity,
        boxes: List<RedactionBoxSpec>,
        blackBox: Boolean
    ) = viewModelScope.launch {
        runToolJob("Burning permanent redactions & rasterizing...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_redacted")
            val pages = advancedEngine.redactPdf(File(doc.filePath), outFile, boxes, blackBox) { p -> updateProgress(p) }
            val saved = repository.registerOutputPdf(outFile, "Redacted")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Permanently burned ${boxes.size} redaction box(es) across $pages page(s)."
            )
        }
    }

    fun runBookmarksAndToc(
        doc: VaultEntity,
        entries: List<BookmarkEntrySpec>,
        prependTocPage: Boolean
    ) = viewModelScope.launch {
        runToolJob("Embedding outline bookmarks & TOC...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_bookmarked")
            val pages = advancedEngine.applyBookmarksAndToc(File(doc.filePath), outFile, entries, prependTocPage)
            val saved = repository.registerOutputPdf(outFile, "Bookmarked")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Embedded ${entries.size} outline bookmark(s)${if (prependTocPage) " + Table of Contents page" else ""} ($pages pages)."
            )
        }
    }

    suspend fun inspectPdfForms(doc: VaultEntity): List<PdfFormFieldInfo> =
        runCatching { advancedEngine.inspectAcroFields(File(doc.filePath)) }.getOrDefault(emptyList())

    fun runFillOrFlattenForms(
        doc: VaultEntity,
        textValues: Map<String, String>,
        checkValues: Map<String, Boolean>,
        flatten: Boolean
    ) = viewModelScope.launch {
        runToolJob(if (flatten) "Filling & flattening form fields..." else "Saving filled form values...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_${if (flatten) "form_flat" else "form_filled"}")
            val pages = advancedEngine.fillOrFlattenAcroForm(File(doc.filePath), outFile, textValues, checkValues, flatten)
            val saved = repository.registerOutputPdf(outFile, if (flatten) "Flattened Form" else "Filled Form")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "${if (flatten) "Filled and flattened" else "Updated"} AcroForm across $pages page(s)."
            )
        }
    }

    fun runAddFillableFields(
        doc: VaultEntity,
        specs: List<NewFormFieldSpec>
    ) = viewModelScope.launch {
        runToolJob("Adding ${specs.size} fillable field(s)...") {
            val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_fillable")
            val pages = advancedEngine.addFillableFieldsToPdf(File(doc.filePath), outFile, specs)
            val saved = repository.registerOutputPdf(outFile, "Fillable")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Added ${specs.size} interactive form field(s) across $pages page(s)."
            )
        }
    }

    // --- PDFCRAFT-STYLE IN-VIEWER FORMS, FILL & SIGN, OUTLINE & SIGNATURES ---

    val signaturesStore: SignaturesStore by lazy {
        SignaturesStore(getApplication<Application>().filesDir)
    }

    private val formSuggestionPrefs by lazy {
        getApplication<Application>().getSharedPreferences("pdf_monk_form_suggestions", android.content.Context.MODE_PRIVATE)
    }

    fun rememberFormSuggestion(value: String) {
        val clean = value.trim()
        if (clean.length !in 2..64) return
        val existing = formSuggestionPrefs.getString("recent_values", "")
            ?.split("\u001F")
            ?.filter { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }
            .orEmpty()
        val updated = (listOf(clean) + existing).take(24)
        formSuggestionPrefs.edit().putString("recent_values", updated.joinToString("\u001F")).apply()
    }

    fun getFormSuggestionsFor(prefix: String): List<String> {
        val all = formSuggestionPrefs.getString("recent_values", "")
            ?.split("\u001F")
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val trimmed = prefix.trim()
        return if (trimmed.isEmpty()) {
            all.take(5)
        } else {
            all.filter { it.startsWith(trimmed, ignoreCase = true) && !it.equals(trimmed, ignoreCase = true) }.take(5)
        }
    }

    suspend fun inspectPdfFormWidgets(doc: VaultEntity): List<PdfFormWidget> =
        if (doc.isEncrypted) emptyList()
        else runCatching { PdfFormAndFillEngine.inspectFormWidgets(File(doc.filePath)) }.getOrDefault(emptyList())

    suspend fun loadPdfOutline(doc: VaultEntity): List<PdfOutlineBookmark> =
        if (doc.isEncrypted) emptyList()
        else runCatching { PdfFormAndFillEngine.extractOutlineBookmarks(File(doc.filePath)) }.getOrDefault(emptyList())

    fun saveFilledFormsAndElements(
        doc: VaultEntity,
        formUpdates: FormFillUpdates?,
        fillElements: List<FillSignPlacedElement>,
        saveAsCopy: Boolean,
        onComplete: (VaultEntity?) -> Unit
    ) = viewModelScope.launch {
        runCatching {
            val srcFile = File(doc.filePath)
            val stampDir = srcFile.parentFile ?: getApplication<Application>().cacheDir
            val stage1 = File(stampDir, "${srcFile.nameWithoutExtension}_stage1_${System.nanoTime()}.pdf")
            val stage2 = File(stampDir, "${srcFile.nameWithoutExtension}_stage2_${System.nanoTime()}.pdf")

            try {
                val afterForms = if (formUpdates != null) {
                    PdfFormAndFillEngine.applyFormUpdates(srcFile, stage1, formUpdates)
                    stage1
                } else {
                    srcFile
                }

                val finalTemp = if (fillElements.isNotEmpty()) {
                    PdfFormAndFillEngine.burnFillSignElements(afterForms, stage2, fillElements)
                    stage2
                } else {
                    afterForms
                }

                val tag = when {
                    formUpdates?.flatten == true -> "Flattened Form"
                    formUpdates != null -> "Filled Form"
                    else -> "Signed"
                }

                if (saveAsCopy) {
                    val suffix = when {
                        formUpdates?.flatten == true -> "form_flat"
                        formUpdates != null -> "filled"
                        else -> "signed"
                    }
                    val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_$suffix")
                    finalTemp.copyTo(outFile, overwrite = true)
                    val saved = repository.registerOutputPdf(outFile, tag)
                    _snackbarMessage.value = "Saved copy: ${saved.fileName}"
                    saved
                } else {
                    com.example.pdf.PdfDocumentInspector.atomicReplaceFile(finalTemp, srcFile)
                    MonkBitmapCache.clearAll()
                    val updated = repository.refreshDocumentStats(doc)
                    _snackbarMessage.value = "Saved form & signatures to ${doc.fileName}"
                    updated
                }
            } finally {
                runCatching { stage1.delete() }
                runCatching { stage2.delete() }
            }
        }.onSuccess { resultDoc ->
            MonkBitmapCache.clearAll()
            onComplete(resultDoc)
        }.onFailure { err ->
            _snackbarMessage.value = err.message ?: "Could not save form changes"
            onComplete(null)
        }
    }

    fun runImageFormatConverter(
        uris: List<Uri>,
        targetFormat: ImageTargetFormat,
        quality: Int,
        baseName: String,
        cropRect: com.example.pdf.NormalizedCropRect? = null,
        maxDimensionPx: Int = 0,
        targetSizeKb: Int? = null,
        rotationDegrees: Int = 0,
        flipHorizontal: Boolean = false,
        grayscale: Boolean = false
    ) = viewModelScope.launch {
        runToolJob("Processing ${uris.size} image(s)...") {
            val (outFile, mime) = advancedEngine.convertImagesBatch(
                imageUris = uris,
                targetFormat = targetFormat,
                qualityPercent = quality,
                exportsDir = repository.exportsDir,
                baseName = baseName,
                cropRect = cropRect,
                maxDimensionPx = maxDimensionPx,
                targetSizeKb = targetSizeKb,
                rotationDegrees = rotationDegrees,
                flipHorizontal = flipHorizontal,
                grayscale = grayscale
            ) { p -> updateProgress(p) }
            val kbNote = if (targetSizeKb != null && targetSizeKb > 0) " (target ≤ ${targetSizeKb} KB)" else ""
            _toolFeedback.value = ToolUiFeedback(
                resultFile = outFile,
                resultMimeType = mime,
                summaryText = "Saved ${outFile.name} (${formatBytes(outFile.length())})$kbNote."
            )
        }
    }

    fun runPhotoCollagePdf(
        uris: List<Uri>,
        layoutMode: CollageLayoutMode,
        preset: PagePreset,
        outputName: String
    ) = viewModelScope.launch {
        runToolJob("Building ${layoutMode.label}...") {
            val outFile = repository.createVaultFile(outputName.ifBlank { "Monk_Photo_Grid" })
            val rect = if (preset == PagePreset.LETTER) PDRectangle.LETTER else PDRectangle.A4
            val pages = advancedEngine.buildPhotoCollagePdf(uris, outFile, layoutMode, rect) { p -> updateProgress(p) }
            val saved = repository.registerOutputPdf(outFile, "Photo Grid")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                summaryText = "Created $pages-page ${layoutMode.label} (${formatBytes(outFile.length())})."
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
                com.example.pdf.PdfDocumentInspector.atomicReplaceFile(tmpFile, srcFile)
                MonkBitmapCache.clearAll()
                val updated = repository.refreshDocumentStats(doc)
                _snackbarMessage.value = "Saved doodle annotations to ${doc.fileName}"
                updated
            }
        }.onSuccess { resultDoc ->
            MonkBitmapCache.clearAll()
            onComplete(resultDoc)
        }.onFailure { err ->
            _snackbarMessage.value = err.message ?: "Could not save doodles"
            onComplete(null)
        }
    }

    fun runCompare(leftDoc: VaultEntity, rightDoc: VaultEntity) = viewModelScope.launch {
        runToolJob("Comparing PDFs page-by-page...") {
            val diff = engine.comparePdfs(File(leftDoc.filePath), File(rightDoc.filePath))
            val changedCount = diff.pageDiffs.count { it.hasChanges }
            _toolFeedback.value = ToolUiFeedback(
                comparison = diff,
                summaryText = "Compared ${diff.leftName} vs ${diff.rightName} · $changedCount/${diff.pageDiffs.size} page(s) changed."
            )
        }
    }

    fun runSaveComparisonPdf(
        leftDoc: VaultEntity,
        rightDoc: VaultEntity,
        includeDiffOverlay: Boolean = true
    ) = viewModelScope.launch {
        runToolJob("Building side-by-side comparison PDF...") {
            val leftFile = File(leftDoc.filePath)
            val rightFile = File(rightDoc.filePath)
            val diff = engine.comparePdfs(leftFile, rightFile)
            val lBase = leftDoc.fileName.substringBeforeLast('.').take(24)
            val rBase = rightDoc.fileName.substringBeforeLast('.').take(24)
            val outFile = repository.createVaultFile("Compare_${lBase}_vs_${rBase}")
            val pages = engine.exportSideBySideComparisonPdf(
                leftFile = leftFile,
                rightFile = rightFile,
                outputFile = outFile,
                includeDiffOverlay = includeDiffOverlay,
                pageDiffs = diff.pageDiffs
            )
            val saved = repository.registerOutputPdf(outFile, "Compared")
            _toolFeedback.value = ToolUiFeedback(
                resultDoc = saved,
                resultFile = outFile,
                comparison = diff,
                summaryText = "Saved $pages-page comparison PDF (PDF 1 + PDF 2${if (includeDiffOverlay) " + Diff" else ""})."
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
