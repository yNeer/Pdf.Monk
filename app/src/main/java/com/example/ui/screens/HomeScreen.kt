package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.VaultEntity
import com.example.data.support.SupportPackItem
import com.example.pdf.MonkRole
import com.example.pdf.PdfToolRegistry
import com.example.pdf.PdfToolType
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGroupedActionCard
import com.example.ui.components.MonkGroupedActionItem
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkSearchPill
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.components.formatBytes
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkOrangeDeep
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald

@Composable
fun HomeScreen(
    documents: List<VaultEntity>,
    folders: List<String>,
    supportPacks: List<SupportPackItem>,
    onOpenTool: (PdfToolType) -> Unit,
    onOpenReader: (Long) -> Unit,
    onImportPdf: () -> Unit,
    onOpenAllTools: () -> Unit,
    onOpenSupportPacks: () -> Unit,
    onOpenVault: (String?) -> Unit,
    onOpenMcpConnector: () -> Unit = {},
    onVerifySignature: () -> Unit = {},
    onSmartPickAnyFile: () -> Unit = {},
    contentPadding: PaddingValues
) {
    var homeSearch by remember { mutableStateOf("") }
    val glass = LocalMonkGlass.current
    val toolCount = PdfToolType.entries.size

    val quickMatches = remember(documents, homeSearch) {
        val q = homeSearch.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else documents.filter {
            it.fileName.lowercase().contains(q) ||
                it.folderName.lowercase().contains(q) ||
                it.actionTag.lowercase().contains(q)
        }
    }

    val toolMatches = remember(homeSearch) {
        val q = homeSearch.trim()
        if (q.isEmpty()) emptyList()
        else PdfToolType.entries.filter { PdfToolRegistry.matchesQuery(it, q) }.take(5)
    }

    val quickAccessDocs = remember(documents) {
        documents.filter { it.isFavorite || it.folderName.equals("Quick Access", ignoreCase = true) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWide = maxWidth >= 660.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // 1. Calm Spotlight Search Pill
            item {
                MonkSearchPill(
                    value = homeSearch,
                    onValueChange = { homeSearch = it },
                    placeholder = "Search PDFs, folders, or $toolCount tools",
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "home_quick_search_input"
                )
            }

            if (homeSearch.isNotBlank()) {
                if (toolMatches.isNotEmpty()) {
                    item {
                        Text(
                            "Tools",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(toolMatches, key = { "tool_hit_${it.name}" }) { tool ->
                        GlassBentoCard(
                            onClick = { onOpenTool(tool) },
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            elevated = true
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                PlayfulBabyMonkVector(role = tool.monkRole, size = 44.dp, animate = false)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        tool.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        tool.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (quickMatches.isEmpty() && toolMatches.isEmpty()) {
                    item {
                        GlassBentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                            Text(
                                text = "No files or tools match \"$homeSearch\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else if (quickMatches.isNotEmpty()) {
                    item {
                        Text(
                            "Vault Files",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(quickMatches.take(6), key = { "search_${it.id}" }) { doc ->
                        GlassBentoCard(
                            onClick = { onOpenReader(doc.id) },
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                MonkIconBadge(
                                    icon = if (doc.isEncrypted) MonkUiIcons.TempleLock else MonkUiIcons.PdfScroll,
                                    contentDescription = null,
                                    size = 42.dp,
                                    iconSize = 20.dp
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(doc.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${doc.folderName} · ${doc.pageCount}p · ${formatBytes(doc.sizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // 2. Serene Hero Card — spacious, crisp white pill CTA, transparent baby monk
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .shadow(
                                elevation = 14.dp,
                                shape = RoundedCornerShape(30.dp),
                                ambientColor = MonkOrangePrimary.copy(alpha = 0.24f),
                                spotColor = MonkOrangePrimary.copy(alpha = 0.28f)
                            )
                            .clip(RoundedCornerShape(30.dp))
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        Color.White.copy(alpha = 0.14f)
                                    )
                                ),
                                shape = RoundedCornerShape(30.dp)
                            )
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_monk_banner),
                            contentDescription = "PDF Monk Banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MonkOrangeDeep.copy(alpha = 0.90f),
                                            MonkOrangePrimary.copy(alpha = 0.72f),
                                            Color.Black.copy(alpha = 0.16f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "$toolCount OFFLINE TOOLS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Calm PDF tools,\nall on your device.",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 42.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White)
                                        .clickable(onClick = onImportPdf)
                                        .padding(horizontal = 18.dp, vertical = 10.dp)
                                        .testTag("home_import_pdf_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = MonkUiIcons.PdfScroll,
                                        contentDescription = "Open PDF",
                                        tint = MonkOrangeDeep,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "Open PDF",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MonkOrangeDeep,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                                            )
                                        )
                                )
                                PlayfulBabyMonkVector(
                                    role = MonkRole.MEDITATE_READER,
                                    size = 102.dp
                                )
                            }
                        }
                    }
                }

                // 3. Calm Grouped Action Card (matches App Folders & Vault design grammar)
                item {
                    MonkGroupedActionCard(
                        title = "Quick Studio",
                        subtitle = "$toolCount offline tools • ${documents.size} PDFs on-device",
                        primaryCtaLabel = "All $toolCount",
                        primaryCtaIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                        primaryCtaTestTag = "home_all_tools_quick",
                        onPrimaryCta = onOpenAllTools,
                        actions = listOf(
                            MonkGroupedActionItem(
                                icon = MonkUiIcons.CameraLens,
                                label = "Scan",
                                subtitle = "Camera",
                                accent = MonkOrangePrimary,
                                testTag = "home_dock_scan",
                                onClick = { onOpenTool(PdfToolType.CAMERA_SCAN) }
                            ),
                            MonkGroupedActionItem(
                                icon = MonkUiIcons.PurePage,
                                label = "Create",
                                subtitle = "Studio",
                                accent = InfoCobalt,
                                testTag = "home_dock_create",
                                onClick = { onOpenTool(PdfToolType.LETTER_STUDIO) }
                            ),
                            MonkGroupedActionItem(
                                icon = MonkUiIcons.MergeScrolls,
                                label = "Merge",
                                subtitle = "Combine",
                                accent = SuccessEmerald,
                                testTag = "home_dock_merge",
                                onClick = { onOpenTool(PdfToolType.MERGE) }
                            ),
                            MonkGroupedActionItem(
                                icon = MonkUiIcons.PdfScroll,
                                label = "Pick File",
                                subtitle = "PDF / ZIP",
                                accent = MaterialTheme.colorScheme.primary,
                                testTag = "home_smart_pick_card",
                                onClick = onSmartPickAnyFile
                            )
                        )
                    )
                }

                // 4. Featured Studio Tools — airy 2x2 Bento Grid with transparent monk companions
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Featured",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(
                                onClick = onOpenAllTools,
                                modifier = Modifier.testTag("home_all_tools_button")
                            ) {
                                Text("All $toolCount Tools")
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        val featured = listOf(
                            PdfToolType.CROP_PDF,
                            PdfToolType.VERIFY_SIGNATURE,
                            PdfToolType.COMPRESS,
                            PdfToolType.OCR_SCAN
                        )
                        val cols = if (isWide) 4 else 2
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            featured.chunked(cols).forEach { rowTools ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    rowTools.forEach { tool ->
                                        val isVerify = tool == PdfToolType.VERIFY_SIGNATURE
                                        GlassBentoCard(
                                            onClick = {
                                                if (isVerify) onVerifySignature() else onOpenTool(tool)
                                            },
                                            cornerRadius = 24.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                            testTag = if (isVerify) "carousel_verify_signature" else "home_bento_${tool.name.lowercase()}"
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(18.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                PlayfulBabyMonkVector(
                                                    role = tool.monkRole,
                                                    size = 62.dp,
                                                    animate = false
                                                )
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        text = tool.shortTitle,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = tool.badge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isVerify) glass.successText else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Calm Folder Pills
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Folders",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(
                                onClick = { onOpenVault(null) },
                                modifier = Modifier.testTag("home_folders_all_button")
                            ) {
                                Text("Manage")
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(folders) { folder ->
                                val isQuick = folder.equals("Quick Access", ignoreCase = true)
                                val count = if (isQuick) quickAccessDocs.size else documents.count {
                                    it.folderName.equals(folder, ignoreCase = true)
                                }
                                FilterChip(
                                    selected = isQuick,
                                    onClick = { onOpenVault(folder) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isQuick) Icons.Rounded.Star else Icons.Rounded.Folder,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("$folder ($count)") },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MonkOrangePrimary,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("home_folder_chip_${folder.lowercase().replace(' ', '_')}")
                                )
                            }
                        }
                    }
                }

                // 6. Recent in Vault — generous breathing room, calm empty state
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Recent",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = { onOpenVault(null) },
                            modifier = Modifier.testTag("home_open_vault_button")
                        ) {
                            Text("View All (${documents.size})")
                        }
                    }
                }

                if (documents.isEmpty()) {
                    item {
                        GlassBentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                            Row(
                                modifier = Modifier.padding(22.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                PlayfulBabyMonkVector(role = MonkRole.MEDITATE_READER, size = 56.dp, animate = false)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Your vault is quiet",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Tap Open PDF or Scan to get started offline.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(documents.take(4), key = { "recent_${it.id}" }) { doc ->
                        GlassBentoCard(
                            onClick = { onOpenReader(doc.id) },
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            testTag = "home_recent_doc_${doc.id}"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                MonkIconBadge(
                                    icon = if (doc.isEncrypted) MonkUiIcons.TempleLock else MonkUiIcons.PdfScroll,
                                    contentDescription = null,
                                    size = 44.dp,
                                    iconSize = 20.dp
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = doc.fileName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${doc.folderName} · ${doc.pageCount}p · ${formatBytes(doc.sizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                MonkTagBadge(text = doc.actionTag)
                            }
                        }
                    }
                }

                // 7. Quiet Privacy & MCP Footer
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassBentoCard(
                            onClick = onOpenMcpConnector,
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            testTag = "home_open_mcp_connector_card"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = MonkUiIcons.BridgeLink,
                                    contentDescription = "MCP Connector",
                                    tint = InfoCobalt,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    "Local MCP Connector",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                MonkTagBadge(text = "LOCAL", accent = InfoCobalt)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenVault(null) }
                                .padding(vertical = 4.dp)
                                .testTag("home_live_stat"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = glass.successText,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "100% Offline · ${documents.size} PDFs · Zero cloud upload",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
