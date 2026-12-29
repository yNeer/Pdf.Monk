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
import android.speech.tts.Voice
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
                                    .background(if (colorMode == ReaderColorMode.SMART_DARK) Color(0xFF1F1713) else Color.White)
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
@OptIn(ExperimentalMaterial3Api::class)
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
    val speeds = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }

    var activePage by remember(file.absolutePath) { mutableIntStateOf(startPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))) }
    var isPlaying by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var statusText by remember { mutableStateOf("Ready to read aloud") }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    var currentPageText by remember { mutableStateOf("") }
    var charOffset by remember { mutableIntStateOf(0) }
    var baseOffset by remember { mutableIntStateOf(0) }
    var spokenSnippet by remember { mutableStateOf("") }
    var fullPlayerOpen by remember { mutableStateOf(false) }
    var voicePickerOpen by remember { mutableStateOf(false) }
    var availableVoices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var selectedVoiceName by remember { mutableStateOf("") }

    fun speakFromOffset(targetPage: Int, text: String, startChar: Int, autoContinue: Boolean) {
        val safePage = targetPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        val safeStart = startChar.coerceIn(0, text.length)
        val tts = ttsInstance
        if (tts == null || !ttsReady) {
            statusText = "Speech engine unavailable on device"
            isPlaying = false
            return
        }
        val slice = text.substring(safeStart)
        if (slice.isBlank()) {
            if (autoContinue && safePage + 1 < pageCount) {
                activePage = safePage + 1
                onPageChanged(activePage)
                scope.launch {
                    val nextText = PdfTextOverlayExtractor.extractPagePlainText(file, activePage)
                    currentPageText = nextText
                    charOffset = 0
                    baseOffset = 0
                    speakFromOffset(activePage, nextText, 0, autoContinue = true)
                }
            } else {
                statusText = "Finished reading"
                isPlaying = false
            }
            return
        }
        baseOffset = safeStart
        charOffset = safeStart
        spokenSnippet = slice.take(120).replace('\n', ' ').trim()
        scope.launch(Dispatchers.Main) {
            tts.setSpeechRate(speed)
            val chunks = slice.chunked(3200)
            statusText = "Reading page ${safePage + 1} of $pageCount"
            isPlaying = true
            chunks.forEachIndexed { idx, chunk ->
                val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                val id = if (idx == chunks.lastIndex) "page_end_${safePage}_${safeStart}" else "page_part_${safePage}_${idx}_${safeStart}"
                tts.speak(chunk, mode, null, id)
            }
        }
    }

    fun speakPage(targetPage: Int, autoContinue: Boolean) {
        val safePage = targetPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        activePage = safePage
        onPageChanged(safePage)
        statusText = "Loading page ${safePage + 1}..."
        scope.launch {
            val text = PdfTextOverlayExtractor.extractPagePlainText(file, safePage)
            currentPageText = text
            charOffset = 0
            baseOffset = 0
            if (text.isBlank()) {
                if (autoContinue && safePage + 1 < pageCount) {
                    speakPage(safePage + 1, autoContinue = true)
                } else {
                    statusText = "No readable text on page ${safePage + 1}"
                    isPlaying = false
                }
                return@launch
            }
            speakFromOffset(safePage, text, 0, autoContinue)
        }
    }

    fun skipByChars(delta: Int) {
        if (currentPageText.isEmpty()) return
        val target = (charOffset + delta).coerceIn(0, (currentPageText.length - 1).coerceAtLeast(0))
        // Snap back to word boundary for cleaner speech
        val snapped = if (delta < 0 && target > 0) {
            val space = currentPageText.lastIndexOf(' ', target)
            if (space >= 0) space + 1 else target
        } else {
            val space = currentPageText.indexOf(' ', target)
            if (space >= 0) space + 1 else target
        }
        speakFromOffset(activePage, currentPageText, snapped, autoContinue = true)
    }

    DisposableEffect(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.getDefault()
                val voices = runCatching {
                    instance?.voices
                        ?.filter { !it.isNetworkConnectionRequired }
                        ?.sortedWith(compareBy({ it.locale.displayName }, { it.name }))
                        .orEmpty()
                }.getOrDefault(emptyList())
                availableVoices = voices
                selectedVoiceName = instance?.voice?.name.orEmpty()
                instance?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                        scope.launch(Dispatchers.Main) {
                            val globalPos = (baseOffset + start).coerceIn(0, currentPageText.length)
                            charOffset = globalPos
                            if (currentPageText.isNotEmpty() && start >= 0 && end > start) {
                                val snippetStart = (globalPos - 24).coerceAtLeast(0)
                                val snippetEnd = (globalPos + 96).coerceAtMost(currentPageText.length)
                                spokenSnippet = currentPageText.substring(snippetStart, snippetEnd)
                                    .replace('\n', ' ')
                                    .trim()
                            }
                        }
                    }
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

    val pageProgress = if (currentPageText.isNotEmpty()) {
        (charOffset.toFloat() / currentPageText.length.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val docProgress = ((activePage + pageProgress) / pageCount.coerceAtLeast(1)).coerceIn(0f, 1f)

    // Compact floating mini player
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = glass.navIslandSurface.copy(alpha = 0.98f),
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .border(1.dp, glass.glassBorder, RoundedCornerShape(20.dp))
            .clickable { fullPlayerOpen = true }
            .testTag("read_aloud_mini_player")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { docProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            )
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
                        text = "Read Aloud · p.${activePage + 1}/$pageCount",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = spokenSnippet.ifBlank { statusText },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { skipByChars(-220) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Replay10, contentDescription = "Back 15 seconds", modifier = Modifier.size(19.dp))
                }
                IconButton(
                    onClick = {
                        val tts = ttsInstance
                        if (isPlaying) {
                            tts?.stop()
                            isPlaying = false
                            statusText = "Paused on page ${activePage + 1}"
                        } else if (currentPageText.isNotBlank()) {
                            speakFromOffset(activePage, currentPageText, charOffset, autoContinue = true)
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
                    onClick = { skipByChars(220) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Forward10, contentDescription = "Forward 15 seconds", modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { fullPlayerOpen = true }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.OpenInFull, contentDescription = "Expand player", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Read Aloud", modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    // Full PdfCraft-style Read Aloud Player Sheet
    if (fullPlayerOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { fullPlayerOpen = false },
            sheetState = sheetState,
            containerColor = glass.navIslandSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Page ${activePage + 1} of $pageCount · $statusText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Live spoken phrase highlight box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = spokenSnippet.ifBlank { "Press play to start reading aloud offline using your device voice." },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Progress bar + estimated remaining
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { docProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                    val remainingChars = (currentPageText.length - charOffset).coerceAtLeast(0)
                    val estSecondsLeft = ((remainingChars / 15.0) / speed).toInt()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Page ${(pageProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("~${estSecondsLeft / 60}:${(estSecondsLeft % 60).toString().padStart(2, '0')} left on page", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Transport controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { speakPage((activePage - 1).coerceAtLeast(0), autoContinue = true) },
                        enabled = activePage > 0
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous page", modifier = Modifier.size(28.dp))
                    }
                    IconButton(onClick = { skipByChars(-220) }) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Back 15s", modifier = Modifier.size(28.dp))
                    }
                    IconButton(
                        onClick = {
                            val tts = ttsInstance
                            if (isPlaying) {
                                tts?.stop()
                                isPlaying = false
                                statusText = "Paused"
                            } else if (currentPageText.isNotBlank()) {
                                speakFromOffset(activePage, currentPageText, charOffset, autoContinue = true)
                            } else {
                                speakPage(activePage, autoContinue = true)
                            }
                        },
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    IconButton(onClick = { skipByChars(220) }) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 15s", modifier = Modifier.size(28.dp))
                    }
                    IconButton(
                        onClick = { speakPage((activePage + 1).coerceAtMost(pageCount - 1), autoContinue = true) },
                        enabled = activePage < pageCount - 1
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next page", modifier = Modifier.size(28.dp))
                    }
                }

                // Speed selector row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Speed", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        speeds.forEach { s ->
                            FilterChip(
                                selected = speed == s,
                                onClick = {
                                    speed = s
                                    ttsInstance?.setSpeechRate(s)
                                    if (isPlaying && currentPageText.isNotBlank()) {
                                        speakFromOffset(activePage, currentPageText, charOffset, autoContinue = true)
                                    }
                                },
                                label = { Text("${s}x", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                // Voice picker button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(glass.glassSurface)
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(14.dp))
                        .clickable { voicePickerOpen = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Voice", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = selectedVoiceName.ifBlank { "Device default offline voice" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("${availableVoices.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    if (voicePickerOpen) {
        AlertDialog(
            onDismissRequest = { voicePickerOpen = false },
            title = { Text("Choose Offline Voice") },
            text = {
                if (availableVoices.isEmpty()) {
                    Text("No extra offline voices found. Using device default TTS voice.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(availableVoices) { voice ->
                            val selected = voice.name == selectedVoiceName
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        ttsInstance?.voice = voice
                                        selectedVoiceName = voice.name
                                        voicePickerOpen = false
                                        if (isPlaying && currentPageText.isNotBlank()) {
                                            speakFromOffset(activePage, currentPageText, charOffset, autoContinue = true)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        voice.locale.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        voice.name,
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
            },
            confirmButton = { TextButton(onClick = { voicePickerOpen = false }) { Text("Done") } }
        )
    }
}
