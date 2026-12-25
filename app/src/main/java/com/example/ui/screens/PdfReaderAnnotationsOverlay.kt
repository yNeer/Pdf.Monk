package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.local.AnnotationKind
import com.example.data.local.PdfAnnotationEntity
import com.example.pdf.NormalizedTextRun
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.theme.LocalMonkGlass
import kotlin.math.roundToInt

enum class ReaderInteractionMode {
    VIEW,
    SELECT_TEXT,
    STICKY_NOTE,
    DOODLE
}

val NotePaletteArgb = listOf(
    0xFFFFD54F.toInt(), // Warm Saffron Yellow
    0xFFFF8A65.toInt(), // Monk Orange Coral
    0xFF81C784.toInt(), // Mint Sage
    0xFF64B5F6.toInt()  // Sky Slate
)

internal fun findHitTextRun(
    textRuns: List<NormalizedTextRun>,
    nx: Float,
    ny: Float
): NormalizedTextRun? {
    return textRuns.minByOrNull { run ->
        val cx = (run.left + run.right) / 2f
        val cy = (run.top + run.bottom) / 2f
        val inBox = nx in (run.left - 0.022f)..(run.right + 0.022f) &&
            ny in (run.top - 0.022f)..(run.bottom + 0.022f)
        if (inBox) (cx - nx) * (cx - nx) + (cy - ny) * (cy - ny)
        else Float.MAX_VALUE
    }?.takeIf { run ->
        nx in (run.left - 0.032f)..(run.right + 0.032f) &&
            ny in (run.top - 0.032f)..(run.bottom + 0.032f)
    }
}

