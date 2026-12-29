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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DynamicForm
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
                GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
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
                                accent = MonkOrangePrimary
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
                                    .border(1.5.dp, MonkOrangePrimary.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                                    .padding(10.dp)
                            ) {
                                when (nUp) {
                                    1 -> Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MonkOrangePrimary.copy(alpha = 0.10f))
                                            .border(1.dp, MonkOrangePrimary.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("1", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MonkOrangePrimary)
                                    }
                                    2 -> Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("1", "2").forEach { num ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(MonkOrangePrimary.copy(alpha = 0.10f))
                                                    .border(1.dp, MonkOrangePrimary.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(num, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MonkOrangePrimary)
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
                                                            .background(MonkOrangePrimary.copy(alpha = 0.10f))
                                                            .border(1.dp, MonkOrangePrimary.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(num, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MonkOrangePrimary)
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
                GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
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
                                            if (selected) MonkOrangePrimary.copy(alpha = 0.12f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        )
                                        .border(
                                            width = if (selected) 1.6.dp else 0.8.dp,
                                            color = if (selected) MonkOrangePrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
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
                                            .background(if (selected) MonkOrangePrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                                    )
                                    Text(
                                        text = sz.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MonkOrangePrimary else MaterialTheme.colorScheme.onSurface,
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
                GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Imposition Print Layout", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        MonkSelectableTile(
                            selected = bookletMode,
                            onClick = { bookletMode = true },
                            title = "Folded Saddle-Stitch Booklet",
                            subtitle = "Orders pages 2-up double-sided so sheets fold cleanly down the middle",
                            badge = "BOOKLET",
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            accent = MonkOrangePrimary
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
                GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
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
                                        .border(2.dp, MonkOrangePrimary)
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
                GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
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
            val pickedUris = remember { mutableStateListOf<Uri>() }
            var targetFmt by remember { mutableStateOf(ImageTargetFormat.WEBP) }
            var quality by remember { mutableFloatStateOf(90f) }
            var baseName by remember { mutableStateOf("Converted_Image") }
            val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)) {
                pickedUris.addAll(it)
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassBentoCard(
                    elevated = true,
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Selected Images (${pickedUris.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            MonkGlassButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("pick_convert_images_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (pickedUris.isEmpty()) "Choose" else "Add More")
                            }
                        }
                        Text("Target Format", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ImageTargetFormat.entries.forEach { fmt ->
                                FilterChip(selected = targetFmt == fmt, onClick = { targetFmt = fmt }, label = { Text(fmt.label) })
                            }
                        }
                        if (targetFmt != ImageTargetFormat.PNG) {
                            Text("Output Quality: ${quality.roundToInt()}%")
                            Slider(value = quality, onValueChange = { quality = it }, valueRange = 30f..100f)
                        }
                    }
                }
                OutlinedTextField(value = baseName, onValueChange = { baseName = it }, label = { Text("Output Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                MonkPrimaryButton(
                    onClick = { viewModel.runImageFormatConverter(pickedUris.toList(), targetFmt, quality.roundToInt(), baseName) },
                    enabled = pickedUris.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().testTag("execute_image_converter")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Convert ${pickedUris.size} Image(s) to ${targetFmt.label}")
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
                    elevated = true,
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
                                                .border(1.5.dp, MonkOrangePrimary, RoundedCornerShape(8.dp))
                                                .background(Color(0xFFFFF1E8))
                                        ) {
                                            Text(
                                                text = "Card ${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MonkOrangePrimary,
                                                modifier = Modifier.align(Alignment.Center)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(3.dp)
                                                    .size(18.dp)
                                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                                    .background(MonkOrangePrimary)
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
