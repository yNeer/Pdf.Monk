package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import com.example.data.local.PagePreset
import com.example.data.local.UserPreferences
import com.example.data.local.VaultEntity
import com.example.pdf.PdfToolType
import com.example.pdf.ScanFilterMode
import com.example.ui.MainViewModel
import com.example.ui.ToolUiFeedback
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkBackgroundAura
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.PlayfulBabyMonkVector
import java.io.File
import kotlin.math.roundToInt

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

    if (tool == PdfToolType.LETTER_STUDIO) {
        DocumentStudioScreen(
            folders = folders,
            feedback = feedback,
            viewModel = viewModel,
            onBack = onBack,
            onOpenReader = onOpenReader,
            onShareFile = onShareFile
        )
        return
    }

    LaunchedEffect(tool) {
        viewModel.resetToolFeedback()
    }

    MonkBackgroundAura {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text(tool.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        MonkSquircleIconButton(
                            onClick = onBack,
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.padding(start = 6.dp).testTag("tool_back")
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    )
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 10.dp,
                    bottom = innerPadding.calculateBottomPadding() + 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PlayfulBabyMonkVector(role = tool.monkRole, size = 86.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MonkTagBadge(text = "${tool.category.title}  |  ${tool.badge}")
                                Text(tool.title, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    tool.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    when (tool) {
                        PdfToolType.MERGE -> MergePanel(
                            documents = documents,
                            onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                            onExecute = { list, outName -> viewModel.runMerge(list, outName) }
                        )

                        PdfToolType.SPLIT -> SplitPanel(
                            selectedDoc = selectedDoc,
                            documents = documents,
                            onSelectDoc = { selectedDoc = it },
                            onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                            onExecute = { doc, byRange, rangeSpec, everyN ->
                                viewModel.runSplit(doc, byRange, rangeSpec, everyN)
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

                        PdfToolType.IMAGES_TO_PDF -> ImagesToPdfPanel(
                            defaultPreset = prefs.defaultPagePreset,
                            defaultQuality = prefs.compressionQuality,
                            onExecute = { uris, name, preset, filter, quality ->
                                viewModel.runImagesToPdf(uris, name, preset, filter, quality)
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
                            onExecute = { doc, asPng, dpi -> viewModel.runPdfToImagesZip(doc, asPng, dpi) }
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

                        else -> AdvancedToolPanels(
                            tool = tool,
                            selectedDoc = selectedDoc,
                            documents = documents,
                            feedback = feedback,
                            onSelectDoc = { selectedDoc = it },
                            onImportExternal = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                            viewModel = viewModel
                        )
                    }
                }

                item {
                    ToolResultFeedbackCard(
                        feedback = feedback,
                        folders = folders,
                        onOpenReader = onOpenReader,
                        onShareFile = onShareFile,
                        onSaveToDownloads = { file, mime -> viewModel.saveToDownloads(file, mime) },
                        onSaveToAppFolder = { resultDoc, targetFolder ->
                            viewModel.moveDocumentToAppFolder(resultDoc, targetFolder)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MergePanel(
    documents: List<VaultEntity>,
    onImportExternal: () -> Unit,
    onExecute: (List<VaultEntity>, String) -> Unit
) {
    val queue = remember(documents) {
        mutableStateListOf<VaultEntity>().apply {
            addAll(documents.take(2))
        }
    }
    var outputName by remember { mutableStateOf("Merged_Monk_Doc") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Merge Queue (${queue.size})", style = MaterialTheme.typography.titleMedium)
                    MonkGlassButton(
                        onClick = onImportExternal,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(MonkUiIcons.PdfScroll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import")
                    }
                }

                if (queue.isEmpty()) {
                    Text("Tap Vault documents below to add them to the merge queue.", style = MaterialTheme.typography.bodySmall)
                } else {
                    queue.forEachIndexed { idx, doc ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${idx + 1}. ${doc.fileName} (${doc.pageCount}p)", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val moved = queue.removeAt(idx)
                                        queue.add(idx - 1, moved)
                                    }
                                },
                                enabled = idx > 0
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (idx < queue.lastIndex) {
                                        val moved = queue.removeAt(idx)
                                        queue.add(idx + 1, moved)
                                    }
                                },
                                enabled = idx < queue.lastIndex
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { queue.removeAt(idx) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (documents.isNotEmpty()) {
                    Text("Add from Vault:", style = MaterialTheme.typography.labelMedium)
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
            }
        }

        OutlinedTextField(
            value = outputName,
            onValueChange = { outputName = it },
            label = { Text("Output PDF Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        MonkPrimaryButton(
            onClick = { onExecute(queue.toList(), outputName) },
            enabled = queue.size >= 2,
            modifier = Modifier.fillMaxWidth().testTag("execute_merge_button")
        ) {
            Text("Merge ${queue.size} PDFs Offline")
        }
    }
}

@Composable
private fun SplitPanel(
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit,
    onExecute: (VaultEntity, Boolean, String, Int) -> Unit
) {
    var byRanges by remember { mutableStateOf(true) }
    var rangeSpec by remember { mutableStateOf("1-2, 3") }
    var everyN by remember { mutableFloatStateOf(1f) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VaultPdfPickerCard("Source PDF to Split", selectedDoc, documents, onSelectDoc, onImportExternal)
        GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = byRanges, onClick = { byRanges = true }, label = { Text("Custom Ranges") })
                    FilterChip(selected = !byRanges, onClick = { byRanges = false }, label = { Text("Every N Pages") })
                }
                if (byRanges) {
                    OutlinedTextField(
                        value = rangeSpec,
                        onValueChange = { rangeSpec = it },
                        label = { Text("Page ranges (e.g. 1-2, 3, 4-5)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("Pages per split file: ${everyN.roundToInt()}", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = everyN,
                        onValueChange = { everyN = it },
                        valueRange = 1f..(selectedDoc?.pageCount?.coerceAtLeast(2)?.toFloat() ?: 5f)
                    )
                }
            }
        }
        MonkPrimaryButton(
            onClick = { selectedDoc?.let { onExecute(it, byRanges, rangeSpec, everyN.roundToInt()) } },
            enabled = selectedDoc != null,
            modifier = Modifier.fillMaxWidth().testTag("execute_split_button")
        ) {
            Text("Split PDF Now")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImagesToPdfPanel(
    defaultPreset: PagePreset,
    defaultQuality: Int,
    onExecute: (List<Uri>, String, PagePreset, ScanFilterMode, Int) -> Unit
) {
    val pickedUris = remember { mutableStateListOf<Uri>() }
    var outName by remember { mutableStateOf("Scanned_Monk_PDF") }
    var preset by remember { mutableStateOf(defaultPreset) }
    var filterMode by remember { mutableStateOf(ScanFilterMode.MAGIC_CONTRAST) }
    var quality by remember { mutableFloatStateOf(defaultQuality.toFloat()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
        pickedUris.addAll(uris)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Selected Photos (${pickedUris.size})", style = MaterialTheme.typography.titleMedium)
                    MonkGlassButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("pick_images_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photos")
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
                Text("Page Size", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PagePreset.entries.forEach { p ->
                        FilterChip(selected = preset == p, onClick = { preset = p }, label = { Text(p.name) })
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
            onClick = { onExecute(pickedUris.toList(), outName, preset, filterMode, quality.roundToInt()) },
            enabled = pickedUris.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().testTag("execute_images_to_pdf")
        ) {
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Supported Offline Formats", style = MaterialTheme.typography.titleMedium)
                Text(
                    "DOCX, ODT, EPUB, Markdown (.md), HTML, CSV, JSON, and Plain Text (.txt).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MonkGlassButton(
                    onClick = { docPicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth().testTag("pick_doc_to_pdf_button")
                ) {
                    Icon(MonkUiIcons.PdfScroll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (pickedUri != null) "Document Selected (Tap to Change)" else "Choose Document File")
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PagePreset.A4, PagePreset.LETTER).forEach { p ->
                        FilterChip(selected = preset == p, onClick = { preset = p }, label = { Text(p.label) })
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Load Support Pack Template:", style = MaterialTheme.typography.labelLarge)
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
            minLines = 7,
            maxLines = 14,
            modifier = Modifier.fillMaxWidth().testTag("create_pdf_body_input")
        )
        MonkPrimaryButton(
            onClick = { onExecute(title, body, preset) },
            modifier = Modifier.fillMaxWidth().testTag("execute_create_pdf")
        ) {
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
    onExecute: (VaultEntity, Boolean, Int) -> Unit
) {
    var asPng by remember { mutableStateOf(true) }
    var dpiWidth by remember { mutableFloatStateOf(1400f) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VaultPdfPickerCard("Source PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
        GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = asPng, onClick = { asPng = true }, label = { Text("PNG (Lossless)") })
                    FilterChip(selected = !asPng, onClick = { asPng = false }, label = { Text("JPG (Compact)") })
                }
                Text("Render Width: ${dpiWidth.roundToInt()} px", style = MaterialTheme.typography.titleSmall)
                Slider(value = dpiWidth, onValueChange = { dpiWidth = it }, valueRange = 720f..2200f)
            }
        }
        MonkPrimaryButton(
            onClick = { selectedDoc?.let { onExecute(it, asPng, dpiWidth.roundToInt()) } },
            enabled = selectedDoc != null,
            modifier = Modifier.fillMaxWidth().testTag("execute_pdf_to_images")
        ) {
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
    val formats = listOf("docx" to "Word (.docx)", "md" to "Markdown (.md)", "html" to "Web (.html)", "txt" to "Plain Text (.txt)")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VaultPdfPickerCard("Source PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
        GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Target Export Format", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    formats.forEach { (ext, label) ->
                        FilterChip(selected = format == ext, onClick = { format = ext }, label = { Text(label) })
                    }
                }
            }
        }
        MonkPrimaryButton(
            onClick = { selectedDoc?.let { onExecute(it, format) } },
            enabled = selectedDoc != null,
            modifier = Modifier.fillMaxWidth().testTag("execute_pdf_to_doc")
        ) {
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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VaultPdfPickerCard("Scanned / Image PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
        GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Also create clean Text PDF", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Saves recognized text as a selectable PDF in Vault", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = alsoBuildPdf, onCheckedChange = { alsoBuildPdf = it })
            }
        }
        MonkPrimaryButton(
            onClick = { selectedDoc?.let { onExecute(it, alsoBuildPdf) } },
            enabled = selectedDoc != null,
            modifier = Modifier.fillMaxWidth().testTag("execute_ocr")
        ) {
            Text("Run Offline ML Kit OCR")
        }
    }
}
