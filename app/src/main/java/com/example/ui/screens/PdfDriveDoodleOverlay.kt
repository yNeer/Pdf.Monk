package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PanToolAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.FilterChip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pdf.DoodleStroke
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkUiIcons
import com.example.ui.theme.LocalMonkGlass
import kotlin.math.hypot

enum class DriveDoodleTool {
    PAN,
    PEN,
    HIGHLIGHTER,
    ERASER
}

data class DoodlePresetColor(
    val name: String,
    val color: Color
)

val DriveDoodlePalette = listOf(
    DoodlePresetColor("Ink", Color(0xFF1F1F1F)),
    DoodlePresetColor("Saffron", Color(0xFFF95B0E)),
    DoodlePresetColor("Crimson", Color(0xFFE53935)),
    DoodlePresetColor("Cobalt", Color(0xFF1E88E5)),
    DoodlePresetColor("Emerald", Color(0xFF2E7D32)),
    DoodlePresetColor("Highlight Yellow", Color(0xFFFBC02D)),
    DoodlePresetColor("Violet", Color(0xFF8E24AA))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriveDoodleTopBar(
    canUndo: Boolean,
    canRedo: Boolean,
    hasAnyStrokes: Boolean,
    saving: Boolean,
    onClose: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearCurrentPage: () -> Unit,
    onSaveCopy: () -> Unit,
    onSaveOverwrite: () -> Unit
) {
    var saveMenuExpanded by remember { mutableStateOf(false) }

    TopAppBar(
        title = {
            Text(
                text = "Annotate",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        navigationIcon = {
            MonkSquircleIconButton(
                onClick = onClose,
                icon = Icons.Rounded.Close,
                contentDescription = "Exit doodle mode",
                modifier = Modifier
                    .padding(start = 6.dp)
                    .testTag("doodle_close")
            )
        },
        actions = {
            MonkSquircleIconButton(
                onClick = onUndo,
                icon = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "Undo stroke",
                enabled = canUndo && !saving,
                modifier = Modifier.testTag("doodle_undo")
            )
            MonkSquircleIconButton(
                onClick = onRedo,
                icon = Icons.AutoMirrored.Rounded.Redo,
                contentDescription = "Redo stroke",
                enabled = canRedo && !saving,
                modifier = Modifier.testTag("doodle_redo")
            )
            MonkSquircleIconButton(
                onClick = onClearCurrentPage,
                icon = Icons.Rounded.DeleteSweep,
                contentDescription = "Clear doodles on current page",
                enabled = hasAnyStrokes && !saving,
                modifier = Modifier.testTag("doodle_clear_page")
            )
            Box(modifier = Modifier.padding(end = 8.dp, start = 2.dp)) {
                MonkPrimaryButton(
                    onClick = { saveMenuExpanded = true },
                    enabled = hasAnyStrokes && !saving,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("doodle_save_button")
                ) {
                    Text(if (saving) "Saving..." else "Save", fontWeight = FontWeight.Bold)
                }
                DropdownMenu(
                    expanded = saveMenuExpanded,
                    onDismissRequest = { saveMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Save") },
                        onClick = {
                            saveMenuExpanded = false
                            onSaveOverwrite()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Save as copy") },
                        onClick = {
                            saveMenuExpanded = false
                            onSaveCopy()
                        }
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = LocalMonkGlass.current.navIslandSurface.copy(alpha = 0.96f),
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
fun PageDoodleCanvasOverlay(
    pageIndex: Int,
    doodleActive: Boolean,
    activeTool: DriveDoodleTool,
    penColor: Color,
    strokeWidthFraction: Float,
    committedStrokes: List<DoodleStroke>,
    onCommitStroke: (DoodleStroke) -> Unit,
    onEraseAt: (pageIndex: Int, normX: Float, normY: Float) -> Unit,
    modifier: Modifier = Modifier,
    stylusOnlyInk: Boolean = false
) {
    val activePoints = remember(pageIndex) { mutableStateListOf<Pair<Float, Float>>() }
    val drawInputEnabled = doodleActive && activeTool != DriveDoodleTool.PAN

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (drawInputEnabled) {
                    Modifier
                        .pointerInput(pageIndex, activeTool, penColor, strokeWidthFraction, stylusOnlyInk) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                val isStylus = firstDown.type == PointerType.Stylus || firstDown.type == PointerType.Eraser
                                if (stylusOnlyInk && !isStylus) {
                                    // Palm/finger rejection: ignore non-stylus down so page pan/scroll remains smooth
                                    return@awaitEachGesture
                                }
                                val w = size.width.coerceAtLeast(1).toFloat()
                                val h = size.height.coerceAtLeast(1).toFloat()
                                val startNx = (firstDown.position.x / w).coerceIn(0f, 1f)
                                val startNy = (firstDown.position.y / h).coerceIn(0f, 1f)
                                val useEraser = activeTool == DriveDoodleTool.ERASER || firstDown.type == PointerType.Eraser

                                if (useEraser) {
                                    firstDown.consume()
                                    onEraseAt(pageIndex, startNx, startNy)
                                    while (true) {
                                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == firstDown.id } ?: break
                                        if (!change.pressed) break
                                        change.consume()
                                        onEraseAt(pageIndex, (change.position.x / w).coerceIn(0f, 1f), (change.position.y / h).coerceIn(0f, 1f))
                                    }
                                } else {
                                    firstDown.consume()
                                    activePoints.clear()
                                    activePoints.add(startNx to startNy)
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == firstDown.id } ?: break
                                            if (!change.pressed) break
                                            change.consume()
                                            @Suppress("DEPRECATION")
                                            change.historical.forEach { hPt ->
                                                val hnx = (hPt.position.x / w).coerceIn(0f, 1f)
                                                val hny = (hPt.position.y / h).coerceIn(0f, 1f)
                                                val prev = activePoints.lastOrNull()
                                                if (prev == null || hypot(hnx - prev.first, hny - prev.second) > 0.002f) {
                                                    activePoints.add(hnx to hny)
                                                }
                                            }
                                            val nx = (change.position.x / w).coerceIn(0f, 1f)
                                            val ny = (change.position.y / h).coerceIn(0f, 1f)
                                            val last = activePoints.lastOrNull()
                                            if (last == null || hypot(nx - last.first, ny - last.second) > 0.0025f) {
                                                activePoints.add(nx to ny)
                                            }
                                        }
                                    } finally {
                                        if (activePoints.isNotEmpty()) {
                                            val isHl = activeTool == DriveDoodleTool.HIGHLIGHTER
                                            val effectiveWidth = if (isHl) strokeWidthFraction * 2.4f else strokeWidthFraction
                                            onCommitStroke(
                                                DoodleStroke(
                                                    pageIndex = pageIndex,
                                                    points = activePoints.toList(),
                                                    colorArgb = penColor.toArgb(),
                                                    strokeWidthFraction = effectiveWidth,
                                                    isHighlighter = isHl
                                                )
                                            )
                                            activePoints.clear()
                                        }
                                    }
                                }
                            }
                        }
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            fun drawDoodleStroke(
                pts: List<Pair<Float, Float>>,
                color: Color,
                widthFrac: Float,
                highlighter: Boolean
            ) {
                if (pts.isEmpty()) return
                val strokePx = (widthFrac * w).coerceAtLeast(2.5f)
                val alphaColor = if (highlighter) color.copy(alpha = 0.36f) else color
                if (pts.size == 1) {
                    val c = Offset(pts[0].first * w, pts[0].second * h)
                    drawCircle(color = alphaColor, radius = strokePx / 2f, center = c)
                } else {
                    val path = Path().apply {
                        moveTo(pts[0].first * w, pts[0].second * h)
                        for (i in 1 until pts.size) {
                            val prev = pts[i - 1]
                            val cur = pts[i]
                            val midX = ((prev.first + cur.first) * 0.5f) * w
                            val midY = ((prev.second + cur.second) * 0.5f) * h
                            quadraticTo(prev.first * w, prev.second * h, midX, midY)
                        }
                        lineTo(pts.last().first * w, pts.last().second * h)
                    }
                    drawPath(
                        path = path,
                        color = alphaColor,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            committedStrokes.forEach { stroke ->
                drawDoodleStroke(
                    pts = stroke.points,
                    color = Color(stroke.colorArgb),
                    widthFrac = stroke.strokeWidthFraction,
                    highlighter = stroke.isHighlighter
                )
            }

            if (activePoints.isNotEmpty()) {
                val isHl = activeTool == DriveDoodleTool.HIGHLIGHTER
                val effectiveWidth = if (isHl) strokeWidthFraction * 2.4f else strokeWidthFraction
                drawDoodleStroke(
                    pts = activePoints,
                    color = penColor,
                    widthFrac = effectiveWidth,
                    highlighter = isHl
                )
            }
        }
    }
}

@Composable
fun DriveDoodleBottomDock(
    visible: Boolean,
    activeTool: DriveDoodleTool,
    penColor: Color,
    strokeWidthFraction: Float,
    onSelectTool: (DriveDoodleTool) -> Unit,
    onSelectColor: (Color) -> Unit,
    onSelectWidth: (Float) -> Unit,
    modifier: Modifier = Modifier,
    stylusOnlyInk: Boolean = false,
    onToggleStylusOnly: (Boolean) -> Unit = {},
    shapeSnapEnabled: Boolean = true,
    onToggleShapeSnap: (Boolean) -> Unit = {}
) {
    val glass = LocalMonkGlass.current
    val widthPresets = remember { listOf(0.0045f to 5.dp, 0.009f to 9.dp, 0.016f to 14.dp) }
    var brushPanelExpanded by remember(activeTool) {
        mutableStateOf(activeTool == DriveDoodleTool.PEN || activeTool == DriveDoodleTool.HIGHLIGHTER)
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = stylusOnlyInk && activeTool != DriveDoodleTool.PAN,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF2B2019).copy(alpha = 0.94f),
                    modifier = Modifier
                        .border(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable { onToggleStylusOnly(false) }
                ) {
                    Text(
                        text = "Stylus-only active · tap here to draw with finger",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFFBF8),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = brushPanelExpanded && (activeTool == DriveDoodleTool.PEN || activeTool == DriveDoodleTool.HIGHLIGHTER),
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                val widthPercent = (((strokeWidthFraction - 0.002f) / 0.022f) * 100f).toInt().coerceIn(5, 100)
                val isHighlighter = activeTool == DriveDoodleTool.HIGHLIGHTER
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1F1713).copy(alpha = 0.96f),
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .widthIn(max = 340.dp)
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFFFC29E).copy(alpha = 0.30f), RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Live Brush Stroke Preview Canvas
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF281D17))
                                .border(0.7.dp, Color(0xFF836350).copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .padding(horizontal = 20.dp)
                            ) {
                                val strokePx = (strokeWidthFraction * 1650f).coerceIn(3f, if (isHighlighter) 32f else 22f)
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(0f, size.height * 0.65f)
                                    cubicTo(
                                        size.width * 0.28f, size.height * 0.05f,
                                        size.width * 0.68f, size.height * 0.98f,
                                        size.width, size.height * 0.38f
                                    )
                                }
                                drawPath(
                                    path = path,
                                    color = if (isHighlighter) penColor.copy(alpha = 0.48f) else penColor,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = strokePx,
                                        cap = if (isHighlighter) androidx.compose.ui.graphics.StrokeCap.Butt else androidx.compose.ui.graphics.StrokeCap.Round
                                    )
                                )
                            }
                        }

                        // -  Slider  +  Size Control
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "−",
                                color = Color(0xFFE6D2C5),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        onSelectWidth((strokeWidthFraction - 0.002f).coerceIn(0.002f, 0.024f))
                                    }
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                            androidx.compose.material3.Slider(
                                value = strokeWidthFraction.coerceIn(0.002f, 0.024f),
                                onValueChange = { onSelectWidth(it) },
                                valueRange = 0.002f..0.024f,
                                colors = androidx.compose.material3.SliderDefaults.colors(
                                    thumbColor = Color(0xFFFF7A33),
                                    activeTrackColor = Color(0xFFFF5E14),
                                    inactiveTrackColor = Color(0xFF423128)
                                ),
                                modifier = Modifier.weight(1f).testTag("doodle_width_slider")
                            )
                            Text(
                                text = "$widthPercent",
                                color = Color(0xFFFFFBF8),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF33251D))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                            Text(
                                text = "+",
                                color = Color(0xFFE6D2C5),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        onSelectWidth((strokeWidthFraction + 0.002f).coerceIn(0.002f, 0.024f))
                                    }
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }

                        // Color Swatch Row (all 7 colors fit cleanly without clipping)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DriveDoodlePalette.forEach { swatch ->
                                val selected = penColor == swatch.color
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(swatch.color)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.2.dp,
                                            color = if (selected) Color(0xFFFFFBF8) else Color(0xFF836350).copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectColor(swatch.color) }
                                        .testTag("doodle_color_${swatch.name.lowercase().replace(' ', '_')}")
                                ) {}
                            }
                        }

                        // Quick Preset Dots + Stylus/Snap Row (all visible, never clipped)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                widthPresets.forEachIndexed { idx, (frac, dotDp) ->
                                    val activeSize = kotlin.math.abs(strokeWidthFraction - frac) < 0.0022f
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (activeSize) Color(0xFFFF5E14).copy(alpha = 0.28f)
                                                else Color(0xFF281D17)
                                            )
                                            .clickable { onSelectWidth(frac) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("doodle_size_$idx")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(dotDp)
                                                .clip(CircleShape)
                                                .background(if (activeSize) Color(0xFFFF7A33) else Color(0xFFE6D2C5))
                                        )
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = stylusOnlyInk,
                                    onClick = { onToggleStylusOnly(!stylusOnlyInk) },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(13.dp)) },
                                    label = { Text("Stylus", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("doodle_stylus_only_chip")
                                )
                                FilterChip(
                                    selected = shapeSnapEnabled,
                                    onClick = { onToggleShapeSnap(!shapeSnapEnabled) },
                                    label = { Text("Snap", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("doodle_shape_snap_chip")
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = glass.navIslandSurface,
                shadowElevation = 14.dp,
                modifier = Modifier
                    .shadow(12.dp, RoundedCornerShape(28.dp), spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(28.dp))
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DoodleToolChip(
                        label = "Scroll",
                        icon = Icons.Rounded.PanToolAlt,
                        selected = activeTool == DriveDoodleTool.PAN,
                        onClick = { onSelectTool(DriveDoodleTool.PAN) },
                        testTag = "doodle_tool_pan"
                    )
                    DoodleToolChip(
                        label = "Pen",
                        icon = MonkUiIcons.CalligraphyNib,
                        selected = activeTool == DriveDoodleTool.PEN,
                        onClick = {
                            if (activeTool == DriveDoodleTool.PEN) {
                                brushPanelExpanded = !brushPanelExpanded
                            } else {
                                onSelectTool(DriveDoodleTool.PEN)
                            }
                        },
                        testTag = "doodle_tool_pen"
                    )
                    DoodleToolChip(
                        label = "Highlight",
                        icon = Icons.Rounded.BorderColor,
                        selected = activeTool == DriveDoodleTool.HIGHLIGHTER,
                        onClick = {
                            if (activeTool == DriveDoodleTool.HIGHLIGHTER) {
                                brushPanelExpanded = !brushPanelExpanded
                            } else {
                                onSelectTool(DriveDoodleTool.HIGHLIGHTER)
                            }
                        },
                        testTag = "doodle_tool_highlighter"
                    )
                    DoodleToolChip(
                        label = "Eraser",
                        icon = Icons.Rounded.AutoFixNormal,
                        selected = activeTool == DriveDoodleTool.ERASER,
                        onClick = { onSelectTool(DriveDoodleTool.ERASER) },
                        testTag = "doodle_tool_eraser"
                    )
                }
            }
        }
    }
}

@Composable
private fun DoodleToolChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "doodleToolScale"
    )
    val shape = RoundedCornerShape(20.dp)
    val pillBrush = if (selected) {
        Brush.horizontalGradient(listOf(Color(0xFFFF7A29), Color(0xFFE04900)))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(pillBrush, shape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
