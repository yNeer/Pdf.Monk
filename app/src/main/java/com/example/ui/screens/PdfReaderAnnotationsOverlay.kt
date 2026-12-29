package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.abs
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

internal fun findHitTextRunIndex(
    textRuns: List<NormalizedTextRun>,
    nx: Float,
    ny: Float
): Int? {
    var bestIdx: Int? = null
    var bestDist = Float.MAX_VALUE
    textRuns.forEachIndexed { idx, run ->
        val inBox = nx in (run.left - 0.022f)..(run.right + 0.022f) &&
            ny in (run.top - 0.022f)..(run.bottom + 0.022f)
        if (inBox) {
            val cx = (run.left + run.right) / 2f
            val cy = (run.top + run.bottom) / 2f
            val d = (cx - nx) * (cx - nx) + (cy - ny) * (cy - ny)
            if (d < bestDist) {
                bestDist = d
                bestIdx = idx
            }
        }
    }
    return bestIdx?.takeIf { idx ->
        val run = textRuns[idx]
        nx in (run.left - 0.032f)..(run.right + 0.032f) &&
            ny in (run.top - 0.032f)..(run.bottom + 0.032f)
    }
}

internal fun findHitTextRun(
    textRuns: List<NormalizedTextRun>,
    nx: Float,
    ny: Float
): NormalizedTextRun? = findHitTextRunIndex(textRuns, nx, ny)?.let { textRuns[it] }

/** Snaps a dragged selection handle to the nearest word, weighting vertical line alignment heavily. */
internal fun findNearestTextRunIndex(
    textRuns: List<NormalizedTextRun>,
    nx: Float,
    ny: Float
): Int? {
    if (textRuns.isEmpty()) return null
    var bestIdx = 0
    var bestScore = Float.MAX_VALUE
    textRuns.forEachIndexed { idx, run ->
        val dx = when {
            nx < run.left -> run.left - nx
            nx > run.right -> nx - run.right
            else -> 0f
        }
        val dy = when {
            ny < run.top -> run.top - ny
            ny > run.bottom -> ny - run.bottom
            else -> 0f
        }
        // Weight vertical distance higher so dragging horizontally stays locked to the current line
        val score = dx * dx + (dy * 3.2f) * (dy * 3.2f)
        if (score < bestScore) {
            bestScore = score
            bestIdx = idx
        }
    }
    return bestIdx
}

internal fun findLineRange(textRuns: List<NormalizedTextRun>, anchorIdx: Int): IntRange {
    if (textRuns.isEmpty()) return 0..0
    val safe = anchorIdx.coerceIn(0, textRuns.lastIndex)
    val target = textRuns[safe]
    val targetCy = (target.top + target.bottom) / 2f
    val lineTol = ((target.bottom - target.top) * 0.65f).coerceAtLeast(0.012f)
    var start = safe
    while (start > 0) {
        val prev = textRuns[start - 1]
        val prevCy = (prev.top + prev.bottom) / 2f
        if (abs(prevCy - targetCy) <= lineTol) start-- else break
    }
    var end = safe
    while (end < textRuns.lastIndex) {
        val next = textRuns[end + 1]
        val nextCy = (next.top + next.bottom) / 2f
        if (abs(nextCy - targetCy) <= lineTol) end++ else break
    }
    return start..end
}

