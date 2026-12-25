package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.pdf.FillSignElementKind
import com.example.pdf.FillSignPlacedElement
import com.example.pdf.PdfFormWidget
import com.example.pdf.PdfFormWidgetKind
import com.example.pdf.SignaturesStore
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.theme.LocalMonkGlass
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

val FillSignInkPalette = listOf(
    Color(0xFF121620), // Ink Black
    Color(0xFF0A4FD9), // Form Blue
    Color(0xFFD92B2B), // Stamp Red
    Color(0xFFF95B0E), // Monk Saffron
    Color(0xFF1F7A3E)  // Emerald
)

private val FieldTintFill = Color(0x403D6BEB)
private val FieldTintBorder = Color(0xA62B5CE6)
private val ActiveFieldBorder = Color(0xFFE04900)

/**
 * Interactive PdfCraft-style AcroForm tint and tap-to-fill overlay rendered on each PDF page.
 * Shows every fillable field tinted translucent blue (like Adobe & pdfcraft-android) and renders
 * live edited values, checkboxes, radios, dropdown picks, and placed signatures right inside boxes.
 */
@Composable
fun PageFormWidgetsOverlay(
    pageIndex: Int,
    widgets: List<PdfFormWidget>,
    textValues: Map<String, String>,
    checkValues: Map<String, Boolean>,
    radioValues: Map<String, String>,
    choiceValues: Map<String, String>,
    signatureImages: Map<String, Bitmap>,
    activeWidgetId: String?,
    interactive: Boolean,
    onTapWidget: (PdfFormWidget) -> Unit,
    modifier: Modifier = Modifier
) {
    val pageWidgets = remember(widgets, pageIndex) {
        widgets.filter { it.pageIndex == pageIndex && !it.isReadOnly }
    }
    if (pageWidgets.isEmpty()) return

    BoxWithConstraints(modifier = modifier) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current

        for (w in pageWidgets) {
            val leftPx = (w.normLeft * wPx).coerceIn(0f, wPx)
            val topPx = (w.normTop * hPx).coerceIn(0f, hPx)
            val boxWPx = ((w.normRight - w.normLeft) * wPx).coerceAtLeast(with(density) { 18.dp.toPx() }).coerceAtMost(wPx - leftPx)
            val boxHPx = ((w.normBottom - w.normTop) * hPx).coerceAtLeast(with(density) { 16.dp.toPx() }).coerceAtMost(hPx - topPx)
            val isActive = w.id == activeWidgetId
            val hasSig = w.kind == PdfFormWidgetKind.SIGNATURE && (w.isSigned || signatureImages.containsKey(w.fieldName))

            // Do not cover a signed signature field with blue tint
            val showBlueTint = !(w.kind == PdfFormWidgetKind.SIGNATURE && hasSig)
            val currentText = textValues[w.fieldName] ?: w.value
            val currentChoice = choiceValues[w.fieldName] ?: w.value
            val currentChecked = checkValues[w.fieldName] ?: w.isChecked
            val currentRadioSelected = (radioValues[w.fieldName]?.let { it == w.radioExportValue }) ?: w.isChecked

            Box(
                modifier = Modifier
                    .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                    .size(
                        width = with(density) { boxWPx.toDp() },
                        height = with(density) { boxHPx.toDp() }
                    )
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        when {
                            isActive -> Color.White.copy(alpha = 0.96f)
                            w.kind == PdfFormWidgetKind.TEXT && textValues.containsKey(w.fieldName) && textValues[w.fieldName] != w.value -> Color.White.copy(alpha = 0.9f)
                            showBlueTint -> FieldTintFill
                            else -> Color.Transparent
                        }
                    )
                    .border(
                        width = if (isActive) 1.8.dp else 0.9.dp,
                        color = if (isActive) ActiveFieldBorder else if (showBlueTint) FieldTintBorder else Color.Transparent,
                        shape = RoundedCornerShape(2.dp)
                    )
                    .then(
                        if (interactive) Modifier.clickable { onTapWidget(w) }
                        else Modifier
                    )
                    .testTag("form_widget_${w.id}"),
                contentAlignment = Alignment.CenterStart
            ) {
                when (w.kind) {
                    PdfFormWidgetKind.TEXT -> {
                        val edited = textValues.containsKey(w.fieldName) && textValues[w.fieldName] != w.value
                        if (edited && currentText.isNotEmpty()) {
                            val display = if (w.isPassword) "•".repeat(currentText.length) else currentText
                            val fontSp = with(density) { (boxHPx * (if (w.isMultiline) 0.25f else 0.56f)).coerceIn(9f, 22f).toSp() }
                            Text(
                                text = display,
                                color = Color(0xFF101318),
                                fontSize = fontSp,
                                maxLines = if (w.isMultiline) 6 else 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 3.dp)
                            )
                        }
                    }
                    PdfFormWidgetKind.COMBO, PdfFormWidgetKind.LIST -> {
                        val edited = choiceValues.containsKey(w.fieldName) && choiceValues[w.fieldName] != w.value
                        if (edited && currentChoice.isNotEmpty()) {
                            val label = w.options.firstOrNull { it.exportValue == currentChoice }?.displayLabel ?: currentChoice
                            val fontSp = with(density) { (boxHPx * 0.54f).coerceIn(9f, 20f).toSp() }
                            Text(
                                text = label,
                                color = Color(0xFF101318),
                                fontSize = fontSp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 3.dp)
                            )
                        }
                    }
                    PdfFormWidgetKind.CHECKBOX -> {
                        val edited = checkValues.containsKey(w.fieldName)
                        if (edited) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (currentChecked) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Checked",
                                        tint = Color(0xFF101318),
                                        modifier = Modifier.fillMaxSize(0.86f)
                                    )
                                }
                            }
                        }
                    }
                    PdfFormWidgetKind.RADIO -> {
                        val edited = radioValues.containsKey(w.fieldName)
                        if (edited) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (currentRadioSelected) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize(0.55f)
                                            .clip(CircleShape)
                                            .background(Color(0xFF101318))
                                    )
                                }
                            }
                        }
                    }
                    PdfFormWidgetKind.SIGNATURE -> {
                        val sigBmp = signatureImages[w.fieldName]
                        if (sigBmp != null) {
                            Image(
                                bitmap = sigBmp.asImageBitmap(),
                                contentDescription = "Signature",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(2.dp)
                            )
                        } else if (!w.isSigned) {
                            Text(
                                text = "Tap to sign",
                                color = Color(0xFF1A42B8),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.align(Alignment.Center).padding(horizontal = 2.dp)
                            )
                        }
                    }
                    PdfFormWidgetKind.BUTTON -> Unit
                }
            }
        }
    }
}

