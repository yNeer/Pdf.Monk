package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.components.formatBytes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DynamicForm
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Rotate90DegreesCcw
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.example.data.local.PagePreset
import com.example.data.local.VaultEntity
import com.example.pdf.BookmarkEntrySpec
import com.example.pdf.CollageLayoutMode
import com.example.pdf.ImageTargetFormat
import com.example.pdf.NewFormFieldKind
import com.example.pdf.NewFormFieldSpec
import com.example.pdf.PdfFormFieldInfo
import com.example.pdf.PdfTargetSize
import com.example.pdf.PdfToolType
import com.example.pdf.RedactionBoxSpec
import com.example.ui.MainViewModel
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkGroupedSwitchRow
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkSelectableTile
import com.example.ui.components.MonkTagBadge
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UtilityToolPanels(
    tool: PdfToolType,
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit,
    viewModel: MainViewModel
) {
    when (tool) {
        PdfToolType.RESIZE_NUP -> {
            var targetSize by remember { mutableStateOf(PdfTargetSize.A4) }
            var nUp by remember { mutableIntStateOf(2) }
            var landscape by remember { mutableStateOf(true) }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                VaultPdfPickerCard("PDF to Resize / Impose", selectedDoc, documents, onSelectDoc, onImportExternal)

                // Live Proportional Sheet Preview Card (Adobe Scan-inspired)
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sheet Layout Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            MonkTagBadge(
                                text = "${targetSize.label} · ${if (landscape) "LANDSCAPE" else "PORTRAIT"} · $nUp-UP",
                                accent = MaterialTheme.colorScheme.primary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            val sheetRatio = if (landscape) 1.414f else 0.707f
                            Box(
                                modifier = Modifier
                                    .height(142.dp)
                                    .aspectRatio(sheetRatio)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White)
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                                    .padding(10.dp)
                            ) {
                                when (nUp) {
                                    1 -> Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("1", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    2 -> Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("1", "2").forEach { num ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(num, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                    else -> Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(listOf("1", "2"), listOf("3", "4")).forEach { pair ->
                                            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                pair.forEach { num ->
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxSize()
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(num, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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

                // Visual Horizontal Paper Size Preset Strip (Adobe Scan-inspired)
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Target Sheet Paper Size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PdfTargetSize.entries.forEach { sz ->
                                val selected = targetSize == sz
                                Column(
                                    modifier = Modifier
                                        .width(78.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        )
                                        .border(
                                            width = if (selected) 1.6.dp else 0.8.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { targetSize = sz }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(
                                                width = if (landscape) 28.dp else 20.dp,
                                                height = if (landscape) 20.dp else 28.dp
                                            )
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                                    )
                                    Text(
                                        text = sz.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Text("Pages per Sheet (N-Up)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        listOf(
                            Triple(1, "1-Up Full Page", "Resize every page cleanly without tiling"),
                            Triple(2, "2-Up Side by Side", "Two pages side-by-side per sheet for handouts"),
                            Triple(4, "4-Up Reference Grid", "Four compact pages per sheet to save paper")
                        ).forEach { (count, title, desc) ->
                            MonkSelectableTile(
                                selected = nUp == count,
                                onClick = {
                                    nUp = count
                                    landscape = count == 2
                                },
                                title = title,
                                subtitle = desc,
                                badge = "${count}-UP",
                                icon = Icons.Rounded.GridView
                            )
                        }
                        MonkGroupedSwitchRow(
                            title = "Landscape Sheet Orientation",
                            subtitle = "Rotate sheet horizontally before placing pages",
                            icon = Icons.Rounded.ScreenRotation,
                            checked = landscape,
                            onCheckedChange = { landscape = it },
                            showDivider = false
                        )
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runResizeAndNup(it, targetSize, nUp, landscape) } },
                    enabled = selectedDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_resize_nup")
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Rebuild ${nUp}-Up ${targetSize.label} PDF")
                }
            }
        }

        PdfToolType.BOOKLET_POSTER -> {
            var bookletMode by remember { mutableStateOf(true) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultPdfPickerCard("Source PDF for Print Layout", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Imposition Print Layout", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        MonkSelectableTile(
                            selected = bookletMode,
                            onClick = { bookletMode = true },
                            title = "Folded Saddle-Stitch Booklet",
                            subtitle = "Orders pages 2-up double-sided so sheets fold cleanly down the middle",
                            badge = "BOOKLET",
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            accent = MaterialTheme.colorScheme.primary
                        )
                        MonkSelectableTile(
                            selected = !bookletMode,
                            onClick = { bookletMode = false },
                            title = "2x2 Wall Poster Tiles",
                            subtitle = "Splits each page into 4 crisp A4 quadrants ready to tape together",
                            badge = "4 SHEETS",
                            icon = Icons.Rounded.ViewAgenda,
                            accent = InfoCobalt
                        )
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runBookletOrPoster(it, bookletMode) } },
                    enabled = selectedDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_booklet_poster")
                ) {
                    Icon(
                        if (bookletMode) Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.ViewAgenda,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (bookletMode) "Build Saddle-Stitch Booklet PDF" else "Generate 2x2 Poster Print PDF")
                }
            }
        }

        PdfToolType.REDACT -> {
            var pageIdx by remember(selectedDoc?.id) { mutableFloatStateOf(0f) }
            var boxX by remember { mutableFloatStateOf(0.18f) }
            var boxY by remember { mutableFloatStateOf(0.28f) }
            var boxW by remember { mutableFloatStateOf(0.45f) }
            var boxH by remember { mutableFloatStateOf(0.08f) }
            var useBlackBox by remember { mutableStateOf(true) }
            val boxes = remember(selectedDoc?.id) { mutableStateListOf<RedactionBoxSpec>() }
            var previewBmp by remember(selectedDoc?.id, pageIdx.roundToInt()) { mutableStateOf<Bitmap?>(null) }

            LaunchedEffect(selectedDoc?.id, pageIdx.roundToInt()) {
                val d = selectedDoc ?: return@LaunchedEffect
                if (!d.isEncrypted) {
                    previewBmp = viewModel.engine.renderPageBitmap(File(d.filePath), pageIdx.roundToInt(), 700)
                }
            }

            val currentPageInt = pageIdx.roundToInt()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultPdfPickerCard("PDF to Redact Permanently", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = useBlackBox, onClick = { useBlackBox = true }, label = { Text("Solid Blackout") })
                            FilterChip(selected = !useBlackBox, onClick = { useBlackBox = false }, label = { Text("Solid Whiteout") })
                        }
                        if ((selectedDoc?.pageCount ?: 1) > 1) {
                            Text("Target Page: ${currentPageInt + 1} / ${selectedDoc?.pageCount ?: 1}", style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = pageIdx,
                                onValueChange = { pageIdx = it },
                                valueRange = 0f..(selectedDoc?.pageCount?.minus(1)?.coerceAtLeast(1)?.toFloat() ?: 1f)
                            )
                        }
                        previewBmp?.let { bmp ->
                            val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.45f, 1.8f)
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(ratio)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            ) {
                                Image(bitmap = bmp.asImageBitmap(), contentDescription = "Redaction preview", contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                                val boxFill = if (useBlackBox) Color.Black else Color.White
                                boxes.filter { it.pageIndex == currentPageInt }.forEach { committed ->
                                    Box(
                                        modifier = Modifier
                                            .offset(x = maxWidth * committed.normLeft, y = maxHeight * committed.normTop)
                                            .size(width = maxWidth * (committed.normRight - committed.normLeft), height = maxHeight * (committed.normBottom - committed.normTop))
                                            .background(boxFill.copy(alpha = 0.92f))
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .offset(x = maxWidth * boxX, y = maxHeight * boxY)
                                        .size(width = maxWidth * boxW, height = maxHeight * boxH)
                                        .background(boxFill.copy(alpha = 0.55f))
                                        .border(2.dp, MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                        Text("Position X: ${(boxX * 100).roundToInt()}% | Y: ${(boxY * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(value = boxX, onValueChange = { boxX = it.coerceAtMost(1f - boxW) }, valueRange = 0f..0.90f)
                        Slider(value = boxY, onValueChange = { boxY = it.coerceAtMost(1f - boxH) }, valueRange = 0f..0.92f)
                        Text("Box Size: ${(boxW * 100).roundToInt()}% x ${(boxH * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(value = boxW, onValueChange = { boxW = it }, valueRange = 0.08f..0.92f)
                        Slider(value = boxH, onValueChange = { boxH = it }, valueRange = 0.04f..0.45f)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonkGlassButton(
                                onClick = {
                                    boxes.add(
                                        RedactionBoxSpec(
                                            pageIndex = currentPageInt,
                                            normLeft = boxX,
                                            normTop = boxY,
                                            normRight = (boxX + boxW).coerceAtMost(1f),
                                            normBottom = (boxY + boxH).coerceAtMost(1f)
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("add_redaction_box_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Redaction Box (${boxes.size})")
                            }
                            if (boxes.isNotEmpty()) {
                                MonkGlassButton(onClick = { boxes.clear() }) { Text("Clear") }
                            }
                        }
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runRedactPdf(it, boxes.toList(), useBlackBox) } },
                    enabled = selectedDoc != null && boxes.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().testTag("execute_redact_pdf")
                ) {
                    Text("Burn Permanent Redactions (${boxes.size})")
                }
            }
        }

        PdfToolType.BOOKMARKS_TOC -> {
            val entries = remember {
                mutableStateListOf(
                    BookmarkEntrySpec("Introduction", 1),
                    BookmarkEntrySpec("Main Details", 2)
                )
            }
            var newTitle by remember { mutableStateOf("") }
            var newPage by remember { mutableStateOf("1") }
            var prependToc by remember { mutableStateOf(true) }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultPdfPickerCard("PDF to Bookmark", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Outline Bookmarks (${entries.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        entries.forEachIndexed { idx, item ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("${idx + 1}. ${item.title}  (p. ${item.pageOneBased})", modifier = Modifier.weight(1f))
                                IconButton(onClick = { entries.removeAt(idx) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove bookmark", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("Section Title") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = newPage, onValueChange = { newPage = it.filter { ch -> ch.isDigit() } }, label = { Text("Page") }, singleLine = true, modifier = Modifier.width(78.dp))
                        }
                        MonkGlassButton(
                            onClick = {
                                val p = newPage.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                if (newTitle.isNotBlank()) {
                                    entries.add(BookmarkEntrySpec(newTitle.trim(), p))
                                    newTitle = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Bookmark Entry")
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Prepend Table of Contents Page", style = MaterialTheme.typography.bodyMedium)
                                Text("Inserts a formatted index as Page 1", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = prependToc, onCheckedChange = { prependToc = it })
                        }
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runBookmarksAndToc(it, entries.toList(), prependToc) } },
                    enabled = selectedDoc != null && entries.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().testTag("execute_bookmarks_toc")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save Bookmarks & TOC")
                }
            }
        }

        PdfToolType.FORMS_STUDIO -> FormsStudioPanel(
            selectedDoc = selectedDoc,
            documents = documents,
            onSelectDoc = onSelectDoc,
            onImportExternal = onImportExternal,
            viewModel = viewModel
        )

        PdfToolType.IMAGE_CONVERTER -> {
            val context = androidx.compose.ui.platform.LocalContext.current
            val pickedUris = remember { mutableStateListOf<Uri>() }
            var targetFmt by remember { mutableStateOf(ImageTargetFormat.JPG) }
            var quality by remember { mutableFloatStateOf(85f) }
            var targetSizeKb by remember { mutableStateOf<Int?>(null) }
            var maxDimPx by remember { mutableIntStateOf(0) }
            var rotationDeg by remember { mutableIntStateOf(0) }
            var flipH by remember { mutableStateOf(false) }
            var grayscale by remember { mutableStateOf(false) }
            var baseName by remember { mutableStateOf("Image_Monk") }
            var cropRect by remember { mutableStateOf(com.example.pdf.NormalizedCropRect()) }
            var previewBmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
            var origBytes by remember { mutableStateOf(0L) }
            var origWidth by remember { mutableIntStateOf(0) }
            var origHeight by remember { mutableIntStateOf(0) }
            var estBytes by remember { mutableStateOf<Long?>(null) }

            val singleUri = pickedUris.singleOrNull()
            LaunchedEffect(singleUri) {
                cropRect = com.example.pdf.NormalizedCropRect()
                rotationDeg = 0
                flipH = false
                grayscale = false
                estBytes = null
                if (singleUri == null) {
                    previewBmp = null
                    origBytes = 0L
                    origWidth = 0
                    origHeight = 0
                    return@LaunchedEffect
                }
                val loaded = withContext(Dispatchers.IO) {
                    val sz = runCatching {
                        context.contentResolver.openFileDescriptor(singleUri, "r")?.use { it.statSize } ?: 0L
                    }.getOrDefault(0L)
                    var fullW = 0
                    var fullH = 0
                    val bmp = runCatching {
                        val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        context.contentResolver.openInputStream(singleUri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
                        fullW = opts.outWidth
                        fullH = opts.outHeight
                        var sample = 1
                        val maxSide = maxOf(opts.outWidth, opts.outHeight)
                        while (maxSide / sample > 1280 && sample < 16) sample *= 2
                        val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                        context.contentResolver.openInputStream(singleUri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, decodeOpts) }
                    }.getOrNull()
                    Triple(bmp, sz, fullW to fullH)
                }
                previewBmp = loaded.first
                origBytes = loaded.second
                origWidth = loaded.third.first
                origHeight = loaded.third.second
            }

            // Live estimated output file size as quality / crop / format / resize / grayscale changes
            LaunchedEffect(previewBmp, origWidth, origHeight, targetFmt, quality.roundToInt(), maxDimPx, cropRect, grayscale, targetSizeKb) {
                val src = previewBmp ?: run {
                    estBytes = null
                    return@LaunchedEffect
                }
                if (targetSizeKb != null && targetFmt != ImageTargetFormat.PNG) {
                    estBytes = targetSizeKb!! * 1024L
                    return@LaunchedEffect
                }
                delay(90)
                val q = quality.roundToInt()
                val estimated = withContext(Dispatchers.IO) {
                    runCatching {
                        val hasCrop = cropRect.left > 0.005f || cropRect.top > 0.005f ||
                            cropRect.right < 0.995f || cropRect.bottom < 0.995f
                        var work = if (hasCrop) {
                            com.example.pdf.DocumentEdgeDetector.cropBitmap(src, cropRect)
                        } else {
                            src
                        }
                        if (grayscale) {
                            val bw = Bitmap.createBitmap(work.width, work.height, Bitmap.Config.ARGB_8888)
                            val canvas = android.graphics.Canvas(bw)
                            val paint = android.graphics.Paint().apply {
                                colorFilter = android.graphics.ColorMatrixColorFilter(
                                    android.graphics.ColorMatrix().apply { setSaturation(0f) }
                                )
                            }
                            canvas.drawBitmap(work, 0f, 0f, paint)
                            if (work !== src) work.recycle()
                            work = bw
                        }
                        val fmt = when (targetFmt) {
                            ImageTargetFormat.PNG -> Bitmap.CompressFormat.PNG
                            ImageTargetFormat.JPG -> Bitmap.CompressFormat.JPEG
                            ImageTargetFormat.WEBP -> if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                                Bitmap.CompressFormat.WEBP_LOSSY
                            } else {
                                @Suppress("DEPRECATION")
                                Bitmap.CompressFormat.WEBP
                            }
                        }
                        val baos = ByteArrayOutputStream()
                        work.compress(fmt, if (targetFmt == ImageTargetFormat.PNG) 100 else q, baos)
                        val sampleBytes = baos.size().toLong()
                        val sampleW = work.width.coerceAtLeast(1)
                        val sampleH = work.height.coerceAtLeast(1)
                        if (work !== src) work.recycle()

                        // Scale proportionally to full cropped/resized pixel dimensions
                        val cropW = (origWidth.takeIf { it > 0 } ?: src.width) * (cropRect.right - cropRect.left).coerceAtLeast(0.05f)
                        val cropH = (origHeight.takeIf { it > 0 } ?: src.height) * (cropRect.bottom - cropRect.top).coerceAtLeast(0.05f)
                        val scaleDown = if (maxDimPx > 0 && maxOf(cropW, cropH) > maxDimPx) {
                            maxDimPx.toFloat() / maxOf(cropW, cropH)
                        } else 1f
                        val targetPixels = (cropW * scaleDown) * (cropH * scaleDown)
                        val samplePixels = sampleW.toFloat() * sampleH.toFloat()
                        val ratio = (targetPixels / samplePixels).coerceIn(0.05f, 36f)
                        // Compression scales slightly sub-linearly with pixel area for photographic content
                        val scaled = (sampleBytes * Math.pow(ratio.toDouble(), 0.85)).toLong()
                        scaled.coerceAtLeast(1024L)
                    }.getOrNull()
                }
                estBytes = estimated
            }

            val grayscaleFilter = remember {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            }

            val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)) {
                pickedUris.addAll(it)
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 1. Picker card
                GlassBentoCard(
                    elevated = false,
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (pickedUris.isEmpty()) "Select Images" else "${pickedUris.size} Image${if (pickedUris.size == 1) "" else "s"} Selected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when {
                                    pickedUris.size == 1 && origBytes > 0L -> "Original: ${formatBytes(origBytes)} · Drag corners to crop"
                                    pickedUris.size > 1 -> "Batch compress, resize & convert to ZIP"
                                    else -> "Crop, rotate, B&W, shrink to exact KB & convert offline"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        MonkGlassButton(
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("pick_convert_images_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (pickedUris.isEmpty()) "Choose" else "Add")
                        }
                    }
                }

                // Tabbed controls matching the app's segmented tabber UI (Crop | Rotate | Compress)
                var activeImageTab by remember { mutableIntStateOf(0) }
                MonkSegmentedSwitch(
                    options = listOf("Crop", "Rotate", "Compress"),
                    selectedIndex = activeImageTab,
                    onSelect = { activeImageTab = it },
                    modifier = Modifier.fillMaxWidth(),
                    testTagPrefix = "image_studio_tab"
                )

                val bmp = previewBmp
                val primaryColor = MaterialTheme.colorScheme.primary
                val croppedPreviewBmp = remember(bmp, cropRect) {
                    if (bmp == null) null
                    else {
                        val hasCrop = cropRect.left > 0.005f || cropRect.top > 0.005f ||
                            cropRect.right < 0.995f || cropRect.bottom < 0.995f
                        if (hasCrop) {
                            runCatching { com.example.pdf.DocumentEdgeDetector.cropBitmap(bmp, cropRect) }.getOrDefault(bmp)
                        } else bmp
                    }
                }

                when (activeImageTab) {
                    0 -> {
                        // Tab 1: Direct Touch-Screen Crop (single image, zero sliders)
                        if (singleUri != null && bmp != null) {
                            GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Drag corners to crop", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            val transformBadge = buildList {
                                                if (rotationDeg != 0) add("${rotationDeg}°")
                                                if (flipH) add("Flipped")
                                                if (grayscale) add("B&W")
                                            }.joinToString(" · ")
                                            if (transformBadge.isNotEmpty()) {
                                                MonkTagBadge(text = transformBadge, accent = primaryColor)
                                            }
                                        }
                                        Text(
                                            text = "Reset",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = primaryColor,
                                            modifier = Modifier.clickable { cropRect = com.example.pdf.NormalizedCropRect() }
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio((bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.65f, 1.8f))
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black)
                                            .pointerInput(bmp.width, bmp.height) {
                                                var activeCorner = -1
                                                detectDragGestures(
                                                    onDragStart = { pos ->
                                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                                        val pts = listOf(
                                                            Offset(cropRect.left * w, cropRect.top * h),
                                                            Offset(cropRect.right * w, cropRect.top * h),
                                                            Offset(cropRect.right * w, cropRect.bottom * h),
                                                            Offset(cropRect.left * w, cropRect.bottom * h)
                                                        )
                                                        val best = pts.withIndex().minByOrNull { (_, p) ->
                                                            kotlin.math.hypot((p.x - pos.x).toDouble(), (p.y - pos.y).toDouble())
                                                        }
                                                        activeCorner = if (best != null &&
                                                            kotlin.math.hypot((best.value.x - pos.x).toDouble(), (best.value.y - pos.y).toDouble()) < 96f
                                                        ) best.index else -1
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        if (activeCorner < 0) return@detectDragGestures
                                                        change.consume()
                                                        val dx = dragAmount.x / size.width.toFloat().coerceAtLeast(1f)
                                                        val dy = dragAmount.y / size.height.toFloat().coerceAtLeast(1f)
                                                        val minSpan = 0.10f
                                                        cropRect = when (activeCorner) {
                                                            0 -> cropRect.copy(
                                                                left = (cropRect.left + dx).coerceIn(0f, cropRect.right - minSpan),
                                                                top = (cropRect.top + dy).coerceIn(0f, cropRect.bottom - minSpan)
                                                            )
                                                            1 -> cropRect.copy(
                                                                right = (cropRect.right + dx).coerceIn(cropRect.left + minSpan, 1f),
                                                                top = (cropRect.top + dy).coerceIn(0f, cropRect.bottom - minSpan)
                                                            )
                                                            2 -> cropRect.copy(
                                                                right = (cropRect.right + dx).coerceIn(cropRect.left + minSpan, 1f),
                                                                bottom = (cropRect.bottom + dy).coerceIn(cropRect.top + minSpan, 1f)
                                                            )
                                                            else -> cropRect.copy(
                                                                left = (cropRect.left + dx).coerceIn(0f, cropRect.right - minSpan),
                                                                bottom = (cropRect.bottom + dy).coerceIn(cropRect.top + minSpan, 1f)
                                                            )
                                                        }
                                                    },
                                                    onDragEnd = { activeCorner = -1 },
                                                    onDragCancel = { activeCorner = -1 }
                                                )
                                            }
                                    ) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Image crop preview",
                                            contentScale = ContentScale.FillBounds,
                                            colorFilter = if (grayscale) grayscaleFilter else null,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                            val l = cropRect.left * size.width
                                            val t = cropRect.top * size.height
                                            val r = cropRect.right * size.width
                                            val b = cropRect.bottom * size.height
                                            val mask = androidx.compose.ui.graphics.Path().apply {
                                                fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                                                addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                                                addRect(androidx.compose.ui.geometry.Rect(l, t, r, b))
                                            }
                                            drawPath(mask, color = Color.Black.copy(alpha = 0.45f))
                                            drawRect(
                                                color = primaryColor,
                                                topLeft = Offset(l, t),
                                                size = androidx.compose.ui.geometry.Size((r - l).coerceAtLeast(1f), (b - t).coerceAtLeast(1f)),
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                                            )
                                            listOf(Offset(l, t), Offset(r, t), Offset(r, b), Offset(l, b)).forEach { pt ->
                                                drawCircle(color = Color.White, radius = 9.5.dp.toPx(), center = pt)
                                                drawCircle(color = primaryColor, radius = 6.dp.toPx(), center = pt)
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val aspects = listOf(
                                            "Free" to null,
                                            "1:1" to 1f,
                                            "4:3" to 4f / 3f,
                                            "16:9" to 16f / 9f,
                                            "Passport" to 35f / 45f
                                        )
                                        aspects.forEach { (label, ratio) ->
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    if (ratio == null) {
                                                        cropRect = com.example.pdf.NormalizedCropRect()
                                                    } else {
                                                        val imgRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
                                                        val targetInNorm = ratio / imgRatio
                                                        val (nw, nh) = if (targetInNorm >= 1f) 1f to (1f / targetInNorm) else targetInNorm to 1f
                                                        val padX = (1f - nw) / 2f
                                                        val padY = (1f - nh) / 2f
                                                        cropRect = com.example.pdf.NormalizedCropRect(padX, padY, 1f - padX, 1f - padY)
                                                    }
                                                },
                                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (pickedUris.size > 1) "Batch mode (${pickedUris.size} images)" else "Select a single image to crop",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (pickedUris.size > 1) "Use Rotate or Compress tabs to process all selected images together." else "Tap Choose above to pick an image.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        // Tab 2: Rotate, Flip & B&W (Grayscale) using the cropped result directly
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Rotate, Flip & Color", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = primaryColor,
                                        modifier = Modifier.clickable {
                                            rotationDeg = 0
                                            flipH = false
                                            grayscale = false
                                        }
                                    )
                                }
                                val tabPreview = croppedPreviewBmp ?: bmp
                                if (tabPreview != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            bitmap = tabPreview.asImageBitmap(),
                                            contentDescription = "Transform preview",
                                            contentScale = ContentScale.Fit,
                                            colorFilter = if (grayscale) grayscaleFilter else null,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp)
                                                .graphicsLayer {
                                                    rotationZ = rotationDeg.toFloat()
                                                    scaleX = if (flipH) -1f else 1f
                                                }
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = rotationDeg == 270,
                                        onClick = { rotationDeg = (rotationDeg + 270) % 360 },
                                        leadingIcon = { Icon(Icons.Rounded.Rotate90DegreesCcw, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("90° Left") }
                                    )
                                    FilterChip(
                                        selected = rotationDeg == 90,
                                        onClick = { rotationDeg = (rotationDeg + 90) % 360 },
                                        leadingIcon = { Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("90° Right") }
                                    )
                                    FilterChip(
                                        selected = rotationDeg == 180,
                                        onClick = { rotationDeg = if (rotationDeg == 180) 0 else 180 },
                                        leadingIcon = { Icon(Icons.Rounded.ScreenRotation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("180°") }
                                    )
                                    FilterChip(
                                        selected = flipH,
                                        onClick = { flipH = !flipH },
                                        leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("Flip H") }
                                    )
                                    FilterChip(
                                        selected = grayscale,
                                        onClick = { grayscale = !grayscale },
                                        leadingIcon = { Icon(Icons.Rounded.Contrast, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("B&W") }
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        // Tab 3: Compress, Reduce Size, Resize & Format with Live File Size Estimate
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Format", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ImageTargetFormat.entries.forEach { fmt ->
                                        FilterChip(
                                            selected = targetFmt == fmt,
                                            onClick = { targetFmt = fmt },
                                            label = { Text(fmt.label) }
                                        )
                                    }
                                }
                                if (targetFmt != ImageTargetFormat.PNG) {
                                    Text("Target File Size", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val targets = listOf(null to "Auto", 50 to "50 KB", 100 to "100 KB", 200 to "200 KB", 500 to "500 KB")
                                        targets.forEach { (kb, label) ->
                                            FilterChip(
                                                selected = targetSizeKb == kb,
                                                onClick = { targetSizeKb = kb },
                                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                    if (targetSizeKb == null) {
                                        val est = estBytes
                                        val deltaText = if (est != null && origBytes > 0L) {
                                            val pct = ((est - origBytes).toDouble() / origBytes.toDouble() * 100.0).roundToInt()
                                            if (pct <= 0) " (${pct}%)" else " (+${pct}%)"
                                        } else ""
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Quality · ${quality.roundToInt()}%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                            if (est != null) {
                                                Text(
                                                    text = if (origBytes > 0L) {
                                                        "${formatBytes(origBytes)} → ~${formatBytes(est)}$deltaText"
                                                    } else {
                                                        "~${formatBytes(est)}"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (origBytes > 0L && est < origBytes) SuccessEmerald else MaterialTheme.colorScheme.primary
                                                )
                                            } else {
                                                Text(
                                                    "${quality.roundToInt()}%",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Slider(value = quality, onValueChange = { quality = it }, valueRange = 20f..100f)
                                    }
                                } else if (estBytes != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Estimated PNG", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "~${formatBytes(estBytes!!)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text("Resize Max Side", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val dims = listOf(0 to "Original", 2048 to "2048px", 1280 to "1280px", 800 to "800px")
                                    dims.forEach { (px, label) ->
                                        FilterChip(
                                            selected = maxDimPx == px,
                                            onClick = { maxDimPx = px },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = baseName,
                                    onValueChange = { baseName = it },
                                    label = { Text("Output Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                val runSave = {
                    viewModel.runImageFormatConverter(
                        uris = pickedUris.toList(),
                        targetFormat = targetFmt,
                        quality = quality.roundToInt(),
                        baseName = baseName,
                        cropRect = if (singleUri != null) cropRect else null,
                        maxDimensionPx = maxDimPx,
                        targetSizeKb = targetSizeKb,
                        rotationDegrees = rotationDeg,
                        flipHorizontal = flipH,
                        grayscale = grayscale
                    )
                }

                if (activeImageTab < 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonkGlassButton(
                            onClick = { runSave() },
                            enabled = pickedUris.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("execute_image_converter")
                        ) {
                            Text("Save")
                        }
                        MonkPrimaryButton(
                            onClick = { activeImageTab += 1 },
                            enabled = pickedUris.isNotEmpty(),
                            modifier = Modifier.weight(1f).testTag("image_studio_continue")
                        ) {
                            Text(if (activeImageTab == 0) "Continue to Rotate" else "Continue to Compress")
                        }
                    }
                } else {
                    MonkPrimaryButton(
                        onClick = { runSave() },
                        enabled = pickedUris.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().testTag("execute_image_converter")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (pickedUris.size > 1) "Save ${pickedUris.size} Images (ZIP)"
                            else "Save ${targetFmt.label}${if (targetSizeKb != null) " (≤${targetSizeKb} KB)" else ""}"
                        )
                    }
                }
            }
        }

        PdfToolType.PHOTO_COLLAGE -> {
            val pickedUris = remember { mutableStateListOf<Uri>() }
            var layoutMode by remember { mutableStateOf(CollageLayoutMode.PASSPORT_CUT_MARKS) }
            var preset by remember { mutableStateOf(PagePreset.A4) }
            var outName by remember { mutableStateOf("Passport_Photo_Grid") }
            val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxItems = 18)) {
                pickedUris.addAll(it)
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassBentoCard(
                    elevated = false,
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Photos (${pickedUris.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            MonkGlassButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("pick_collage_images_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (pickedUris.isEmpty()) "Add Photos" else "Add More")
                            }
                        }
                        if (pickedUris.isNotEmpty()) {
                            // Live A4 Sheet Preview with removable photo cards (Orion-inspired)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${preset.name} Sheet Preview",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1F1611)
                                    )
                                    Text(
                                        "${pickedUris.size} item${if (pickedUris.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF6B5548)
                                    )
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pickedUris.forEachIndexed { idx, uri ->
                                        Box(
                                            modifier = Modifier
                                                .size(width = 86.dp, height = 62.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                                .background(Color(0xFFFFF1E8))
                                        ) {
                                            Text(
                                                text = "Card ${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.align(Alignment.Center)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(3.dp)
                                                    .size(18.dp)
                                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                                    .clickable {
                                                        if (idx in pickedUris.indices) pickedUris.removeAt(idx)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("×", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Text("Grid Layout", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CollageLayoutMode.entries.forEach { m ->
                                FilterChip(selected = layoutMode == m, onClick = { layoutMode = m }, label = { Text(m.label) })
                            }
                        }
                        Text("Paper Sheet", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(PagePreset.A4, PagePreset.LETTER).forEach { p ->
                                FilterChip(selected = preset == p, onClick = { preset = p }, label = { Text(p.label) })
                            }
                        }
                    }
                }
                OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output PDF Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                MonkPrimaryButton(
                    onClick = { viewModel.runPhotoCollagePdf(pickedUris.toList(), layoutMode, preset, outName) },
                    enabled = pickedUris.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().testTag("execute_photo_collage")
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Printable Photo PDF")
                }
            }
        }

        else -> Unit
    }
}
