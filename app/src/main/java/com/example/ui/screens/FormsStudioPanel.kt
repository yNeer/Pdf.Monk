package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DynamicForm
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VaultEntity
import com.example.pdf.NewFormFieldKind
import com.example.pdf.NewFormFieldSpec
import com.example.pdf.PdfFormFieldInfo
import com.example.pdf.PdfMonkCoreBridge
import com.example.ui.MainViewModel
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkGroupedSwitchRow
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkTagBadge
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormsStudioPanel(
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit,
    viewModel: MainViewModel
) {
    var builderTab by remember { mutableStateOf(false) }
    val existingFields = remember(selectedDoc?.id) { mutableStateListOf<PdfFormFieldInfo>() }
    val textValues = remember(selectedDoc?.id) { mutableStateMapOf<String, String>() }
    val checkValues = remember(selectedDoc?.id) { mutableStateMapOf<String, Boolean>() }
    var flattenForm by remember { mutableStateOf(false) }

    val addedFields = remember(selectedDoc?.id) { mutableStateListOf<NewFormFieldSpec>() }
    var fieldName by remember { mutableStateOf("Applicant_Name") }
    var fieldKind by remember { mutableStateOf(NewFormFieldKind.TEXT) }
    var defaultVal by remember { mutableStateOf("") }
    var fieldPage by remember(selectedDoc?.id) { mutableIntStateOf(0) }
    var fieldX by remember { mutableFloatStateOf(0.14f) }
    var fieldY by remember { mutableFloatStateOf(0.28f) }
    var fieldW by remember { mutableFloatStateOf(0.38f) }
    var fieldH by remember { mutableFloatStateOf(0.045f) }

    var previewBmp by remember(selectedDoc?.id, fieldPage) { mutableStateOf<Bitmap?>(null) }
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }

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

    LaunchedEffect(selectedDoc?.id, fieldPage) {
        val doc = selectedDoc ?: run {
            previewBmp = null
            return@LaunchedEffect
        }
        previewBmp = if (!doc.isEncrypted) {
            viewModel.engine.renderPageBitmap(File(doc.filePath), fieldPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0)), 720)
        } else {
            null
        }
    }

    fun uniqueFieldName(base: String): String {
        val clean = base.trim().replace(Regex("\\s+"), "_").ifBlank { "Field" }
        val taken = (addedFields.map { it.name } + existingFields.map { it.name }).toSet()
        if (clean !in taken) return clean
        var idx = 2
        while ("${clean}_$idx" in taken) idx++
        return "${clean}_$idx"
    }

    fun buildDraftSpec(): NewFormFieldSpec = NewFormFieldSpec(
        name = uniqueFieldName(fieldName),
        kind = fieldKind,
        pageIndex = fieldPage.coerceIn(0, ((selectedDoc?.pageCount ?: 1) - 1).coerceAtLeast(0)),
        normX = fieldX.coerceIn(0.02f, 0.90f),
        normY = fieldY.coerceIn(0.02f, 0.92f),
        defaultValue = defaultVal.ifBlank { if (fieldKind == NewFormFieldKind.DATE) todayStr else "" },
        normW = if (fieldKind == NewFormFieldKind.CHECKBOX) 0.048f else fieldW.coerceIn(0.14f, 0.88f),
        normH = if (fieldKind == NewFormFieldKind.CHECKBOX) 0.036f else fieldH.coerceIn(0.03f, 0.12f)
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VaultPdfPickerCard("Target Form PDF", selectedDoc, documents, onSelectDoc, onImportExternal)

        // Engine status pill + mode switch
        MonkSegmentedSwitch(
            options = listOf("Fill Fields (${existingFields.size})", "Build Fields (${addedFields.size})"),
            selectedIndex = if (builderTab) 1 else 0,
            onSelect = { builderTab = it == 1 },
            modifier = Modifier.fillMaxWidth(),
            testTagPrefix = "forms_studio_mode"
        )

        if (!builderTab) {
            // --- FILL EXISTING ACROFORM TAB ---
            GlassBentoCard(elevated = false, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonkIconBadge(
                                icon = Icons.Rounded.DynamicForm,
                                contentDescription = null,
                                size = 34.dp,
                                iconSize = 18.dp,
                                accent = InfoCobalt
                            )
                            Column {
                                Text("Detected Form Fields", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (PdfMonkCoreBridge.isNativeRustAvailable) "Pure-Rust AcroForm Engine" else "Rust-ready AcroForm Engine",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessEmerald
                                )
                            }
                        }
                        if (existingFields.isNotEmpty()) {
                            TextButton(onClick = {
                                existingFields.forEach { f ->
                                    if (f.isCheckBox) checkValues[f.name] = false
                                    else textValues[f.name] = ""
                                }
                            }) {
                                Text("Clear All")
                            }
                        }
                    }

                    if (existingFields.isEmpty()) {
                        Text(
                            text = "No interactive AcroForm fields were found in this PDF (for example, scanned PDFs don't have embedded fields yet). Tap \"Build Fields\" above to tap-and-place Text, Date, or Checkbox fields right onto the page.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MonkGlassButton(
                            onClick = { builderTab = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Switch to Build Fields")
                        }
                    } else {
                        existingFields.forEach { field ->
                            val isDateHint = field.name.contains("date", ignoreCase = true)
                            if (field.isCheckBox) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(InfoCobalt.copy(alpha = 0.08f))
                                        .clickable(enabled = !field.isReadOnly) {
                                            checkValues[field.name] = !(checkValues[field.name] ?: false)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.CheckBox, contentDescription = null, tint = InfoCobalt, modifier = Modifier.size(18.dp))
                                        Text(field.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (field.isReadOnly) MonkTagBadge(text = "LOCKED", accent = MaterialTheme.colorScheme.primary)
                                    }
                                    Checkbox(
                                        checked = checkValues[field.name] ?: false,
                                        enabled = !field.isReadOnly,
                                        onCheckedChange = { checkValues[field.name] = it }
                                    )
                                }
                            } else {
                                OutlinedTextField(
                                    value = textValues[field.name].orEmpty(),
                                    onValueChange = { textValues[field.name] = it },
                                    enabled = !field.isReadOnly,
                                    label = { Text(field.name) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isDateHint) Icons.Rounded.CalendarToday else Icons.Rounded.TextFields,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        if (isDateHint && !field.isReadOnly) {
                                            TextButton(onClick = { textValues[field.name] = todayStr }) {
                                                Text("Today", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        MonkGroupedSwitchRow(
                            title = "Flatten & Lock Filled Form",
                            subtitle = "Bakes answers visibly into the page so no viewer can alter them",
                            icon = Icons.Rounded.Lock,
                            checked = flattenForm,
                            onCheckedChange = { flattenForm = it },
                            accent = MaterialTheme.colorScheme.primary,
                            showDivider = false
                        )
                    }
                }
            }

            MonkPrimaryButton(
                onClick = {
                    selectedDoc?.let {
                        viewModel.runFillOrFlattenForms(it, textValues.toMap(), checkValues.toMap(), flattenForm)
                    }
                },
                enabled = selectedDoc != null && existingFields.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().testTag("execute_fill_forms")
            ) {
                Icon(if (flattenForm) Icons.Rounded.Lock else Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (flattenForm) "Fill, Bake & Lock Form PDF" else "Save Filled Form PDF")
            }
        } else {
            // --- BUILD FILLABLE FIELDS TAB (WITH LIVE INTERACTIVE VISUAL PREVIEW) ---
            GlassBentoCard(elevated = false, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonkIconBadge(
                                icon = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                size = 34.dp,
                                iconSize = 18.dp,
                                accent = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text("Tap or Drag on Page", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Page ${fieldPage + 1} · X ${(fieldX * 100).roundToInt()}% · Y ${(fieldY * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        MonkTagBadge(text = if (selectedDoc == null) "A4 MOCKUP" else "LIVE PAGE", accent = SuccessEmerald)
                    }

                    if ((selectedDoc?.pageCount ?: 1) > 1) {
                        val maxPage = (selectedDoc?.pageCount ?: 1) - 1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Target Page: ${fieldPage + 1} / ${maxPage + 1}", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = false,
                                    enabled = fieldPage > 0,
                                    onClick = { if (fieldPage > 0) fieldPage-- },
                                    label = { Text("Prev") }
                                )
                                FilterChip(
                                    selected = false,
                                    enabled = fieldPage < maxPage,
                                    onClick = { if (fieldPage < maxPage) fieldPage++ },
                                    label = { Text("Next") }
                                )
                            }
                        }
                    }

                    // Interactive visual page preview
                    val ratio = previewBmp?.let {
                        (it.width.toFloat() / it.height.coerceAtLeast(1)).coerceIn(0.55f, 1.35f)
                    } ?: 0.707f
                    val density = LocalDensity.current

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .aspectRatio(ratio)
                            .shadow(6.dp, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFD6CCC4), RoundedCornerShape(12.dp))
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val w = size.width.coerceAtLeast(1)
                                    val h = size.height.coerceAtLeast(1)
                                    fieldX = (offset.x / w - fieldW / 2f).coerceIn(0.02f, (0.98f - fieldW).coerceAtLeast(0.02f))
                                    fieldY = (offset.y / h - fieldH / 2f).coerceIn(0.02f, (0.98f - fieldH).coerceAtLeast(0.02f))
                                }
                            }
                            .pointerInput(fieldW, fieldH) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val w = size.width.coerceAtLeast(1).toFloat()
                                    val h = size.height.coerceAtLeast(1).toFloat()
                                    fieldX = (fieldX + dragAmount.x / w).coerceIn(0.02f, (0.98f - fieldW).coerceAtLeast(0.02f))
                                    fieldY = (fieldY + dragAmount.y / h).coerceIn(0.02f, (0.98f - fieldH).coerceAtLeast(0.02f))
                                }
                            }
                    ) {
                        val boxWpx = with(density) { maxWidth.toPx() }
                        val boxHpx = with(density) { maxHeight.toPx() }

                        val bmp = previewBmp
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Form placement preview",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxWidth(0.55f).height(8.dp).clip(CircleShape).background(Color(0xFFEAE3DD)))
                                repeat(8) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(if (idx % 3 == 0) 0.72f else 0.94f)
                                            .height(5.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFF1ECE7))
                                    )
                                }
                            }
                        }

                        // Render already-queued fields on this page
                        addedFields.filter { it.pageIndex == fieldPage }.forEach { spec ->
                            val fw = (spec.normW * maxWidth.value).dp
                            val fh = (spec.normH * maxHeight.value).dp
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (spec.normX * boxWpx).roundToInt(),
                                            (spec.normY * boxHpx).roundToInt()
                                        )
                                    }
                                    .size(width = fw, height = fh)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(SuccessEmerald.copy(alpha = 0.22f))
                                    .border(1.2.dp, SuccessEmerald, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 3.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = if (spec.kind == NewFormFieldKind.CHECKBOX) "✓" else spec.name,
                                    fontSize = 8.sp,
                                    color = Color(0xFF0A4D30),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Active draft field overlay (moves live as you tap/drag!)
                        val draftW = if (fieldKind == NewFormFieldKind.CHECKBOX) 20.dp else (fieldW * maxWidth.value).dp
                        val draftH = if (fieldKind == NewFormFieldKind.CHECKBOX) 20.dp else (fieldH * maxHeight.value).dp
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (fieldX * boxWpx).roundToInt(),
                                        (fieldY * boxHpx).roundToInt()
                                    )
                                }
                                .size(width = draftW, height = draftH)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                                .border(1.8.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = when (fieldKind) {
                                    NewFormFieldKind.CHECKBOX -> "□"
                                    NewFormFieldKind.DATE -> defaultVal.ifBlank { todayStr }
                                    NewFormFieldKind.TEXT -> defaultVal.ifBlank { fieldName.ifBlank { "Field" } }
                                },
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7A2800),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Field Properties Card
            GlassBentoCard(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Field Type & Quick Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NewFormFieldKind.entries.forEach { k ->
                            val icon = when (k) {
                                NewFormFieldKind.TEXT -> Icons.Rounded.TextFields
                                NewFormFieldKind.DATE -> Icons.Rounded.CalendarToday
                                NewFormFieldKind.CHECKBOX -> Icons.Rounded.CheckBox
                            }
                            FilterChip(
                                selected = fieldKind == k,
                                onClick = {
                                    fieldKind = k
                                    when (k) {
                                        NewFormFieldKind.DATE -> {
                                            fieldW = 0.26f; fieldH = 0.042f
                                            if (fieldName == "Applicant_Name") fieldName = "Date_Signed"
                                        }
                                        NewFormFieldKind.CHECKBOX -> {
                                            fieldW = 0.048f; fieldH = 0.036f
                                            if (fieldName == "Applicant_Name") fieldName = "Agree_Terms"
                                        }
                                        NewFormFieldKind.TEXT -> {
                                            fieldW = 0.38f; fieldH = 0.045f
                                        }
                                    }
                                },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(k.label.removeSuffix(" Field")) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                )
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "Full_Name" to NewFormFieldKind.TEXT,
                            "Email" to NewFormFieldKind.TEXT,
                            "Phone" to NewFormFieldKind.TEXT,
                            "Date" to NewFormFieldKind.DATE,
                            "Agree" to NewFormFieldKind.CHECKBOX
                        ).forEach { (presetName, presetKind) ->
                            FilterChip(
                                selected = fieldName == presetName,
                                onClick = {
                                    fieldName = presetName
                                    fieldKind = presetKind
                                    if (presetKind == NewFormFieldKind.DATE) defaultVal = todayStr
                                },
                                label = { Text(presetName.replace('_', ' '), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = fieldName,
                        onValueChange = { fieldName = it },
                        label = { Text("Field Name / ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (fieldKind != NewFormFieldKind.CHECKBOX) {
                        OutlinedTextField(
                            value = defaultVal,
                            onValueChange = { defaultVal = it },
                            label = { Text(if (fieldKind == NewFormFieldKind.DATE) "Default Date (optional)" else "Pre-filled Value (optional)") },
                            trailingIcon = {
                                if (fieldKind == NewFormFieldKind.DATE) {
                                    TextButton(onClick = { defaultVal = todayStr }) {
                                        Text("Today", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Field Width: ${(fieldW * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(value = fieldW, onValueChange = { fieldW = it }, valueRange = 0.14f..0.85f)
                        Text("Field Height: ${(fieldH * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(value = fieldH, onValueChange = { fieldH = it }, valueRange = 0.03f..0.10f)
                    }

                    MonkGlassButton(
                        onClick = {
                            addedFields.add(buildDraftSpec())
                            fieldY = (fieldY + fieldH + 0.025f).coerceAtMost(0.86f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Field to Queue (${addedFields.size})")
                    }
                }
            }

            // Queued Fields List
            if (addedFields.isNotEmpty()) {
                GlassBentoCard(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Queued Fields (${addedFields.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        addedFields.forEachIndexed { idx, spec ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SuccessEmerald.copy(alpha = 0.08f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${spec.name} · ${spec.kind.label.removeSuffix(" Field")} · p.${spec.pageIndex + 1}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = {
                                        addedFields.add(
                                            spec.copy(
                                                name = uniqueFieldName(spec.name),
                                                normY = (spec.normY + 0.055f).coerceAtMost(0.90f)
                                            )
                                        )
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(15.dp))
                                }
                                IconButton(
                                    onClick = { addedFields.removeAt(idx) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Smart CTA: embeds queued fields, OR directly embeds the active draft field if queue is empty
            MonkPrimaryButton(
                onClick = {
                    selectedDoc?.let { doc ->
                        val payload = if (addedFields.isNotEmpty()) addedFields.toList() else listOf(buildDraftSpec())
                        viewModel.runAddFillableFields(doc, payload)
                    }
                },
                enabled = selectedDoc != null,
                modifier = Modifier.fillMaxWidth().testTag("execute_add_form_fields")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (addedFields.isEmpty()) "Embed \"${fieldName.ifBlank { "Field" }}\" on Page ${fieldPage + 1}"
                    else "Embed ${addedFields.size} Fillable Field(s)"
                )
            }
        }
    }
}
