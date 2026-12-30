package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class ReaderInteractionMode {
    VIEW,
    SELECT_TEXT,
    STICKY_NOTE,
    DOODLE
}

val NotePaletteArgb = listOf(
    0xFFFFD54F.toInt(), // Highlighter Yellow
    0xFF81C784.toInt(), // Highlighter Green
    0xFFFF8A65.toInt(), // Highlighter Coral / Pink
    0xFF64B5F6.toInt()  // Highlighter Blue
)

/** A tight single-line rectangle produced by grouping selected word runs by visual baseline. */
data class NormalizedLineRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val text: String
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
            ny in (run.top - 0.020f)..(run.bottom + 0.020f)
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
            ny in (run.top - 0.028f)..(run.bottom + 0.028f)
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
        val score = dx * dx + (dy * 3.4f) * (dy * 3.4f)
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

/**
 * Groups a contiguous range of [NormalizedTextRun]s into tight per-line rectangles so
 * multi-line selections and highlights hug only the actual text (matching Google Drive).
 */
internal fun buildLineRects(
    textRuns: List<NormalizedTextRun>,
    range: IntRange
): List<NormalizedLineRect> {
    if (textRuns.isEmpty()) return emptyList()
    val start = range.first.coerceIn(0, textRuns.lastIndex)
    val end = range.last.coerceIn(start, textRuns.lastIndex)
    val result = mutableListOf<NormalizedLineRect>()
    var group = mutableListOf<NormalizedTextRun>()
    var groupCy = 0f
    var groupH = 0.012f

    fun flush() {
        if (group.isEmpty()) return
        val minL = group.minOf { it.left }
        val maxR = group.maxOf { it.right }
        val minT = group.minOf { it.top }
        val maxB = group.maxOf { it.bottom }
        result.add(
            NormalizedLineRect(
                left = minL,
                top = minT,
                right = maxR,
                bottom = maxB,
                text = group.joinToString(" ") { it.text }
            )
        )
        group = mutableListOf()
    }

    for (i in start..end) {
        val run = textRuns[i]
        val cy = (run.top + run.bottom) * 0.5f
        val h = (run.bottom - run.top).coerceAtLeast(0.012f)
        if (group.isEmpty()) {
            group.add(run)
            groupCy = cy
            groupH = h
        } else if (abs(cy - groupCy) <= maxOf(groupH, h) * 0.62f) {
            group.add(run)
            groupCy = (groupCy * (group.size - 1) + cy) / group.size
            groupH = maxOf(groupH, h)
        } else {
            flush()
            group.add(run)
            groupCy = cy
            groupH = h
        }
    }
    flush()
    return result
}

internal fun buildMergedTextRun(
    textRuns: List<NormalizedTextRun>,
    range: IntRange
): NormalizedTextRun? {
    val lines = buildLineRects(textRuns, range)
    if (lines.isEmpty()) return null
    if (lines.size == 1) {
        val l = lines.first()
        return NormalizedTextRun(l.text, l.left, l.top, l.right, l.bottom)
    }
    return NormalizedTextRun(
        text = lines.joinToString("\n") { it.text },
        left = lines.minOf { it.left },
        top = lines.minOf { it.top },
        right = lines.maxOf { it.right },
        bottom = lines.maxOf { it.bottom }
    )
}

private enum class ActiveHandleDrag {
    NONE, START, END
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
    onClearSelection: (() -> Unit)? = null,
    onSelectionDragActiveChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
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
    val activeSelectionLines = remember(validRange, textRuns) {
        if (validRange != null) buildLineRects(textRuns, validRange) else emptyList()
    }

    val currentRange by rememberUpdatedState(validRange)
    val currentRuns by rememberUpdatedState(textRuns)
    val currentHighlights by rememberUpdatedState(pageHighlights)
    val currentMode by rememberUpdatedState(mode)
    val currentOnDragActive by rememberUpdatedState(onSelectionDragActiveChange)
    val currentOnUpdateRange by rememberUpdatedState(onUpdateSelectedRange)
    val currentOnSelectRun by rememberUpdatedState(onSelectTextRun)
    val currentOnLongPress by rememberUpdatedState(onLongPressSelectText)
    val currentOnTapHighlight by rememberUpdatedState(onTapHighlight)
    val currentOnTapAddNote by rememberUpdatedState(onTapAddStickyNote)
    val currentOnClearSelection by rememberUpdatedState(onClearSelection)