internal fun buildMergedTextRun(
    textRuns: List<NormalizedTextRun>,
    range: IntRange
): NormalizedTextRun? {
    if (textRuns.isEmpty()) return null
    val start = range.first.coerceIn(0, textRuns.lastIndex)
    val end = range.last.coerceIn(start, textRuns.lastIndex)
    val slice = textRuns.subList(start, end + 1)
    if (slice.size == 1) return slice.first()
    val sb = StringBuilder()
    var prevCy = (slice[0].top + slice[0].bottom) / 2f
    var prevH = (slice[0].bottom - slice[0].top).coerceAtLeast(0.012f)
    slice.forEachIndexed { idx, run ->
        if (idx > 0) {
            val cy = (run.top + run.bottom) / 2f
            val h = (run.bottom - run.top).coerceAtLeast(0.012f)
            if (abs(cy - prevCy) > maxOf(prevH, h) * 0.55f) {
                sb.append('\n')
            } else {
                sb.append(' ')
            }
            prevCy = cy
            prevH = h
        }
        sb.append(run.text)
    }
    return NormalizedTextRun(
        text = sb.toString(),
        left = slice.minOf { it.left },
        top = slice.minOf { it.top },
        right = slice.maxOf { it.right },
        bottom = slice.maxOf { it.bottom }
    )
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
    selectedRange: IntRange? = null,
    onUpdateSelectedRange: ((startIdx: Int, endIdx: Int) -> Unit)? = null,
    onSelectionDragActiveChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val pageHighlights = remember(annotations, pageIndex) {
        annotations.filter { it.pageIndex == pageIndex && it.kind == AnnotationKind.HIGHLIGHT }
    }
    val pageNotes = remember(annotations, pageIndex) {
        annotations.filter { it.pageIndex == pageIndex && it.kind == AnnotationKind.NOTE }
    }
    val validRange = remember(selectedRange, textRuns.size) {
        selectedRange?.takeIf { textRuns.isNotEmpty() }?.let { r ->
            val s = r.first.coerceIn(0, textRuns.lastIndex)
            val e = r.last.coerceIn(s, textRuns.lastIndex)
            s..e
        }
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
                                        val hitIdx = findHitTextRunIndex(textRuns, nx, ny)
                                        if (hitIdx != null) {
                                            if (onUpdateSelectedRange != null) {
                                                onUpdateSelectedRange(hitIdx, hitIdx)
                                            } else {
                                                onSelectTextRun(textRuns[hitIdx])
                                            }
                                        }
                                    }
                                }
                                ReaderInteractionMode.VIEW,
                                ReaderInteractionMode.DOODLE -> Unit
                            }
                        }
                    }
                }
                mode == ReaderInteractionMode.VIEW && onLongPressSelectText != null -> {
                    Modifier.pointerInput(pageIndex, mode, onLongPressSelectText, textRuns, onUpdateSelectedRange) {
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

                                // Allow continuous slide-to-select right from the initial long-press (like Google Drive)
                                val anchorIdx = if (textRuns.isNotEmpty() && onUpdateSelectedRange != null) {
                                    findHitTextRunIndex(textRuns, nx, ny)
                                } else null
                                var lastTargetIdx = anchorIdx
                                onSelectionDragActiveChange?.invoke(true)
                                try {
                                    do {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                        if (change != null && change.pressed) {
                                            if (anchorIdx != null && onUpdateSelectedRange != null) {
                                                val curX = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val curY = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val targetIdx = findNearestTextRunIndex(textRuns, curX, curY)
                                                if (targetIdx != null && targetIdx != lastTargetIdx) {
                                                    lastTargetIdx = targetIdx
                                                    onUpdateSelectedRange(minOf(anchorIdx, targetIdx), maxOf(anchorIdx, targetIdx))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                            change.consume()
                                        }
                                    } while (event.changes.any { it.pressed })
                                } finally {
                                    onSelectionDragActiveChange?.invoke(false)
                                }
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
        val primaryAccent = MaterialTheme.colorScheme.primary

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle word outlines while in Select Text mode so users see interactive words
            if (mode == ReaderInteractionMode.SELECT_TEXT) {
                textRuns.forEach { run ->
                    drawRect(
                        color = primaryAccent.copy(alpha = 0.14f),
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

            // Active multi-word selection highlights (per word so multi-line wraps cleanly)
            if (validRange != null) {
                for (i in validRange) {
                    val run = textRuns[i]
                    drawRoundRect(
                        color = primaryAccent.copy(alpha = 0.30f),
                        topLeft = Offset(run.left * size.width, run.top * size.height),
                        size = Size(
                            ((run.right - run.left) * size.width).coerceAtLeast(6f),
                            ((run.bottom - run.top) * size.height).coerceAtLeast(6f)
                        ),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                val startRun = textRuns[validRange.first]
                val endRun = textRuns[validRange.last]
                val barW = 2.5.dp.toPx()
                drawRect(
                    color = primaryAccent,
                    topLeft = Offset(startRun.left * size.width - barW / 2f, startRun.top * size.height),
                    size = Size(barW, ((startRun.bottom - startRun.top) * size.height).coerceAtLeast(10f))
                )
                drawRect(
                    color = primaryAccent,
                    topLeft = Offset(endRun.right * size.width - barW / 2f, endRun.top * size.height),
                    size = Size(barW, ((endRun.bottom - endRun.top) * size.height).coerceAtLeast(10f))
                )
            } else {
                selectedRun?.let { sel ->
                    drawRoundRect(
                        color = primaryAccent.copy(alpha = 0.36f),
                        topLeft = Offset(sel.left * size.width, sel.top * size.height),
                        size = Size(
                            ((sel.right - sel.left) * size.width).coerceAtLeast(8f),
                            ((sel.bottom - sel.top) * size.height).coerceAtLeast(6f)
                        ),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }
        }

        // Draggable Start & End Selection Teardrop Handles (bounds-safe, scroll-lock safe)
        if (validRange != null && onUpdateSelectedRange != null) {
            val startRun = textRuns[validRange.first]
            val endRun = textRuns[validRange.last]
            val handleRadiusPx = with(androidx.compose.ui.platform.LocalDensity.current) { 7.dp.toPx() }
            val hitBoxPx = with(androidx.compose.ui.platform.LocalDensity.current) { 44.dp.toPx() }
            val halfHit = (hitBoxPx / 2f).roundToInt()

            val currentRange by androidx.compose.runtime.rememberUpdatedState(validRange)
            val currentOnDragActive by androidx.compose.runtime.rememberUpdatedState(onSelectionDragActiveChange)
            androidx.compose.runtime.DisposableEffect(pageIndex) {
                onDispose { currentOnDragActive?.invoke(false) }
            }

            // Start handle (bottom-left of first selected word)
            val startX = (startRun.left * wPx - handleRadiusPx * 0.6f).roundToInt() - halfHit
            val startY = (startRun.bottom * hPx + handleRadiusPx * 0.7f).roundToInt() - halfHit
            Box(
                modifier = Modifier
                    .offset { IntOffset(startX, startY) }
                    .size(44.dp)
                    .pointerInput(pageIndex, textRuns) {
                        var dragX = 0f
                        var dragY = 0f
                        var lastStart = -1
                        detectDragGestures(
                            onDragStart = {
                                val r = currentRange
                                val safeIdx = r.first.coerceIn(0, textRuns.lastIndex.coerceAtLeast(0))
                                if (textRuns.isEmpty()) return@detectDragGestures
                                val sRun = textRuns[safeIdx]
                                dragX = sRun.left * wPx
                                dragY = (sRun.top + sRun.bottom) * 0.5f * hPx
                                lastStart = safeIdx
                                currentOnDragActive?.invoke(true)
                            },
                            onDragEnd = { currentOnDragActive?.invoke(false) },
                            onDragCancel = { currentOnDragActive?.invoke(false) },
                            onDrag = { change, dragAmount ->
                                if (textRuns.isEmpty()) return@detectDragGestures
                                change.consume()
                                dragX += dragAmount.x
                                dragY += dragAmount.y
                                val nx = (dragX / wPx).coerceIn(0f, 1f)
                                val ny = (dragY / hPx).coerceIn(0f, 1f)
                                val target = findNearestTextRunIndex(textRuns, nx, ny)
                                if (target != null && target != lastStart) {
                                    lastStart = target
                                    val anchor = currentRange.last.coerceIn(0, textRuns.lastIndex)
                                    onUpdateSelectedRange(minOf(target, anchor), maxOf(target, anchor))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        )
                    }
                    .testTag("selection_handle_start"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                        .background(primaryAccent)
                        .border(1.5.dp, Color.White, RoundedCornerShape(topStart = 2.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                )
            }

            // End handle (bottom-right of last selected word)
            val endX = (endRun.right * wPx + handleRadiusPx * 0.6f).roundToInt() - halfHit
            val endY = (endRun.bottom * hPx + handleRadiusPx * 0.7f).roundToInt() - halfHit
            Box(
                modifier = Modifier
                    .offset { IntOffset(endX, endY) }
                    .size(44.dp)
                    .pointerInput(pageIndex, textRuns) {
                        var dragX = 0f
                        var dragY = 0f
                        var lastEnd = -1
                        detectDragGestures(
                            onDragStart = {
                                val r = currentRange
                                val safeIdx = r.last.coerceIn(0, textRuns.lastIndex.coerceAtLeast(0))
                                if (textRuns.isEmpty()) return@detectDragGestures
                                val eRun = textRuns[safeIdx]
                                dragX = eRun.right * wPx
                                dragY = (eRun.top + eRun.bottom) * 0.5f * hPx
                                lastEnd = safeIdx
                                currentOnDragActive?.invoke(true)
                            },
                            onDragEnd = { currentOnDragActive?.invoke(false) },
                            onDragCancel = { currentOnDragActive?.invoke(false) },
                            onDrag = { change, dragAmount ->
                                if (textRuns.isEmpty()) return@detectDragGestures
                                change.consume()
                                dragX += dragAmount.x
                                dragY += dragAmount.y
                                val nx = (dragX / wPx).coerceIn(0f, 1f)
                                val ny = (dragY / hPx).coerceIn(0f, 1f)
                                val target = findNearestTextRunIndex(textRuns, nx, ny)
                                if (target != null && target != lastEnd) {
                                    lastEnd = target
                                    val anchor = currentRange.first.coerceIn(0, textRuns.lastIndex)
                                    onUpdateSelectedRange(minOf(anchor, target), maxOf(anchor, target))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        )
                    }
                    .testTag("selection_handle_end"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 2.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                        .background(primaryAccent)
                        .border(1.5.dp, Color.White, RoundedCornerShape(topStart = 10.dp, topEnd = 2.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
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
    selectedWordCount: Int = 1,
    onSelectLine: (() -> Unit)? = null,
    onSelectAll: (() -> Unit)? = null,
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "\"${selectedRun.text.replace('\n', ' ')}\"",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedWordCount > 1) "$selectedWordCount words selected · drag handles" else "Drag handles to expand selection",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear selection")
                }
            }
            if (onSelectLine != null || onSelectAll != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onSelectLine != null) {
                        TextButton(
                            onClick = onSelectLine,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("select_line_btn")
                        ) {
                            Text("Select Line", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (onSelectAll != null) {
                        TextButton(
                            onClick = onSelectAll,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("select_all_page_btn")
                        ) {
                            Text("Select All", style = MaterialTheme.typography.labelLarge)
                        }
                    }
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
        elevated = false,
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
