package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.VaultEntity
import com.example.ui.MainViewModel
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkTagBadge
import com.example.ui.theme.SuccessEmerald
import java.io.File
import kotlin.math.roundToInt

/**
 * Completely redesigned Visual + Text Compare PDF studio:
 * - Clean Baseline (PDF 1) & Revised (PDF 2) pickers with 1-tap Swap
 * - Large interactive zoomable viewer (Diff / Split / PDF 1 / PDF 2) with pinch, pan, double-tap & Fullscreen expand
 * - Page-by-page navigation & 1-tap Side-by-Side Comparison PDF export (PDF 1 + PDF 2 [+ Diff])
 */
@Composable
fun ComparePdfToolPanel(
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit,
    viewModel: MainViewModel
) {
    var rightDoc by remember(documents) {
        mutableStateOf(
            documents.firstOrNull { it.id != selectedDoc?.id }
                ?: documents.getOrNull(1)
                ?: documents.firstOrNull()
        )
    }
    var diffPageIdx by remember { mutableIntStateOf(0) }
    var viewMode by remember { mutableIntStateOf(0) } // 0=Diff, 1=Split, 2=PDF 1, 3=PDF 2
    var includeDiffInExport by remember { mutableStateOf(true) }
    var fullscreenOpen by remember { mutableStateOf(false) }
    var isRendering by remember { mutableStateOf(false) }
    var visualTriple by remember(selectedDoc?.id, rightDoc?.id, diffPageIdx) {
        mutableStateOf<Triple<Bitmap?, Bitmap?, Bitmap?>?>(null)
    }

    val maxPages = maxOf(selectedDoc?.pageCount ?: 1, rightDoc?.pageCount ?: 1).coerceAtLeast(1)
    LaunchedEffect(maxPages) {
        if (diffPageIdx >= maxPages) diffPageIdx = (maxPages - 1).coerceAtLeast(0)
    }

    LaunchedEffect(selectedDoc?.id, rightDoc?.id, diffPageIdx) {
        val left = selectedDoc
        val right = rightDoc
        if (left != null && right != null) {
            isRendering = true
            visualTriple = runCatching {
                viewModel.advancedEngine.renderVisualDiffOverlay(
                    File(left.filePath),
                    File(right.filePath),
                    diffPageIdx
                )
            }.getOrNull()
            isRendering = false
        } else {
            visualTriple = null
            isRendering = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Clean PDF 1 / PDF 2 Picker with Swap button
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultPdfPickerCard("PDF 1 · Baseline", selectedDoc, documents, onSelectDoc, onImportExternal)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(34.dp)
                            .clickable(enabled = selectedDoc != null && rightDoc != null) {
                                val oldLeft = selectedDoc
                                val oldRight = rightDoc
                                if (oldLeft != null && oldRight != null) {
                                    onSelectDoc(oldRight)
                                    rightDoc = oldLeft
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Swap PDF 1 and PDF 2",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                VaultPdfPickerCard("PDF 2 · Revised", rightDoc, documents, { rightDoc = it }, onImportExternal)
            }
        }

        // 2. Large Interactive Visual Comparison Card
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Visual Compare",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonkTagBadge(
                            text = "Page ${diffPageIdx + 1}/$maxPages",
                            accent = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = { fullscreenOpen = true },
                            enabled = visualTriple != null,
                            modifier = Modifier.size(32.dp).testTag("compare_expand_fullscreen")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Expand visual compare",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                MonkSegmentedSwitch(
                    options = listOf("Diff", "Split", "PDF 1", "PDF 2"),
                    selectedIndex = viewMode,
                    onSelect = { viewMode = it },
                    modifier = Modifier.fillMaxWidth(),
                    testTagPrefix = "compare_mode_tab"
                )

                ZoomableCompareCanvas(
                    triple = visualTriple,
                    viewMode = viewMode,
                    isLoading = isRendering,
                    heightModifier = Modifier.fillMaxWidth().height(380.dp)
                )

                // Page Navigation Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonkGlassButton(
                        onClick = { if (diffPageIdx > 0) diffPageIdx-- },
                        enabled = diffPageIdx > 0,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Prev", style = MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        text = "Page ${diffPageIdx + 1} of $maxPages",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MonkGlassButton(
                        onClick = { if (diffPageIdx < maxPages - 1) diffPageIdx++ },
                        enabled = diffPageIdx < maxPages - 1,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Next", style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // 3. Export Format & Actions Card
        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Comparison PDF Report",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !includeDiffInExport,
                        onClick = { includeDiffInExport = false },
                        label = { Text("PDF 1 + PDF 2") }
                    )
                    FilterChip(
                        selected = includeDiffInExport,
                        onClick = { includeDiffInExport = true },
                        label = { Text("PDF 1 + PDF 2 + Diff") }
                    )
                }
                MonkPrimaryButton(
                    onClick = {
                        val left = selectedDoc
                        val right = rightDoc
                        if (left != null && right != null) {
                            viewModel.runCompare(left, right)
                        }
                    },
                    enabled = selectedDoc != null && rightDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_compare")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Compare Page-by-Page")
                }
                MonkGlassButton(
                    onClick = {
                        val left = selectedDoc
                        val right = rightDoc
                        if (left != null && right != null) {
                            viewModel.runSaveComparisonPdf(left, right, includeDiffOverlay = includeDiffInExport)
                        }
                    },
                    enabled = selectedDoc != null && rightDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("save_comparison_pdf")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (includeDiffInExport) "Save PDF 1 + PDF 2 + Diff" else "Save PDF 1 + PDF 2 Report")
                }
            }
        }
    }

    // Fullscreen Expandable Zoom Viewer Dialog
    if (fullscreenOpen) {
        Dialog(
            onDismissRequest = { fullscreenOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Visual Compare · Page ${diffPageIdx + 1}/$maxPages",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Pinch or double-tap to zoom · drag to pan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { fullscreenOpen = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close fullscreen")
                        }
                    }

                    MonkSegmentedSwitch(
                        options = listOf("Diff", "Split", "PDF 1", "PDF 2"),
                        selectedIndex = viewMode,
                        onSelect = { viewMode = it },
                        modifier = Modifier.fillMaxWidth()
                    )

                    ZoomableCompareCanvas(
                        triple = visualTriple,
                        viewMode = viewMode,
                        isLoading = isRendering,
                        heightModifier = Modifier.fillMaxWidth().weight(1f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonkGlassButton(
                            onClick = { if (diffPageIdx > 0) diffPageIdx-- },
                            enabled = diffPageIdx > 0
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                            Text("Prev")
                        }
                        Text(
                            text = "Page ${diffPageIdx + 1} / $maxPages",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        MonkGlassButton(
                            onClick = { if (diffPageIdx < maxPages - 1) diffPageIdx++ },
                            enabled = diffPageIdx < maxPages - 1
                        ) {
                            Text("Next")
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableCompareCanvas(
    triple: Triple<Bitmap?, Bitmap?, Bitmap?>?,
    viewMode: Int,
    isLoading: Boolean,
    heightModifier: Modifier
) {
    var scale by remember(viewMode) { mutableFloatStateOf(1f) }
    var pan by remember(viewMode) { mutableStateOf(Offset.Zero) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = heightModifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1A1A1D))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .pointerInput(viewMode) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                pan = Offset.Zero
                            } else {
                                scale = 2.2f
                            }
                        }
                    )
                }
                .pointerInput(viewMode) {
                    detectTransformGestures { _, panDelta, zoomDelta, _ ->
                        val nextScale = (scale * zoomDelta).coerceIn(1f, 4f)
                        scale = nextScale
                        pan = if (nextScale > 1.02f) {
                            Offset(
                                x = (pan.x + panDelta.x).coerceIn(-1200f, 1200f),
                                y = (pan.y + panDelta.y).coerceIn(-1200f, 1200f)
                            )
                        } else {
                            Offset.Zero
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                triple == null -> Text(
                    text = "Select PDF 1 and PDF 2 to preview",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray
                )
                else -> {
                    val (leftBmp, rightBmp, diffBmp) = triple
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = pan.x
                                translationY = pan.y
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when (viewMode) {
                            0 -> SingleBitmapPreview(diffBmp ?: leftBmp ?: rightBmp, if (diffBmp != null) "Diff Overlay (Coral = changed)" else "No overlap")
                            1 -> Row(
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    SingleBitmapPreview(leftBmp, "PDF 1")
                                }
                                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    SingleBitmapPreview(rightBmp, "PDF 2")
                                }
                            }
                            2 -> SingleBitmapPreview(leftBmp, "PDF 1")
                            else -> SingleBitmapPreview(rightBmp, "PDF 2")
                        }
                    }
                }
            }
        }

        // Compact Zoom Controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    val next = (scale - 0.5f).coerceIn(1f, 4f)
                    scale = next
                    if (next <= 1.02f) pan = Offset.Zero
                },
                enabled = scale > 1f,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
            }
            Text(
                text = "${(scale * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (scale > 1.05f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        scale = 1f
                        pan = Offset.Zero
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
            IconButton(
                onClick = { scale = (scale + 0.5f).coerceIn(1f, 4f) },
                enabled = scale < 4f,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
            }
            if (scale > 1.05f) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable {
                        scale = 1f
                        pan = Offset.Zero
                    }
                )
            }
        }
    }
}

@Composable
private fun SingleBitmapPreview(bmp: Bitmap?, label: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text("No page", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color.Black.copy(alpha = 0.62f),
            modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}
