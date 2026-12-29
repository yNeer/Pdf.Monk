package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VaultEntity
import com.example.pdf.DocumentStudioTemplates
import com.example.pdf.StudioElement
import com.example.pdf.StudioFontFamily
import com.example.pdf.StudioPageSize
import com.example.pdf.StudioPaperStyle
import com.example.pdf.StudioTemplateKind
import com.example.pdf.StudioTextAlign
import com.example.ui.MainViewModel
import com.example.ui.ToolUiFeedback
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkBackgroundAura
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkQuickActionTile
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkTagBadge
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkAmberAccent
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentStudioScreen(
    folders: List<String>,
    feedback: ToolUiFeedback,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenReader: (Long) -> Unit,
    onShareFile: (File, String) -> Unit
) {
    val context = LocalContext.current
    var nextId by remember { mutableLongStateOf(500L) }
    fun allocateId(): Long = nextId++

    var docTitle by remember { mutableStateOf(StudioTemplateKind.LEAVE_APPLICATION.defaultFileName) }
    var activeTemplate by remember { mutableStateOf(StudioTemplateKind.LEAVE_APPLICATION) }
    var pageSize by remember { mutableStateOf(StudioPageSize.A4) }
    var paperStyle by remember { mutableStateOf(StudioPaperStyle.SAFFRON_HEADER) }

    val elements = remember {
        mutableStateListOf<StudioElement>().apply {
            addAll(DocumentStudioTemplates.buildTemplate(StudioTemplateKind.LEAVE_APPLICATION, 100L))
        }
    }
    var selectedElementId by remember { mutableStateOf<Long?>(elements.firstOrNull()?.id) }
    var editingTextElement by remember { mutableStateOf<StudioElement.TextElement?>(null) }
    var editingTableElement by remember { mutableStateOf<StudioElement.TableElement?>(null) }
    var signatureDialogOpen by remember { mutableStateOf(false) }
    var copiedImageElement by remember { mutableStateOf<StudioElement.ImageElement?>(null) }

    LaunchedEffect(Unit) {
        viewModel.resetToolFeedback()
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()?.let { raw ->
                val maxDim = 1280
                val scaled: Bitmap = if (raw.width > maxDim || raw.height > maxDim) {
                    val ratio = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height)
                    Bitmap.createScaledBitmap(
                        raw,
                        (raw.width * ratio).roundToInt().coerceAtLeast(1),
                        (raw.height * ratio).roundToInt().coerceAtLeast(1),
                        true
                    ).also { if (it !== raw) raw.recycle() }
                } else {
                    raw
                }
                val newId = allocateId()
                elements.add(
                    StudioElement.ImageElement(
                        id = newId,
                        xFraction = 0.30f,
                        yFraction = 0.38f,
                        widthFraction = 0.38f,
                        bitmap = scaled,
                        label = "Photo",
                        roundedCorners = true
                    )
                )
                selectedElementId = newId
            } ?: viewModel.postMessage("Could not load selected image")
        }
    }

    val selectedElement = elements.firstOrNull { it.id == selectedElementId }

    fun updateElement(updated: StudioElement) {
        val idx = elements.indexOfFirst { it.id == updated.id }
        if (idx >= 0) elements[idx] = updated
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
                            Column {
                                Text("Word & Canvas Studio", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "Drag elements • Tap to edit • Export PDF & Word",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        },
                        navigationIcon = {
                            MonkSquircleIconButton(
                                onClick = onBack,
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.padding(start = 6.dp).testTag("studio_back")
                            )
                        },
                        actions = {
                            MonkPrimaryButton(
                                onClick = {
                                    viewModel.runExportStudioPdf(
                                        elements = elements.toList(),
                                        outputName = docTitle,
                                        pageSize = pageSize,
                                        paperStyle = paperStyle
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.padding(end = 8.dp).testTag("studio_top_export_pdf")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("PDF")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = glass.navIslandSurface.copy(alpha = 0.90f),
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                            actionIconContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = glass.glassBorder.copy(alpha = 0.65f)
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = innerPadding.calculateTopPadding() + 14.dp,
                        bottom = innerPadding.calculateBottomPadding() + 48.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                // 1. Starter Templates & Paper Presets
                item {
                    GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Layouts & Paper", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable {
                                                activeTemplate = StudioTemplateKind.PURE_BLANK
                                                docTitle = StudioTemplateKind.PURE_BLANK.defaultFileName
                                                paperStyle = StudioPaperStyle.CLASSIC_WHITE
                                                elements.clear()
                                                selectedElementId = null
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                            .testTag("studio_clear_blank_white")
                                    ) {
                                        Text(
                                            "Clear Blank",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    MonkTagBadge(text = if (elements.isEmpty()) "Pure White" else "${elements.size} Layers")
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StudioTemplateKind.entries) { tpl ->
                                    FilterChip(
                                        selected = activeTemplate == tpl,
                                        onClick = {
                                            activeTemplate = tpl
                                            docTitle = tpl.defaultFileName
                                            if (tpl == StudioTemplateKind.PURE_BLANK) {
                                                paperStyle = StudioPaperStyle.CLASSIC_WHITE
                                            }
                                            elements.clear()
                                            elements.addAll(DocumentStudioTemplates.buildTemplate(tpl, allocateId()))
                                            nextId += 30L
                                            selectedElementId = elements.firstOrNull()?.id
                                        },
                                        label = { Text(tpl.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MonkOrangePrimary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("studio_tpl_${tpl.name.lowercase()}")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = docTitle,
                                onValueChange = { docTitle = it },
                                label = { Text("Document File Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("studio_title_input")
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StudioPageSize.entries) { sz ->
                                    FilterChip(
                                        selected = pageSize == sz,
                                        onClick = { pageSize = sz },
                                        label = { Text(sz.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MonkOrangePrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                                items(StudioPaperStyle.entries) { style ->
                                    FilterChip(
                                        selected = paperStyle == style,
                                        onClick = { paperStyle = style },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(style.accentArgb))
                                                    .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                            )
                                        },
                                        label = { Text(style.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MonkOrangePrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Live Interactive Canva / Word Page Canvas
                item {
                    StudioPagePreviewCanvas(
                        elements = elements,
                        selectedId = selectedElementId,
                        pageSize = pageSize,
                        paperStyle = paperStyle,
                        onSelectElement = { id ->
                            if (selectedElementId == id) {
                                when (val el = elements.firstOrNull { it.id == id }) {
                                    is StudioElement.TextElement -> editingTextElement = el
                                    is StudioElement.TableElement -> editingTableElement = el
                                    else -> Unit
                                }
                            } else {
                                selectedElementId = id
                            }
                        },
                        onMoveElement = { id, dxFrac, dyFrac ->
                            val idx = elements.indexOfFirst { it.id == id }
                            if (idx >= 0) {
                                val current = elements[idx]
                                val maxX = (0.96f - current.widthFraction).coerceAtLeast(0.04f)
                                val nx = (current.xFraction + dxFrac).coerceIn(0.02f, maxX)
                                val ny = (current.yFraction + dyFrac).coerceIn(0.02f, 0.92f)
                                elements[idx] = when (current) {
                                    is StudioElement.TextElement -> current.copy(xFraction = nx, yFraction = ny)
                                    is StudioElement.ImageElement -> current.copy(xFraction = nx, yFraction = ny)
                                    is StudioElement.DividerElement -> current.copy(xFraction = nx, yFraction = ny)
                                    is StudioElement.TableElement -> current.copy(xFraction = nx, yFraction = ny)
                                }
                            }
                        },
                        onClearSelection = { selectedElementId = null }
                    )
                }

                // 2b. Quick Office Formatting Ribbon (one-tap B / I / U / Size / Bullet)
                item {
                    val activeText = selectedElement as? StudioElement.TextElement
                    AnimatedVisibility(visible = activeText != null) {
                        activeText?.let { t ->
                            GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    item {
                                        FilterChip(
                                            selected = t.bold,
                                            onClick = { updateElement(t.copy(bold = !t.bold)) },
                                            leadingIcon = { Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", modifier = Modifier.size(16.dp)) },
                                            label = { Text("B", fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MonkOrangePrimary,
                                                selectedLabelColor = Color.White,
                                                selectedLeadingIconColor = Color.White
                                            )
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = t.italic,
                                            onClick = { updateElement(t.copy(italic = !t.italic)) },
                                            leadingIcon = { Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", modifier = Modifier.size(16.dp)) },
                                            label = { Text("I", fontStyle = FontStyle.Italic) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MonkOrangePrimary,
                                                selectedLabelColor = Color.White,
                                                selectedLeadingIconColor = Color.White
                                            )
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = t.underline,
                                            onClick = { updateElement(t.copy(underline = !t.underline)) },
                                            leadingIcon = { Icon(Icons.Rounded.FormatUnderlined, contentDescription = "Underline", modifier = Modifier.size(16.dp)) },
                                            label = { Text("U", textDecoration = TextDecoration.Underline) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MonkOrangePrimary,
                                                selectedLabelColor = Color.White,
                                                selectedLeadingIconColor = Color.White
                                            )
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                updateElement(t.copy(fontSizePt = (t.fontSizePt - 1f).coerceAtLeast(8f)))
                                            },
                                            label = { Text("A-") }
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                updateElement(t.copy(fontSizePt = (t.fontSizePt + 1f).coerceAtMost(40f)))
                                            },
                                            label = { Text("A+ ${t.fontSizePt.roundToInt()}") }
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                val bulleted = t.text.lines().joinToString("\n") { line ->
                                                    if (line.isBlank() || line.trimStart().startsWith("• ")) line else "• $line"
                                                }
                                                updateElement(t.copy(text = bulleted))
                                            },
                                            label = { Text("• List") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Insert Toolbar (Canva / Apple Pages Quick Element Dock)
                item {
                    GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Insert Studio Element", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MonkQuickActionTile(
                                    icon = Icons.Rounded.TextFields,
                                    label = "Text",
                                    accent = MonkOrangePrimary,
                                    onClick = {
                                        val id = allocateId()
                                        val created = StudioElement.TextElement(
                                            id = id,
                                            xFraction = 0.08f,
                                            yFraction = 0.48f,
                                            widthFraction = 0.80f,
                                            text = "Tap Edit Text to write your paragraph, heading, or note.",
                                            fontSizePt = 12f
                                        )
                                        elements.add(created)
                                        selectedElementId = id
                                        editingTextElement = created
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "studio_add_text"
                                )
                                MonkQuickActionTile(
                                    icon = Icons.Rounded.TableChart,
                                    label = "Table",
                                    accent = MonkOrangePrimary,
                                    onClick = {
                                        val id = allocateId()
                                        val created = StudioElement.TableElement(
                                            id = id,
                                            xFraction = 0.08f,
                                            yFraction = 0.42f,
                                            widthFraction = 0.84f,
                                            rows = listOf(
                                                listOf("Item", "Qty", "Amount"),
                                                listOf("Item 1", "1", "0.00"),
                                                listOf("Item 2", "1", "0.00")
                                            ),
                                            headerRow = true,
                                            headerBgArgb = 0xFFFFF1E8.toInt(),
                                            borderColorArgb = 0xFFE7CFC0.toInt(),
                                            textColorArgb = 0xFF1F1611.toInt(),
                                            fontSizePt = 9.5f,
                                            rowHeightPt = 22f
                                        )
                                        elements.add(created)
                                        selectedElementId = id
                                        editingTableElement = created
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "studio_add_table"
                                )
                                MonkQuickActionTile(
                                    icon = Icons.Rounded.AddPhotoAlternate,
                                    label = "Photo",
                                    accent = InfoCobalt,
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "studio_add_photo"
                                )
                                MonkQuickActionTile(
                                    icon = Icons.Rounded.Draw,
                                    label = "Sign",
                                    accent = SuccessEmerald,
                                    onClick = { signatureDialogOpen = true },
                                    modifier = Modifier.weight(1f),
                                    testTag = "studio_add_signature"
                                )
                                MonkQuickActionTile(
                                    icon = Icons.Rounded.HorizontalRule,
                                    label = "Line",
                                    accent = MonkAmberAccent,
                                    onClick = {
                                        val id = allocateId()
                                        elements.add(
                                            StudioElement.DividerElement(
                                                id = id,
                                                xFraction = 0.08f,
                                                yFraction = 0.56f,
                                                widthFraction = 0.84f,
                                                colorArgb = paperStyle.accentArgb,
                                                thicknessPt = 1.6f
                                            )
                                        )
                                        selectedElementId = id
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "studio_add_divider"
                                )
                                if (copiedImageElement != null) {
                                    MonkQuickActionTile(
                                        icon = Icons.Rounded.AddPhotoAlternate,
                                        label = "Paste",
                                        accent = MonkOrangePrimary,
                                        onClick = {
                                            copiedImageElement?.let { img ->
                                                val copyId = allocateId()
                                                elements.add(
                                                    img.copy(
                                                        id = copyId,
                                                        xFraction = (img.xFraction + 0.04f).coerceAtMost(0.8f),
                                                        yFraction = (img.yFraction + 0.04f).coerceAtMost(0.85f)
                                                    )
                                                )
                                                selectedElementId = copyId
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "studio_paste_image_dock"
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Contextual Word / Canva Element Formatting Inspector
                item {
                    AnimatedVisibility(visible = selectedElement != null) {
                        selectedElement?.let { el ->
                            StudioElementInspector(
                                element = el,
                                onUpdate = { updateElement(it) },
                                onEditTextRequest = { editingTextElement = it },
                                onEditTableRequest = { editingTableElement = it },
                                onBringToFront = {
                                    val idx = elements.indexOfFirst { it.id == el.id }
                                    if (idx >= 0 && idx < elements.lastIndex) {
                                        val moved = elements.removeAt(idx)
                                        elements.add(moved)
                                    }
                                },
                                onDuplicate = {
                                    val copyId = allocateId()
                                    val dup: StudioElement = when (el) {
                                        is StudioElement.TextElement -> el.copy(
                                            id = copyId,
                                            xFraction = (el.xFraction + 0.03f).coerceAtMost(0.8f),
                                            yFraction = (el.yFraction + 0.04f).coerceAtMost(0.88f)
                                        )
                                        is StudioElement.ImageElement -> el.copy(
                                            id = copyId,
                                            xFraction = (el.xFraction + 0.03f).coerceAtMost(0.8f),
                                            yFraction = (el.yFraction + 0.04f).coerceAtMost(0.88f)
                                        )
                                        is StudioElement.DividerElement -> el.copy(
                                            id = copyId,
                                            yFraction = (el.yFraction + 0.04f).coerceAtMost(0.90f)
                                        )
                                        is StudioElement.TableElement -> el.copy(
                                            id = copyId,
                                            xFraction = (el.xFraction + 0.02f).coerceAtMost(0.8f),
                                            yFraction = (el.yFraction + 0.04f).coerceAtMost(0.85f)
                                        )
                                    }
                                    elements.add(dup)
                                    selectedElementId = copyId
                                },
                                onDelete = {
                                    elements.removeAll { it.id == el.id }
                                    selectedElementId = elements.lastOrNull()?.id
                                },
                                hasCopiedImage = copiedImageElement != null,
                                onCopyImage = { img ->
                                    copiedImageElement = img
                                },
                                onPasteImage = {
                                    copiedImageElement?.let { img ->
                                        val copyId = allocateId()
                                        elements.add(
                                            img.copy(
                                                id = copyId,
                                                xFraction = (img.xFraction + 0.04f).coerceAtMost(0.8f),
                                                yFraction = (img.yFraction + 0.04f).coerceAtMost(0.85f)
                                            )
                                        )
                                        selectedElementId = copyId
                                    }
                                }
                            )
                        }
                    }
                }

                // 5. Export Actions (PDF to Vault + Word .docx)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MonkPrimaryButton(
                            onClick = {
                                viewModel.runExportStudioPdf(
                                    elements = elements.toList(),
                                    outputName = docTitle,
                                    pageSize = pageSize,
                                    paperStyle = paperStyle
                                )
                            },
                            enabled = elements.isNotEmpty(),
                            modifier = Modifier.weight(1f).testTag("studio_save_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save PDF to Vault")
                        }

                        MonkGlassButton(
                            onClick = {
                                viewModel.runExportStudioDocx(
                                    elements = elements.toList(),
                                    outputName = docTitle
                                )
                            },
                            enabled = elements.any { it is StudioElement.TextElement || it is StudioElement.TableElement },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("studio_export_docx_button")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Word")
                        }
                    }
                }

                // 6. Completed Output Card (Open / Folder / Downloads / Share)
                item {
                    ToolResultFeedbackCard(
                        feedback = feedback,
                        folders = folders,
                        onOpenReader = onOpenReader,
                        onShareFile = onShareFile,
                        onSaveToDownloads = { file, mime -> viewModel.saveToDownloads(file, mime) },
                        onSaveToAppFolder = { resultDoc: VaultEntity, targetFolder: String ->
                            viewModel.moveDocumentToAppFolder(resultDoc, targetFolder)
                        }
                    )
                }
            }
        }
    }
    }

    editingTextElement?.let { target ->
        StudioTextEditDialog(
            initialText = target.text,
            onDismiss = { editingTextElement = null },
            onSave = { updatedText ->
                updateElement(target.copy(text = updatedText))
                editingTextElement = null
            }
        )
    }

    editingTableElement?.let { target ->
        StudioTableEditDialog(
            initialRows = target.rows,
            onDismiss = { editingTableElement = null },
            onSave = { updatedRows ->
                updateElement(target.copy(rows = updatedRows))
                editingTableElement = null
            }
        )
    }

    if (signatureDialogOpen) {
        StudioSignatureInsertDialog(
            onDismiss = { signatureDialogOpen = false },
            onInsertSignature = { bmp ->
                val id = allocateId()
                elements.add(
                    StudioElement.ImageElement(
                        id = id,
                        xFraction = 0.08f,
                        yFraction = 0.78f,
                        widthFraction = 0.28f,
                        bitmap = bmp,
                        label = "Signature",
                        isSignature = true
                    )
                )
                selectedElementId = id
                signatureDialogOpen = false
            }
        )
    }
}

@Composable
private fun StudioPagePreviewCanvas(
    elements: List<StudioElement>,
    selectedId: Long?,
    pageSize: StudioPageSize,
    paperStyle: StudioPaperStyle,
    onSelectElement: (Long) -> Unit,
    onMoveElement: (Long, Float, Float) -> Unit,
    onClearSelection: () -> Unit
) {
    val density = LocalDensity.current
    val aspect = pageSize.widthPt / pageSize.heightPt

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .shadow(14.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Color(paperStyle.bgArgb))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClearSelection)
            .testTag("studio_page_canvas")
    ) {
        val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val canvasHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val ptToPxScale = canvasWidthPx / pageSize.widthPt

        if (paperStyle.hasLetterheadFrame) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((10f * ptToPxScale / density.density).dp)
                    .background(Color(paperStyle.accentArgb))
            )
            val padDp = (22f * ptToPxScale / density.density).dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padDp)
                    .border(0.8.dp, Color(paperStyle.accentArgb).copy(alpha = 0.28f))
            )
        }

        elements.forEach { el ->
            val isSelected = el.id == selectedId
            val currentOnMove by rememberUpdatedState(onMoveElement)
            val xPx = (el.xFraction * canvasWidthPx).roundToInt()
            val yPx = (el.yFraction * canvasHeightPx).roundToInt()
            val widthDp = with(density) { (el.widthFraction * canvasWidthPx).toDp() }

            val itemModifier = Modifier
                .offset { IntOffset(xPx, yPx) }
                .width(widthDp)
                .pointerInput(el.id, canvasWidthPx, canvasHeightPx) {
                    detectDragGestures(
                        onDragStart = { onSelectElement(el.id) },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            currentOnMove(
                                el.id,
                                dragAmount.x / canvasWidthPx,
                                dragAmount.y / canvasHeightPx
                            )
                        }
                    )
                }
                .clickable { onSelectElement(el.id) }
                .then(
                    if (isSelected) {
                        Modifier.border(
                            1.8.dp,
                            MonkOrangePrimary,
                            RoundedCornerShape(4.dp)
                        )
                    } else {
                        Modifier
                    }
                )

            when (el) {
                is StudioElement.DividerElement -> {
                    Box(
                        modifier = itemModifier.padding(vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((el.thicknessPt * ptToPxScale / density.density).coerceAtLeast(1.5f).dp)
                                .background(Color(el.colorArgb))
                        )
                    }
                }

                is StudioElement.ImageElement -> {
                    val cornerShape = if (el.roundedCorners) RoundedCornerShape(10.dp) else RoundedCornerShape(0.dp)
                    Box(
                        modifier = itemModifier
                            .clip(cornerShape)
                            .then(
                                if (el.framedBorder) {
                                    Modifier.border(1.4.dp, Color(paperStyle.accentArgb), cornerShape)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        val imgRatio = el.bitmap.width.toFloat() / el.bitmap.height.coerceAtLeast(1)
                        Image(
                            bitmap = el.bitmap.asImageBitmap(),
                            contentDescription = el.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(imgRatio.coerceIn(0.25f, 4f))
                                .alpha(el.opacity)
                        )
                    }
                }

                is StudioElement.TableElement -> {
                    val colCount = el.rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                    val rowH = (el.rowHeightPt * ptToPxScale / density.density).coerceAtLeast(16f).dp
                    val cellFontSp = (el.fontSizePt * ptToPxScale / density.density / density.fontScale).coerceAtLeast(5.5f).sp
                    Column(
                        modifier = itemModifier
                            .border(0.8.dp, Color(el.borderColorArgb))
                    ) {
                        el.rows.forEachIndexed { rIdx, row ->
                            val isHeader = el.headerRow && rIdx == 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowH)
                                    .background(if (isHeader) Color(el.headerBgArgb) else Color.Transparent)
                            ) {
                                for (cIdx in 0 until colCount) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .border(0.4.dp, Color(el.borderColorArgb))
                                            .padding(horizontal = 3.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = row.getOrNull(cIdx).orEmpty(),
                                            color = Color(el.textColorArgb),
                                            fontSize = cellFontSp,
                                            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                is StudioElement.TextElement -> {
                    val hasBox = el.fillColorArgb != null || el.borderColorArgb != null
                    val padH = if (hasBox) (10f * ptToPxScale / density.density).dp else 2.dp
                    val padV = if (hasBox) (8f * ptToPxScale / density.density).dp else 2.dp
                    val fontSp = (el.fontSizePt * ptToPxScale / density.density / density.fontScale).coerceAtLeast(6f).sp
                    val lineH = fontSp * 1.38f

                    Box(
                        modifier = itemModifier
                            .then(
                                if (el.fillColorArgb != null) Modifier.background(Color(el.fillColorArgb))
                                else Modifier
                            )
                            .then(
                                if (el.borderColorArgb != null) Modifier.border(0.9.dp, Color(el.borderColorArgb))
                                else Modifier
                            )
                            .padding(horizontal = padH, vertical = padV)
                    ) {
                        Text(
                            text = el.text.ifBlank { "(Tap Edit Text)" },
                            color = Color(el.textColorArgb),
                            fontSize = fontSp,
                            lineHeight = lineH,
                            fontFamily = when (el.fontFamily) {
                                StudioFontFamily.SANS -> FontFamily.SansSerif
                                StudioFontFamily.SERIF -> FontFamily.Serif
                                StudioFontFamily.MONO -> FontFamily.Monospace
                            },
                            fontWeight = if (el.bold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (el.italic) FontStyle.Italic else FontStyle.Normal,
                            textDecoration = if (el.underline) TextDecoration.Underline else TextDecoration.None,
                            textAlign = when (el.align) {
                                StudioTextAlign.LEFT -> TextAlign.Start
                                StudioTextAlign.CENTER -> TextAlign.Center
                                StudioTextAlign.RIGHT -> TextAlign.End
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
