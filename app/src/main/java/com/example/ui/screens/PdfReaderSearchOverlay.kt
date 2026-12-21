package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pdf.PdfSearchHit
import com.example.pdf.PdfTextOverlayExtractor
import com.example.ui.theme.LocalMonkGlass
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Streaming in-PDF search state inspired by Google Drive PDF Viewer and pdfcraft-android's SearchState.
 * Case-insensitive by default (`caseSensitive = false`) and searches from the reader's current page,
 * wrapping around while keeping hits sorted in natural reading order.
 */
@Stable
class PdfReaderSearchState(private val scope: CoroutineScope) {
    var query by mutableStateOf("")
    var caseSensitive by mutableStateOf(false)
    var wholeWords by mutableStateOf(false)
    var resultsSheetOpen by mutableStateOf(false)

    val hits = mutableStateListOf<PdfSearchHit>()
    var currentHitIndex by mutableIntStateOf(-1)
        private set
    var searchedPages by mutableIntStateOf(0)
        private set
    var totalPages by mutableIntStateOf(0)
        private set
    var running by mutableStateOf(false)
        private set
    var hasSearchedOnce by mutableStateOf(false)
        private set

    private var job: Job? = null

    val currentHit: PdfSearchHit?
        get() = hits.getOrNull(currentHitIndex)

    val matchingPageCount: Int
        get() = hits.map { it.pageIndex }.distinct().size

    val hitPageSet: Set<Int>
        get() = hits.mapTo(HashSet()) { it.pageIndex }

    fun hitsOnPage(pageIndex: Int): List<Pair<Int, PdfSearchHit>> {
        if (hits.isEmpty()) return emptyList()
        val result = mutableListOf<Pair<Int, PdfSearchHit>>()
        for (i in hits.indices) {
            if (hits[i].pageIndex == pageIndex) result.add(i to hits[i])
        }
        return result
    }

    fun run(
        sourceFile: File,
        newQuery: String,
        pageCount: Int,
        fromPage: Int,
        debounceMs: Long = 0L,
        onFirstHit: (PdfSearchHit) -> Unit
    ) {
        job?.cancel()
        query = newQuery
        hits.clear()
        currentHitIndex = -1
        searchedPages = 0
        totalPages = pageCount.coerceAtLeast(0)
        val trimmed = newQuery.trim()
        if (trimmed.isEmpty() || pageCount <= 0 || !sourceFile.exists()) {
            running = false
            hasSearchedOnce = false
            resultsSheetOpen = false
            return
        }

        running = true
        hasSearchedOnce = true
        val caseFlag = caseSensitive
        val wordFlag = wholeWords
        val safeFrom = fromPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))

        job = scope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            if (!isActive) return@launch

            var announced = false
            withContext(Dispatchers.IO) {
                runCatching {
                    PDDocument.load(sourceFile).use { doc ->
                        val actualPages = doc.numberOfPages.coerceAtLeast(1)
                        withContext(Dispatchers.Main) { totalPages = actualPages }
                        for (k in 0 until actualPages) {
                            if (!isActive) return@use
                            val pageIdx = (safeFrom + k) % actualPages
                            val pageHits = PdfTextOverlayExtractor.searchPageHitsFromDoc(
                                doc = doc,
                                pageIndexZeroBased = pageIdx,
                                query = trimmed,
                                caseSensitive = caseFlag,
                                wholeWords = wordFlag
                            )
                            withContext(Dispatchers.Main) {
                                if (!isActive) return@withContext
                                if (pageHits.isNotEmpty()) {
                                    // Keep hits in ascending reading order regardless of starting page
                                    val insertAt = hits.indexOfFirst { it.pageIndex > pageIdx }
                                        .let { if (it < 0) hits.size else it }
                                    hits.addAll(insertAt, pageHits)
                                    if (currentHitIndex >= insertAt) {
                                        currentHitIndex += pageHits.size
                                    }
                                    if (!announced) {
                                        announced = true
                                        currentHitIndex = insertAt
                                        onFirstHit(pageHits.first())
                                    }
                                }
                                searchedPages = k + 1
                            }
                        }
                    }
                }
            }
            if (isActive) {
                running = false
            }
        }
    }

    fun step(forward: Boolean): PdfSearchHit? {
        if (hits.isEmpty()) return null
        currentHitIndex = if (currentHitIndex < 0) {
            0
        } else {
            (currentHitIndex + if (forward) 1 else -1).mod(hits.size)
        }
        return hits[currentHitIndex]
    }

    fun select(index: Int): PdfSearchHit? {
        if (index !in hits.indices) return null
        currentHitIndex = index
        return hits[index]
    }

    fun clear() {
        job?.cancel()
        query = ""
        hits.clear()
        currentHitIndex = -1
        searchedPages = 0
        running = false
        hasSearchedOnce = false
        resultsSheetOpen = false
    }
}

