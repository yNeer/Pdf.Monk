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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("PDF to Resize / Impose", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Target Sheet Paper Size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PdfTargetSize.entries.forEach { sz ->
                                FilterChip(selected = targetSize == sz, onClick = { targetSize = sz }, label = { Text(sz.label) })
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
                    Text("Rebuild ${nUp}-Up ${targetSize.label} PDF")
                }
            }
        }

        PdfToolType.BOOKLET_POSTER -> {
            var bookletMode by remember { mutableStateOf(true) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("Source PDF for Print Layout", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("PDF to Redact Permanently", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("PDF to Bookmark", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Outline Bookmarks (${entries.size})", style = MaterialTheme.typography.titleSmall)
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
                    Text("Save Bookmarks & TOC")
                }
            }
        }

        PdfToolType.FORMS_STUDIO -> {
            var builderTab by remember { mutableStateOf(false) }
            val existingFields = remember(selectedDoc?.id) { mutableStateListOf<PdfFormFieldInfo>() }
            val textValues = remember(selectedDoc?.id) { mutableStateMapOf<String, String>() }
            val checkValues = remember(selectedDoc?.id) { mutableStateMapOf<String, Boolean>() }
            var flattenForm by remember { mutableStateOf(false) }

            val addedFields = remember(selectedDoc?.id) { mutableStateListOf<NewFormFieldSpec>() }
            var fieldName by remember { mutableStateOf("Applicant_Name") }
            var fieldKind by remember { mutableStateOf(NewFormFieldKind.TEXT) }
            var fieldPage by remember { mutableFloatStateOf(0f) }
            var fieldX by remember { mutableFloatStateOf(0.25f) }
            var fieldY by remember { mutableFloatStateOf(0.32f) }

            LaunchedEffect(selectedDoc?.id) {
                existingFields.clear()
                textValues.clear()
                checkValues.clear()
                selectedDoc?.let { doc ->
                    val found = viewModel.inspectPdfForms(doc)
                    existingFields.addAll(found)
                    found.forEach { f ->
                        if (f.isCheckBox) checkValues[f.name] = f.isChecked
                        else textValues[f.name] = f.textValue
                    }
                    if (found.isEmpty()) builderTab = true
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("Target Form PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !builderTab,
                        onClick = { builderTab = false },
                        leadingIcon = { Icon(Icons.Rounded.DynamicForm, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Fill Fields (${existingFields.size})") }
                    )
                    FilterChip(
                        selected = builderTab,
                        onClick = { builderTab = true },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Create Fillable Fields") }
                    )
                }
                if (!builderTab) {
                    GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (existingFields.isEmpty()) {
                                Text("No existing AcroForm fields detected in this PDF. Switch to \"Create Fillable Fields\" to add your own.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                existingFields.forEach { field ->
                                    if (field.isCheckBox) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(field.name, modifier = Modifier.weight(1f))
                                            Checkbox(checked = checkValues[field.name] ?: false, onCheckedChange = { checkValues[field.name] = it })
                                        }
                                    } else {
                                        OutlinedTextField(
                                            value = textValues[field.name].orEmpty(),
                                            onValueChange = { textValues[field.name] = it },
                                            label = { Text(field.name) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Flatten filled form (make read-only)")
                                    Switch(checked = flattenForm, onCheckedChange = { flattenForm = it })
                                }
                            }
                        }
                    }
                    MonkPrimaryButton(
                        onClick = { selectedDoc?.let { viewModel.runFillOrFlattenForms(it, textValues.toMap(), checkValues.toMap(), flattenForm) } },
                        enabled = selectedDoc != null && existingFields.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().testTag("execute_fill_forms")
                    ) {
                        Text(if (flattenForm) "Fill & Flatten Form PDF" else "Save Filled Form PDF")
                    }
                } else {
                    GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = fieldName, onValueChange = { fieldName = it }, label = { Text("Field Name / ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NewFormFieldKind.entries.forEach { k ->
                                    FilterChip(selected = fieldKind == k, onClick = { fieldKind = k }, label = { Text(k.label) })
                                }
                            }
                            if ((selectedDoc?.pageCount ?: 1) > 1) {
                                Text("Page: ${fieldPage.roundToInt() + 1}", style = MaterialTheme.typography.bodySmall)
                                Slider(value = fieldPage, onValueChange = { fieldPage = it }, valueRange = 0f..(selectedDoc?.pageCount?.minus(1)?.coerceAtLeast(1)?.toFloat() ?: 1f))
                            }
                            Text("Placement X: ${(fieldX * 100).roundToInt()}% | Y: ${(fieldY * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                            Slider(value = fieldX, onValueChange = { fieldX = it }, valueRange = 0.05f..0.85f)
                            Slider(value = fieldY, onValueChange = { fieldY = it }, valueRange = 0.08f..0.88f)
                            MonkGlassButton(
                                onClick = {
                                    addedFields.add(NewFormFieldSpec(fieldName.trim(), fieldKind, fieldPage.roundToInt(), fieldX, fieldY))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Queue Field (${addedFields.size})")
                            }
                            addedFields.forEachIndexed { idx, spec ->
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${idx + 1}. ${spec.name} (${spec.kind.label}, p.${spec.pageIndex + 1})", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                    IconButton(onClick = { addedFields.removeAt(idx) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete field", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    MonkPrimaryButton(
                        onClick = { selectedDoc?.let { viewModel.runAddFillableFields(it, addedFields.toList()) } },
                        enabled = selectedDoc != null && addedFields.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().testTag("execute_add_form_fields")
                    ) {
                        Text("Embed ${addedFields.size} Fillable Field(s)")
                    }
                }
            }
        }

        PdfToolType.IMAGE_CONVERTER -> {
            val pickedUris = remember { mutableStateListOf<Uri>() }
            var targetFmt by remember { mutableStateOf(ImageTargetFormat.WEBP) }
            var quality by remember { mutableFloatStateOf(90f) }
            var baseName by remember { mutableStateOf("Converted_Image") }
            val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)) {
                pickedUris.addAll(it)
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Selected Images (${pickedUris.size})", style = MaterialTheme.typography.titleMedium)
                            MonkGlassButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("pick_convert_images_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Choose")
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Photos (${pickedUris.size})", style = MaterialTheme.typography.titleMedium)
                            MonkGlassButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("pick_collage_images_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Photos")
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
