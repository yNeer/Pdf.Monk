package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pdf.StudioElement
import com.example.pdf.StudioFontFamily
import com.example.pdf.StudioTextAlign
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkTagBadge
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkInkDark
import com.example.ui.theme.MonkOrangePrimary
import kotlin.math.roundToInt

private val STUDIO_TEXT_COLORS = listOf(
    0xFF1F1611.toInt() to "Ink",
    0xFF000000.toInt() to "Black",
    0xFFE65100.toInt() to "Saffron",
    0xFF1D4E89.toInt() to "Navy",
    0xFF166948.toInt() to "Emerald",
    0xFF8C1D40.toInt() to "Burgundy",
    0xFFFFFFFF.toInt() to "White"
)

private val STUDIO_FILL_COLORS: List<Pair<Int?, String>> = listOf(
    null to "None",
    0xFFFFF1E6.toInt() to "Soft Saffron",
    0xFFE65100.toInt() to "Accent Orange",
    0xFFF4F7FA.toInt() to "Cool Slate",
    0xFFEDF7F1.toInt() to "Mint Tint",
    0xFFFFFAF0.toInt() to "Warm Cream"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioElementInspector(
    element: StudioElement,
    onUpdate: (StudioElement) -> Unit,
    onEditTextRequest: (StudioElement.TextElement) -> Unit,
    onEditTableRequest: (StudioElement.TableElement) -> Unit = {},
    onBringToFront: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    hasCopiedImage: Boolean = false,
    onCopyImage: ((StudioElement.ImageElement) -> Unit)? = null,
    onPasteImage: (() -> Unit)? = null
) {
    val glass = LocalMonkGlass.current

    GlassBentoCard(
        elevated = false,
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        testTag = "studio_element_inspector"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonkTagBadge(
                    text = when (element) {
                        is StudioElement.TextElement -> "TEXT BLOCK"
                        is StudioElement.ImageElement -> if (element.isSignature) "SIGNATURE" else "PHOTO / GRAPHIC"
                        is StudioElement.DividerElement -> "DIVIDER LINE"
                        is StudioElement.TableElement -> "OFFICE TABLE"
                    }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBringToFront,
                        modifier = Modifier.testTag("studio_bring_front")
                    ) {
                        Icon(Icons.Rounded.FlipToFront, contentDescription = "Bring to Front", modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onDuplicate,
                        modifier = Modifier.testTag("studio_duplicate_element")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("studio_delete_element")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete Element",
                            tint = glass.errorText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            when (element) {
                is StudioElement.TextElement -> {
                    MonkPrimaryButton(
                        onClick = { onEditTextRequest(element) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_edit_text_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Edit Text Content")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioFontFamily.entries.forEach { family ->
                            FilterChip(
                                selected = element.fontFamily == family,
                                onClick = { onUpdate(element.copy(fontFamily = family)) },
                                label = { Text(family.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MonkOrangePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = element.bold,
                            onClick = { onUpdate(element.copy(bold = !element.bold)) },
                            leadingIcon = { Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", modifier = Modifier.size(18.dp)) },
                            label = { Text("Bold", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MonkOrangePrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = element.italic,
                            onClick = { onUpdate(element.copy(italic = !element.italic)) },
                            leadingIcon = { Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", modifier = Modifier.size(18.dp)) },
                            label = { Text("Italic") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MonkOrangePrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = element.underline,
                            onClick = { onUpdate(element.copy(underline = !element.underline)) },
                            leadingIcon = { Icon(Icons.Rounded.FormatUnderlined, contentDescription = "Underline", modifier = Modifier.size(18.dp)) },
                            label = { Text("Underline") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MonkOrangePrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(glass.glassSurface)
                                .border(1.dp, glass.glassBorder, RoundedCornerShape(14.dp))
                                .padding(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                Triple(StudioTextAlign.LEFT, Icons.AutoMirrored.Rounded.FormatAlignLeft, "align_left" to "Align Left"),
                                Triple(StudioTextAlign.CENTER, Icons.Rounded.FormatAlignCenter, "align_center" to "Align Center"),
                                Triple(StudioTextAlign.RIGHT, Icons.AutoMirrored.Rounded.FormatAlignRight, "align_right" to "Align Right")
                            ).forEach { (alignVal, alignIcon, tagDesc) ->
                                val isSel = element.align == alignVal
                                IconButton(
                                    onClick = { onUpdate(element.copy(align = alignVal)) },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSel) MonkOrangePrimary else Color.Transparent)
                                        .testTag(tagDesc.first)
                                ) {
                                    Icon(
                                        imageVector = alignIcon,
                                        contentDescription = tagDesc.second,
                                        tint = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text("Font Size: ${element.fontSizePt.roundToInt()} pt", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = element.fontSizePt,
                        onValueChange = { onUpdate(element.copy(fontSizePt = it)) },
                        valueRange = 8f..34f
                    )

                    Text("Box Width: ${(element.widthFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = element.widthFraction,
                        onValueChange = { newW ->
                            val clampedX = element.xFraction.coerceAtMost(0.95f - newW)
                            onUpdate(element.copy(widthFraction = newW, xFraction = clampedX.coerceAtLeast(0.03f)))
                        },
                        valueRange = 0.22f..0.90f
                    )

                    Text("Text Color", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        STUDIO_TEXT_COLORS.forEach { (argb, label) ->
                            val active = element.textColorArgb == argb
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (active) 3.dp else 1.2.dp,
                                        color = if (active) MonkOrangePrimary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdate(element.copy(textColorArgb = argb)) }
                                    .testTag("text_color_$label")
                            )
                        }
                    }

                    Text("Highlight / Card Background", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        STUDIO_FILL_COLORS.forEach { (fillArgb, label) ->
                            val active = element.fillColorArgb == fillArgb
                            FilterChip(
                                selected = active,
                                onClick = {
                                    val border = if (fillArgb == null) null else 0xFFFFCBA8.toInt()
                                    onUpdate(element.copy(fillColorArgb = fillArgb, borderColorArgb = border))
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                is StudioElement.ImageElement -> {
                    Text("Image Width: ${(element.widthFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = element.widthFraction,
                        onValueChange = { newW ->
                            val clampedX = element.xFraction.coerceAtMost(0.95f - newW)
                            onUpdate(element.copy(widthFraction = newW, xFraction = clampedX.coerceAtLeast(0.03f)))
                        },
                        valueRange = 0.12f..0.88f
                    )
                    Text("Opacity: ${(element.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = element.opacity,
                        onValueChange = { onUpdate(element.copy(opacity = it)) },
                        valueRange = 0.25f..1f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Rounded Corners", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = element.roundedCorners,
                            onCheckedChange = { onUpdate(element.copy(roundedCorners = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Accent Frame Border", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = element.framedBorder,
                            onCheckedChange = { onUpdate(element.copy(framedBorder = it)) }
                        )
                    }
                    if (onCopyImage != null || onPasteImage != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onCopyImage != null) {
                                androidx.compose.material3.OutlinedButton(
                                    onClick = { onCopyImage(element) },
                                    modifier = Modifier.weight(1f).testTag("studio_copy_image")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy Image")
                                }
                            }
                            if (onPasteImage != null) {
                                androidx.compose.material3.OutlinedButton(
                                    onClick = onPasteImage,
                                    enabled = hasCopiedImage,
                                    modifier = Modifier.weight(1f).testTag("studio_paste_image")
                                ) {
                                    Text("Paste Image")
                                }
                            }
                        }
                    }
                }

                is StudioElement.DividerElement -> {
                    Text("Line Width: ${(element.widthFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = element.widthFraction,
                        onValueChange = { onUpdate(element.copy(widthFraction = it)) },
                        valueRange = 0.15f..0.90f
                    )
                    Text("Thickness: ${String.format("%.1f", element.thicknessPt)} pt", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = element.thicknessPt,
                        onValueChange = { onUpdate(element.copy(thicknessPt = it)) },
                        valueRange = 0.8f..5f
                    )
                }

                is StudioElement.TableElement -> {
                    val colCount = element.rows.maxOfOrNull { it.size } ?: 0
                    MonkPrimaryButton(
                        onClick = { onEditTableRequest(element) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("studio_edit_table_button")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Edit Table Cells (${element.rows.size}×$colCount)")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonkGlassButton(
                            onClick = {
                                val cols = (element.rows.maxOfOrNull { it.size } ?: 3).coerceAtLeast(1)
                                onUpdate(element.copy(rows = element.rows + listOf(List(cols) { "" })))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("+ Row") }
                        MonkGlassButton(
                            onClick = {
                                if (element.rows.size > 1) {
                                    onUpdate(element.copy(rows = element.rows.dropLast(1)))
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("- Row") }
                        MonkGlassButton(
                            onClick = {
                                onUpdate(element.copy(rows = element.rows.map { it + "" }))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("+ Col") }
                        MonkGlassButton(
                            onClick = {
                                if (colCount > 1) {
                                    onUpdate(element.copy(rows = element.rows.map { it.dropLast(1) }))
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("- Col") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Shaded Header Row", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = element.headerRow,
                            onCheckedChange = { onUpdate(element.copy(headerRow = it)) }
                        )
                    }
                    Text("Table Width: ${(element.widthFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = element.widthFraction,
                        onValueChange = { onUpdate(element.copy(widthFraction = it)) },
                        valueRange = 0.35f..0.92f
                    )
                    Text("Font Size: ${String.format("%.1f", element.fontSizePt)} pt", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = element.fontSizePt,
                        onValueChange = { onUpdate(element.copy(fontSizePt = it)) },
                        valueRange = 7f..15f
                    )
                    Text("Row Height: ${element.rowHeightPt.roundToInt()} pt", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = element.rowHeightPt,
                        onValueChange = { onUpdate(element.copy(rowHeightPt = it)) },
                        valueRange = 16f..40f
                    )
                }
            }
        }
    }
}

@Composable
fun StudioTableEditDialog(
    initialRows: List<List<String>>,
    onDismiss: () -> Unit,
    onSave: (List<List<String>>) -> Unit
) {
    val colCount = (initialRows.maxOfOrNull { it.size } ?: 3).coerceAtLeast(1)
    var draftRows by remember(initialRows) {
        mutableStateOf(
            initialRows.map { row ->
                if (row.size < colCount) row + List(colCount - row.size) { "" } else row
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Table Cells", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                draftRows.forEachIndexed { rIdx, row ->
                    Text(
                        if (rIdx == 0) "Header Row" else "Row $rIdx",
                        style = MaterialTheme.typography.labelSmall,
                        color = MonkOrangePrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEachIndexed { cIdx, cellVal ->
                            OutlinedTextField(
                                value = cellVal,
                                onValueChange = { newVal ->
                                    draftRows = draftRows.mapIndexed { ri, r ->
                                        if (ri == rIdx) {
                                            r.mapIndexed { ci, cv -> if (ci == cIdx) newVal else cv }
                                        } else r
                                    }
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            MonkPrimaryButton(
                onClick = { onSave(draftRows) },
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text("Apply Table")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun StudioTextEditDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Text Block") },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Letter / Document Text") },
                minLines = 5,
                maxLines = 12,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_text_editor_field")
            )
        },
        confirmButton = {
            MonkPrimaryButton(
                onClick = { onSave(draft) },
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier.testTag("studio_save_text_dialog")
            ) {
                Text("Apply Text")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun StudioSignatureInsertDialog(
    onDismiss: () -> Unit,
    onInsertSignature: (Bitmap) -> Unit
) {
    var inkColor by remember { mutableStateOf(MonkInkDark) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw Signature to Insert") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = inkColor == MonkInkDark, onClick = { inkColor = MonkInkDark }, label = { Text("Ink") })
                    FilterChip(selected = inkColor == Color(0xFF1D4E89), onClick = { inkColor = Color(0xFF1D4E89) }, label = { Text("Blue") })
                    FilterChip(selected = inkColor == MonkOrangePrimary, onClick = { inkColor = MonkOrangePrimary }, label = { Text("Saffron") })
                }
                SignatureDrawPad(inkColor = inkColor) { bmp ->
                    onInsertSignature(bmp)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            MonkGlassButton(
                onClick = onDismiss,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Close")
            }
        }
    )
}
