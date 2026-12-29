package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Filter1
import androidx.compose.material.icons.rounded.Filter2
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PagePreset
import com.example.data.local.UserPreferences
import com.example.data.local.VaultEntity
import com.example.pdf.ImageMarginMode
import com.example.pdf.ImageOrientationMode
import com.example.pdf.PdfToolRegistry
import com.example.pdf.PdfToolType
import com.example.pdf.ScanFilterMode
import com.example.ui.MainViewModel
import com.example.ui.ToolUiFeedback
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkBackgroundAura
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSelectableTile
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkStepProgressHeader
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.PdfToolIcons
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald
import java.io.File
import kotlin.math.roundToInt

private fun toolTabsFor(tool: PdfToolType): List<String> = when (tool) {
    // Dedicated studio / custom 3-tab UIs handle their own tabs/stages
    PdfToolType.CAMERA_SCAN,
    PdfToolType.LETTER_STUDIO,
    PdfToolType.VERIFY_SIGNATURE,
    PdfToolType.CROP_PDF -> emptyList()

    // 2-tab multi-input / creation / comparison tools
    PdfToolType.MERGE -> listOf("Combine", "Result")
    PdfToolType.IMAGES_TO_PDF -> listOf("Photos", "Result")
    PdfToolType.DOC_TO_PDF -> listOf("Document", "Result")
    PdfToolType.CREATE_PDF -> listOf("Write", "Result")
    PdfToolType.IMAGE_CONVERTER -> listOf("Convert", "Result")
    PdfToolType.PHOTO_COLLAGE -> listOf("Layout", "Result")
    PdfToolType.QR_STAMP -> listOf("Design", "Result")
    PdfToolType.COMPARE -> listOf("Compare", "Result")

    // 3-tab single-PDF workflow tools (File | tailored action | Result)
    PdfToolType.SPLIT -> listOf("File", "Split", "Result")
    PdfToolType.ORGANIZE -> listOf("File", "Arrange", "Result")
    PdfToolType.RESIZE_NUP -> listOf("File", "Resize", "Result")
    PdfToolType.BOOKLET_POSTER -> listOf("File", "Layout", "Result")
    PdfToolType.REDACT -> listOf("File", "Redact", "Result")
    PdfToolType.WATERMARK -> listOf("File", "Design", "Result")
    PdfToolType.PAGE_NUMBERS -> listOf("File", "Style", "Result")
    PdfToolType.BOOKMARKS_TOC -> listOf("File", "Index", "Result")
    PdfToolType.SIGN -> listOf("File", "Sign", "Result")
    PdfToolType.FORMS_STUDIO -> listOf("File", "Forms", "Result")
    PdfToolType.PDF_TO_IMAGES -> listOf("File", "Export", "Result")
    PdfToolType.PDF_TO_DOCS -> listOf("File", "Export", "Result")
    PdfToolType.COMPRESS -> listOf("File", "Compress", "Result")
    PdfToolType.OCR_SCAN -> listOf("File", "OCR", "Result")
    PdfToolType.FLATTEN -> listOf("File", "Optimize", "Result")
    PdfToolType.PROTECT -> listOf("File", "Lock", "Result")
    PdfToolType.UNLOCK -> listOf("File", "Unlock", "Result")
    PdfToolType.METADATA -> listOf("File", "Inspect", "Result")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolStudioScreen(
    tool: PdfToolType,
    initialDocId: Long?,
    documents: List<VaultEntity>,
    folders: List<String>,
    prefs: UserPreferences,
    feedback: ToolUiFeedback,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenReader: (Long) -> Unit,
    onShareFile: (File, String) -> Unit
) {
    var selectedDoc by remember(documents, initialDocId) {
        mutableStateOf(
            documents.firstOrNull { it.id == initialDocId } ?: documents.firstOrNull()
        )
    }

    val importPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPdf(uri) { imported -> selectedDoc = imported }
        }
    }

    var activeTool by remember(tool) { mutableStateOf(tool) }
    val pipelineHistory by viewModel.pipelineHistory.collectAsStateWithLifecycle()

    if (activeTool == PdfToolType.LETTER_STUDIO) {
        DocumentStudioScreen(
            folders = folders,
            feedback = feedback,
            viewModel = viewModel,
            onBack = {
                viewModel.clearPipelineHistory()
                onBack()
            },
            onOpenReader = onOpenReader,
            onShareFile = onShareFile
        )
        return
    }

    if (activeTool == PdfToolType.CAMERA_SCAN) {
        CameraScannerScreen(
            folders = folders,
            defaultPreset = prefs.defaultPagePreset,
            defaultQuality = prefs.compressionQuality,
            feedback = feedback,
            viewModel = viewModel,
            onBack = {
                if (tool == PdfToolType.CAMERA_SCAN) onBack() else activeTool = tool
            },
            onOpenReader = onOpenReader,
            onShareFile = onShareFile,
            initialEditDoc = initialDocId?.let { id -> documents.firstOrNull { it.id == id } }
        )
        return
    }

    LaunchedEffect(activeTool) {
        viewModel.resetToolFeedback()
    }

    val glass = LocalMonkGlass.current
    MonkBackgroundAura {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MonkIconBadge(
                                    icon = PdfToolIcons.forTool(activeTool),
                                    contentDescription = null,
                                    size = 34.dp,
                                    iconSize = 18.dp,
                                    accent = PdfToolIcons.accentForCategory(activeTool.category)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                    Text(
                                        activeTool.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        activeTool.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            MonkSquircleIconButton(
                                onClick = {
                                    viewModel.clearPipelineHistory()
                                    onBack()
                                },
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.padding(start = 6.dp).testTag("tool_back")
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = glass.navIslandSurface.copy(alpha = 0.92f),
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                            actionIconContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    androidx.compose.material3.HorizontalDivider(
                        thickness = 0.8.dp,
                        color = glass.glassBorder.copy(alpha = 0.65f)
                    )
                }
            }
        ) { innerPadding ->
            val tabs = remember(activeTool) { toolTabsFor(activeTool) }
            val isThreeTabSinglePdf = tabs.size == 3
            val resultTabIndex = tabs.lastIndex
            val hasResult = !feedback.busy && (
                feedback.resultFile != null ||
                    feedback.resultDoc != null ||
                    feedback.summaryText != null
                )
            var activeTabIndex by remember(activeTool) {
                mutableStateOf(
                    if (isThreeTabSinglePdf && selectedDoc != null) 1 else 0
                )
            }
            LaunchedEffect(hasResult) {
                if (hasResult && tabs.isNotEmpty()) {
                    activeTabIndex = resultTabIndex
                }
            }
            BackHandler(enabled = tabs.isNotEmpty() && activeTabIndex > 0) {
                activeTabIndex = if (activeTabIndex == resultTabIndex && isThreeTabSinglePdf && selectedDoc != null) 1 else activeTabIndex - 1
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxSize()
                        .padding(
                            top = innerPadding.calculateTopPadding() + 8.dp
                        )
                ) {
                    if (tabs.isNotEmpty()) {
                        MonkSegmentedSwitch(
                            options = tabs,
                            selectedIndex = activeTabIndex.coerceIn(0, tabs.lastIndex),
                            onSelect = { activeTabIndex = it },
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .testTag("tool_studio_tabs")
                        )
                    }
                    if (pipelineHistory.isNotEmpty()) {
                        GlassBentoCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            cornerRadius = 14.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MonkTagBadge(text = "CHAIN", accent = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = pipelineHistory.joinToString(" → ") { it.tool.shortTitle } + " → ${activeTool.shortTitle}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val targetTabKey = if (tabs.isEmpty()) 0 else activeTabIndex.coerceIn(0, tabs.lastIndex)
                    AnimatedContent(
                        targetState = targetTabKey,
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(200))) togetherWith
                                    (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 10 } + fadeOut(tween(150)))
                            } else {
                                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 8 } + fadeIn(tween(200))) togetherWith
                                    (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(150)))
                            }
                        },
                        label = "tool_studio_page"
                    ) { tabIdx ->
                        val showingResultPage = tabs.isNotEmpty() && tabIdx == resultTabIndex
                        val showingInputPage = isThreeTabSinglePdf && tabIdx == 0
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 14.dp,
                                bottom = innerPadding.calculateBottomPadding() + 40.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            if (showingResultPage) {
                                if (hasResult) {
                                    item {
                                        ToolResultFeedbackCard(
                                            feedback = feedback,
                                            folders = folders,
                                            currentTool = activeTool,
                                            onOpenReader = onOpenReader,
                                            onShareFile = onShareFile,
                                            onSaveToDownloads = { file, mime -> viewModel.saveToDownloads(file, mime) },
                                            onSaveToAppFolder = { resultDoc, targetFolder ->
                                                viewModel.moveDocumentToAppFolder(resultDoc, targetFolder)
                                            },
                                            onChainToTool = { nextTool, producedDoc ->
                                                viewModel.recordPipelineChainStep(activeTool, producedDoc)
                                                selectedDoc = producedDoc
                                                activeTool = nextTool
                                            }
                                        )
                                    }
                                    item {
                                        MonkGlassButton(
                                            onClick = { activeTabIndex = if (isThreeTabSinglePdf) 1 else 0 },
                                            modifier = Modifier.fillMaxWidth().testTag("tool_back_to_options")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Back to ${if (isThreeTabSinglePdf) tabs[1] else tabs[0]}")
                                        }
                                    }
                                } else {
                                    item {
                                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                MonkIconBadge(
                                                    icon = PdfToolIcons.forTool(activeTool),
                                                    contentDescription = null,
                                                    accent = PdfToolIcons.accentForCategory(activeTool.category),
                                                    size = 48.dp,
                                                    iconSize = 24.dp
                                                )
                                                Text("No result yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "Configure ${activeTool.shortTitle} and run it to preview, save, share, or chain your output here.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                MonkPrimaryButton(
                                                    onClick = { activeTabIndex = if (isThreeTabSinglePdf) 1 else 0 },
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text("Go to ${if (isThreeTabSinglePdf) tabs[1] else tabs[0]}")
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (showingInputPage) {
                                item {
                                    VaultPdfPickerCard(
                                        label = "Choose PDF for ${activeTool.shortTitle}",
                                        selectedDoc = selectedDoc,
                                        documents = documents,
                                        onSelectDoc = {
                                            selectedDoc = it
                                            activeTabIndex = 1
                                        },
                                        onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) }
                                    )
                                }
                                if (selectedDoc != null) {
                                    item {
                                        MonkPrimaryButton(
                                            onClick = { activeTabIndex = 1 },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Continue to ${tabs[1]} →")
                                        }
                                    }
                                }
                            } else {
                                item {
                                    when (activeTool) {
                                        PdfToolType.MERGE -> MergePanel(
                                            documents = documents,
                                            onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                                            onPreviewDoc = onOpenReader,
                                            onExecute = { list, outName -> viewModel.runMerge(list, outName) }
                                        )

                                        PdfToolType.SPLIT -> SplitPanel(
                                            selectedDoc = selectedDoc,
                                            documents = documents,
                                            onSelectDoc = { selectedDoc = it },
                                            onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                                            onExecute = { doc, byRange, rangeSpec, everyN, evenOdd ->
                                                viewModel.runSplit(doc, byRange, rangeSpec, everyN, evenOdd)
                                            }
                                        )

                                        PdfToolType.ORGANIZE -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                VaultPdfPickerCard(
                                                    label = "Document to Organize",
                                                    selectedDoc = selectedDoc,
                                                    documents = documents,
                                                    onSelectDoc = { selectedDoc = it },
                                                    onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) }
                                                )
                                                selectedDoc?.let { doc ->
                                                    PageOrganizerGrid(
                                                        doc = doc,
                                                        engine = viewModel.engine,
                                                        onApply = { transforms ->
                                                            viewModel.runOrganize(doc, transforms, "${doc.fileName.substringBeforeLast('.')}_organized")
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        PdfToolType.CAMERA_SCAN, PdfToolType.LETTER_STUDIO -> Unit

                                        PdfToolType.IMAGES_TO_PDF -> ImagesToPdfPanel(
                                            defaultPreset = prefs.defaultPagePreset,
                                            defaultQuality = prefs.compressionQuality,
                                            onLaunchCameraScanner = { activeTool = PdfToolType.CAMERA_SCAN },
                                            onExecute = { uris, name, preset, filter, quality, margin, orientation ->
                                                viewModel.runImagesToPdf(uris, name, preset, filter, quality, margin, orientation)
                                            }
                                        )

                                        PdfToolType.DOC_TO_PDF -> DocToPdfPanel(
                                            defaultPreset = prefs.defaultPagePreset,
                                            onExecute = { uri, outName, preset ->
                                                viewModel.runDocToPdf(uri, outName, preset)
                                            }
                                        )

                                        PdfToolType.CREATE_PDF -> CreatePdfPanel(
                                            templates = viewModel.supportPackManager.getTemplatesList(),
                                            defaultPreset = prefs.defaultPagePreset,
                                            onExecute = { title, md, preset ->
                                                viewModel.runCreateMarkdownPdf(title, md, preset)
                                            }
                                        )

                                        PdfToolType.PDF_TO_IMAGES -> PdfToImagesPanel(
                                            selectedDoc = selectedDoc,
                                            documents = documents,
                                            onSelectDoc = { selectedDoc = it },
                                            onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                                            onExecute = { doc, asPng, dpi, gray -> viewModel.runPdfToImagesZip(doc, asPng, dpi, gray) }
                                        )

                                        PdfToolType.PDF_TO_DOCS -> PdfToDocsPanel(
                                            selectedDoc = selectedDoc,
                                            documents = documents,
                                            onSelectDoc = { selectedDoc = it },
                                            onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                                            onExecute = { doc, fmt -> viewModel.runPdfToDocExport(doc, fmt) }
                                        )

                                        PdfToolType.OCR_SCAN -> OcrPanel(
                                            selectedDoc = selectedDoc,
                                            documents = documents,
                                            onSelectDoc = { selectedDoc = it },
                                            onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                                            onExecute = { doc, makePdf -> viewModel.runOcrScan(doc, makePdf) }
                                        )

                                        PdfToolType.VERIFY_SIGNATURE -> VerifySignatureToolPanel(
                                            selectedDoc = selectedDoc,
                                            documents = documents,
                                            onSelectDoc = { selectedDoc = it },
                                            onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) }
                                        )

                                        PdfToolType.CROP_PDF -> CropPdfToolPanel(
                                            selectedDoc = selectedDoc,
                                            documents = documents,
                                            onSelectDoc = { selectedDoc = it },
                                            onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                                            onOpenReader = onOpenReader,
                                            viewModel = viewModel
                                        )

                                        else -> AdvancedToolPanels(
                                            tool = activeTool,
                                            selectedDoc = selectedDoc,
                                            documents = documents,
                                            feedback = feedback,
                                            onSelectDoc = { selectedDoc = it },
                                            onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                                            viewModel = viewModel
                                        )
                                    }
                                }
                                if (feedback.busy || feedback.error != null) {
                                    item {
                                        ToolResultFeedbackCard(
                                            feedback = feedback,
                                            folders = folders,
                                            currentTool = activeTool,
                                            onOpenReader = onOpenReader,
                                            onShareFile = onShareFile,
                                            onSaveToDownloads = { file, mime -> viewModel.saveToDownloads(file, mime) },
                                            onSaveToAppFolder = { resultDoc, targetFolder ->
                                                viewModel.moveDocumentToAppFolder(resultDoc, targetFolder)
                                            },
                                            onChainToTool = { nextTool, producedDoc ->
                                                viewModel.recordPipelineChainStep(activeTool, producedDoc)
                                                selectedDoc = producedDoc
                                                activeTool = nextTool
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MergePanel(
    documents: List<VaultEntity>,
    onImportExternal: () -> Unit,
    onPreviewDoc: (Long) -> Unit,
    onExecute: (List<VaultEntity>, String) -> Unit
) {
    val queue = remember {
        mutableStateListOf<VaultEntity>().apply {
            addAll(documents.take(2))
        }
    }
    LaunchedEffect(documents) {
        val validIds = documents.map { it.id }.toSet()
        queue.removeAll { it.id !in validIds }
        if (queue.isEmpty() && documents.isNotEmpty()) {
            queue.addAll(documents.take(2))
        }
    }
    var outputName by remember { mutableStateOf("Merged_Monk_Doc") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${queue.size} file${if (queue.size == 1) "" else "s"} selected",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            MonkTagBadge(
                text = "${queue.sumOf { it.pageCount }} pages total",
                accent = MaterialTheme.colorScheme.primary
            )
        }

        if (queue.isEmpty()) {
            GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Tap + Add more files or pick Vault PDFs below to build your merge queue.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            queue.forEachIndexed { idx, doc ->
                var thumbBmp by remember(doc.id, doc.filePath) { mutableStateOf<android.graphics.Bitmap?>(null) }
                LaunchedEffect(doc.id, doc.filePath) {
                    if (!doc.isEncrypted) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                val f = File(doc.filePath)
                                if (f.exists()) {
                                    android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                                        android.graphics.pdf.PdfRenderer(pfd).use { r ->
                                            if (r.pageCount > 0) {
                                                r.openPage(0).use { page ->
                                                    val w = 96
                                                    val h = (page.height.toFloat() / page.width.coerceAtLeast(1) * w).toInt().coerceIn(96, 148)
                                                    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                                                    android.graphics.Canvas(bmp).drawColor(android.graphics.Color.WHITE)
                                                    page.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                                    thumbBmp = bmp
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Reorder Stack (Up/Down)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val moved = queue.removeAt(idx)
                                            queue.add(idx - 1, moved)
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < queue.lastIndex) {
                                            val moved = queue.removeAt(idx)
                                            queue.add(idx + 1, moved)
                                        }
                                    },
                                    enabled = idx < queue.lastIndex,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(16.dp))
                                }
                            }
                            // Number Badge
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            // Live Thumbnail
                            Box(
                                modifier = Modifier
                                    .size(width = 40.dp, height = 52.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = thumbBmp
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = doc.fileName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(MonkUiIcons.PdfScroll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(doc.fileName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${com.example.ui.components.formatBytes(doc.sizeBytes)} · ${doc.pageCount} page${if (doc.pageCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { queue.removeAt(idx) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Action Pills: Preview | All N pages
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MonkGlassButton(
                                onClick = { onPreviewDoc(doc.id) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Preview", style = MaterialTheme.typography.labelMedium)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "All ${doc.pageCount} page${if (doc.pageCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // + Add More Files CTA
        MonkGlassButton(
            onClick = onImportExternal,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 13.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add more files")
        }

        if (documents.isNotEmpty()) {
            Text("Quick add from Vault:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(documents) { doc ->
                    FilterChip(
                        selected = queue.any { it.id == doc.id },
                        onClick = { queue.add(doc) },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(doc.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = outputName,
            onValueChange = { outputName = it },
            label = { Text("Output filename") },
            trailingIcon = {
                Text(".pdf", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        MonkPrimaryButton(
            onClick = { onExecute(queue.toList(), outputName) },
            enabled = queue.size >= 2,
            modifier = Modifier.fillMaxWidth().testTag("execute_merge_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Merge ${queue.size} PDFs Offline")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SplitPanel(
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit,
    onExecute: (VaultEntity, Boolean, String, Int, Boolean?) -> Unit
) {
    // 0 = Custom Ranges, 1 = Fixed Interval, 2 = Even Pages, 3 = Odd Pages
    var splitMode by remember { mutableStateOf(0) }
    var rangeSpec by remember { mutableStateOf("1-2, 3") }
    var everyN by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(selectedDoc?.id, selectedDoc?.pageCount) {
        val pages = (selectedDoc?.pageCount ?: 3).coerceAtLeast(1)
        if (everyN > pages.toFloat()) everyN = pages.toFloat()
        rangeSpec = when {
            pages <= 1 -> "1"
            pages == 2 -> "1, 2"
            else -> "1-2, 3"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VaultPdfPickerCard("Source PDF to Split", selectedDoc, documents, onSelectDoc, onImportExternal)
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = splitMode == 0,
                        onClick = { splitMode = 0 },
                        leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Custom Ranges") }
                    )
                    FilterChip(
                        selected = splitMode == 1,
                        onClick = { splitMode = 1 },
                        leadingIcon = { Icon(Icons.Rounded.FormatListNumbered, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Every N Pages") }
                    )
                    FilterChip(
                        selected = splitMode == 2,
                        onClick = { splitMode = 2 },
                        leadingIcon = { Icon(Icons.Rounded.Filter2, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Even Pages") }
                    )
                    FilterChip(
                        selected = splitMode == 3,
                        onClick = { splitMode = 3 },
                        leadingIcon = { Icon(Icons.Rounded.Filter1, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Odd Pages") }
                    )
                }
                when (splitMode) {
                    0 -> OutlinedTextField(
                        value = rangeSpec,
                        onValueChange = { rangeSpec = it },
                        label = { Text("Page ranges or manual split points (e.g. 1-2, 3, 4-5)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    1 -> {
                        Text("Pages per split file: ${everyN.roundToInt()}", style = MaterialTheme.typography.titleSmall)
                        Slider(
                            value = everyN,
                            onValueChange = { everyN = it },
                            valueRange = 1f..(selectedDoc?.pageCount?.coerceAtLeast(2)?.toFloat() ?: 5f)
                        )
                    }
                    2 -> Text("Extracts pages 2, 4, 6, ... into a separate PDF.", style = MaterialTheme.typography.bodySmall)
                    3 -> Text("Extracts pages 1, 3, 5, ... into a separate PDF.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        MonkPrimaryButton(
            onClick = {
                selectedDoc?.let {
                    val evenOdd: Boolean? = when (splitMode) {
                        2 -> true
                        3 -> false
                        else -> null
                    }
                    onExecute(it, splitMode == 0, rangeSpec, everyN.roundToInt(), evenOdd)
                }
            },
            enabled = selectedDoc != null,
            modifier = Modifier.fillMaxWidth().testTag("execute_split_button")
        ) {
            Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Split PDF Now")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImagesToPdfPanel(
    defaultPreset: PagePreset,
    defaultQuality: Int,
    onLaunchCameraScanner: () -> Unit,
    onExecute: (List<Uri>, String, PagePreset, ScanFilterMode, Int, ImageMarginMode, ImageOrientationMode) -> Unit
) {
    val pickedUris = remember { mutableStateListOf<Uri>() }
    var outName by remember { mutableStateOf("Scanned_Monk_PDF") }
    var preset by remember { mutableStateOf(defaultPreset) }
    var filterMode by remember { mutableStateOf(ScanFilterMode.MAGIC_CONTRAST) }
    var marginMode by remember { mutableStateOf(ImageMarginMode.NARROW) }
    var orientation by remember { mutableStateOf(ImageOrientationMode.AUTO) }
    var quality by remember { mutableFloatStateOf(defaultQuality.toFloat()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
        pickedUris.addAll(uris)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Selected Photos (${pickedUris.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonkGlassButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("pick_images_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photos")
                    }
                    MonkGlassButton(
                        onClick = onLaunchCameraScanner,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("open_camera_scanner_from_images")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scan Camera")
                    }
                }
                Text("Scan Enhancement Filter", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScanFilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { filterMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text("Page Size & Orientation", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PagePreset.entries.forEach { p ->
                        FilterChip(selected = preset == p, onClick = { preset = p }, label = { Text(p.name) })
                    }
                    ImageOrientationMode.entries.forEach { o ->
                        FilterChip(selected = orientation == o, onClick = { orientation = o }, label = { Text(o.label) })
                    }
                }
                Text("Page Margins", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ImageMarginMode.entries.forEach { m ->
                        FilterChip(selected = marginMode == m, onClick = { marginMode = m }, label = { Text(m.label) })
                    }
                }
                Text("Image Quality: ${quality.roundToInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(value = quality, onValueChange = { quality = it }, valueRange = 30f..100f)
            }
        }
        OutlinedTextField(
            value = outName,
            onValueChange = { outName = it },
            label = { Text("Output PDF Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        MonkPrimaryButton(
            onClick = { onExecute(pickedUris.toList(), outName, preset, filterMode, quality.roundToInt(), marginMode, orientation) },
            enabled = pickedUris.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().testTag("execute_images_to_pdf")
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Build PDF from ${pickedUris.size} Image(s)")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DocToPdfPanel(
    defaultPreset: PagePreset,
    onExecute: (Uri, String, PagePreset) -> Unit
) {
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var outName by remember { mutableStateOf("") }
    var preset by remember { mutableStateOf(defaultPreset) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pickedUri = uri
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Supported Offline Formats (8)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("docx", "odt", "epub", "md", "html", "csv", "json", "txt").forEach { ext ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = PdfToolIcons.forExportFormat(ext),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            MonkTagBadge(text = ext.uppercase(), accent = InfoCobalt)
                        }
                    }
                }
                MonkGlassButton(
                    onClick = { docPicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth().testTag("pick_doc_to_pdf_button")
                ) {
                    Icon(MonkUiIcons.PdfScroll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        pickedUri?.lastPathSegment?.substringAfterLast('/')?.let { "Selected: $it" }
                            ?: "Choose Document File"
                    )
                }
                Text("Paper Size", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PagePreset.entries.forEach { p ->
                        FilterChip(
                            selected = preset == p,
                            onClick = { preset = p },
                            leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(p.label) }
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = outName,
            onValueChange = { outName = it },
            label = { Text("Custom Output Name (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        MonkPrimaryButton(
            onClick = { pickedUri?.let { onExecute(it, outName, preset) } },
            enabled = pickedUri != null,
            modifier = Modifier.fillMaxWidth().testTag("execute_doc_to_pdf")
        ) {
            Icon(Icons.Rounded.Transform, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Convert Document to PDF")
        }
    }
}

@Composable
private fun CreatePdfPanel(
    templates: List<Pair<String, String>>,
    defaultPreset: PagePreset,
    onExecute: (String, String, PagePreset) -> Unit
) {
    var title by remember { mutableStateOf("My_Offline_Document") }
    var body by remember { mutableStateOf(templates.firstOrNull()?.second ?: "# Document Title\n\nWrite Markdown here.") }
    val preset = defaultPreset

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Templates", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(templates) { (name, content) ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                title = name.replace(' ', '_')
                                body = content
                            },
                            label = { Text(name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("PDF Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Markdown / Rich Text Body") },
                    minLines = 6,
                    maxLines = 14,
                    modifier = Modifier.fillMaxWidth().testTag("create_pdf_body_input")
                )
            }
        }
        MonkPrimaryButton(
            onClick = { onExecute(title, body, preset) },
            modifier = Modifier.fillMaxWidth().testTag("execute_create_pdf")
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Generate Styled PDF")
        }
    }
}

@Composable
private fun PdfToImagesPanel(
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit,
    onExecute: (VaultEntity, Boolean, Int, Boolean) -> Unit
) {
    var asPng by remember { mutableStateOf(true) }
    var dpiWidth by remember { mutableFloatStateOf(1400f) }
    var grayscale by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VaultPdfPickerCard("Source PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = asPng,
                        onClick = { asPng = true },
                        leadingIcon = { Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("PNG (Lossless)") }
                    )
                    FilterChip(
                        selected = !asPng,
                        onClick = { asPng = false },
                        leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("JPG (Compact)") }
                    )
                }
                Text("Render Width: ${dpiWidth.roundToInt()} px", style = MaterialTheme.typography.titleSmall)
                Slider(value = dpiWidth, onValueChange = { dpiWidth = it }, valueRange = 720f..2200f)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Export in Grayscale", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = grayscale, onCheckedChange = { grayscale = it })
                }
            }
        }
        MonkPrimaryButton(
            onClick = { selectedDoc?.let { onExecute(it, asPng, dpiWidth.roundToInt(), grayscale) } },
            enabled = selectedDoc != null,
            modifier = Modifier.fillMaxWidth().testTag("execute_pdf_to_images")
        ) {
            Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Export All Pages as ZIP")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PdfToDocsPanel(
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit,
    onExecute: (VaultEntity, String) -> Unit
) {
    var format by remember { mutableStateOf("docx") }
    val formats = listOf(
        Triple("docx", "Word (.docx)", "Editable document paragraphs"),
        Triple("rtf", "Rich Text (.rtf)", "Universal formatted text file"),
        Triple("xlsx", "Excel (.xlsx)", "Spreadsheet rows & tables"),
        Triple("pptx", "PowerPoint (.pptx)", "Slide deck from document sections"),
        Triple("md", "Markdown (.md)", "Headings, lists & clean plain markup"),
        Triple("html", "Web (.html)", "Self-contained styled web page"),
        Triple("txt", "Plain Text (.txt)", "Raw universal UTF-8 text"),
        Triple("csv", "CSV Lines (.csv)", "Line-by-line spreadsheet rows"),
        Triple("json", "JSON Data (.json)", "Structured page-indexed JSON")
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VaultPdfPickerCard("Source PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Target Export Format (9)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    formats.forEach { (ext, label, _) ->
                        FilterChip(
                            selected = format == ext,
                            onClick = { format = ext },
                            leadingIcon = {
                                Icon(
                                    imageVector = PdfToolIcons.forExportFormat(ext),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(label) }
                        )
                    }
                }
                val activeDesc = formats.firstOrNull { it.first == format }?.third.orEmpty()
                Text(activeDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        MonkPrimaryButton(
            onClick = { selectedDoc?.let { onExecute(it, format) } },
            enabled = selectedDoc != null,
            modifier = Modifier.fillMaxWidth().testTag("execute_pdf_to_doc")
        ) {
            Icon(PdfToolIcons.forExportFormat(format), contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Convert PDF to .${format.uppercase()}")
        }
    }
}

@Composable
private fun OcrPanel(
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit,
    onExecute: (VaultEntity, Boolean) -> Unit
) {
    var alsoBuildPdf by remember { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VaultPdfPickerCard("Scanned / Image PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("OCR Output Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    MonkTagBadge(text = "TESSERACT • ENG", accent = SuccessEmerald)
                }
                MonkSelectableTile(
                    selected = alsoBuildPdf,
                    onClick = { alsoBuildPdf = true },
                    title = "Searchable PDF + Text",
                    subtitle = "Saves recognized text as a selectable & searchable PDF in Vault",
                    badge = "RECOMMENDED",
                    icon = Icons.Rounded.DocumentScanner,
                    accent = MaterialTheme.colorScheme.primary
                )
                MonkSelectableTile(
                    selected = !alsoBuildPdf,
                    onClick = { alsoBuildPdf = false },
                    title = "Plain Text Extraction Only",
                    subtitle = "Fast offline recognition returning copyable text summary",
                    badge = "TEXT ONLY",
                    icon = Icons.Rounded.TextFields,
                    accent = InfoCobalt
                )
            }
        }
        MonkPrimaryButton(
            onClick = { selectedDoc?.let { onExecute(it, alsoBuildPdf) } },
            enabled = selectedDoc != null,
            modifier = Modifier.fillMaxWidth().testTag("execute_ocr")
        ) {
            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Run Offline Tesseract OCR")
        }
    }
}
