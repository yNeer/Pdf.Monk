package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pdf.PdfMonkCoreBridge
import com.example.pdf.PdfToolRegistry
import com.example.pdf.PdfToolType
import com.example.pdf.ToolCategory
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkOneLineStat
import com.example.ui.components.MonkSearchPill
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.PdfToolIcons
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkAmberAccent
import com.example.ui.theme.MonkOrangeDeep
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun ToolsHubScreen(
    onOpenTool: (PdfToolType) -> Unit,
    contentPadding: PaddingValues
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ToolCategory?>(null) }
    var viewModeIndex by remember { mutableIntStateOf(0) } // 0 = Bento Grid, 1 = Compact List

    val filteredTools = remember(searchQuery, selectedCategory) {
        PdfToolType.entries.filter { tool ->
            val matchesCat = selectedCategory == null || tool.category == selectedCategory
            matchesCat && PdfToolRegistry.matchesQuery(tool, searchQuery)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val columns = if (maxWidth >= 720.dp) 3 else 2

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("PDF Monk Studio", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${PdfToolType.entries.size} modular offline tools with zero cloud uploads",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    MonkTagBadge(text = "${filteredTools.size} shown")
                }
            }

            item {
                MonkSearchPill(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search ${PdfToolType.entries.size} tools (Redact, Scan, UPI, Letter)...",
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "tools_search_input"
                )
            }

            item {
                MonkSegmentedSwitch(
                    options = listOf("Bento Grid", "Compact List"),
                    selectedIndex = viewModeIndex,
                    onSelect = { viewModeIndex = it },
                    modifier = Modifier.fillMaxWidth(),
                    testTagPrefix = "tools_view_mode"
                )
            }

            item {
                val engineNote = if (PdfMonkCoreBridge.isNativeRustAvailable) {
                    "Rust native active"
                } else {
                    "Rust-ready offline engine"
                }
                MonkOneLineStat(
                    text = "${ToolCategory.entries.size} categories · ${PdfToolType.entries.size} tools · $engineNote",
                    icon = Icons.Rounded.VerifiedUser,
                    accent = SuccessEmerald,
                    testTag = "tools_live_stat"
                )
            }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        leadingIcon = {
                            Icon(MonkUiIcons.LotusTools, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("All (${PdfToolType.entries.size})") },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MonkOrangePrimary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("filter_all_tools")
                    )
                }
                items(ToolCategory.entries) { cat ->
                    val catIcon = when (cat) {
                        ToolCategory.ORGANIZE_PAGES -> MonkUiIcons.PdfScroll
                        ToolCategory.EDIT_REDACT -> Icons.Rounded.EditNote
                        ToolCategory.SIGN_FORMS -> MonkUiIcons.CalligraphyNib
                        ToolCategory.CONVERT -> Icons.Rounded.SwapHoriz
                        ToolCategory.CREATE_DESIGN -> Icons.Rounded.Brush
                        ToolCategory.OCR_OPTIMIZE -> Icons.Rounded.Tune
                        ToolCategory.SECURITY_COMPARE -> MonkUiIcons.TempleLock
                    }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        leadingIcon = {
                            Icon(catIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(cat.title) },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MonkOrangePrimary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("filter_${cat.name.lowercase()}")
                    )
                }
            }
        }

            if (searchQuery.isBlank() && selectedCategory == null) {
                item {
                    val quickWorkflows = listOf(
                        PdfToolType.CAMERA_SCAN,
                        PdfToolType.LETTER_STUDIO,
                        PdfToolType.REDACT,
                        PdfToolType.COMPARE,
                        PdfToolType.QR_STAMP,
                        PdfToolType.OCR_SCAN
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Featured Studio Picks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(quickWorkflows, key = { "feat_${it.name}" }) { tool ->
                                GlassBentoCard(
                                    onClick = { onOpenTool(tool) },
                                    cornerRadius = 18.dp,
                                    elevated = true,
                                    modifier = Modifier.width(156.dp),
                                    testTag = "featured_tool_${tool.name.lowercase()}"
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PlayfulBabyMonkVector(role = tool.monkRole, size = 40.dp, animate = false)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tool.shortTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(tool.badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val grouped = filteredTools.groupBy { it.category }
            grouped.forEach { (category, toolsInCat) ->
                val catAccent = when (category) {
                    ToolCategory.ORGANIZE_PAGES -> MonkOrangePrimary
                    ToolCategory.EDIT_REDACT -> MonkOrangeDeep
                    ToolCategory.SIGN_FORMS -> MonkAmberAccent
                    ToolCategory.CONVERT -> InfoCobalt
                    ToolCategory.CREATE_DESIGN -> WarningAmber
                    ToolCategory.OCR_OPTIMIZE -> SuccessEmerald
                    ToolCategory.SECURITY_COMPARE -> MonkOrangeDeep
                }
                item(key = "header_${category.name}") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Text(
                            text = category.title,
                            style = MaterialTheme.typography.titleLarge
                        )
                        MonkTagBadge(text = "${toolsInCat.size}", accent = catAccent)
                    }
                }
                if (viewModeIndex == 1) {
                    items(toolsInCat, key = { "list_${it.name}" }) { tool ->
                        GlassBentoCard(
                            onClick = { onOpenTool(tool) },
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            elevated = true,
                            testTag = "tool_card_${tool.name.lowercase()}"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MonkIconBadge(
                                    icon = PdfToolIcons.forTool(tool),
                                    contentDescription = null,
                                    size = 44.dp,
                                    iconSize = 22.dp,
                                    accent = catAccent
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(tool.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(tool.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                MonkTagBadge(text = tool.badge, accent = catAccent)
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                } else {
                    val rows = toolsInCat.chunked(columns)
                    items(rows.size, key = { idx -> "${category.name}_row_$idx" }) { rowIndex ->
                        val rowTools = rows[rowIndex]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowTools.forEach { tool ->
                                GlassBentoCard(
                                    onClick = { onOpenTool(tool) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    cornerRadius = 20.dp,
                                    elevated = true,
                                    testTag = "tool_card_${tool.name.lowercase()}"
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            MonkIconBadge(
                                                icon = PdfToolIcons.forTool(tool),
                                                contentDescription = null,
                                                size = 46.dp,
                                                iconSize = 24.dp,
                                                accent = catAccent
                                            )
                                            MonkTagBadge(text = tool.badge, accent = catAccent)
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = tool.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = tool.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(columns - rowTools.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item {
                GlassBentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = LocalMonkGlass.current.successText)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("100% On-Device Privacy Guarantee", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Every operation runs locally without uploading files. Pre-press CMYK & archival PDF-A conversions stay offline via Android System Print.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
