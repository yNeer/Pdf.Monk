package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalMonkGlass
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Editable PDF paragraph model, ported from PdfCraft for Android (`Edit.kt`).
 * Coordinates in [bounds] are normalized `0f..1f` relative to the displayed page container.
 */
data class PdfEditParagraph(
    val pageIndex: Int,
    val id: Int,
    val text: String,
    val bounds: Rect,
    val fontFamilyKey: String = "helvetica", // "helvetica" | "times" | "courier"
    val fontSizeSp: Float = 14f,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val colorHex: String = "#000000",
    val align: String = "left" // "left" | "center" | "right" | "justify"
)

/**
 * Editable image box model, ported from PdfCraft for Android (`Edit.kt`).
 * Coordinates in [bounds] are normalized `0f..1f` relative to the displayed page container.
 */
data class PdfEditImage(
    val pageIndex: Int,
    val id: Int,
    val bounds: Rect,
    val rotationQuarterTurns: Int = 0
)

/** What Edit PDF mode is currently doing. */
enum class PdfEditMode { Select, AddText, AddImage }

private val EditSelectionBlue = Color(0xFF448AFF)
private val EditBarMinHeight = 64.dp

private val PdfEditColorSwatches = listOf(
    "#ff0000" to "Red",
    "#ffff00" to "Yellow",
    "#0000ff" to "Blue",
    "#00ff00" to "Light green",
    "#9900ff" to "Purple",
    "#00ffff" to "Cyan",
    "#009900" to "Green",
    "#ffffff" to "White",
    "#000000" to "Black"
)

private enum class PdfFormatPanel { None, Size, Font, Color, Align, List }

/**
 * Edit PDF bottom toolbar ported from PdfCraft (`EditToolbar`):
 * - Nothing selected: Organize Pages | Add Text | Add Image
 * - Paragraph selected: Bold, Italic, Underline, Size slider, Font face, Color swatch, Align, List
 */
@Composable
fun PdfEditToolbar(
    editMode: PdfEditMode,
    selectedParagraph: PdfEditParagraph?,
    onChangeMode: (PdfEditMode) -> Unit,
    onOpenOrganize: () -> Unit,
    onUpdateParagraph: (PdfEditParagraph) -> Unit,
    modifier: Modifier = Modifier
) {
    if (selectedParagraph != null) {
        PdfEditFormatBar(
            paragraph = selectedParagraph,
            onUpdate = onUpdateParagraph,
            modifier = modifier
        )
    } else {
        PdfEditToolsBar(
            editMode = editMode,
            onChangeMode = onChangeMode,
            onOpenOrganize = onOpenOrganize,
            modifier = modifier
        )
    }
}

@Composable
private fun PdfEditToolsBar(
    editMode: PdfEditMode,
    onChangeMode: (PdfEditMode) -> Unit,
    onOpenOrganize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    Column(modifier = modifier.fillMaxWidth().background(glass.navIslandSurface)) {
        HorizontalDivider(thickness = 0.7.dp, color = glass.glassBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = EditBarMinHeight)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PdfEditBarItem(
                icon = Icons.Rounded.GridView,
                label = "Organize",
                selected = false,
                width = 96.dp,
                onClick = onOpenOrganize
            )
            Box(
                Modifier
                    .padding(horizontal = 10.dp)
                    .width(1.dp)
                    .height(30.dp)
                    .background(glass.glassBorder)
            )
            PdfEditBarItem(
                icon = Icons.Rounded.TextFields,
                label = "Add text",
                selected = editMode == PdfEditMode.AddText,
                width = 76.dp,
                onClick = {
                    onChangeMode(if (editMode == PdfEditMode.AddText) PdfEditMode.Select else PdfEditMode.AddText)
                }
            )
            PdfEditBarItem(
                icon = Icons.Rounded.AddPhotoAlternate,
                label = "Add image",
                selected = editMode == PdfEditMode.AddImage,
                width = 86.dp,
                onClick = {
                    onChangeMode(if (editMode == PdfEditMode.AddImage) PdfEditMode.Select else PdfEditMode.AddImage)
                }
            )
        }
    }
}