    DisposableEffect(pageIndex) {
        onDispose { currentOnDragActive?.invoke(false) }
    }

    val handleHitRadiusPx = with(density) { 28.dp.toPx() }
    val handleVisualOffsetPx = with(density) { 9.dp.toPx() }
    val tapSlopPx = with(density) { 10.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .pointerInput(pageIndex) {
                awaitEachGesture {
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    // Intercept handle touch on Initial pass so LazyColumn/zoom NEVER steals the drag
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val dxDown = down.position.x
                    val dyDown = down.position.y
                    val nxDown = (dxDown / w).coerceIn(0f, 1f)
                    val nyDown = (dyDown / h).coerceIn(0f, 1f)

                    val activeMode = currentMode
                    if (activeMode == ReaderInteractionMode.DOODLE) return@awaitEachGesture

                    val runs = currentRuns
                    val range = currentRange
                    val updateRange = currentOnUpdateRange

                    // 1. Check teardrop handle hit FIRST (stationary page-space coordinates = zero jitter!)
                    if (range != null && runs.isNotEmpty() && updateRange != null) {
                        val sRun = runs[range.first]
                        val eRun = runs[range.last]
                        val sCenter = Offset(sRun.left * w - handleVisualOffsetPx * 0.55f, sRun.bottom * h + handleVisualOffsetPx)
                        val eCenter = Offset(eRun.right * w + handleVisualOffsetPx * 0.55f, eRun.bottom * h + handleVisualOffsetPx)
                        val dStart = hypot((dxDown - sCenter.x).toDouble(), (dyDown - sCenter.y).toDouble()).toFloat()
                        val dEnd = hypot((dxDown - eCenter.x).toDouble(), (dyDown - eCenter.y).toDouble()).toFloat()
                        val pickedHandle = when {
                            dStart <= handleHitRadiusPx && dStart <= dEnd -> ActiveHandleDrag.START
                            dEnd <= handleHitRadiusPx -> ActiveHandleDrag.END
                            else -> ActiveHandleDrag.NONE
                        }
                        if (pickedHandle != ActiveHandleDrag.NONE) {
                            down.consume()
                            val fixedAnchor = if (pickedHandle == ActiveHandleDrag.START) range.last else range.first
                            var lastTarget = if (pickedHandle == ActiveHandleDrag.START) range.first else range.last
                            // Bias Y slightly up so the finger hovering below the handle selects the word right above it
                            val yBias = (handleVisualOffsetPx * 1.15f) / h
                            currentOnDragActive?.invoke(true)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            try {
                                do {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    if (change != null && change.pressed) {
                                        change.consume()
                                        val cx = (change.position.x / w).coerceIn(0f, 1f)
                                        val cy = (change.position.y / h - yBias).coerceIn(0f, 1f)
                                        val target = findNearestTextRunIndex(runs, cx, cy)
                                        if (target != null && target != lastTarget) {
                                            lastTarget = target
                                            updateRange(minOf(fixedAnchor, target), maxOf(fixedAnchor, target))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            } finally {
                                currentOnDragActive?.invoke(false)
                            }
                            return@awaitEachGesture
                        }
                    }

                    // 2. Sticky note placement mode: simple tap
                    if (activeMode == ReaderInteractionMode.STICKY_NOTE) {
                        val up = waitForUpOrCancellation()
                        if (up != null) {
                            currentOnTapAddNote(nxDown, nyDown)
                        }
                        return@awaitEachGesture
                    }

                    // 3. Explicit SELECT_TEXT mode: tap highlight, tap word, or tap empty to clear
                    if (activeMode == ReaderInteractionMode.SELECT_TEXT) {
                        val up = waitForUpOrCancellation()
                        if (up != null) {
                            val hitHighlight = currentHighlights.firstOrNull { hl ->
                                nxDown in (hl.normLeft - 0.012f)..(hl.normRight + 0.012f) &&
                                    nyDown in (hl.normTop - 0.010f)..(hl.normBottom + 0.010f)
                            }
                            if (hitHighlight != null) {
                                currentOnTapHighlight(hitHighlight)
                            } else {
                                val hitIdx = findHitTextRunIndex(runs, nxDown, nyDown)
                                if (hitIdx != null) {
                                    if (updateRange != null) updateRange(hitIdx, hitIdx)
                                    else currentOnSelectRun(runs[hitIdx])
                                } else {
                                    currentOnClearSelection?.invoke()
                                }
                            }
                        }
                        return@awaitEachGesture
                    }

                    // 4. VIEW mode: tap existing highlight to inspect, tap outside to clear selection,
                    //    or long-press + continuous slide to select words (Google Drive style!)
                    if (activeMode == ReaderInteractionMode.VIEW && currentOnLongPress != null) {
                        val longPressSlopPx = viewConfiguration.touchSlop.coerceAtLeast(18f)
                        var isLongPress = false
                        var movedTooFar = false
                        var multiTouch = false
                        var upChange: androidx.compose.ui.input.pointer.PointerInputChange? = null

                        try {
                            withTimeout(viewConfiguration.longPressTimeoutMillis) {
                                while (true) {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val pressedChanges = event.changes.filter { it.pressed }
                                    if (pressedChanges.size > 1) {
                                        multiTouch = true
                                        break
                                    }
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        upChange = change
                                        break
                                    }
                                    val moved = hypot(
                                        (change.position.x - dxDown).toDouble(),
                                        (change.position.y - dyDown).toDouble()
                                    ).toFloat()
                                    if (moved > longPressSlopPx) {
                                        movedTooFar = true
                                        break
                                    }
                                }
                            }
                        } catch (_: PointerEventTimeoutCancellationException) {
                            isLongPress = true
                        }

                        if (!isLongPress && !movedTooFar && !multiTouch && upChange != null) {
                            val moved = hypot((upChange!!.position.x - dxDown).toDouble(), (upChange!!.position.y - dyDown).toDouble()).toFloat()
                            if (moved <= tapSlopPx) {
                                val hitHighlight = currentHighlights.firstOrNull { hl ->
                                    nxDown in (hl.normLeft - 0.010f)..(hl.normRight + 0.010f) &&
                                        nyDown in (hl.normTop - 0.008f)..(hl.normBottom + 0.008f)
                                }
                                if (hitHighlight != null) {
                                    upChange?.consume()
                                    currentOnTapHighlight(hitHighlight)
                                } else if (currentRange != null) {
                                    upChange?.consume()
                                    currentOnClearSelection?.invoke()
                                }
                            }
                        } else if (isLongPress) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val initialRuns = currentRuns
                            val anchorIdx = if (initialRuns.isNotEmpty() && currentOnUpdateRange != null) {
                                findHitTextRunIndex(initialRuns, nxDown, nyDown)
                                    ?: findNearestTextRunIndex(initialRuns, nxDown, nyDown)?.takeIf { idx ->
                                        val r = initialRuns[idx]
                                        val dx = when {
                                            nxDown < r.left -> r.left - nxDown
                                            nxDown > r.right -> nxDown - r.right
                                            else -> 0f
                                        }
                                        val dy = when {
                                            nyDown < r.top -> r.top - nyDown
                                            nyDown > r.bottom -> nyDown - r.bottom
                                            else -> 0f
                                        }
                                        hypot(dx.toDouble(), dy.toDouble()) <= 0.075
                                    }
                            } else null

                            if (anchorIdx != null && currentOnUpdateRange != null) {
                                currentOnUpdateRange?.invoke(anchorIdx, anchorIdx)
                            } else {
                                currentOnLongPress?.invoke(nxDown, nyDown)
                            }

                            var lastTargetIdx = anchorIdx
                            currentOnDragActive?.invoke(true)
                            try {
                                do {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    if (change != null && change.pressed) {
                                        change.consume()
                                        val latestRuns = currentRuns
                                        val latestUpdate = currentOnUpdateRange
                                        val activeAnchor = lastTargetIdx?.let { anchorIdx } ?: anchorIdx
                                        if (activeAnchor != null && latestRuns.isNotEmpty() && latestUpdate != null) {
                                            val curX = (change.position.x / w).coerceIn(0f, 1f)
                                            val curY = (change.position.y / h).coerceIn(0f, 1f)
                                            val targetIdx = findNearestTextRunIndex(latestRuns, curX, curY)
                                            if (targetIdx != null && targetIdx != lastTargetIdx) {
                                                lastTargetIdx = targetIdx
                                                latestUpdate(minOf(activeAnchor, targetIdx), maxOf(activeAnchor, targetIdx))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            } finally {
                                currentOnDragActive?.invoke(false)
                            }
                        }
                    }
                }
            }
    ) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val primaryAccent = MaterialTheme.colorScheme.primary

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Saved highlights (tight per-line rounded highlighter strokes, no giant boxes!)
            pageHighlights.forEach { hl ->
                drawRoundRect(
                    color = Color(hl.colorArgb).copy(alpha = 0.38f),
                    topLeft = Offset(hl.normLeft * size.width, hl.normTop * size.height),
                    size = Size(
                        ((hl.normRight - hl.normLeft) * size.width).coerceAtLeast(8f),
                        ((hl.normBottom - hl.normTop) * size.height).coerceAtLeast(6f)
                    ),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }

            // Active selection rendered cleanly line-by-line (Google Drive style)
            if (activeSelectionLines.isNotEmpty() && validRange != null) {
                activeSelectionLines.forEach { line ->
                    drawRoundRect(
                        color = primaryAccent.copy(alpha = 0.28f),
                        topLeft = Offset(line.left * size.width, line.top * size.height),
                        size = Size(
                            ((line.right - line.left) * size.width).coerceAtLeast(6f),
                            ((line.bottom - line.top) * size.height).coerceAtLeast(6f)
                        ),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
                val startRun = textRuns[validRange.first]
                val endRun = textRuns[validRange.last]
                val barW = 2.dp.toPx()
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
                        color = primaryAccent.copy(alpha = 0.32f),
                        topLeft = Offset(sel.left * size.width, sel.top * size.height),
                        size = Size(
                            ((sel.right - sel.left) * size.width).coerceAtLeast(8f),
                            ((sel.bottom - sel.top) * size.height).coerceAtLeast(6f)
                        ),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }
        }

        // Purely visual Google Drive-style teardrop handles (hit-testing runs in stationary parent!)
        if (validRange != null && onUpdateSelectedRange != null) {
            val startRun = textRuns[validRange.first]
            val endRun = textRuns[validRange.last]
            val visualSizePx = with(density) { 18.dp.toPx() }
            val halfVisual = (visualSizePx / 2f).roundToInt()

            val startX = (startRun.left * wPx - handleVisualOffsetPx * 0.7f).roundToInt() - halfVisual
            val startY = (startRun.bottom * hPx + 2f).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(startX, startY) }
                    .size(18.dp)
                    .shadow(4.dp, RoundedCornerShape(topStart = 2.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                    .background(primaryAccent)
                    .border(1.5.dp, Color.White, RoundedCornerShape(topStart = 2.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                    .testTag("selection_handle_start")
            )

            val endX = (endRun.right * wPx + handleVisualOffsetPx * 0.7f).roundToInt() - halfVisual
            val endY = (endRun.bottom * hPx + 2f).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(endX, endY) }
                    .size(18.dp)
                    .shadow(4.dp, RoundedCornerShape(topStart = 12.dp, topEnd = 2.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 2.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                    .background(primaryAccent)
                    .border(1.5.dp, Color.White, RoundedCornerShape(topStart = 12.dp, topEnd = 2.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                    .testTag("selection_handle_end")
            )
        }

        // Anchored Sticky Note Pins
        pageNotes.forEach { note ->
            val px = (note.normLeft * wPx).roundToInt().coerceIn(8, (wPx - 44).toInt().coerceAtLeast(8))
            val py = (note.normTop * hPx).roundToInt().coerceIn(8, (hPx - 44).toInt().coerceAtLeast(8))
            Box(
                modifier = Modifier
                    .offset { IntOffset(px, py) }
                    .minimumInteractiveComponentSize()
                    .shadow(5.dp, CircleShape)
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

/**
 * Sleek Google Drive PDF Viewer–style floating selection capsule:
 * - Compact single row with Copy, inline 4-color Highlight swatches, Note, Line/All, Close.
 */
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
        shape = RoundedCornerShape(28.dp),
        color = if (glass.isDark) Color(0xFF262629) else Color.White,
        shadowElevation = 8.dp,
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .border(0.8.dp, glass.glassBorder, RoundedCornerShape(28.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = onCopy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("selection_copy_btn")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(20.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                )

                // Inline 4-color highlighter swatches (1-tap highlight, Google Drive style)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    NotePaletteArgb.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(1.5.dp, Color.White, CircleShape)
                                .clickable { onHighlight(argb) }
                                .testTag("highlight_color_btn")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(20.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                )

                TextButton(
                    onClick = onConvertToNote,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Note", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                }

                if (onSelectLine != null) {
                    TextButton(
                        onClick = onSelectLine,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("select_line_btn")
                    ) {
                        Text("Line", style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (onSelectAll != null) {
                    TextButton(
                        onClick = onSelectAll,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("select_all_page_btn")
                    ) {
                        Text("All", style = MaterialTheme.typography.labelLarge)
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear selection", modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = if (selectedWordCount > 1) {
                    "$selectedWordCount words · ${selectedRun.text.replace('\n', ' ')}"
                } else {
                    selectedRun.text.replace('\n', ' ')
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

/**
 * Sleek Google Drive–style floating inspector capsule when tapping an existing highlight:
 * Recolor (4 swatches), Copy text, Add Note, or Delete.
 */
@Composable
fun HighlightActionBar(
    highlight: PdfAnnotationEntity,
    onRecolor: (colorArgb: Int) -> Unit,
    onCopy: () -> Unit,
    onAddNote: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = if (glass.isDark) Color(0xFF262629) else Color.White,
        shadowElevation = 8.dp,
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .border(0.8.dp, glass.glassBorder, RoundedCornerShape(28.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            NotePaletteArgb.forEach { argb ->
                val isSelected = highlight.colorArgb == argb
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                            shape = CircleShape
                        )
                        .clickable { onRecolor(argb) }
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            )
            IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy highlight", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onAddNote, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Note from highlight", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete highlight",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(18.dp))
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
private fun ReaderAnnotationsContent(
    annotations: List<PdfAnnotationEntity>,
    onJumpToPage: (Int) -> Unit,
    onEditNote: (PdfAnnotationEntity) -> Unit,
    onDeleteAnnotation: (Long) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Notes & Highlights (${annotations.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(36.dp).testTag("reader_side_pane_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close notes & highlights",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        if (annotations.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 36.dp, horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "No notes or highlights yet",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Long-press any word on a page to select, highlight, copy, or pin a margin note.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(annotations, key = { it.id }) { ann ->
                    val isNote = ann.kind == AnnotationKind.NOTE
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = {
                            onJumpToPage(ann.pageIndex)
                            if (isNote) onEditNote(ann)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(ann.colorArgb)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isNote) Icons.AutoMirrored.Rounded.StickyNote2 else Icons.Rounded.FormatColorFill,
                                    contentDescription = null,
                                    tint = Color(0xFF281D18),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isNote) ann.noteText else "\"${ann.selectedText}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Page ${ann.pageIndex + 1} · ${if (isNote) "Sticky Note" else "Highlight"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteAnnotation(ann.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Native Material 3 ModalBottomSheet for phones so the PDF viewer, top bar,
 * and bottom bar stay 100% full width and never shift sideways.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderAnnotationsBottomSheet(
    annotations: List<PdfAnnotationEntity>,
    onJumpToPage: (Int) -> Unit,
    onEditNote: (PdfAnnotationEntity) -> Unit,
    onDeleteAnnotation: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("reader_annotations_bottom_sheet")
    ) {
        ReaderAnnotationsContent(
            annotations = annotations,
            onJumpToPage = { p ->
                onDismiss()
                onJumpToPage(p)
            },
            onEditNote = onEditNote,
            onDeleteAnnotation = onDeleteAnnotation,
            onClose = onDismiss,
            modifier = Modifier.padding(bottom = 12.dp)
        )
    }
}

/**
 * Opaque docked side pane for wide tablets only (>= 720dp).
 */
@Composable
fun ReaderAnnotationsSidePane(
    annotations: List<PdfAnnotationEntity>,
    onJumpToPage: (Int) -> Unit,
    onEditNote: (PdfAnnotationEntity) -> Unit,
    onDeleteAnnotation: (Long) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxHeight()
            .testTag("reader_tablet_side_pane")
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            )
            ReaderAnnotationsContent(
                annotations = annotations,
                onJumpToPage = onJumpToPage,
                onEditNote = onEditNote,
                onDeleteAnnotation = onDeleteAnnotation,
                onClose = onClose,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(top = 56.dp)
            )
        }
    }
}