/**
 * Draws Google Drive / PdfCraft-style text search highlights directly over a rendered PDF page.
 * Inactive matches are highlighted in warm translucent yellow; the active match is saffron-orange
 * with a crisp border so the user's eye jumps right to it.
 */
@Composable
fun PageSearchHighlightsCanvas(
    pageHits: List<Pair<Int, PdfSearchHit>>,
    activeHitIndex: Int,
    modifier: Modifier = Modifier
) {
    if (pageHits.isEmpty()) return
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        val strokeWidth = 1.5.dp.toPx()

        for ((globalIdx, hit) in pageHits) {
            val isActive = globalIdx == activeHitIndex
            val fill = if (isActive) Color(0x8CFF6A1A) else Color(0x70FFE24D)
            val border = if (isActive) Color(0xFFE04900) else Color(0x55C89600)
            for (rect in hit.rects) {
                val left = (rect.left * w).coerceIn(0f, w)
                val top = (rect.top * h).coerceIn(0f, h)
                val rectW = ((rect.right - rect.left) * w).coerceAtLeast(6f).coerceAtMost(w - left)
                val rectH = ((rect.bottom - rect.top) * h).coerceAtLeast(6f).coerceAtMost(h - top)
                val tl = Offset(left, top)
                val sz = Size(rectW, rectH)
                drawRoundRect(color = fill, topLeft = tl, size = sz, cornerRadius = corner)
                drawRoundRect(
                    color = border,
                    topLeft = tl,
                    size = sz,
                    cornerRadius = corner,
                    style = Stroke(width = if (isActive) strokeWidth else 0.75.dp.toPx())
                )
            }
        }
    }
}

/**
 * Google Drive-style floating Find bar with live hit counter, case-insensitive default + toggles
 * for Match Case (`Aa`) and Whole Word, progress indicator, Prev/Next hit arrows, and a button to
 * inspect all match snippets.
 */
