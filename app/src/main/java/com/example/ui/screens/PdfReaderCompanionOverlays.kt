package com.example.ui.screens

import android.graphics.Bitmap
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.pdf.PdfMonkEngine
import com.example.pdf.PdfOutlineBookmark
import com.example.pdf.PdfTextOverlayExtractor
import com.example.pdf.ReaderColorMode
import com.example.ui.theme.LocalMonkGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * PdfCraft-inspired Pages Thumbnail Grid modal: shows every page at a glance with the current
 * page highlighted in Saffron and amber badges marking pages that match the active search query.
 */
@Composable
fun PagesThumbnailGridDialog(
    file: File,
    engine: PdfMonkEngine,
    pageCount: Int,
    currentPage: Int,
    colorMode: ReaderColorMode,
    searchHitPages: Set<Int>,
    onSelectPage: (Int) -> Unit,
    onOpenJumpInput: () -> Unit,
    onDismiss: () -> Unit
) {
    val thumbs = remember(file.absolutePath, colorMode) { mutableStateMapOf<Int, Bitmap>() }
    val glass = LocalMonkGlass.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(min = 320.dp, max = 660.dp),
            shape = RoundedCornerShape(24.dp),
            color = glass.navIslandSurface,
            shadowElevation = 18.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Pages ($pageCount)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onDismiss(); onOpenJumpInput() }) {
                        Text("Go to #")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close pages grid")
                    }
                }
                HorizontalDivider(color = glass.glassBorder)

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 118.dp),
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("pages_thumbnail_grid")
                ) {
                    items(count = pageCount, key = { it }) { pageIdx ->
                        val bmp = thumbs[pageIdx]
                        LaunchedEffect(file.absolutePath, pageIdx, colorMode) {
                            if (thumbs[pageIdx] == null) {
                                val rendered = engine.renderPageBitmap(
                                    file = file,
                                    pageIndex = pageIdx,
                                    maxWidthPx = 300,
                                    colorMode = colorMode
                                )
                                if (rendered != null) thumbs[pageIdx] = rendered
                            }
                        }
                        val isCurrent = pageIdx == currentPage
                        val hasSearchHit = searchHitPages.contains(pageIdx)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectPage(pageIdx)
                                    onDismiss()
                                }
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.72f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (colorMode == ReaderColorMode.SMART_DARK) Color(0xFF1C1C20) else Color.White)
                                    .border(
                                        width = if (isCurrent) 2.5.dp else 1.dp,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else glass.glassBorder,
                                        shape = RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Page ${pageIdx + 1}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize().padding(2.dp)
                                    )
                                } else {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                }
                                if (hasSearchHit) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFD54F)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Search,
                                            contentDescription = "Has search match",
                                            tint = Color(0xFF1D1712),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${pageIdx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Embedded PDF Table of Contents / Outline dialog, adapted from pdfcraft-android's ViewerSheets.
 */
@Composable
fun OutlineBookmarksDialog(
    outline: List<PdfOutlineBookmark>,
    loading: Boolean,
    onJumpToPage: (Int) -> Unit,
    onOpenBookmarksTool: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Table of Contents") },
        text = {
            when {
                loading -> {
                    Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                outline.isEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "This PDF has no embedded outline bookmarks yet.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "Use Bookmarks & TOC in Tools to add clickable chapters and a Table of Contents page.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(outline) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onJumpToPage(item.pageIndex)
                                        onDismiss()
                                    }
                                    .padding(
                                        start = (8 + item.level.coerceIn(0, 4) * 14).dp,
                                        end = 8.dp,
                                        top = 9.dp,
                                        bottom = 9.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (item.level == 0) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "p.${item.pageIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        dismissButton = {
            if (outline.isEmpty()) {
                TextButton(onClick = { onDismiss(); onOpenBookmarksTool() }) {
                    Text("Add Bookmarks")
                }
            }
        }
    )
}

/**
 * Offline Android Text-to-Speech mini player bar inspired by pdfcraft-android's Read Aloud feature.
 * Automatically reads each page aloud and advances page-by-page with speed control.
 */
@Composable
fun ReadAloudMiniPlayer(
    file: File,
    pageCount: Int,
    startPage: Int,
    onPageChanged: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val glass = LocalMonkGlass.current
    val speeds = remember { listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }

    var activePage by remember(file.absolutePath) { mutableIntStateOf(startPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))) }
    var isPlaying by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var statusText by remember { mutableStateOf("Ready to read aloud") }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }

    fun speakPage(targetPage: Int, autoContinue: Boolean) {
        val safePage = targetPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        activePage = safePage
        onPageChanged(safePage)
        statusText = "Loading page ${safePage + 1}..."
        scope.launch {
            val text = PdfTextOverlayExtractor.extractPagePlainText(file, safePage)
            val tts = ttsInstance
            if (tts == null || !ttsReady) {
                statusText = "Speech engine unavailable on device"
                isPlaying = false
                return@launch
            }
            if (text.isBlank()) {
                if (autoContinue && safePage + 1 < pageCount) {
                    speakPage(safePage + 1, autoContinue = true)
                } else {
                    statusText = "No readable text on page ${safePage + 1}"
                    isPlaying = false
                }
                return@launch
            }
            withContext(Dispatchers.Main) {
                tts.setSpeechRate(speed)
                // Android TTS max single utterance length is ~4000 chars; chunk safely
                val chunks = text.chunked(3200)
                statusText = "Reading page ${safePage + 1} of $pageCount"
                isPlaying = true
                chunks.forEachIndexed { idx, chunk ->
                    val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                    val id = if (idx == chunks.lastIndex) "page_end_$safePage" else "page_part_${safePage}_$idx"
                    tts.speak(chunk, mode, null, id)
                }
            }
        }
    }

    DisposableEffect(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.getDefault()
                instance?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onError(utteranceId: String?) {
                        scope.launch(Dispatchers.Main) {
                            statusText = "Speech paused"
                            isPlaying = false
                        }
                    }
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId?.startsWith("page_end_") == true) {
                            scope.launch(Dispatchers.Main) {
                                if (isPlaying && activePage + 1 < pageCount) {
                                    speakPage(activePage + 1, autoContinue = true)
                                } else {
                                    statusText = "Finished reading"
                                    isPlaying = false
                                }
                            }
                        }
                    }
                })
                ttsReady = true
                ttsInstance = instance
                scope.launch(Dispatchers.Main) {
                    speakPage(activePage, autoContinue = true)
                }
            } else {
                scope.launch(Dispatchers.Main) {
                    statusText = "TTS initialization failed"
                }
            }
        }
        onDispose {
            runCatching {
                instance?.stop()
                instance?.shutdown()
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = glass.navIslandSurface.copy(alpha = 0.98f),
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .border(1.dp, glass.glassBorder, RoundedCornerShape(20.dp))
            .testTag("read_aloud_mini_player")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Read Aloud",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { speakPage((activePage - 1).coerceAtLeast(0), autoContinue = true) },
                enabled = activePage > 0,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous page")
            }
            IconButton(
                onClick = {
                    val tts = ttsInstance
                    if (isPlaying) {
                        tts?.stop()
                        isPlaying = false
                        statusText = "Paused on page ${activePage + 1}"
                    } else {
                        speakPage(activePage, autoContinue = true)
                    }
                },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White
                )
            }
            IconButton(
                onClick = { speakPage((activePage + 1).coerceAtMost(pageCount - 1), autoContinue = true) },
                enabled = activePage < pageCount - 1,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next page")
            }
            FilterChip(
                selected = false,
                onClick = {
                    val nextIdx = (speeds.indexOf(speed) + 1) % speeds.size
                    speed = speeds[nextIdx]
                    ttsInstance?.setSpeechRate(speed)
                    if (isPlaying) speakPage(activePage, autoContinue = true)
                },
                label = { Text("${speed}x", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(containerColor = glass.glassSurfaceElevated)
            )
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Read Aloud", modifier = Modifier.size(18.dp))
            }
        }
    }
}