/**
 * Renders placed Fill & Sign elements on a page with live 60fps drag-to-move, draggable corner
 * resize handle, double-tap text editing, and proper hit-routing to underlying AcroForm widgets.
 */
@Composable
fun PageFillSignElementsOverlay(
    pageIndex: Int,
    active: Boolean,
    selectedTool: FillSignElementKind,
    elements: List<FillSignPlacedElement>,
    formWidgetsOnPage: List<PdfFormWidget> = emptyList(),
    selectedElementId: Long?,
    onTapFormWidget: (PdfFormWidget) -> Unit = {},
    onTapPlace: (normX: Float, normY: Float) -> Unit,
    onSelectElement: (Long?) -> Unit,
    onEditElement: (FillSignPlacedElement) -> Unit = {},
    onMoveElementBy: (id: Long, deltaNormX: Float, deltaNormY: Float) -> Unit,
    onResizeElement: (id: Long, newScale: Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val pageElements = elements.filter { it.pageIndex == pageIndex }
    val latestWidgets by rememberUpdatedState(formWidgetsOnPage)
    val latestSelectedId by rememberUpdatedState(selectedElementId)
    val latestOnTapWidget by rememberUpdatedState(onTapFormWidget)
    val latestOnTapPlace by rememberUpdatedState(onTapPlace)
    val latestOnSelect by rememberUpdatedState(onSelectElement)
    val latestOnEdit by rememberUpdatedState(onEditElement)
    val latestOnMoveBy by rememberUpdatedState(onMoveElementBy)
    val latestOnResize by rememberUpdatedState(onResizeElement)

    BoxWithConstraints(
        modifier = modifier.then(
            if (active) {
                Modifier.pointerInput(pageIndex, selectedTool) {
                    detectTapGestures { offset ->
                        val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.01f, 0.99f)
                        val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0.01f, 0.99f)

                        // Always give underlying AcroForm widgets priority so users can tap blue fields
                        val hitWidget = latestWidgets.firstOrNull { w ->
                            !w.isReadOnly &&
                                nx in (w.normLeft - 0.012f)..(w.normRight + 0.012f) &&
                                ny in (w.normTop - 0.012f)..(w.normBottom + 0.012f)
                        }
                        if (hitWidget != null) {
                            latestOnSelect(null)
                            latestOnTapWidget(hitWidget)
                            return@detectTapGestures
                        }

                        if (latestSelectedId != null) {
                            latestOnSelect(null)
                        } else {
                            latestOnTapPlace(nx.coerceIn(0.03f, 0.97f), ny.coerceIn(0.03f, 0.97f))
                        }
                    }
                }
            } else {
                Modifier
            }
        )
    ) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current
        val handlePx = with(density) { 26.dp.toPx() }

        for (elem in pageElements) {
            androidx.compose.runtime.key(elem.id) {
                val currentElem by rememberUpdatedState(elem)
                val isSelected = elem.id == selectedElementId
                val cx = elem.normX * wPx
                val cy = elem.normY * hPx
                val sc = elem.scale.coerceIn(0.45f, 3.2f)

                val estW = with(density) {
                    when (elem.kind) {
                        FillSignElementKind.SIGNATURE -> (wPx * 0.32f * sc).coerceIn(72.dp.toPx(), wPx * 0.85f)
                        FillSignElementKind.INITIALS -> (wPx * 0.18f * sc).coerceIn(52.dp.toPx(), wPx * 0.56f)
                        FillSignElementKind.TEXT, FillSignElementKind.DATE -> {
                            val charW = (elem.text.length.coerceAtLeast(5) * 9.0f * sc).dp.toPx()
                            charW.coerceIn(88.dp.toPx(), wPx * 0.90f)
                        }
                        FillSignElementKind.BOX -> (112f * sc).dp.toPx().coerceIn(48.dp.toPx(), wPx * 0.85f)
                        FillSignElementKind.LINE -> (148f * sc).dp.toPx().coerceIn(52.dp.toPx(), wPx * 0.92f)
                        FillSignElementKind.CHECK, FillSignElementKind.CROSS, FillSignElementKind.DOT -> (36f * sc).dp.toPx().coerceIn(28.dp.toPx(), 110.dp.toPx())
                    }
                }
                val estH = with(density) {
                    when (elem.kind) {
                        FillSignElementKind.SIGNATURE -> (estW * 0.36f).coerceAtLeast(36.dp.toPx())
                        FillSignElementKind.INITIALS -> (estW * 0.48f).coerceAtLeast(32.dp.toPx())
                        FillSignElementKind.TEXT, FillSignElementKind.DATE -> {
                            val lines = ((elem.text.length.coerceAtLeast(1) / 22) + 1).coerceIn(1, 3)
                            (lines * 24f * sc + 16f).dp.toPx().coerceIn(40.dp.toPx(), 160.dp.toPx())
                        }
                        FillSignElementKind.BOX -> (44f * sc).dp.toPx().coerceIn(28.dp.toPx(), hPx * 0.42f)
                        FillSignElementKind.LINE -> (28f * sc).dp.toPx().coerceIn(24.dp.toPx(), 64.dp.toPx())
                        FillSignElementKind.CHECK, FillSignElementKind.CROSS, FillSignElementKind.DOT -> (36f * sc).dp.toPx().coerceIn(28.dp.toPx(), 110.dp.toPx())
                    }
                }

                val boxLeft = (cx - estW / 2f).coerceIn(0f, (wPx - estW).coerceAtLeast(0f))
                val boxTop = (cy - estH / 2f).coerceIn(0f, (hPx - estH).coerceAtLeast(0f))

                Box(
                    modifier = Modifier
                        .offset { IntOffset(boxLeft.roundToInt(), boxTop.roundToInt()) }
                        .size(with(density) { estW.toDp() }, with(density) { estH.toDp() })
                        .graphicsLayer { rotationZ = elem.rotationDegrees }
                        .then(
                            if (isSelected) Modifier
                                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                            else Modifier
                        )
                        .then(
                            if (active) {
                                Modifier
                                    .pointerInput(elem.id) {
                                        detectTapGestures(
                                            onTap = { latestOnSelect(currentElem.id) },
                                            onDoubleTap = {
                                                latestOnSelect(currentElem.id)
                                                if (currentElem.kind == FillSignElementKind.TEXT || currentElem.kind == FillSignElementKind.DATE) {
                                                    latestOnEdit(currentElem)
                                                }
                                            }
                                        )
                                    }
                                    .pointerInput(elem.id, wPx, hPx) {
                                        detectDragGestures(
                                            onDragStart = { latestOnSelect(currentElem.id) },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                latestOnMoveBy(
                                                    currentElem.id,
                                                    dragAmount.x / wPx,
                                                    dragAmount.y / hPx
                                                )
                                            }
                                        )
                                    }
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val inkColor = Color(elem.colorArgb)
                    when (elem.kind) {
                        FillSignElementKind.TEXT, FillSignElementKind.DATE -> {
                            Text(
                                text = elem.text.ifBlank { "Tap to edit" },
                                color = if (elem.text.isBlank()) inkColor.copy(alpha = 0.45f) else inkColor,
                                fontSize = (13.5f * sc).coerceIn(10f, 38f).sp,
                                lineHeight = (17f * sc).coerceIn(13f, 44f).sp,
                                fontWeight = if (elem.kind == FillSignElementKind.DATE) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        FillSignElementKind.CHECK -> {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Checkmark",
                                tint = inkColor,
                                modifier = Modifier.fillMaxSize(0.86f)
                            )
                        }
                        FillSignElementKind.CROSS -> {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Cross",
                                tint = inkColor,
                                modifier = Modifier.fillMaxSize(0.86f)
                            )
                        }
                        FillSignElementKind.DOT -> {
                            Box(
                                modifier = Modifier
                                    .size((13f * sc).coerceIn(6f, 38f).dp)
                                    .clip(CircleShape)
                                    .background(inkColor)
                            )
                        }
                        FillSignElementKind.BOX -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize(0.90f)
                                    .border((1.7f * sc.coerceAtMost(2.2f)).dp, inkColor, RoundedCornerShape(3.dp))
                            )
                        }
                        FillSignElementKind.LINE -> {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawLine(
                                    color = inkColor,
                                    start = Offset(4f, size.height / 2f),
                                    end = Offset(size.width - 4f, size.height / 2f),
                                    strokeWidth = (1.8f * sc.coerceAtMost(2.2f)).dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        FillSignElementKind.SIGNATURE, FillSignElementKind.INITIALS -> {
                            val bmp = remember(elem.imageFilePath) {
                                elem.imageFilePath?.let { path ->
                                    File(path).takeIf { it.isFile }?.let { BitmapFactory.decodeFile(it.absolutePath) }
                                }
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = elem.kind.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // Draggable bottom-right corner resize handle when selected
                if (active && isSelected) {
                    val handleX = (boxLeft + estW - handlePx / 2f).coerceIn(0f, (wPx - handlePx).coerceAtLeast(0f))
                    val handleY = (boxTop + estH - handlePx / 2f).coerceIn(0f, (hPx - handlePx).coerceAtLeast(0f))
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(handleX.roundToInt(), handleY.roundToInt()) }
                            .size(26.dp)
                            .shadow(4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, Color.White, CircleShape)
                            .pointerInput(elem.id) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val delta = (dragAmount.x + dragAmount.y) / 140f
                                    val nextScale = (currentElem.scale + delta).coerceIn(0.45f, 3.2f)
                                    latestOnResize(currentElem.id, nextScale)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "Drag to resize",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Top bar for Fill & Sign / Interactive Form Filling mode, modeled on pdfcraft-android.
 */
@Composable
fun FillSignTopBar(
    hasChanges: Boolean,
    hasFormWidgets: Boolean,
    saving: Boolean,
    onDone: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    onResetForm: () -> Unit,
    onSave: (saveAsCopy: Boolean, flattenForm: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    var saveMenuOpen by remember { mutableStateOf(false) }

    Surface(
        color = glass.navIslandSurface.copy(alpha = 0.97f),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDone, modifier = Modifier.testTag("fill_sign_done_button")) {
                    Icon(Icons.Rounded.Check, contentDescription = "Done", tint = MaterialTheme.colorScheme.primary)
                }
                Text(
                    text = "Fill & Sign",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                }
                IconButton(onClick = onRedo, enabled = canRedo) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                }
                Box {
                    MonkPrimaryButton(
                        onClick = { saveMenuOpen = true },
                        enabled = hasChanges && !saving,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("fill_sign_save_button")
                    ) {
                        if (saving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save")
                        }
                    }
                    DropdownMenu(expanded = saveMenuOpen, onDismissRequest = { saveMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Save Copy (Keep Original)") },
                            onClick = { saveMenuOpen = false; onSave(true, false) }
                        )
                        DropdownMenuItem(
                            text = { Text("Save & Replace Original") },
                            onClick = { saveMenuOpen = false; onSave(false, false) }
                        )
                        if (hasFormWidgets) {
                            DropdownMenuItem(
                                text = { Text("Save Flattened Copy (Read-Only)") },
                                onClick = { saveMenuOpen = false; onSave(true, true) }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Reset All Form Fields", color = MaterialTheme.colorScheme.error) },
                                onClick = { saveMenuOpen = false; onResetForm() }
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.7f), thickness = 0.8.dp)
        }
    }
}

/**
 * Floating editor bar for active AcroForm text field with Reset, Previous, Next buttons and
 * previously-entered suggestion chips — directly mirroring pdfcraft-android's FieldEditor + FieldTopBar.
 */
@Composable
fun ActiveFormFieldEditorBar(
    widget: PdfFormWidget,
    value: String,
    canPrev: Boolean,
    canNext: Boolean,
    suggestions: List<String>,
    onValueChange: (String) -> Unit,
    onReset: () -> Unit,
    onPrevField: () -> Unit,
    onNextField: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    val focusRequester = remember(widget.id) { FocusRequester() }
    LaunchedEffect(widget.id) {
        focusRequester.requestFocus()
    }

    Surface(
        color = glass.navIslandSurface.copy(alpha = 0.98f),
        shadowElevation = 12.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .border(1.dp, glass.glassBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .testTag("form_active_editor_bar")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Reset / Previous / Next header (matching pdfcraft-android FieldTopBar)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onReset, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                    Text("Reset", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = widget.tooltip.ifBlank { widget.fieldName },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onPrevField, enabled = canPrev, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous field")
                }
                IconButton(onClick = onNextField, enabled = canNext, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next field")
                }
                TextButton(onClick = onDone, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedTextField(
                value = value,
                onValueChange = { incoming ->
                    val capped = widget.maxLength?.let { incoming.take(it) } ?: incoming
                    onValueChange(capped)
                },
                placeholder = {
                    Text(
                        if (widget.maxLength != null) "Enter text (max ${widget.maxLength})" else "Enter value"
                    )
                },
                singleLine = !widget.isMultiline,
                maxLines = if (widget.isMultiline) 4 else 1,
                visualTransformation = if (widget.isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(imeAction = if (widget.isMultiline) ImeAction.Default else ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { if (canNext) onNextField() else onDone() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("form_active_text_input")
            )

            // Quick previous-entry suggestions (matching pdfcraft-android suggestionsFor)
            if (!widget.isPassword && suggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestions.forEach { sug ->
                        Surface(
                            onClick = { onValueChange(widget.maxLength?.let { sug.take(it) } ?: sug) },
                            shape = RoundedCornerShape(10.dp),
                            color = glass.glassSurfaceElevated,
                            modifier = Modifier.border(1.dp, glass.glassBorder, RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = sug,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bottom toolbar for Fill & Sign mode with all PdfCraft elements:
 * Text, Cross, Check, Dot, Box, Line, Date, and Sign/Initials + ink color selector.
 */
@Composable
fun FillSignBottomDock(
    visible: Boolean,
    selectedTool: FillSignElementKind,
    selectedInkColor: Color,
    selectedElement: FillSignPlacedElement?,
    formFieldCount: Int = 0,
    onSelectTool: (FillSignElementKind) -> Unit,
    onSelectInkColor: (Color) -> Unit,
    onOpenSignPanel: () -> Unit,
    onEditSelectedElement: () -> Unit = {},
    onDuplicateSelectedElement: () -> Unit = {},
    onScaleSelectedElement: (Float) -> Unit,
    onRotateSelectedElement: (Float) -> Unit = {},
    onRecolorSelectedElement: (Color) -> Unit,
    onDeleteSelectedElement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Element-specific floating menu when a placed Fill & Sign item is selected (drag/resize/rotate/edit/duplicate/color/delete)
            selectedElement?.let { elem ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = glass.navIslandSurface.copy(alpha = 0.98f),
                    shadowElevation = 8.dp,
                    modifier = Modifier.border(1.dp, glass.glassBorder, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = elem.kind.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        if (elem.kind == FillSignElementKind.TEXT || elem.kind == FillSignElementKind.DATE) {
                            IconButton(onClick = onEditSelectedElement, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit text", modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = { onScaleSelectedElement(1f / 1.18f) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Smaller", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onScaleSelectedElement(1.18f) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = "Bigger", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onRotateSelectedElement(-15f) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = "Rotate left 15 degrees", modifier = Modifier.size(18.dp))
                        }
                        val shownDeg = ((elem.rotationDegrees.roundToInt() % 360) + 360) % 360
                        Text(
                            text = "${shownDeg}°",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (shownDeg != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onRotateSelectedElement(0f) }
                                .padding(horizontal = 5.dp, vertical = 4.dp)
                        )
                        IconButton(onClick = { onRotateSelectedElement(15f) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate right 15 degrees", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDuplicateSelectedElement, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(17.dp))
                        }
                        if (elem.kind != FillSignElementKind.SIGNATURE && elem.kind != FillSignElementKind.INITIALS) {
                            FillSignInkPalette.forEach { col ->
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            width = if (elem.colorArgb == col.toArgb()) 2.dp else 1.dp,
                                            color = Color.White,
                                            shape = CircleShape
                                        )
                                        .clickable { onRecolorSelectedElement(col) }
                                )
                            }
                        }
                        IconButton(onClick = onDeleteSelectedElement, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete element",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Main Fill & Sign tool strip
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = glass.navIslandSurface.copy(alpha = 0.97f),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FillToolChip(Icons.Rounded.TextFields, "Text", selectedTool == FillSignElementKind.TEXT) {
                            onSelectTool(FillSignElementKind.TEXT)
                        }
                        FillToolChip(Icons.Rounded.Check, "Check", selectedTool == FillSignElementKind.CHECK) {
                            onSelectTool(FillSignElementKind.CHECK)
                        }
                        FillToolChip(Icons.Rounded.Close, "Cross", selectedTool == FillSignElementKind.CROSS) {
                            onSelectTool(FillSignElementKind.CROSS)
                        }
                        FillToolChip(Icons.Rounded.Circle, "Dot", selectedTool == FillSignElementKind.DOT) {
                            onSelectTool(FillSignElementKind.DOT)
                        }
                        FillToolChip(Icons.Rounded.CheckBoxOutlineBlank, "Box", selectedTool == FillSignElementKind.BOX) {
                            onSelectTool(FillSignElementKind.BOX)
                        }
                        FillToolChip(Icons.Rounded.HorizontalRule, "Line", selectedTool == FillSignElementKind.LINE) {
                            onSelectTool(FillSignElementKind.LINE)
                        }
                        FillToolChip(Icons.Rounded.CalendarToday, "Date", selectedTool == FillSignElementKind.DATE) {
                            onSelectTool(FillSignElementKind.DATE)
                        }
                        FillToolChip(
                            Icons.Rounded.Draw,
                            "Sign",
                            selectedTool == FillSignElementKind.SIGNATURE || selectedTool == FillSignElementKind.INITIALS
                        ) {
                            onOpenSignPanel()
                        }
                    }

                    // Ink Color row + helper hint
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FillSignInkPalette.forEach { col ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(
                                        width = if (selectedInkColor == col) 2.2.dp else 1.dp,
                                        color = if (selectedInkColor == col) MaterialTheme.colorScheme.primary else Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectInkColor(col) }
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = when {
                                selectedElement != null -> "Drag to move · Corner dot to resize"
                                formFieldCount > 0 -> "Tap blue field or place ${selectedTool.label.lowercase()}"
                                else -> "Tap page to place ${selectedTool.label.lowercase()}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FillToolChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val fg = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Dialog to pick an option for ComboBox / ListBox AcroForm widgets (mirroring pdfcraft-android Forms.kt).
 */
@Composable
fun FormChoicePickerDialog(
    widget: PdfFormWidget,
    currentValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(widget.tooltip.ifBlank { widget.fieldName }) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(widget.options) { opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onSelect(opt.exportValue)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentValue == opt.exportValue,
                            onClick = {
                                onSelect(opt.exportValue)
                                onDismiss()
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(opt.displayLabel.ifBlank { opt.exportValue }, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

/**
 * Dialog prompting text for Fill & Sign Text / Date placements.
 */
@Composable
fun FillSignTextPromptDialog(
    isDate: Boolean,
    initialText: String? = null,
    isEditing: Boolean = false,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultVal = remember(isDate, initialText) {
        initialText ?: if (isDate) SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) else ""
    }
    var value by remember(defaultVal) { mutableStateOf(defaultVal) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    isEditing && isDate -> "Edit Date Stamp"
                    isEditing -> "Edit Placed Text"
                    isDate -> "Insert Date Stamp"
                    else -> "Add Text to PDF"
                }
            )
        },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(if (isDate) "Date" else "Text") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            MonkPrimaryButton(
                onClick = { if (value.isNotBlank()) onConfirm(value.trim()) },
                enabled = value.isNotBlank(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) { Text(if (isEditing) "Update" else "Place") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/**
 * Saved signature & initials panel with dashed boxes, matching pdfcraft-android's SignPanel.
 */
@Composable
fun SignaturePickerDialog(
    store: SignaturesStore,
    version: Int,
    onPickSaved: (initials: Boolean) -> Unit,
    onCreateNew: (initials: Boolean) -> Unit,
    onClearSaved: (initials: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Signature & Initials") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (isInitials in listOf(false, true)) {
                    val bmp = remember(isInitials, version) { store.load(isInitials) }
                    val label = if (isInitials) "Add initials" else "Add signature"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .drawBehind {
                                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                                drawRoundRect(
                                    color = dividerColor,
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash)
                                )
                            }
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (bmp != null) onPickSaved(isInitials) else onCreateNew(isInitials)
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (bmp != null) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .background(Color.White, RoundedCornerShape(6.dp))
                                    .padding(4.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            IconButton(onClick = { onCreateNew(isInitials) }) {
                                Icon(Icons.Rounded.Draw, contentDescription = "Redraw", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onClearSaved(isInitials) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

/**
 * Full Signature / Initials drawing & image-import pad, adapted from pdfcraft-android SignaturePadScreen.
 */
@Composable
fun SignaturePadDialog(
    initials: Boolean,
    inkColor: Color,
    onDone: (bitmap: Bitmap, saveToDevice: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<MutableList<Offset>>() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var saveToDevice by remember { mutableStateOf(true) }
    var importedBmp by remember { mutableStateOf<Bitmap?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.let { importedBmp = it }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Text(
                        text = if (initials) "Create Initials" else "Create Signature",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val bmp = importedBmp ?: renderSignatureStrokesToBitmap(strokes, canvasSize, inkColor)
                            if (bmp != null) onDone(bmp, saveToDevice)
                        },
                        enabled = importedBmp != null || strokes.any { it.size >= 2 }
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { importedBmp = null },
                        shape = RoundedCornerShape(12.dp),
                        color = if (importedBmp == null) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Draw", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Surface(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (importedBmp != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Image", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { strokes.clear(); importedBmp = null }) {
                        Text("Clear")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .onSizeChanged { canvasSize = it }
                ) {
                    val img = importedBmp
                    if (img != null) {
                        Image(
                            bitmap = img.asImageBitmap(),
                            contentDescription = "Imported signature",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(16.dp)
                        )
                    } else {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { pos -> strokes.add(mutableStateListOf(pos)) }
                                    ) { change, _ ->
                                        change.consume()
                                        strokes.lastOrNull()?.add(change.position)
                                    }
                                }
                        ) {
                            drawLine(
                                color = Color(0xFFBDBDBD),
                                start = Offset(28f, size.height * 0.72f),
                                end = Offset(size.width - 28f, size.height * 0.72f),
                                strokeWidth = 2f
                            )
                            for (s in strokes) {
                                if (s.size < 2) continue
                                val path = Path().apply {
                                    s.forEachIndexed { idx, pt ->
                                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = inkColor,
                                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                        if (strokes.isEmpty()) {
                            Text(
                                text = if (initials) "Draw initials here" else "Sign above the line",
                                color = Color(0xFF909090),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Save on device for quick reuse", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = saveToDevice, onCheckedChange = { saveToDevice = it })
                }
            }
        }
    }
}

private fun renderSignatureStrokesToBitmap(
    strokes: List<List<Offset>>,
    size: IntSize,
    color: Color
): Bitmap? {
    val allPoints = strokes.flatten()
    if (allPoints.size < 2 || size.width <= 0 || size.height <= 0) return null
    val pad = 14f
    val minX = (allPoints.minOf { it.x } - pad).coerceAtLeast(0f)
    val minY = (allPoints.minOf { it.y } - pad).coerceAtLeast(0f)
    val maxX = (allPoints.maxOf { it.x } + pad).coerceAtMost(size.width.toFloat())
    val maxY = (allPoints.maxOf { it.y } + pad).coerceAtMost(size.height.toFloat())
    val w = (maxX - minX).toInt().coerceAtLeast(2)
    val h = (maxY - minY).toInt().coerceAtLeast(2)

    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 6.5f
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
        this.color = color.toArgb()
    }
    for (s in strokes) {
        if (s.size < 2) continue
        val p = android.graphics.Path()
        s.forEachIndexed { idx, pt ->
            if (idx == 0) p.moveTo(pt.x - minX, pt.y - minY) else p.lineTo(pt.x - minX, pt.y - minY)
        }
        canvas.drawPath(p, paint)
    }
    return bmp
}