@Composable
fun PageAnnotationsOverlay(
    pageIndex: Int,
    mode: ReaderInteractionMode,
    textRuns: List<NormalizedTextRun>,
    annotations: List<PdfAnnotationEntity>,
    selectedRun: NormalizedTextRun?,
    onSelectTextRun: (NormalizedTextRun) -> Unit,
    onTapAddStickyNote: (normX: Float, normY: Float) -> Unit,
    onTapExistingNote: (PdfAnnotationEntity) -> Unit,
    onTapHighlight: (PdfAnnotationEntity) -> Unit,
    onLongPressSelectText: ((normX: Float, normY: Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val pageHighlights = remember(annotations, pageIndex) {
        annotations.filter { it.pageIndex == pageIndex && it.kind == AnnotationKind.HIGHLIGHT }
    }
    val pageNotes = remember(annotations, pageIndex) {
        annotations.filter { it.pageIndex == pageIndex && it.kind == AnnotationKind.NOTE }
    }

    BoxWithConstraints(
        modifier = modifier.then(
            when {
                mode == ReaderInteractionMode.SELECT_TEXT || mode == ReaderInteractionMode.STICKY_NOTE -> {
                    Modifier.pointerInput(pageIndex, mode, textRuns, pageHighlights) {
                        detectTapGestures { offset ->
                            val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            when (mode) {
                                ReaderInteractionMode.STICKY_NOTE -> onTapAddStickyNote(nx, ny)
                                ReaderInteractionMode.SELECT_TEXT -> {
                                    val hitHighlight = pageHighlights.firstOrNull { h ->
                                        nx in (h.normLeft - 0.015f)..(h.normRight + 0.015f) &&
                                            ny in (h.normTop - 0.015f)..(h.normBottom + 0.015f)
                                    }
                                    if (hitHighlight != null) {
                                        onTapHighlight(hitHighlight)
                                    } else {
                                        val hitRun = findHitTextRun(textRuns, nx, ny)
                                        if (hitRun != null) onSelectTextRun(hitRun)
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                }
                mode == ReaderInteractionMode.VIEW && onLongPressSelectText != null -> {
                    Modifier.pointerInput(pageIndex, mode, onLongPressSelectText) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var isLongPress = false
                            try {
                                withTimeout(viewConfiguration.longPressTimeoutMillis) {
                                    waitForUpOrCancellation()
                                }
                            } catch (_: PointerEventTimeoutCancellationException) {
                                isLongPress = true
                            }
                            if (isLongPress) {
                                val nx = (down.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (down.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPressSelectText(nx, ny)
                                waitForUpOrCancellation()?.consume()
                            }
                        }
                    }
                }
                else -> Modifier
            }
        )
    ) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle word outlines while in Select Text mode so users see interactive words
            if (mode == ReaderInteractionMode.SELECT_TEXT) {
                textRuns.forEach { run ->
                    drawRect(
                        color = Color(0x22FF6A1A),
                        topLeft = Offset(run.left * size.width, run.top * size.height),
                        size = Size((run.right - run.left) * size.width, (run.bottom - run.top) * size.height)
                    )
                }
            }

            // Saved Highlight Rectangles
            pageHighlights.forEach { hl ->
                drawRoundRect(
                    color = Color(hl.colorArgb).copy(alpha = 0.42f),
                    topLeft = Offset(hl.normLeft * size.width, hl.normTop * size.height),
                    size = Size(
                        ((hl.normRight - hl.normLeft) * size.width).coerceAtLeast(8f),
                        ((hl.normBottom - hl.normTop) * size.height).coerceAtLeast(6f)
                    ),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            // Currently tapped selection preview
            selectedRun?.let { sel ->
                drawRoundRect(
                    color = Color(0x66FF6A1A),
                    topLeft = Offset(sel.left * size.width, sel.top * size.height),
                    size = Size(
                        ((sel.right - sel.left) * size.width).coerceAtLeast(8f),
                        ((sel.bottom - sel.top) * size.height).coerceAtLeast(6f)
                    ),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }

        // Anchored Sticky Note Pins
        pageNotes.forEach { note ->
            val px = (note.normLeft * wPx).roundToInt().coerceIn(8, (wPx - 44).toInt().coerceAtLeast(8))
            val py = (note.normTop * hPx).roundToInt().coerceIn(8, (hPx - 44).toInt().coerceAtLeast(8))
            Box(
                modifier = Modifier
                    .offset { IntOffset(px, py) }
                    .minimumInteractiveComponentSize()
                    .shadow(6.dp, CircleShape)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(note.colorArgb))
                    .border(1.5.dp, Color.White, CircleShape)
                    .clickable { onTapExistingNote(note) }
                    .testTag("sticky_note_pin_${note.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                    contentDescription = "Open sticky note",
                    tint = Color(0xFF281D18),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun SelectedTextActionBar(
    selectedRun: NormalizedTextRun,
    onHighlight: (colorArgb: Int) -> Unit,
    onCopy: () -> Unit,
    onConvertToNote: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = glass.navIslandSurface.copy(alpha = 0.96f),
        shadowElevation = 10.dp,
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .border(1.dp, glass.glassBorder, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "\"${selectedRun.text}\"",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear selection")
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NotePaletteArgb.take(3).forEach { argb ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(1.5.dp, Color.White, CircleShape)
                            .clickable { onHighlight(argb) }
                            .testTag("highlight_color_btn")
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onCopy) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
                TextButton(onClick = onConvertToNote) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Note")
                }
            }
        }
    }
}

@Composable
fun StickyNoteEditorDialog(
    pageOneBased: Int,
    initialText: String = "",
    initialColorArgb: Int = NotePaletteArgb.first(),
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (noteText: String, colorArgb: Int) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var noteText by remember(initialText) { mutableStateOf(initialText) }
    var colorArgb by remember(initialColorArgb) { mutableIntStateOf(initialColorArgb) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(if (isEditing) "Sticky Note (Page $pageOneBased)" else "Add Sticky Note (Page $pageOneBased)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Pin Color:", style = MaterialTheme.typography.labelLarge)
                    NotePaletteArgb.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (colorArgb == argb) 2.5.dp else 1.dp,
                                    color = if (colorArgb == argb) MaterialTheme.colorScheme.primary else Color.White,
                                    shape = CircleShape
                                )
                                .clickable { colorArgb = argb }
                        )
                    }
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Margin note") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("sticky_note_text_input")
                )
            }
        },
        confirmButton = {
            MonkPrimaryButton(
                onClick = { onSave(noteText, colorArgb) },
                enabled = noteText.isNotBlank(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.testTag("sticky_note_save_button")
            ) { Text("Save Note") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun ReaderAnnotationsSidePane(
    annotations: List<PdfAnnotationEntity>,
    onJumpToPage: (Int) -> Unit,
    onEditNote: (PdfAnnotationEntity) -> Unit,
    onDeleteAnnotation: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    GlassBentoCard(
        elevated = true,
        cornerRadius = 22.dp,
        modifier = modifier
            .fillMaxHeight()
            .padding(top = 80.dp, bottom = 16.dp, end = 12.dp)
            .testTag("reader_tablet_side_pane")
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Rounded.StickyNote2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Notes & Highlights (${annotations.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = glass.glassBorder)
            if (annotations.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Switch to Select Text or Sticky Note mode in the toolbar to highlight text or pin margin notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                    items(annotations, key = { it.id }) { ann ->
                        val isNote = ann.kind == AnnotationKind.NOTE
                        GlassBentoCard(
                            onClick = {
                                onJumpToPage(ann.pageIndex)
                                if (isNote) onEditNote(ann)
                            },
                            cornerRadius = 14.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(ann.colorArgb)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isNote) Icons.AutoMirrored.Rounded.StickyNote2 else Icons.Rounded.FormatColorFill,
                                        contentDescription = null,
                                        tint = Color(0xFF281D18),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isNote) ann.noteText else "\"${ann.selectedText}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Page ${ann.pageIndex + 1} • ${if (isNote) "Sticky Note" else "Highlight"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteAnnotation(ann.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove annotation", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