@Composable
private fun PdfEditBarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    width: Dp,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val fg = if (selected) accent else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .width(width)
            .heightIn(min = EditBarMinHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(5.dp))
        Text(label, color = fg, fontSize = 12.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun PdfEditFormatBar(
    paragraph: PdfEditParagraph,
    onUpdate: (PdfEditParagraph) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    val accent = MaterialTheme.colorScheme.primary
    var panel by remember(paragraph.pageIndex, paragraph.id) { mutableStateOf(PdfFormatPanel.None) }
    fun toggle(target: PdfFormatPanel) {
        panel = if (panel == target) PdfFormatPanel.None else target
    }

    Column(modifier = modifier.fillMaxWidth().background(glass.navIslandSurface)) {
        HorizontalDivider(thickness = 0.7.dp, color = glass.glassBorder)
        when (panel) {
            PdfFormatPanel.Size -> PdfEditSizePanel(paragraph.fontSizeSp) {
                onUpdate(paragraph.copy(fontSizeSp = it))
            }
            PdfFormatPanel.Font -> PdfEditFontPanel(paragraph.fontFamilyKey) {
                onUpdate(paragraph.copy(fontFamilyKey = it))
            }
            PdfFormatPanel.Color -> PdfEditColorPanel(paragraph.colorHex) {
                onUpdate(paragraph.copy(colorHex = it))
            }
            PdfFormatPanel.Align -> PdfEditAlignPanel(paragraph.align) {
                onUpdate(paragraph.copy(align = it))
            }
            PdfFormatPanel.List -> PdfEditListPanel(PdfListStyle.of(paragraph.text)) { style ->
                onUpdate(paragraph.copy(text = PdfListStyle.apply(paragraph.text, style)))
            }
            PdfFormatPanel.None -> Unit
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(EditBarMinHeight),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PdfFormatLetterButton("T", "Bold", paragraph.bold, weight = FontWeight.Black) {
                onUpdate(paragraph.copy(bold = !paragraph.bold))
            }
            PdfFormatLetterButton("T", "Italic", paragraph.italic, italic = true) {
                onUpdate(paragraph.copy(italic = !paragraph.italic))
            }
            PdfFormatLetterButton("T", "Underline", paragraph.underline, underline = true) {
                onUpdate(paragraph.copy(underline = !paragraph.underline))
            }
            PdfFormatLetterButton("tT", "Text size", panel == PdfFormatPanel.Size, small = true) {
                toggle(PdfFormatPanel.Size)
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clickable(role = Role.Button) { toggle(PdfFormatPanel.Font) }
                    .semantics { contentDescription = "Font" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Ag",
                    color = if (panel == PdfFormatPanel.Font) accent else MaterialTheme.colorScheme.onSurface,
                    fontSize = 19.sp,
                    fontFamily = FontFamily.Serif
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clickable(role = Role.Button) { toggle(PdfFormatPanel.Color) }
                    .semantics { contentDescription = "Color" },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(parsePdfHexColor(paragraph.colorHex), CircleShape)
                        .then(
                            if (panel == PdfFormatPanel.Color) {
                                Modifier.drawBehind {
                                    drawCircle(accent, size.minDimension / 2 + 3.dp.toPx(), style = Stroke(2.dp.toPx()))
                                }
                            } else Modifier
                        )
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clickable(role = Role.Button) { toggle(PdfFormatPanel.Align) }
                    .semantics { contentDescription = "Align text" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = pdfAlignIcon(paragraph.align),
                    contentDescription = null,
                    tint = if (panel == PdfFormatPanel.Align) accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clickable(role = Role.Button) { toggle(PdfFormatPanel.List) }
                    .semantics { contentDescription = "List style" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    contentDescription = null,
                    tint = if (panel == PdfFormatPanel.List) accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun PdfFormatLetterButton(
    letters: String,
    description: String,
    selected: Boolean,
    weight: FontWeight = FontWeight.SemiBold,
    italic: Boolean = false,
    underline: Boolean = false,
    small: Boolean = false,
    onClick: () -> Unit
) {
    val fg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .size(42.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letters,
            color = fg,
            fontSize = if (small) 18.sp else 23.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = weight,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = if (underline) TextDecoration.Underline else null
        )
    }
}

@Composable
private fun PdfEditSizePanel(currentPt: Float, onSize: (Float) -> Unit) {
    var size by remember(currentPt) { mutableFloatStateOf(currentPt.coerceIn(6f, 66f)) }
    val fg = MaterialTheme.colorScheme.onSurface
    Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp)) {
        Text(
            "Text size: ${size.roundToInt()} pt",
            color = fg,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text("A", color = fg.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp))
            Slider(
                value = size,
                onValueChange = { size = ((it / 2f).roundToInt() * 2f).coerceIn(6f, 66f) },
                onValueChangeFinished = { onSize(size) },
                valueRange = 6f..66f,
                steps = 29,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.weight(1f)
            )
            Text("A", color = fg.copy(alpha = 0.7f), fontSize = 22.sp, modifier = Modifier.padding(horizontal = 8.dp))
        }
    }
}

@Composable
private fun PdfEditFontPanel(current: String, onFont: (String) -> Unit) {
    val faces = listOf(
        "helvetica" to "Sans Serif (Helvetica)",
        "times" to "Serif (Times)",
        "courier" to "Monospace (Courier)"
    )
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 180.dp)
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        items(faces.size) { i ->
            val (key, label) = faces[i]
            val chosen = key == current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clickable { onFont(key) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f),
                    fontFamily = pdfFontFamilyFor(key)
                )
                if (chosen) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun PdfEditColorPanel(currentHex: String, onColor: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
        for ((hex, name) in PdfEditColorSwatches) {
            val col = parsePdfHexColor(hex)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .background(col)
                    .clickable { onColor(hex) }
                    .semantics { contentDescription = name },
                contentAlignment = Alignment.Center
            ) {
                if (currentHex.equals(hex, ignoreCase = true)) {
                    val lightBg = hex == "#ffffff" || hex == "#ffff00" || hex == "#00ffff" || hex == "#00ff00"
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (lightBg) Color.Black else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfEditListPanel(current: PdfListStyle, onPick: (PdfListStyle) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        for (style in PdfListStyle.entries) {
            Box(
                modifier = Modifier
                    .height(38.dp)
                    .widthIn(min = 38.dp)
                    .clickable { onPick(style) }
                    .padding(horizontal = 6.dp)
                    .semantics { contentDescription = style.contentDescription },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    style.label,
                    color = if (style == current) accent else MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = if (style == current) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun PdfEditAlignPanel(current: String, onAlign: (String) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        for (a in listOf("left", "center", "right", "justify")) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable { onAlign(a) }
                    .semantics { contentDescription = "Align $a" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    pdfAlignIcon(a),
                    contentDescription = null,
                    tint = if (a == current) accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * Interactive Edit & Select overlay rendered on top of a PDF page:
 * - Unselected paragraphs: dashed border outline (tap to select)
 * - Selected paragraph: solid `#448AFF` outline, 4 round corner resize handles, drag-to-move,
 *   and floating dark menu (`Edit text | Select all | Delete`)
 * - Inline editing: live `BasicTextField` overlaid in place
 * - Selected image: drag-to-move, bottom-right corner resize, and floating menu (`Rotate L/R | Delete`)
 */
@Composable
fun BoxScope.PdfCraftEditSelectOverlay(
    paragraphs: List<PdfEditParagraph>,
    selectedParagraphId: Int?,
    inlineEditingId: Int?,
    selectAllOnEdit: Boolean,
    selectedImage: PdfEditImage?,
    onSelectParagraph: (PdfEditParagraph?) -> Unit,
    onStartInlineEdit: (PdfEditParagraph, Boolean) -> Unit,
    onCommitParagraph: (PdfEditParagraph) -> Unit,
    onDeleteParagraph: (PdfEditParagraph) -> Unit,
    onUpdateImage: (PdfEditImage) -> Unit,
    onDeleteImage: (PdfEditImage) -> Unit,
    modifier: Modifier = Modifier
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val selectedPara = paragraphs.firstOrNull { it.id == selectedParagraphId }

    Box(modifier = modifier.fillMaxSize().onSizeChanged { boxSize = it }) {
        val w = boxSize.width.toFloat().coerceAtLeast(1f)
        val h = boxSize.height.toFloat().coerceAtLeast(1f)

        // Dashed outlines when nothing is selected
        if (selectedPara == null && selectedImage == null) {
            Canvas(Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 7f))
                paragraphs.forEach { para ->
                    val left = para.bounds.left * w
                    val top = para.bounds.top * h
                    val width = (para.bounds.right - para.bounds.left) * w
                    val height = (para.bounds.bottom - para.bounds.top) * h
                    drawRect(
                        color = EditSelectionBlue.copy(alpha = 0.6f),
                        topLeft = Offset(left - 3f, top - 3f),
                        size = Size(width + 6f, height + 6f),
                        style = Stroke(width = 1.dp.toPx(), pathEffect = dash)
                    )
                }
            }
            // Tap hit targets for each paragraph
            val density = LocalDensity.current
            with(density) {
                paragraphs.forEach { para ->
                    val left = (para.bounds.left * w).roundToInt()
                    val top = (para.bounds.top * h).roundToInt()
                    val pw = ((para.bounds.right - para.bounds.left) * w).coerceAtLeast(24f)
                    val ph = ((para.bounds.bottom - para.bounds.top) * h).coerceAtLeast(20f)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(left, top) }
                            .size(pw.toDp(), ph.toDp())
                            .clickable { onSelectParagraph(para) }
                    )
                }
            }
        }

        // Selected paragraph: blue box + handles + floating menu OR inline BasicTextField editor
        if (selectedPara != null) {
            if (inlineEditingId == selectedPara.id) {
                PdfInlineParagraphEditor(
                    para = selectedPara,
                    pageW = w,
                    pageH = h,
                    selectAll = selectAllOnEdit,
                    onCommit = onCommitParagraph
                )
            } else {
                PdfSelectedParagraphBox(
                    para = selectedPara,
                    pageW = w,
                    pageH = h,
                    onMove = { dxNorm, dyNorm ->
                        val b = selectedPara.bounds
                        val moved = Rect(
                            (b.left + dxNorm).coerceIn(0f, 1f - b.width),
                            (b.top + dyNorm).coerceIn(0f, 1f - b.height),
                            (b.right + dxNorm).coerceIn(b.width, 1f),
                            (b.bottom + dyNorm).coerceIn(b.height, 1f)
                        )
                        onCommitParagraph(selectedPara.copy(bounds = moved))
                    },
                    onResizeWidth = { dwNorm, shiftLeft ->
                        val b = selectedPara.bounds
                        val newLeft = if (shiftLeft) (b.left + dwNorm).coerceIn(0f, b.right - 0.08f) else b.left
                        val newRight = if (!shiftLeft) (b.right + dwNorm).coerceIn(b.left + 0.08f, 1f) else b.right
                        onCommitParagraph(selectedPara.copy(bounds = Rect(newLeft, b.top, newRight, b.bottom)))
                    },
                    onEditText = { onStartInlineEdit(selectedPara, false) },
                    onSelectAll = { onStartInlineEdit(selectedPara, true) },
                    onDelete = { onDeleteParagraph(selectedPara) }
                )
            }
        }

        // Selected image: blue box + move + bottom-right resize + rotate/delete menu
        selectedImage?.let { img ->
            PdfSelectedImageBox(
                img = img,
                pageW = w,
                pageH = h,
                onUpdate = onUpdateImage,
                onDelete = { onDeleteImage(img) }
            )
        }
    }
}

@Composable
private fun BoxScope.PdfSelectedParagraphBox(
    para: PdfEditParagraph,
    pageW: Float,
    pageH: Float,
    onMove: (Float, Float) -> Unit,
    onResizeWidth: (Float, Boolean) -> Unit,
    onEditText: () -> Unit,
    onSelectAll: () -> Unit,
    onDelete: () -> Unit
) {
    val density = LocalDensity.current
    val pad = with(density) { 3.dp.toPx() }
    val a0 = Offset(para.bounds.left * pageW - pad, para.bounds.top * pageH - pad)
    val b0 = Offset(para.bounds.right * pageW + pad, para.bounds.bottom * pageH + pad)
    var move by remember(para) { mutableStateOf(Offset.Zero) }
    var grow by remember(para) { mutableFloatStateOf(0f) }
    var growLeft by remember(para) { mutableStateOf(false) }

    val a = Offset(a0.x + move.x + if (growLeft) grow else 0f, a0.y + move.y)
    val b = Offset(b0.x + move.x + if (growLeft) 0f else grow, b0.y + move.y)

    Canvas(Modifier.fillMaxSize()) {
        drawRect(EditSelectionBlue, topLeft = a, size = Size(b.x - a.x, b.y - a.y), style = Stroke(2.dp.toPx()))
        for (h in listOf(a, Offset(b.x, a.y), b, Offset(a.x, b.y))) {
            drawCircle(Color.White, 7.dp.toPx(), h)
            drawCircle(EditSelectionBlue, 7.dp.toPx(), h, style = Stroke(2.dp.toPx()))
        }
    }

    with(density) {
        // Drag body to move; tap to edit inline
        Box(
            modifier = Modifier
                .offset { IntOffset(a.x.roundToInt(), a.y.roundToInt()) }
                .size((b.x - a.x).coerceAtLeast(24f).toDp(), (b.y - a.y).coerceAtLeast(24f).toDp())
                .pointerInput(para) { detectTapGestures { onEditText() } }
                .pointerInput(para) {
                    detectDragGestures(
                        onDragEnd = {
                            val m = move
                            move = Offset.Zero
                            if (m.getDistance() > 2f) onMove(m.x / pageW, m.y / pageH)
                        },
                        onDragCancel = { move = Offset.Zero }
                    ) { change, d ->
                        change.consume()
                        move += d
                    }
                }
        )
        // Four corner resize handles
        for ((corner, left) in listOf(a to true, Offset(b.x, a.y) to false, b to false, Offset(a.x, b.y) to true)) {
            Box(
                modifier = Modifier
                    .offset { IntOffset((corner.x - 22.dp.toPx()).roundToInt(), (corner.y - 22.dp.toPx()).roundToInt()) }
                    .size(44.dp)
                    .pointerInput(para, left) {
                        detectDragGestures(
                            onDragStart = { growLeft = left },
                            onDragEnd = {
                                val g = grow
                                grow = 0f
                                if (abs(g) > 2f) onResizeWidth(g / pageW, left)
                            },
                            onDragCancel = { grow = 0f }
                        ) { change, d ->
                            change.consume()
                            grow += d.x
                        }
                    }
            )
        }
    }

    if (move == Offset.Zero && grow == 0f) {
        PdfEditFloatingMenu(a, b) {
            PdfEditMenuText("Edit text", onEditText)
            PdfEditMenuSplit()
            PdfEditMenuText("Select all", onSelectAll)
            PdfEditMenuSplit()
            PdfEditMenuText("Delete", onDelete)
        }
    }
}

@Composable
private fun BoxScope.PdfInlineParagraphEditor(
    para: PdfEditParagraph,
    pageW: Float,
    pageH: Float,
    selectAll: Boolean,
    onCommit: (PdfEditParagraph) -> Unit
) {
    val density = LocalDensity.current
    val focus = remember { FocusRequester() }
    var value by remember(para.id, selectAll) {
        mutableStateOf(
            TextFieldValue(
                text = para.text,
                selection = if (selectAll) TextRange(0, para.text.length) else TextRange(para.text.length)
            )
        )
    }
    LaunchedEffect(para.id) { runCatching { focus.requestFocus() } }
    LaunchedEffect(value.text) {
        if (value.text != para.text) onCommit(para.copy(text = value.text))
    }

    val left = para.bounds.left * pageW
    val top = para.bounds.top * pageH
    val width = ((para.bounds.right - para.bounds.left) * pageW).coerceAtLeast(80f)
    val height = ((para.bounds.bottom - para.bounds.top) * pageH).coerceAtLeast(36f)

    with(density) {
        Box(
            modifier = Modifier
                .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                .width(width.toDp())
                .heightIn(min = height.toDp())
                .background(Color.White.copy(alpha = 0.96f))
                .drawBehind { drawRect(EditSelectionBlue, size = size, style = Stroke(2.dp.toPx())) }
                .padding(4.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = { value = it },
                textStyle = TextStyle(
                    color = parsePdfHexColor(para.colorHex),
                    fontSize = para.fontSizeSp.sp,
                    lineHeight = (para.fontSizeSp * 1.25f).sp,
                    fontFamily = pdfFontFamilyFor(para.fontFamilyKey),
                    fontWeight = if (para.bold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (para.italic) FontStyle.Italic else FontStyle.Normal,
                    textDecoration = if (para.underline) TextDecoration.Underline else null,
                    textAlign = when (para.align) {
                        "center" -> TextAlign.Center
                        "right" -> TextAlign.End
                        "justify" -> TextAlign.Justify
                        else -> TextAlign.Start
                    }
                ),
                cursorBrush = SolidColor(EditSelectionBlue),
                modifier = Modifier.fillMaxWidth().focusRequester(focus)
            )
        }
    }
}

@Composable
private fun BoxScope.PdfSelectedImageBox(
    img: PdfEditImage,
    pageW: Float,
    pageH: Float,
    onUpdate: (PdfEditImage) -> Unit,
    onDelete: () -> Unit
) {
    val density = LocalDensity.current
    val a0 = Offset(img.bounds.left * pageW, img.bounds.top * pageH)
    val b0 = Offset(img.bounds.right * pageW, img.bounds.bottom * pageH)
    var move by remember(img) { mutableStateOf(Offset.Zero) }
    var scale by remember(img) { mutableFloatStateOf(1f) }
    val w0 = (b0.x - a0.x).coerceAtLeast(16f)
    val h0 = (b0.y - a0.y).coerceAtLeast(16f)
    val a = a0 + move
    val b = Offset(a.x + w0 * scale, a.y + h0 * scale)

    Canvas(Modifier.fillMaxSize()) {
        drawRect(EditSelectionBlue, topLeft = a, size = Size(b.x - a.x, b.y - a.y), style = Stroke(2.dp.toPx()))
        for (h in listOf(a, Offset(b.x, a.y), b, Offset(a.x, b.y))) {
            drawCircle(Color.White, 7.dp.toPx(), h)
            drawCircle(EditSelectionBlue, 7.dp.toPx(), h, style = Stroke(2.dp.toPx()))
        }
    }

    with(density) {
        Box(
            modifier = Modifier
                .offset { IntOffset(a.x.roundToInt(), a.y.roundToInt()) }
                .size((b.x - a.x).toDp(), (b.y - a.y).toDp())
                .pointerInput(img) {
                    detectDragGestures(
                        onDragEnd = {
                            val m = move
                            move = Offset.Zero
                            if (m.getDistance() > 2f) {
                                val dx = m.x / pageW
                                val dy = m.y / pageH
                                onUpdate(
                                    img.copy(
                                        bounds = Rect(
                                            (img.bounds.left + dx).coerceIn(0f, 1f - img.bounds.width),
                                            (img.bounds.top + dy).coerceIn(0f, 1f - img.bounds.height),
                                            (img.bounds.right + dx).coerceIn(img.bounds.width, 1f),
                                            (img.bounds.bottom + dy).coerceIn(img.bounds.height, 1f)
                                        )
                                    )
                                )
                            }
                        },
                        onDragCancel = { move = Offset.Zero }
                    ) { change, d ->
                        change.consume()
                        move += d
                    }
                }
        )
        Box(
            modifier = Modifier
                .offset { IntOffset((b.x - 22.dp.toPx()).roundToInt(), (b.y - 22.dp.toPx()).roundToInt()) }
                .size(44.dp)
                .pointerInput(img) {
                    detectDragGestures(
                        onDragEnd = {
                            val s = scale
                            scale = 1f
                            if (abs(s - 1f) > 0.02f) {
                                val nw = (img.bounds.width * s).coerceIn(0.05f, 1f - img.bounds.left)
                                val nh = (img.bounds.height * s).coerceIn(0.05f, 1f - img.bounds.top)
                                onUpdate(img.copy(bounds = Rect(img.bounds.left, img.bounds.top, img.bounds.left + nw, img.bounds.top + nh)))
                            }
                        },
                        onDragCancel = { scale = 1f }
                    ) { change, d ->
                        change.consume()
                        scale = ((w0 * scale + d.x) / w0).coerceIn(0.15f, 6f)
                    }
                }
        )
    }

    if (move == Offset.Zero && scale == 1f) {
        PdfEditFloatingMenu(a, b) {
            PdfEditMenuIconButton(Icons.AutoMirrored.Rounded.RotateLeft, "Turn left") {
                onUpdate(img.copy(rotationQuarterTurns = (img.rotationQuarterTurns + 3) % 4))
            }
            PdfEditMenuIconButton(Icons.AutoMirrored.Rounded.RotateRight, "Turn right") {
                onUpdate(img.copy(rotationQuarterTurns = (img.rotationQuarterTurns + 1) % 4))
            }
            PdfEditMenuIconButton(Icons.Rounded.DeleteOutline, "Delete image", onDelete)
        }
    }
}

@Composable
private fun BoxScope.PdfEditFloatingMenu(a: Offset, b: Offset, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    var menu by remember { mutableStateOf(IntSize.Zero) }
    val gap = with(density) { 12.dp.toPx() }
    val x = ((a.x + b.x) / 2f - menu.width / 2f).coerceAtLeast(with(density) { 8.dp.toPx() })
    val above = a.y - gap - menu.height
    val y = if (above > with(density) { 8.dp.toPx() }) above else b.y + gap
    Row(
        modifier = Modifier
            .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
            .onSizeChanged { menu = it }
            .shadow(6.dp, RoundedCornerShape(8.dp))
            .background(Color(0xFF303030), RoundedCornerShape(8.dp))
            .height(46.dp),
        verticalAlignment = Alignment.CenterVertically
    ) { content() }
}

@Composable
private fun PdfEditMenuText(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(46.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PdfEditMenuIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PdfEditMenuSplit() {
    Box(Modifier.width(1.dp).height(46.dp).background(Color(0xFF4B4B4B)))
}

private fun pdfAlignIcon(align: String): ImageVector = when (align) {
    "center" -> Icons.Rounded.FormatAlignCenter
    "right" -> Icons.AutoMirrored.Rounded.FormatAlignRight
    "justify" -> Icons.Rounded.FormatAlignJustify
    else -> Icons.AutoMirrored.Rounded.FormatAlignLeft
}

private fun pdfFontFamilyFor(key: String): FontFamily = when (key.lowercase()) {
    "times", "serif" -> FontFamily.Serif
    "courier", "mono" -> FontFamily.Monospace
    else -> FontFamily.SansSerif
}

private fun parsePdfHexColor(hex: String): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.Black)
}
