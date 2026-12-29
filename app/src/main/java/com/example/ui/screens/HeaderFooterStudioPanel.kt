package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VaultEntity
import com.example.pdf.BandAlignment
import com.example.pdf.HeaderFooterOptions
import com.example.pdf.PageNumberFormat
import com.example.pdf.PageNumberPosition
import com.example.ui.MainViewModel
import com.example.ui.components.GlassBentoCard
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

private data class BandColorPreset(
    val label: String,
    val color: Color,
    val rgb: Triple<Float, Float, Float>
)

private val bandColorPresets = listOf(
    BandColorPreset("Espresso", Color(0xFF47382E), Triple(0.28f, 0.22f, 0.18f)),
    BandColorPreset("Saffron", Color(0xFFD9540F), Triple(0.85f, 0.33f, 0.06f)),
    BandColorPreset("Slate", Color(0xFF475569), Triple(0.28f, 0.33f, 0.41f)),
    BandColorPreset("Cobalt", Color(0xFF1D4ED8), Triple(0.11f, 0.31f, 0.85f)),
    BandColorPreset("Emerald", Color(0xFF047857), Triple(0.02f, 0.47f, 0.34f))
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeaderFooterStudioPanel(
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit,
    viewModel: MainViewModel
) {
    var headerEnabled by remember { mutableStateOf(true) }
    var headerText by remember { mutableStateOf("PDF Monk Verified") }
    var headerAlignment by remember { mutableStateOf(BandAlignment.LEFT) }
    var showHeaderDivider by remember { mutableStateOf(true) }

    var footerEnabled by remember { mutableStateOf(false) }
    var footerText by remember { mutableStateOf("Internal Use Only") }
    var footerAlignment by remember { mutableStateOf(BandAlignment.LEFT) }
    var showFooterDivider by remember { mutableStateOf(false) }

    var pageNumbersEnabled by remember { mutableStateOf(true) }
    var numberPosition by remember { mutableStateOf(PageNumberPosition.BOTTOM_CENTER) }
    var numberFormat by remember { mutableStateOf(PageNumberFormat.PAGE_X_OF_Y) }
    var startNumber by remember { mutableIntStateOf(1) }
    var skipFirstPage by remember { mutableStateOf(false) }

    var fontSizePt by remember { mutableFloatStateOf(10f) }
    var marginPt by remember { mutableFloatStateOf(24f) }
    var selectedColorIdx by remember { mutableIntStateOf(0) }
    var previewCoverPage by remember { mutableStateOf(false) }

    var previewBitmap by remember(selectedDoc?.id, previewCoverPage) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(selectedDoc?.id, previewCoverPage) {
        val doc = selectedDoc ?: run {
            previewBitmap = null
            return@LaunchedEffect
        }
        val targetIdx = if (!previewCoverPage && doc.pageCount > 1) 1 else 0
        if (!doc.isEncrypted) {
            previewBitmap = viewModel.engine.renderPageBitmap(File(doc.filePath), targetIdx, 600)
        } else {
            previewBitmap = null
        }
    }

    val activeColor = bandColorPresets[selectedColorIdx]
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val previewTotal = remember(selectedDoc?.pageCount, startNumber, skipFirstPage) {
        val count = (selectedDoc?.pageCount ?: 4).coerceAtLeast(1)
        if (skipFirstPage) (startNumber + (count - 2).coerceAtLeast(0))
        else (startNumber + (count - 1).coerceAtLeast(0))
    }
    val previewPageNum = if (skipFirstPage) startNumber else (if (previewCoverPage) startNumber else startNumber + 1)
    val docBaseName = selectedDoc?.fileName?.substringBeforeLast('.') ?: "Report"

    fun resolvePreview(raw: String): String = raw
        .replace("{date}", today, ignoreCase = true)
        .replace("{file}", docBaseName, ignoreCase = true)
        .replace("{page}", previewPageNum.toString(), ignoreCase = true)
        .replace("{total}", previewTotal.toString(), ignoreCase = true)

    val somethingEnabled =
        (headerEnabled && headerText.isNotBlank()) ||
            (footerEnabled && footerText.isNotBlank()) ||
            pageNumbersEnabled

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VaultPdfPickerCard("Target PDF", selectedDoc, documents, onSelectDoc, onImportExternal)

        // 1. Live Visual Page Preview Card
        GlassBentoCard(elevated = false, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonkIconBadge(
                            icon = Icons.Rounded.Visibility,
                            contentDescription = null,
                            size = 32.dp,
                            iconSize = 17.dp,
                            accent = InfoCobalt
                        )
                        Column {
                            Text("Live Page Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (skipFirstPage && previewCoverPage) {
                                    "Page 1 (Cover — skipped)"
                                } else {
                                    "Stamped as ${numberFormat.format(previewPageNum, previewTotal)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    MonkTagBadge(
                        text = if (selectedDoc == null) "A4 MOCKUP" else "${selectedDoc.pageCount}P LIVE",
                        accent = if (selectedDoc == null) MaterialTheme.colorScheme.primary else SuccessEmerald
                    )
                }

                if (skipFirstPage) {
                    MonkSegmentedSwitch(
                        options = listOf("Cover (p.1)", "Content (p.2+)"),
                        selectedIndex = if (previewCoverPage) 0 else 1,
                        onSelect = { previewCoverPage = it == 0 },
                        modifier = Modifier.fillMaxWidth(),
                        testTagPrefix = "hf_preview_page"
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HeaderFooterPagePreview(
                        bitmap = previewBitmap,
                        isSkippedCover = skipFirstPage && previewCoverPage,
                        headerText = if (headerEnabled) resolvePreview(headerText) else "",
                        headerAlignment = headerAlignment,
                        showHeaderDivider = showHeaderDivider,
                        footerText = if (footerEnabled) resolvePreview(footerText) else "",
                        footerAlignment = footerAlignment,
                        showFooterDivider = showFooterDivider,
                        pageNumberText = if (pageNumbersEnabled) numberFormat.format(previewPageNum, previewTotal) else "",
                        numberPosition = numberPosition,
                        accentColor = if (selectedColorIdx == 0) Color(0xFFD9540F) else activeColor.color,
                        bodyColor = activeColor.color,
                        fontSizeScale = (fontSizePt / 10f).coerceIn(0.75f, 1.45f),
                        marginDp = (marginPt * 0.42f).coerceIn(8f, 22f).dp
                    )
                }
            }
        }

        // 2. Header Studio Card
        GlassBentoCard(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonkIconBadge(
                            icon = Icons.Rounded.VerticalAlignTop,
                            contentDescription = null,
                            size = 34.dp,
                            iconSize = 18.dp,
                            accent = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Header", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Appears along the top edge", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = headerEnabled, onCheckedChange = { headerEnabled = it })
                }

                if (headerEnabled) {
                    OutlinedTextField(
                        value = headerText,
                        onValueChange = { headerText = it },
                        label = { Text("Custom Header Text") },
                        placeholder = { Text("e.g. Confidential · {date}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("hf_header_input")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Confidential", "Draft", "{date}", "{file}").forEach { chip ->
                            FilterChip(
                                selected = headerText == chip,
                                onClick = { headerText = chip },
                                label = { Text(chip, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    AlignmentRow(
                        label = "Header Alignment",
                        selected = headerAlignment,
                        onSelect = { headerAlignment = it }
                    )
                    MonkGroupedSwitchRow(
                        title = "Thin divider line below header",
                        icon = Icons.Rounded.HorizontalRule,
                        checked = showHeaderDivider,
                        onCheckedChange = { showHeaderDivider = it },
                        accent = MaterialTheme.colorScheme.primary,
                        showDivider = false
                    )
                }
            }
        }

        // 3. Footer Studio Card
        GlassBentoCard(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonkIconBadge(
                            icon = Icons.Rounded.VerticalAlignBottom,
                            contentDescription = null,
                            size = 34.dp,
                            iconSize = 18.dp,
                            accent = InfoCobalt
                        )
                        Column {
                            Text("Footer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Custom note along the bottom edge", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = footerEnabled, onCheckedChange = { footerEnabled = it })
                }

                if (footerEnabled) {
                    OutlinedTextField(
                        value = footerText,
                        onValueChange = { footerText = it },
                        label = { Text("Custom Footer Text") },
                        placeholder = { Text("e.g. Internal Use Only · © 2026") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("hf_footer_input")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Internal Use Only", "PDF Monk Verified", "{date}", "Do Not Distribute").forEach { chip ->
                            FilterChip(
                                selected = footerText == chip,
                                onClick = { footerText = chip },
                                label = { Text(chip, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    AlignmentRow(
                        label = "Footer Alignment",
                        selected = footerAlignment,
                        onSelect = { footerAlignment = it }
                    )
                    MonkGroupedSwitchRow(
                        title = "Thin divider line above footer",
                        icon = Icons.Rounded.HorizontalRule,
                        checked = showFooterDivider,
                        onCheckedChange = { showFooterDivider = it },
                        accent = InfoCobalt,
                        showDivider = false
                    )
                }
            }
        }

        // 4. Page Numbering Card (6-slot visual grid + formats + start # + skip cover)
        GlassBentoCard(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonkIconBadge(
                            icon = Icons.Rounded.FormatListNumbered,
                            contentDescription = null,
                            size = 34.dp,
                            iconSize = 18.dp,
                            accent = SuccessEmerald
                        )
                        Column {
                            Text("Page Numbers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("6 placements & 4 numbering styles", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = pageNumbersEnabled, onCheckedChange = { pageNumbersEnabled = it })
                }

                if (pageNumbersEnabled) {
                    Text("Number Format", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PageNumberFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = numberFormat == fmt,
                                onClick = { numberFormat = fmt },
                                label = { Text(fmt.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SuccessEmerald,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text("Placement Grid (6 positions)", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                PageNumberPosition.TOP_LEFT,
                                PageNumberPosition.TOP_CENTER,
                                PageNumberPosition.TOP_RIGHT
                            ).forEach { pos ->
                                PositionGridTile(
                                    pos = pos,
                                    selected = numberPosition == pos,
                                    onClick = { numberPosition = pos },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                PageNumberPosition.BOTTOM_LEFT,
                                PageNumberPosition.BOTTOM_CENTER,
                                PageNumberPosition.BOTTOM_RIGHT
                            ).forEach { pos ->
                                PositionGridTile(
                                    pos = pos,
                                    selected = numberPosition == pos,
                                    onClick = { numberPosition = pos },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Start Numbering At", style = MaterialTheme.typography.labelLarge)
                            Text("First numbered page begins at $startNumber", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { if (startNumber > 1) startNumber-- },
                                enabled = startNumber > 1
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease start number")
                            }
                            Text(
                                text = "$startNumber",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { if (startNumber < 999) startNumber++ }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase start number")
                            }
                        }
                    }

                    MonkGroupedSwitchRow(
                        title = "Skip first page (Cover page)",
                        subtitle = "Leaves page 1 clean without header, footer, or number",
                        checked = skipFirstPage,
                        onCheckedChange = { skipFirstPage = it },
                        accent = SuccessEmerald,
                        showDivider = false
                    )
                }
            }
        }

        // 5. Typography, Margin & Color Card
        GlassBentoCard(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonkIconBadge(
                        icon = Icons.Rounded.Palette,
                        contentDescription = null,
                        size = 34.dp,
                        iconSize = 18.dp,
                        accent = activeColor.color
                    )
                    Text("Style, Size & Margins", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    bandColorPresets.forEachIndexed { idx, preset ->
                        val selected = idx == selectedColorIdx
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(preset.color)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.6f),
                                    shape = CircleShape
                                )
                                .clickable { selectedColorIdx = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(activeColor.label, style = MaterialTheme.typography.labelLarge, color = activeColor.color)
                }

                Text("Font Size: ${fontSizePt.roundToInt()} pt", style = MaterialTheme.typography.labelLarge)
                Slider(value = fontSizePt, onValueChange = { fontSizePt = it }, valueRange = 7f..16f)

                Text("Edge Margin: ${marginPt.roundToInt()} pt", style = MaterialTheme.typography.labelLarge)
                Slider(value = marginPt, onValueChange = { marginPt = it }, valueRange = 14f..54f)

                Text(
                    "Tip: Use {date}, {file}, {page}, or {total} tokens inside header or footer text.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Primary Action Button
        val ctaLabel = buildList {
            if (headerEnabled && headerText.isNotBlank()) add("Header")
            if (footerEnabled && footerText.isNotBlank()) add("Footer")
            if (pageNumbersEnabled) add("Numbers")
        }.joinToString(" + ").ifBlank { "Layout" }

        MonkPrimaryButton(
            onClick = {
                selectedDoc?.let { doc ->
                    viewModel.runHeaderFooterAndNumbers(
                        doc = doc,
                        options = HeaderFooterOptions(
                            headerEnabled = headerEnabled,
                            headerText = headerText.trim(),
                            headerAlignment = headerAlignment,
                            showHeaderDivider = showHeaderDivider,
                            footerEnabled = footerEnabled,
                            footerText = footerText.trim(),
                            footerAlignment = footerAlignment,
                            showFooterDivider = showFooterDivider,
                            pageNumbersEnabled = pageNumbersEnabled,
                            numberPosition = numberPosition,
                            numberFormat = numberFormat,
                            startNumber = startNumber,
                            skipFirstPage = skipFirstPage,
                            fontSizePt = fontSizePt,
                            marginPt = marginPt,
                            colorRgb = activeColor.rgb,
                            accentRgb = if (selectedColorIdx == 0) Triple(0.85f, 0.33f, 0.06f) else activeColor.rgb
                        )
                    )
                }
            },
            enabled = selectedDoc != null && somethingEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("execute_page_numbers")
        ) {
            Icon(Icons.Rounded.FormatListNumbered, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Stamp $ctaLabel on PDF")
        }
    }
}

@Composable
private fun HeaderFooterPagePreview(
    bitmap: Bitmap?,
    isSkippedCover: Boolean,
    headerText: String,
    headerAlignment: BandAlignment,
    showHeaderDivider: Boolean,
    footerText: String,
    footerAlignment: BandAlignment,
    showFooterDivider: Boolean,
    pageNumberText: String,
    numberPosition: PageNumberPosition,
    accentColor: Color,
    bodyColor: Color,
    fontSizeScale: Float,
    marginDp: androidx.compose.ui.unit.Dp
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.707f)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, Color(0xFFD6CCC4), shape)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Page preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Crisp document skeleton lines so users get instant visual feedback even before picking a PDF
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 48.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth(0.55f).height(8.dp).clip(CircleShape).background(Color(0xFFEAE3DD)))
                Spacer(Modifier.height(4.dp))
                repeat(7) { idx ->
                    val frac = when (idx) {
                        3 -> 0.72f
                        6 -> 0.64f
                        else -> 0.96f
                    }
                    Box(modifier = Modifier.fillMaxWidth(frac).height(5.dp).clip(CircleShape).background(Color(0xFFF0EAE5)))
                }
            }
        }

        if (!isSkippedCover) {
            val topNumText = when (numberPosition) {
                PageNumberPosition.TOP_LEFT,
                PageNumberPosition.TOP_CENTER,
                PageNumberPosition.TOP_RIGHT -> pageNumberText
                else -> ""
            }
            val bottomNumText = when (numberPosition) {
                PageNumberPosition.BOTTOM_LEFT,
                PageNumberPosition.BOTTOM_CENTER,
                PageNumberPosition.BOTTOM_RIGHT -> pageNumberText
                else -> ""
            }

            // Top band (Header + optional Top Page Number)
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(start = marginDp, end = marginDp, top = marginDp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (headerText.isNotBlank()) {
                        Text(
                            text = headerText,
                            fontSize = (7.5f * fontSizeScale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(
                                when (headerAlignment) {
                                    BandAlignment.LEFT -> Alignment.CenterStart
                                    BandAlignment.CENTER -> Alignment.Center
                                    BandAlignment.RIGHT -> Alignment.CenterEnd
                                }
                            )
                        )
                    }
                    if (topNumText.isNotBlank()) {
                        Text(
                            text = topNumText,
                            fontSize = (7.5f * fontSizeScale).sp,
                            fontWeight = FontWeight.Medium,
                            color = bodyColor,
                            maxLines = 1,
                            modifier = Modifier.align(
                                when (numberPosition) {
                                    PageNumberPosition.TOP_LEFT -> Alignment.CenterStart
                                    PageNumberPosition.TOP_CENTER -> Alignment.Center
                                    else -> Alignment.CenterEnd
                                }
                            )
                        )
                    }
                }
                if (showHeaderDivider && headerText.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = Color(0xFFBDB3AA))
                }
            }

            // Bottom band (Footer + optional Bottom Page Number)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = marginDp, end = marginDp, bottom = marginDp)
            ) {
                if (showFooterDivider && footerText.isNotBlank()) {
                    HorizontalDivider(thickness = 0.7.dp, color = Color(0xFFBDB3AA))
                    Spacer(Modifier.height(3.dp))
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (footerText.isNotBlank()) {
                        Text(
                            text = footerText,
                            fontSize = (7.5f * fontSizeScale).sp,
                            color = bodyColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(
                                when (footerAlignment) {
                                    BandAlignment.LEFT -> Alignment.CenterStart
                                    BandAlignment.CENTER -> Alignment.Center
                                    BandAlignment.RIGHT -> Alignment.CenterEnd
                                }
                            )
                        )
                    }
                    if (bottomNumText.isNotBlank()) {
                        Text(
                            text = bottomNumText,
                            fontSize = (7.5f * fontSizeScale).sp,
                            fontWeight = FontWeight.Medium,
                            color = bodyColor,
                            maxLines = 1,
                            modifier = Modifier.align(
                                when (numberPosition) {
                                    PageNumberPosition.BOTTOM_LEFT -> Alignment.CenterStart
                                    PageNumberPosition.BOTTOM_CENTER -> Alignment.Center
                                    else -> Alignment.CenterEnd
                                }
                            )
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("Cover Page — Unstamped", color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun AlignmentRow(
    label: String,
    selected: BandAlignment,
    onSelect: (BandAlignment) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BandAlignment.entries.forEach { align ->
                val icon = when (align) {
                    BandAlignment.LEFT -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                    BandAlignment.CENTER -> Icons.Rounded.FormatAlignCenter
                    BandAlignment.RIGHT -> Icons.AutoMirrored.Rounded.FormatAlignRight
                }
                FilterChip(
                    selected = selected == align,
                    onClick = { onSelect(align) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(align.label) }
                )
            }
        }
    }
}

@Composable
private fun PositionGridTile(
    pos: PageNumberPosition,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) SuccessEmerald.copy(alpha = 0.16f) else Color.Transparent
    val border = if (selected) SuccessEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(if (selected) 1.5.dp else 0.8.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = pos.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
