package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.material3.FilterChip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.data.local.VaultEntity
import com.example.pdf.PdfMonkEngine
import com.example.pdf.PdfToolRegistry
import com.example.pdf.PdfToolType
import com.example.ui.ToolUiFeedback
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkProgressBar
import com.example.ui.components.MonkShimmerBox
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.SaveToAppFolderDialog
import com.example.ui.components.formatBytes
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkOrangePrimary
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultPdfPickerCard(
    label: String,
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit
) {
    var pickerOpen by remember { mutableStateOf(false) }

    GlassBentoCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { pickerOpen = true },
        cornerRadius = 18.dp,
        elevated = selectedDoc != null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MonkIconBadge(
                icon = MonkUiIcons.PdfScroll,
                contentDescription = null,
                size = 38.dp,
                iconSize = 18.dp,
                accent = if (selectedDoc != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = selectedDoc?.fileName ?: "Tap to choose PDF",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selectedDoc != null) {
                    Text(
                        text = "${selectedDoc.pageCount}p · ${formatBytes(selectedDoc.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            MonkGlassButton(
                onClick = { pickerOpen = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("pick_vault_pdf_button")
            ) {
                Text(if (selectedDoc != null) "Change" else "Choose")
            }
            MonkSquircleIconButton(
                onClick = onImportExternal,
                icon = Icons.Rounded.FolderOpen,
                contentDescription = "Import from device",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("import_external_pdf_button")
            )
        }
    }

    if (pickerOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { pickerOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Select PDF",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${documents.size} document(s) in your local Vault",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    MonkGlassButton(
                        onClick = {
                            pickerOpen = false
                            onImportExternal()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Device")
                    }
                }
                if (documents.isEmpty()) {
                    Text(
                        "Your Vault is empty. Tap Device to import a PDF from storage.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(documents, key = { it.id }) { item ->
                            val isSelected = selectedDoc?.id == item.id
                            GlassBentoCard(
                                onClick = {
                                    onSelectDoc(item)
                                    pickerOpen = false
                                },
                                cornerRadius = 16.dp,
                                elevated = isSelected
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MonkIconBadge(
                                        icon = Icons.Rounded.PictureAsPdf,
                                        contentDescription = null,
                                        size = 36.dp,
                                        iconSize = 18.dp,
                                        accent = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.fileName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${item.pageCount}p · ${formatBytes(item.sizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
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

data class OrganizerPageItem(
    val uid: Int,
    val originalIndex: Int,
    var rotationDegrees: Int = 0
)

@Composable
fun PageOrganizerGrid(
    doc: VaultEntity,
    engine: PdfMonkEngine,
    onApply: (List<PdfMonkEngine.PageTransform>) -> Unit
) {
    val file = remember(doc.filePath) { File(doc.filePath) }
    val itemsList = remember(doc.id, doc.pageCount) {
        mutableStateListOf<OrganizerPageItem>().apply {
            for (i in 0 until doc.pageCount.coerceAtLeast(1)) {
                add(OrganizerPageItem(uid = i, originalIndex = i))
            }
        }
    }
    val thumbnails = remember(doc.id) { mutableMapOf<Int, Bitmap?>() }
    var thumbTick by remember { mutableStateOf(0) }

    LaunchedEffect(doc.id, doc.pageCount) {
        for (i in 0 until doc.pageCount.coerceAtLeast(1)) {
            thumbnails[i] = engine.renderPageBitmap(file, i, maxWidthPx = 280)
            thumbTick++
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pages (${itemsList.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            FilterChip(
                selected = false,
                onClick = {
                    for (i in itemsList.indices) {
                        val cur = itemsList[i]
                        itemsList[i] = cur.copy(rotationDegrees = (cur.rotationDegrees + 90) % 360)
                    }
                },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Rotate All +90°") },
                modifier = Modifier.testTag("organize_rotate_all_button")
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(itemsList, key = { _, it -> "${it.uid}_${it.rotationDegrees}" }) { idx, item ->
                val bmp = remember(thumbTick, item.originalIndex) { thumbnails[item.originalIndex] }
                GlassBentoCard(elevated = false, cornerRadius = 16.dp, modifier = Modifier.width(142.dp)) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Page ${item.originalIndex + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                MonkShimmerBox(modifier = Modifier.fillMaxSize(), cornerRadius = 8.dp)
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "#${idx + 1} (${item.rotationDegrees}°)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val moved = itemsList.removeAt(idx)
                                        itemsList.add(idx - 1, moved)
                                    }
                                },
                                enabled = idx > 0
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move Left", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    itemsList[idx] = item.copy(rotationDegrees = (item.rotationDegrees + 90) % 360)
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate 90", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (idx < itemsList.lastIndex) {
                                        val moved = itemsList.removeAt(idx)
                                        itemsList.add(idx + 1, moved)
                                    }
                                },
                                enabled = idx < itemsList.lastIndex
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move Right", modifier = Modifier.size(18.dp))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(
                                onClick = {
                                    val nextUid = (itemsList.maxOfOrNull { it.uid } ?: 0) + 1
                                    itemsList.add(idx + 1, item.copy(uid = nextUid))
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate Page", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (itemsList.size > 1) itemsList.removeAt(idx)
                                },
                                enabled = itemsList.size > 1
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Page", tint = LocalMonkGlass.current.errorText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        MonkPrimaryButton(
            onClick = {
                onApply(itemsList.map { PdfMonkEngine.PageTransform(it.originalIndex, it.rotationDegrees) })
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("apply_organize_pages_button")
        ) {
            Text("Save Organized PDF (${itemsList.size} pages)")
        }
    }
}

@Composable
fun SignatureDrawPad(
    inkColor: Color,
    onBitmapReady: (Bitmap) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(600, 260)) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { start -> currentStroke = listOf(start) },
                        onDrag = { change, _ ->
                            change.consume()
                            currentStroke = currentStroke + change.position
                        },
                        onDragEnd = {
                            if (currentStroke.size > 1) strokes.add(currentStroke)
                            currentStroke = emptyList()
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val all = strokes + listOf(currentStroke)
                for (pts in all) {
                    if (pts.size < 2) continue
                    val p = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(
                        path = p,
                        color = inkColor,
                        style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
            if (strokes.isEmpty() && currentStroke.isEmpty()) {
                Text(
                    text = "Sign smoothly here with your finger",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MonkGlassButton(
                onClick = { strokes.clear() },
                modifier = Modifier.weight(0.45f)
            ) {
                Text("Clear")
            }
            MonkPrimaryButton(
                enabled = strokes.isNotEmpty(),
                onClick = {
                    val w = canvasSize.width.coerceAtLeast(400)
                    val h = canvasSize.height.coerceAtLeast(180)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    val paint = Paint().apply {
                        isAntiAlias = true
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                        strokeWidth = 9f
                        color = android.graphics.Color.argb(
                            (inkColor.alpha * 255).toInt(),
                            (inkColor.red * 255).toInt(),
                            (inkColor.green * 255).toInt(),
                            (inkColor.blue * 255).toInt()
                        )
                    }
                    for (pts in strokes) {
                        if (pts.size < 2) continue
                        val ap = AndroidPath().apply {
                            moveTo(pts.first().x, pts.first().y)
                            pts.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        canvas.drawPath(ap, paint)
                    }
                    onBitmapReady(bmp)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("stamp_signature_button")
            ) {
                Text("Stamp Signature")
            }
        }
    }
}

@Composable
fun ToolResultFeedbackCard(
    feedback: ToolUiFeedback,
    folders: List<String>,
    currentTool: PdfToolType? = null,
    onOpenReader: (Long) -> Unit,
    onShareFile: (File, String) -> Unit,
    onSaveToDownloads: (File, String) -> Unit,
    onSaveToAppFolder: (VaultEntity, String) -> Unit,
    onChainToTool: ((PdfToolType, VaultEntity) -> Unit)? = null
) {
    val glass = LocalMonkGlass.current
    val clipboard = LocalClipboardManager.current
    var appFolderPickerOpen by remember { mutableStateOf(false) }

    if (feedback.busy) {
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(feedback.label, style = MaterialTheme.typography.titleMedium)
                MonkProgressBar(progress = feedback.progress)
            }
        }
        return
    }

    feedback.error?.let { err ->
        GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = glass.errorText)
                Text(err, style = MaterialTheme.typography.bodyMedium, color = glass.errorText)
            }
        }
    }

    if (feedback.summaryText != null || feedback.resultDoc != null || feedback.resultFile != null) {
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, testTag = "tool_result_card") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MonkIconBadge(
                            icon = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            size = 40.dp,
                            iconSize = 21.dp,
                            accent = glass.successText
                        )
                        Column {
                            Text("Ready Offline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            feedback.resultDoc?.let { d ->
                                Text(
                                    text = "${d.fileName} • ${d.pageCount}p • ${formatBytes(d.sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    feedback.summaryText?.takeIf { it.length > 18 }?.let { txt ->
                        TextButton(onClick = { clipboard.setText(AnnotatedString(txt)) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                    }
                }
                feedback.summaryText?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }

                // Inline live PDF preview (iLovePDF / PDF24 style) before saving or opening full reader
                val previewFile = feedback.resultFile
                val previewDoc = feedback.resultDoc
                if (previewFile != null && previewDoc != null && !previewDoc.isEncrypted &&
                    previewFile.extension.equals("pdf", ignoreCase = true) && previewFile.exists()
                ) {
                    var previewPageIdx by remember(previewFile.absolutePath, previewFile.lastModified()) { mutableStateOf(0) }
                    var previewTotalPages by remember(previewFile.absolutePath, previewFile.lastModified()) {
                        mutableStateOf(previewDoc.pageCount.coerceAtLeast(1))
                    }
                    var previewBmp by remember(previewFile.absolutePath, previewFile.lastModified(), previewPageIdx) {
                        mutableStateOf<Bitmap?>(null)
                    }
                    LaunchedEffect(previewFile.absolutePath, previewFile.lastModified(), previewPageIdx) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                android.os.ParcelFileDescriptor.open(previewFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                                    android.graphics.pdf.PdfRenderer(pfd).use { renderer ->
                                        previewTotalPages = renderer.pageCount.coerceAtLeast(1)
                                        val safeIdx = previewPageIdx.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                                        renderer.openPage(safeIdx).use { page ->
                                            val maxW = 720
                                            val scale = maxW.toFloat() / page.width.coerceAtLeast(1)
                                            val w = (page.width * scale).toInt().coerceIn(240, 720)
                                            val h = (page.height * scale).toInt().coerceIn(240, 1020)
                                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                            Canvas(bmp).drawColor(android.graphics.Color.WHITE)
                                            page.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                            previewBmp = bmp
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Output Preview",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (previewTotalPages > 1) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { if (previewPageIdx > 0) previewPageIdx-- },
                                        enabled = previewPageIdx > 0,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous page", modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        "${previewPageIdx + 1} / $previewTotalPages",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(
                                        onClick = { if (previewPageIdx < previewTotalPages - 1) previewPageIdx++ },
                                        enabled = previewPageIdx < previewTotalPages - 1,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next page", modifier = Modifier.size(16.dp))
                                    }
                                }
                            } else {
                                MonkTagBadge(text = "Page 1 of 1", accent = glass.successText)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .clickable { onOpenReader(previewDoc.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = previewBmp
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Output PDF Preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                            } else {
                                Text(
                                    "Rendering preview...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }

                feedback.comparison?.let { diff ->
                    var resultTab by remember(diff) { mutableIntStateOf(if (diff.pageDiffs.isNotEmpty()) 0 else 1) }
                    val changedPages = diff.pageDiffs.count { it.hasChanges }

                    Spacer(Modifier.height(6.dp))
                    // Clean 3-stat summary strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("Added", "+${diff.addedLines.size}", glass.successText),
                            Triple("Removed", "−${diff.removedLines.size}", glass.errorText),
                            Triple("Unchanged", "${diff.unchangedCount}", MaterialTheme.colorScheme.onSurfaceVariant)
                        ).forEach { (label, value, tint) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tint)
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    if (diff.pageDiffs.isNotEmpty()) {
                        Text(
                            text = "${diff.leftName.removeSuffix(".pdf")} (${diff.leftPages}p) vs ${diff.rightName.removeSuffix(".pdf")} (${diff.rightPages}p) · $changedPages changed",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    com.example.ui.components.MonkSegmentedSwitch(
                        options = listOf("Pages (${diff.pageDiffs.size})", "Added (${diff.addedLines.size})", "Removed (${diff.removedLines.size})"),
                        selectedIndex = resultTab,
                        onSelect = { resultTab = it },
                        modifier = Modifier.fillMaxWidth(),
                        testTagPrefix = "compare_result_tab"
                    )

                    when (resultTab) {
                        0 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                diff.pageDiffs.forEach { pg ->
                                    val statusLabel = when {
                                        !pg.leftExists -> "Added Page"
                                        !pg.rightExists -> "Removed Page"
                                        pg.hasChanges -> "+${pg.addedLines.size}  −${pg.removedLines.size}"
                                        else -> "Identical"
                                    }
                                    val statusTint = if (pg.hasChanges) MaterialTheme.colorScheme.primary else glass.successText
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Page ${pg.pageIndex + 1}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                MonkTagBadge(text = statusLabel, accent = statusTint)
                                            }
                                            pg.addedLines.firstOrNull()?.let { sample ->
                                                Text(
                                                    text = "+ $sample",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = glass.successText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            pg.removedLines.firstOrNull()?.let { sample ->
                                                Text(
                                                    text = "− $sample",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = glass.errorText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            if (diff.addedLines.isEmpty()) {
                                Text("No added lines found.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    diff.addedLines.take(25).forEach { line ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(glass.successText.copy(alpha = 0.09f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(28.dp)
                                                    .background(glass.successText)
                                            )
                                            Text(
                                                text = "+ $line",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = glass.successText,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            if (diff.removedLines.isEmpty()) {
                                Text("No removed lines found.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    diff.removedLines.take(25).forEach { line ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(glass.errorText.copy(alpha = 0.09f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(28.dp)
                                                    .background(glass.errorText)
                                            )
                                            Text(
                                                text = "− $line",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = glass.errorText,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    feedback.resultDoc?.let { doc ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonkPrimaryButton(
                                onClick = { onOpenReader(doc.id) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                                modifier = Modifier.weight(1f).testTag("result_open_reader")
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Preview")
                            }
                            MonkSquircleIconButton(
                                onClick = { appFolderPickerOpen = true },
                                icon = Icons.Rounded.CreateNewFolder,
                                contentDescription = "Save to App Folder",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("result_save_app_folder")
                            )
                        }
                    }
                    feedback.resultFile?.let { file ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonkGlassButton(
                                onClick = { onSaveToDownloads(file, feedback.resultMimeType) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                                modifier = Modifier.weight(1f).testTag("result_save_downloads")
                            ) {
                                Icon(MonkUiIcons.ScrollDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save")
                            }
                            MonkGlassButton(
                                onClick = { onShareFile(file, feedback.resultMimeType) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                                modifier = Modifier.weight(1f).testTag("result_share")
                            ) {
                                Icon(MonkUiIcons.LotusShare, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share")
                            }
                        }
                    }
                }

                // Pipeline / Chaining: send output directly to another tool without re-uploading
                val resultPdf = feedback.resultDoc
                if (resultPdf != null && !resultPdf.isEncrypted && onChainToTool != null) {
                    val suggestions = if (currentTool != null) {
                        PdfToolRegistry.descriptorFor(currentTool).chainTargets
                    } else {
                        listOf(PdfToolType.COMPRESS, PdfToolType.SIGN, PdfToolType.WATERMARK, PdfToolType.PROTECT)
                    }
                    if (suggestions.isNotEmpty()) {
                        Text(
                            text = "Continue Workflow (Zero Re-Upload)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(suggestions) { nextTool ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onChainToTool(nextTool, resultPdf) },
                                    label = { Text("-> ${nextTool.shortTitle}") },
                                    modifier = Modifier.testTag("chain_to_${nextTool.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (appFolderPickerOpen && feedback.resultDoc != null) {
        SaveToAppFolderDialog(
            title = "Save Output to App Folder",
            fileNameHint = feedback.resultDoc.fileName,
            folders = folders,
            currentFolder = feedback.resultDoc.folderName,
            allowCopyVsMove = false,
            onDismiss = { appFolderPickerOpen = false },
            onConfirm = { targetFolder, _ ->
                appFolderPickerOpen = false
                onSaveToAppFolder(feedback.resultDoc, targetFolder)
            }
        )
    }
}
