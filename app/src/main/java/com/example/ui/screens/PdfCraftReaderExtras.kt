package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMonkGlass
import kotlin.math.roundToInt

/**
 * Customizable quick toolbar items inspired by PdfCraft for Android.
 */
enum class QuickToolbarTool(val id: String, val label: String) {
    READ_ALOUD("read_aloud", "Read Aloud"),
    PAGES("pages", "Pages Grid"),
    REFLOW("reflow", "Reading Mode"),
    CONTENTS("contents", "Contents & Bookmarks"),
    THEME("theme", "Color Mode"),
    COMMENTS("comments", "Comment List"),
    DRAW("draw", "Draw & Annotate"),
    FILL_SIGN("fill_sign", "Fill & Sign"),
    CREATE_PDF("create_pdf", "Create PDF"),
    ORGANIZE("organize", "Organize Pages");

    companion object {
        val defaultOrder: List<QuickToolbarTool> = listOf(
            READ_ALOUD, PAGES, REFLOW, CONTENTS, THEME, COMMENTS, DRAW, FILL_SIGN, CREATE_PDF, ORGANIZE
        )

        fun parse(serialized: String): List<QuickToolbarTool> {
            if (serialized.isBlank()) return defaultOrder
            val parsed = serialized.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.id == token.trim() } }
                .distinct()
            return if (parsed.isEmpty()) defaultOrder else parsed
        }

        fun serialize(tools: List<QuickToolbarTool>): String = tools.joinToString(",") { it.id }
    }
}

/**
 * Sheet allowing users to toggle and reorder the viewer's quick toolbar actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeToolbarSheet(
    enabledTools: List<QuickToolbarTool>,
    onSave: (List<QuickToolbarTool>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalMonkGlass.current
    val initialOrdered = remember(enabledTools) {
        val disabled = QuickToolbarTool.entries.filterNot { it in enabledTools }
        enabledTools + disabled
    }
    val itemsState = remember(initialOrdered) {
        mutableStateListOf<Pair<QuickToolbarTool, Boolean>>().apply {
            addAll(initialOrdered.map { it to (it in enabledTools) })
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glass.navIslandSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Customize Toolbar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Choose & reorder quick viewer actions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(
                    onClick = {
                        itemsState.clear()
                        itemsState.addAll(QuickToolbarTool.defaultOrder.map { it to true })
                    }
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Reset")
                }
            }
            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(itemsState, key = { _, pair -> pair.first.id }) { index, (tool, checked) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(glass.glassSurface, RoundedCornerShape(14.dp))
                            .border(1.dp, glass.glassBorder, RoundedCornerShape(14.dp))
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tool.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    val moved = itemsState.removeAt(index)
                                    itemsState.add(index - 1, moved)
                                }
                            },
                            enabled = index > 0,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                if (index < itemsState.lastIndex) {
                                    val moved = itemsState.removeAt(index)
                                    itemsState.add(index + 1, moved)
                                }
                            },
                            enabled = index < itemsState.lastIndex,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                        }
                        Switch(
                            checked = checked,
                            onCheckedChange = { next ->
                                itemsState[index] = tool to next
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                TextButton(
                    onClick = {
                        val selected = itemsState.filter { it.second }.map { it.first }
                        onSave(selected.ifEmpty { QuickToolbarTool.defaultOrder })
                        onDismiss()
                    }
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Floating zoom pill for tablets, DeX, and Chromebooks (PdfCraft-style ZoomButtons).
 */
@Composable
fun PdfReaderZoomButtons(
    zoomScale: Float,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = glass.navIslandSurface.copy(alpha = 0.94f),
        shadowElevation = 6.dp,
        modifier = modifier.border(1.dp, glass.glassBorder, RoundedCornerShape(24.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            IconButton(onClick = onZoomOut, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
            }
            TextButton(onClick = onResetZoom) {
                Text(
                    text = "${(zoomScale * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onZoomIn, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onResetZoom, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.FitScreen, contentDescription = "Fit width", modifier = Modifier.size(18.dp))
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Hide zoom bar", modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

/**
 * Hardware keyboard shortcut handler for PdfReaderScreen (Chromebooks, DeX, Bluetooth keyboards).
 */
fun handlePdfReaderKeyEvent(
    event: KeyEvent,
    onFind: () -> Unit,
    onPrint: () -> Unit,
    onNextPage: () -> Unit,
    onPrevPage: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onEscape: () -> Unit
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    val ctrl = event.isCtrlPressed || event.isMetaPressed
    return when {
        ctrl && event.key == Key.F -> { onFind(); true }
        ctrl && event.key == Key.P -> { onPrint(); true }
        ctrl && (event.key == Key.Equals || event.key == Key.NumPadAdd) -> { onZoomIn(); true }
        ctrl && (event.key == Key.Minus || event.key == Key.NumPadSubtract) -> { onZoomOut(); true }
        ctrl && event.key == Key.Zero -> { onResetZoom(); true }
        event.key == Key.PageDown || event.key == Key.DirectionRight -> { onNextPage(); true }
        event.key == Key.PageUp || event.key == Key.DirectionLeft -> { onPrevPage(); true }
        event.key == Key.Spacebar && !event.isShiftPressed -> { onNextPage(); true }
        event.key == Key.Spacebar && event.isShiftPressed -> { onPrevPage(); true }
        event.key == Key.Equals || event.key == Key.NumPadAdd -> { onZoomIn(); true }
        event.key == Key.Minus || event.key == Key.NumPadSubtract -> { onZoomOut(); true }
        event.key == Key.Zero -> { onResetZoom(); true }
        event.key == Key.Escape -> { onEscape(); true }
        else -> false
    }
}
