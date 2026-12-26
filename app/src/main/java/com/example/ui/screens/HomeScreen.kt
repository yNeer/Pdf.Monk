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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.support.PackInstallState
import com.example.data.support.SupportPackItem
import com.example.pdf.MonkRole
import com.example.pdf.PdfToolRegistry
import com.example.pdf.PdfToolType
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkOneLineStat
import com.example.ui.components.MonkQuickActionTile
import com.example.ui.components.MonkSearchPill
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.components.formatBytes
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkAmberAccent
import com.example.ui.theme.MonkOrangeDeep
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.MonkOrangeVibrant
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
    val installedPacks = supportPacks.count { it.state == PackInstallState.INSTALLED }
    val pagerState = rememberPagerState(pageCount = { 3 })
    var homeSearch by remember { mutableStateOf("") }
    val glass = LocalMonkGlass.current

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
        else PdfToolType.entries.filter { PdfToolRegistry.matchesQuery(it, q) }.take(4)
    }

    val quickAccessDocs = remember(documents) {
        documents.filter { it.isFavorite || it.folderName.equals("Quick Access", ignoreCase = true) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWide = maxWidth >= 660.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(158.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = MonkOrangePrimary.copy(alpha = 0.32f),
                        spotColor = MonkOrangePrimary.copy(alpha = 0.36f)
                    )
                    .clip(RoundedCornerShape(28.dp))
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.60f),
                                Color.White.copy(alpha = 0.16f)
                            )
                        ),
                        shape = RoundedCornerShape(28.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_monk_banner),
                    contentDescription = "PDF Monk Studio Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MonkOrangeDeep.copy(alpha = 0.92f),
                                    MonkOrangePrimary.copy(alpha = 0.66f),
                                    Color.Black.copy(alpha = 0.18f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.22f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "28 TOOLS  •  100% OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Every PDF tool,\nin one calm vault.",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .shadow(6.dp, RoundedCornerShape(20.dp))
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .border(1.dp, Color.White, RoundedCornerShape(20.dp))
                                .clickable(onClick = onImportPdf)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("home_import_pdf_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = MonkUiIcons.PdfScroll,
                                contentDescription = "Save or Open PDF",
                                tint = MonkOrangeDeep,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "Save & Open PDF",
                                style = MaterialTheme.typography.labelLarge,
                                color = MonkOrangeDeep,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)
                                    )
                                )
                        )
                        PlayfulBabyMonkVector(
                            role = MonkRole.MEDITATE_READER,
                            size = 98.dp
                        )
                    }
                }
            }
        }

        // iOS Control-Center Style Instant Action Strip
        item {
            val dockActions = listOf(
                Triple("Scan", Icons.Rounded.CameraAlt, { onOpenTool(PdfToolType.CAMERA_SCAN) }),
                Triple("Letter", Icons.Rounded.Draw, { onOpenTool(PdfToolType.LETTER_STUDIO) }),
                Triple("Merge", Icons.AutoMirrored.Rounded.MergeType, { onOpenTool(PdfToolType.MERGE) }),
                Triple("Import", MonkUiIcons.PdfScroll, onImportPdf)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                dockActions.forEach { (label, icon, action) ->
                    MonkQuickActionTile(
                        icon = icon,
                        label = label,
                        onClick = action,
                        modifier = Modifier.weight(1f),
                        testTag = "home_dock_${label.lowercase()}"
                    )
                }
            }
        }

        // Smart Universal File Picker Card (shows only actions matching PDF / Image / ZIP)
        item {
            GlassBentoCard(
                onClick = onSmartPickAnyFile,
                elevated = true,
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                testTag = "home_smart_pick_card"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MonkIconBadge(
                        icon = MonkUiIcons.PdfScroll,
                        contentDescription = "Pick any file",
                        accent = MonkOrangePrimary,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Pick Any File",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "PDF, Image or ZIP — shows only related tools",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MonkTagBadge(text = "PDF", accent = MonkOrangePrimary)
                        MonkTagBadge(text = "ZIP", accent = InfoCobalt)
                    }
                }
            }
        }

        item {
            MonkSearchPill(
                value = homeSearch,
                onValueChange = { homeSearch = it },
                placeholder = "Spotlight search: PDFs, folders, or any of 30 tools...",
                modifier = Modifier.fillMaxWidth(),
                testTag = "home_quick_search_input"
            )
        }

        if (homeSearch.isBlank()) {
            item {
                val totalPages = documents.sumOf { it.pageCount }
                val totalBytes = documents.sumOf { it.sizeBytes }
                val statusText = if (documents.isEmpty()) {
                    "Empty vault ready · ${PdfToolType.entries.size} offline tools · 0 bytes leave this device"
                } else {
                    "${documents.size} PDFs · $totalPages pages · ${formatBytes(totalBytes)} on-device · 0 bytes uploaded"
                }
                MonkOneLineStat(
                    text = statusText,
                    icon = Icons.Rounded.VerifiedUser,
                    accent = SuccessEmerald,
                    onClick = { onOpenVault(null) },
                    testTag = "home_live_stat"
                )
            }
        }

        if (homeSearch.isNotBlank()) {
            if (toolMatches.isNotEmpty()) {
                item {
                    Text(
                        "Matching Studio Tools",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(toolMatches, key = { "tool_hit_${it.name}" }) { tool ->
                    GlassBentoCard(
                        onClick = { onOpenTool(tool) },
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        elevated = true
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PlayfulBabyMonkVector(role = tool.monkRole, size = 40.dp, animate = false)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tool.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tool.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            MonkTagBadge(text = tool.badge)
                        }
                    }
                }
            }

            if (quickMatches.isEmpty() && toolMatches.isEmpty()) {
                item {
                    GlassBentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Text(
                            text = "No saved files or tools match \"$homeSearch\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else if (quickMatches.isNotEmpty()) {
                item {
                    Text(
                        "Matching Vault PDFs",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(quickMatches.take(6), key = { "search_${it.id}" }) { doc ->
                    GlassBentoCard(
                        onClick = { onOpenReader(doc.id) },
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MonkIconBadge(
                                icon = if (doc.isEncrypted) MonkUiIcons.TempleLock else MonkUiIcons.PdfScroll,
                                contentDescription = null,
                                size = 40.dp,
                                iconSize = 19.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${doc.folderName}  |  ${doc.pageCount}p  |  ${formatBytes(doc.sizeBytes)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            MonkTagBadge(text = doc.folderName)
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quick Access & App Folders", style = MaterialTheme.typography.titleLarge)
                    TextButton(
                        onClick = { onOpenVault(null) },
                        modifier = Modifier.testTag("home_folders_all_button")
                    ) {
                        Text("Manage")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(folders) { folder ->
                        val isQuick = folder.equals("Quick Access", ignoreCase = true)
                        val count = if (isQuick) quickAccessDocs.size else documents.count { it.folderName.equals(folder, ignoreCase = true) }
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
                            shape = RoundedCornerShape(16.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MonkOrangePrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("home_folder_chip_${folder.lowercase().replace(' ', '_')}")
                        )
                    }
                }
                if (quickAccessDocs.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(quickAccessDocs.take(6), key = { "qa_${it.id}" }) { qaDoc ->
                            GlassBentoCard(
                                onClick = { onOpenReader(qaDoc.id) },
                                cornerRadius = 16.dp,
                                modifier = Modifier.width(196.dp),
                                testTag = "home_quick_access_doc_${qaDoc.id}"
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MonkIconBadge(
                                        icon = MonkUiIcons.PdfScroll,
                                        contentDescription = null,
                                        size = 36.dp,
                                        iconSize = 18.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(qaDoc.fileName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${qaDoc.folderName} • ${qaDoc.pageCount}p", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    when (page) {
                        0 -> GlassBentoCard(
                            onClick = onVerifySignature,
                            elevated = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "carousel_verify_signature"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MonkIconBadge(
                                    icon = Icons.Rounded.Verified,
                                    contentDescription = "Verify Digital Signature",
                                    accent = SuccessEmerald,
                                    size = 54.dp,
                                    iconSize = 28.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    MonkTagBadge(text = "OFFLINE PKCS#7 · GREEN TICK", accent = SuccessEmerald)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Verify Digital Signature", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Check e-Mitra, Jan Aadhaar, RajKaj & CCA India signed PDFs offline.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = SuccessEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        1 -> {
                            val latest = documents.firstOrNull()
                            GlassBentoCard(
                                onClick = {
                                    if (latest != null) onOpenReader(latest.id) else onOpenVault(null)
                                },
                                elevated = true,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "carousel_resume_pdf"
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    PlayfulBabyMonkVector(role = MonkRole.OCR_DETECTIVE, size = 64.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        MonkTagBadge(text = "QUICK RESUME")
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = latest?.fileName ?: "Your Offline Vault",
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (latest != null) {
                                                "${latest.pageCount} pages - ${formatBytes(latest.sizeBytes)} - Tap to read"
                                            } else {
                                                "Import or create your first PDF document"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    MonkIconBadge(
                                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Resume",
                                        size = 42.dp,
                                        iconSize = 20.dp
                                    )
                                }
                            }
                        }

                        else -> GlassBentoCard(
                            onClick = { onOpenTool(PdfToolType.SIGN) },
                            elevated = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "carousel_sign_pdf"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PlayfulBabyMonkVector(role = MonkRole.SIGN_SCRIBE, size = 64.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    MonkTagBadge(text = "INK & SECURITY")
                                    Spacer(Modifier.height(4.dp))
                                    Text("Sign, Watermark & AES-128 Lock", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Sketch crisp signatures or lock files with zero cloud upload.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                                MonkIconBadge(
                                    icon = MonkUiIcons.CalligraphyNib,
                                    contentDescription = "Sign & Security Tools",
                                    size = 42.dp,
                                    iconSize = 20.dp
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = if (active) 22.dp else 7.dp, height = 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                )
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Core Studio Tools", style = MaterialTheme.typography.titleLarge)
                TextButton(
                    onClick = onOpenAllTools,
                    modifier = Modifier.testTag("home_all_tools_button")
                ) {
                    Text("All 28 Tools")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        item {
            val topTools = listOf(
                PdfToolType.LETTER_STUDIO,
                PdfToolType.CAMERA_SCAN,
                PdfToolType.MERGE,
                PdfToolType.IMAGES_TO_PDF
            )
            val cols = if (isWide) 4 else 2
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                topTools.chunked(cols).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { tool ->
                            GlassBentoCard(
                                onClick = { onOpenTool(tool) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                testTag = "home_bento_${tool.name.lowercase()}"
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        PlayfulBabyMonkVector(role = tool.monkRole, size = 62.dp)
                                        MonkTagBadge(text = tool.badge)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = tool.shortTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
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
                    }
                }
            }
        }

        item {
            val moreTools = listOf(
                PdfToolType.DOC_TO_PDF,
                PdfToolType.COMPRESS,
                PdfToolType.OCR_SCAN,
                PdfToolType.PROTECT
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                moreTools.forEach { tool ->
                    GlassBentoCard(
                        onClick = { onOpenTool(tool) },
                        modifier = Modifier.weight(1f),
                        cornerRadius = 18.dp,
                        testTag = "home_mini_${tool.name.lowercase()}"
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PlayfulBabyMonkVector(role = tool.monkRole, size = 46.dp, animate = false)
                            Text(
                                text = tool.shortTitle,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassBentoCard(
                onClick = onOpenMcpConnector,
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                elevated = true,
                testTag = "home_open_mcp_connector_card"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MonkIconBadge(
                        icon = MonkUiIcons.BridgeLink,
                        contentDescription = "MCP Connector",
                        size = 42.dp,
                        iconSize = 20.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Local MCP Connector", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Zero-dependency JSON-RPC 2.0 server & client (no domain needed)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    MonkTagBadge(text = "MCP", accent = InfoCobalt)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent in Vault", style = MaterialTheme.typography.titleLarge)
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
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlayfulBabyMonkVector(role = MonkRole.MEDITATE_READER, size = 56.dp)
                        Text(
                            text = "No documents yet. Tap Save & Open PDF above or create one in Tools.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(documents.take(3).size) { index ->
                val doc = documents[index]
                GlassBentoCard(
                    onClick = { onOpenReader(doc.id) },
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    testTag = "home_recent_doc_${doc.id}"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MonkIconBadge(
                            icon = if (doc.isEncrypted) MonkUiIcons.TempleLock else MonkUiIcons.PdfScroll,
                            contentDescription = null
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = doc.fileName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${doc.folderName}  |  ${doc.pageCount} pages  |  ${formatBytes(doc.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        MonkTagBadge(text = doc.actionTag)
                    }
                }
            }
        }
        }
    }
}