@Composable
fun DriveReaderSearchBar(
    searchState: PdfReaderSearchState,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onToggleCaseSensitive: () -> Unit,
    onToggleWholeWords: () -> Unit,
    onPrevHit: () -> Unit,
    onNextHit: () -> Unit,
    onSelectHit: (PdfSearchHit) -> Unit = {},
    onClear: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(glass.navIslandSurface.copy(alpha = 0.97f))
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = {
                    keyboard?.hide()
                    onClose()
                },
                modifier = Modifier.testTag("drive_search_close")
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Close find",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = glass.glassSurfaceElevated,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .border(
                        width = 1.dp,
                        color = if (searchState.query.isNotEmpty()) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else glass.glassBorder,
                        shape = RoundedCornerShape(22.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchState.query.isEmpty()) {
                            Text(
                                text = "Find in PDF",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = searchState.query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboard?.hide()
                                    onSubmit()
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("drive_search_input")
                        )
                    }

                    if (searchState.running) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (searchState.hits.isNotEmpty()) {
                        Text(
                            text = "${(searchState.currentHitIndex + 1).coerceAtLeast(1)}/${searchState.hits.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { searchState.resultsSheetOpen = !searchState.resultsSheetOpen }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                .testTag("drive_search_counter")
                        )
                    }

                    if (searchState.query.isNotEmpty()) {
                        IconButton(
                            onClick = onClear,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onPrevHit,
                enabled = searchState.hits.isNotEmpty(),
                modifier = Modifier
                    .size(36.dp)
                    .testTag("drive_search_prev")
            ) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match")
            }
            IconButton(
                onClick = onNextHit,
                enabled = searchState.hits.isNotEmpty(),
                modifier = Modifier
                    .size(36.dp)
                    .testTag("drive_search_next")
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match")
            }
        }

        // Compact secondary option bar: Match case (OFF by default), Whole word, and Matches list trigger
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SearchOptionChip(
                label = "Aa",
                active = searchState.caseSensitive,
                onClick = onToggleCaseSensitive,
                testTag = "drive_search_case_toggle"
            )
            SearchOptionChip(
                label = "Whole word",
                active = searchState.wholeWords,
                onClick = onToggleWholeWords,
                testTag = "drive_search_word_toggle"
            )
            Spacer(modifier = Modifier.weight(1f))
            when {
                searchState.hits.isNotEmpty() -> {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (searchState.resultsSheetOpen) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else Color.Transparent
                            )
                            .clickable { searchState.resultsSheetOpen = !searchState.resultsSheetOpen }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("drive_search_list_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = "All matches",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${searchState.hits.size} in ${searchState.matchingPageCount}p",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                searchState.hasSearchedOnce && !searchState.running && searchState.query.isNotBlank() -> {
                    Text(
                        text = "No matches",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("drive_search_no_matches")
                    )
                }
                else -> {
                    Text(
                        text = if (searchState.caseSensitive) "Case sensitive" else "Not case sensitive",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (searchState.running && searchState.totalPages > 0) {
            LinearProgressIndicator(
                progress = { (searchState.searchedPages.toFloat() / searchState.totalPages.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent
            )
        } else {
            HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.7f), thickness = 0.8.dp)
        }

        // Expandable Google Drive-style Matches Snippet Drawer
        AnimatedVisibility(
            visible = searchState.resultsSheetOpen && searchState.hits.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                color = glass.navIslandSurface.copy(alpha = 0.98f),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(searchState.hits) { idx, hit ->
                        val isActive = idx == searchState.currentHitIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else glass.glassSurface
                                )
                                .border(
                                    width = if (isActive) 1.dp else 0.5.dp,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else glass.glassBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    searchState.select(idx)
                                    onSelectHit(hit)
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "p.${hit.pageIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = buildHighlightedSnippet(hit, isActive),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchOptionChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val glass = LocalMonkGlass.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primary else glass.glassSurface,
        modifier = Modifier
            .border(
                width = 1.dp,
                color = if (active) MaterialTheme.colorScheme.primary else glass.glassBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

private fun buildHighlightedSnippet(hit: PdfSearchHit, isActive: Boolean): AnnotatedString {
    val snippet = hit.contextSnippet.ifBlank { hit.matchText }
    return buildAnnotatedString {
        append(snippet)
        val s = hit.snippetMatchStart
        val e = hit.snippetMatchEnd
        if (s >= 0 && e > s && e <= snippet.length) {
            addStyle(
                SpanStyle(
                    background = if (isActive) Color(0x99FF6A1A) else Color(0x99FFE24D),
                    color = Color(0xFF1A1412),
                    fontWeight = FontWeight.Bold
                ),
                start = s,
                end = e
            )
        }
    }
}

/**
 * Highlights all occurrences of [query] inside Smart Text Reflow mode with Google Drive colors.
 */
fun buildHighlightedReflowText(
    sourceText: String,
    query: String,
    caseSensitive: Boolean,
    wholeWords: Boolean,
    activeMatchIndex: Int
): AnnotatedString {
    if (query.isBlank() || sourceText.isEmpty()) return AnnotatedString(sourceText)
    val ranges = PdfTextOverlayExtractor.findMatchRanges(sourceText, query, caseSensitive, wholeWords)
    if (ranges.isEmpty()) return AnnotatedString(sourceText)
    return buildAnnotatedString {
        append(sourceText)
        ranges.forEachIndexed { idx, range ->
            val isActive = idx == activeMatchIndex
            addStyle(
                SpanStyle(
                    background = if (isActive) Color(0xB3FF6A1A) else Color(0x88FFE24D),
                    color = Color(0xFF1B1510),
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                ),
                start = range.first,
                end = range.last + 1
            )
        }
    }
}
