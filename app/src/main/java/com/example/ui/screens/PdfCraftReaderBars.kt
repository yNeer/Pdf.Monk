package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pdf.PdfToolType
import com.example.pdf.ReaderColorMode
import com.example.ui.theme.LocalMonkGlass

/**
 * Clean Adobe Scan & PdfCraft-inspired viewer top bar:
 * Back  <Document Name> ... Rename (pencil), Search, More.
 */
@Composable
fun PdfCraftReaderTopBar(
    embeddedTwoPane: Boolean,
    hasExpandFullScreen: Boolean,
    isEncrypted: Boolean,
    readAloudActive: Boolean,
    onBack: () -> Unit,
    onExpandFullScreen: (() -> Unit)?,
    onToggleReadAloud: () -> Unit,
    onOpenSearch: () -> Unit,
    onShare: () -> Unit,
    onOpenMoreMenu: () -> Unit,
    moreMenuContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    readingProgress: Float = 0f,
    documentTitle: String = "",
    onRename: (() -> Unit)? = null
) {
    val glass = LocalMonkGlass.current
    val surfaceColor = if (glass.isDark) Color(0xFF1A1A1A) else glass.navIslandSurface.copy(alpha = 0.98f)
    val contentColor = if (glass.isDark) Color(0xFFF6F6F6) else MaterialTheme.colorScheme.onSurface
    val animProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = readingProgress.coerceIn(0f, 1f),
        label = "reading_progress"
    )

    Surface(
        color = surfaceColor,
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!embeddedTwoPane) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = contentColor)
                    }
                } else if (hasExpandFullScreen && onExpandFullScreen != null) {
                    IconButton(onClick = onExpandFullScreen, modifier = Modifier.testTag("reader_expand_fullscreen")) {
                        Icon(Icons.Rounded.OpenInFull, contentDescription = "Expand reader", tint = contentColor)
                    }
                }

                if (documentTitle.isNotBlank()) {
                    Text(
                        text = documentTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (onRename != null) {
                                    Modifier.clickable(onClick = onRename)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .testTag("reader_title")
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }

                if (onRename != null) {
                    IconButton(onClick = onRename, modifier = Modifier.testTag("reader_rename")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Rename PDF", tint = contentColor)
                    }
                }
                if (!isEncrypted) {
                    IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("reader_find")) {
                        Icon(Icons.Rounded.Search, contentDescription = "Find in PDF", tint = contentColor)
                    }
                }
                Box {
                    IconButton(onClick = onOpenMoreMenu, modifier = Modifier.testTag("reader_more_menu")) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = contentColor)
                    }
                    moreMenuContent()
                }
            }
            if (!isEncrypted && animProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(contentColor.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animProgress)
                            .height(2.dp)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            } else {
                HorizontalDivider(thickness = 0.6.dp, color = contentColor.copy(alpha = 0.12f))
            }
        }
    }
}

/**
 * PdfCraft-style speaker toggle switch inside the viewer top bar.
 */
@Composable
private fun PdfCraftReadAloudSwitch(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val knobX by animateDpAsState(if (checked) 22.dp else 2.dp, label = "tts_knob")
    val trackColor by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.primary else Color(0xFF4A4A4F),
        label = "tts_track"
    )
    Box(
        modifier = modifier
            .size(width = 56.dp, height = 30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(trackColor)
            .clickable(role = Role.Switch, onClick = onToggle),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobX)
                .size(width = 32.dp, height = 26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (checked) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = "Read aloud",
                tint = Color(0xFF1F1F22),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * PdfCraft-inspired bottom dock combining:
 * - Centered drag handle pill to expand/collapse the quick shortcut chip strip
 * - Scrollable shortcut chips row (`Read aloud`, `Pages`, `Reflow`, `Contents`, `Theme`, `Create PDF`, `Organize`)
 * - 7-slot equal-width quick toolbar (`Pages`, `Comment ▸`, `Highlight ▸`, `Draw`, `Fill & Sign ▸`, `Export ▸`, `More tools`)
 */
@Composable
fun PdfCraftBottomQuickBar(
    interactionMode: ReaderInteractionMode,
    reflowMode: Boolean,
    readAloudActive: Boolean,
    colorMode: ReaderColorMode,
    formFieldCount: Int,
    annotationCount: Int,
    onOpenPagesGrid: () -> Unit,
    onToggleStickyNote: () -> Unit,
    onOpenNotesPane: () -> Unit,
    onToggleHighlightSelect: () -> Unit,
    onOpenDraw: () -> Unit,
    onOpenFillSign: () -> Unit,
    onToggleReflow: () -> Unit,
    onToggleReadAloud: () -> Unit,
    onOpenContents: () -> Unit,
    onCycleColorMode: () -> Unit,
    onOpenCreatePdf: () -> Unit,
    onOpenOrganize: () -> Unit,
    onSaveToFolder: () -> Unit,
    onSaveToDownloads: () -> Unit,
    onPrint: () -> Unit,
    onExtractText: () -> Unit,
    onShare: () -> Unit,
    onOpenMoreTools: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    val surfaceColor = if (glass.isDark) Color(0xFF1F1713) else glass.navIslandSurface.copy(alpha = 0.98f)
    val contentColor = if (glass.isDark) Color(0xFFFFFBF8) else MaterialTheme.colorScheme.onSurface
    val mutedColor = contentColor.copy(alpha = 0.65f)
    var shortcutsExpanded by remember { mutableStateOf(true) }
    var exportMenuOpen by remember { mutableStateOf(false) }
    var commentMenuOpen by remember { mutableStateOf(false) }

    Surface(
        color = surfaceColor,
        shadowElevation = 18.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 0.8.dp,
                color = glass.glassBorder.copy(alpha = 0.65f),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Centered handle pill — tap to show/hide shortcut chip strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { shortcutsExpanded = !shortcutsExpanded }
                    .padding(top = 8.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(contentColor.copy(alpha = 0.30f))
                )
            }

            // Scrollable quick shortcut chips row (inspired by Screenshot 1)
            AnimatedVisibility(
                visible = shortcutsExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuickShortcutChip(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        label = "Read aloud",
                        tint = Color(0xFF4C8BF5),
                        active = readAloudActive,
                        surfaceDark = glass.isDark,
                        onClick = onToggleReadAloud
                    )
                    QuickShortcutChip(
                        icon = Icons.Rounded.AutoStories,
                        label = "Reflow",
                        tint = Color(0xFFFF9800),
                        active = reflowMode,
                        surfaceDark = glass.isDark,
                        onClick = onToggleReflow
                    )
                    QuickShortcutChip(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        label = "Contents",
                        tint = Color(0xFFAB7AE8),
                        active = false,
                        surfaceDark = glass.isDark,
                        onClick = onOpenContents
                    )
                    QuickShortcutChip(
                        icon = Icons.Rounded.Brightness4,
                        label = colorMode.label,
                        tint = Color(0xFF26A69A),
                        active = colorMode != ReaderColorMode.LIGHT,
                        surfaceDark = glass.isDark,
                        onClick = onCycleColorMode
                    )
                    QuickShortcutChip(
                        icon = Icons.AutoMirrored.Rounded.NoteAdd,
                        label = "Create PDF",
                        tint = Color(0xFFEF5350),
                        active = false,
                        surfaceDark = glass.isDark,
                        onClick = onOpenCreatePdf
                    )
                    QuickShortcutChip(
                        icon = Icons.Rounded.GridView,
                        label = "Organize",
                        tint = Color(0xFF8BC34A),
                        active = false,
                        surfaceDark = glass.isDark,
                        onClick = onOpenOrganize
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = contentColor.copy(alpha = 0.10f))

            // 7-Slot PdfCraft Quick Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockToolSlot(
                    icon = Icons.Rounded.GridView,
                    label = "Pages",
                    selected = false,
                    hasSubMenu = false,
                    tint = contentColor,
                    modifier = Modifier.weight(1f).testTag("dock_pages_btn"),
                    onClick = onOpenPagesGrid
                )
                Box(modifier = Modifier.weight(1f)) {
                    DockToolSlot(
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        label = "Comment",
                        selected = interactionMode == ReaderInteractionMode.STICKY_NOTE,
                        hasSubMenu = true,
                        badgeCount = annotationCount.takeIf { it > 0 },
                        tint = contentColor,
                        modifier = Modifier.fillMaxWidth().testTag("reader_sticky_note_chip"),
                        onClick = { commentMenuOpen = true }
                    )
                    DropdownMenu(expanded = commentMenuOpen, onDismissRequest = { commentMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(if (interactionMode == ReaderInteractionMode.STICKY_NOTE) "Exit Sticky Note Mode" else "Add Sticky Note") },
                            onClick = { commentMenuOpen = false; onToggleStickyNote() }
                        )
                        DropdownMenuItem(
                            text = { Text("View Notes & Highlights ($annotationCount)") },
                            onClick = { commentMenuOpen = false; onOpenNotesPane() }
                        )
                    }
                }
                DockToolSlot(
                    icon = Icons.Rounded.BorderColor,
                    label = "Highlight",
                    selected = interactionMode == ReaderInteractionMode.SELECT_TEXT,
                    hasSubMenu = true,
                    tint = contentColor,
                    modifier = Modifier.weight(1f).testTag("reader_select_text_chip"),
                    onClick = onToggleHighlightSelect
                )
                DockToolSlot(
                    icon = Icons.Rounded.Edit,
                    label = "Draw",
                    selected = false,
                    hasSubMenu = false,
                    tint = contentColor,
                    modifier = Modifier.weight(1f).testTag("drive_doodle_fab"),
                    onClick = onOpenDraw
                )
                DockToolSlot(
                    icon = Icons.Rounded.Draw,
                    label = "Fill & Sign",
                    selected = false,
                    hasSubMenu = true,
                    badgeCount = formFieldCount.takeIf { it > 0 },
                    tint = if (formFieldCount > 0) MaterialTheme.colorScheme.primary else contentColor,
                    modifier = Modifier.weight(1f).testTag("reader_fill_sign_chip"),
                    onClick = onOpenFillSign
                )
                Box(modifier = Modifier.weight(1f)) {
                    DockToolSlot(
                        icon = Icons.Rounded.Download,
                        label = "Export",
                        selected = false,
                        hasSubMenu = true,
                        tint = contentColor,
                        modifier = Modifier.fillMaxWidth().testTag("dock_export_btn"),
                        onClick = { exportMenuOpen = true }
                    )
                    DropdownMenu(expanded = exportMenuOpen, onDismissRequest = { exportMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Save to App Folder") },
                            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = { exportMenuOpen = false; onSaveToFolder() }
                        )
                        DropdownMenuItem(
                            text = { Text("Save to Downloads") },
                            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = { exportMenuOpen = false; onSaveToDownloads() }
                        )
                        DropdownMenuItem(
                            text = { Text("Print PDF") },
                            leadingIcon = { Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = { exportMenuOpen = false; onPrint() }
                        )
                        DropdownMenuItem(
                            text = { Text("Extract Text") },
                            leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = { exportMenuOpen = false; onExtractText() }
                        )
                        DropdownMenuItem(
                            text = { Text("Share") },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = { exportMenuOpen = false; onShare() }
                        )
                    }
                }
                DockToolSlot(
                    icon = Icons.Rounded.ViewAgenda,
                    label = "More tools",
                    selected = false,
                    hasSubMenu = false,
                    tint = mutedColor.copy(alpha = 0.92f),
                    modifier = Modifier.weight(1f).testTag("dock_more_tools_btn"),
                    onClick = onOpenMoreTools
                )
            }
        }
    }
}

@Composable
private fun QuickShortcutChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    active: Boolean,
    surfaceDark: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        active -> tint.copy(alpha = 0.22f)
        surfaceDark -> Color(0xFF281D17)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val fg = if (surfaceDark) Color(0xFFFFFBF8) else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (active) 1.dp else 0.5.dp,
                color = if (active) tint else fg.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun DockToolSlot(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    hasSubMenu: Boolean,
    badgeCount: Int? = null,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val activeBg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent
    val iconColor = if (selected) MaterialTheme.colorScheme.primary else tint
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 42.dp, height = 34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(activeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = iconColor, modifier = Modifier.size(21.dp))
            if (badgeCount != null && badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 4.dp, vertical = 0.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else "$badgeCount",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        lineHeight = 9.sp
                    )
                }
            }
            if (hasSubMenu) {
                val triColor = iconColor.copy(alpha = 0.65f)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .size(6.dp)
                        .drawBehind {
                            val p = Path().apply {
                                moveTo(size.width, 0f)
                                lineTo(size.width, size.height)
                                lineTo(0f, size.height)
                                close()
                            }
                            drawPath(p, triColor)
                        }
                )
            }
        }
        Text(
            text = label,
            fontSize = 9.5.sp,
            lineHeight = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else tint.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private data class MoreToolTile(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val bgTint: Color,
    val onClick: () -> Unit
)

/**
 * PdfCraft-inspired "More tools" modal sheet (matching Screenshot 2) with colorful tinted
 * squircle icon grid grouping all related PDF tools under one clean sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfCraftMoreToolsSheet(
    onOpenTool: (PdfToolType) -> Unit,
    onOpenPagesGrid: () -> Unit,
    onOpenContents: () -> Unit,
    onToggleReflow: () -> Unit,
    onToggleReadAloud: () -> Unit,
    onOpenFillSign: () -> Unit,
    onOpenPrint: () -> Unit,
    onCycleColorMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalMonkGlass.current
    val sheetBg = if (glass.isDark) Color(0xFF1F1713) else glass.navIslandSurface
    val textColor = if (glass.isDark) Color(0xFFFFFBF8) else MaterialTheme.colorScheme.onSurface

    val saffronFg = Color(0xFFFF7A33)
    val saffronBg = Color(0xFF33251D)
    val emeraldFg = Color(0xFF5AE6A2)
    val emeraldBg = Color(0xFF1B3328)
    val cobaltFg = Color(0xFF7CB8FF)
    val cobaltBg = Color(0xFF1E2B3B)
    val amberFg = Color(0xFFFFC157)
    val amberBg = Color(0xFF362819)

    val tiles = remember(onOpenTool, onOpenPagesGrid, onOpenContents, onToggleReflow, onToggleReadAloud, onOpenFillSign, onOpenPrint, onCycleColorMode) {
        listOf(
            MoreToolTile("Combine\nfiles", Icons.AutoMirrored.Rounded.CallMerge, saffronFg, saffronBg) { onDismiss(); onOpenTool(PdfToolType.MERGE) },
            MoreToolTile("Compress\nPDF", Icons.Rounded.Compress, emeraldFg, emeraldBg) { onDismiss(); onOpenTool(PdfToolType.COMPRESS) },
            MoreToolTile("Crop\nPDF", Icons.Rounded.ContentCut, saffronFg, saffronBg) { onDismiss(); onOpenTool(PdfToolType.CROP_PDF) },
            MoreToolTile("Verify\nSign", Icons.Rounded.Lock, emeraldFg, emeraldBg) { onDismiss(); onOpenTool(PdfToolType.VERIFY_SIGNATURE) },
            MoreToolTile("Organize\npages", Icons.Rounded.GridView, amberFg, amberBg) { onDismiss(); onOpenTool(PdfToolType.ORGANIZE) },
            MoreToolTile("Split\npages", Icons.Rounded.ContentCut, saffronFg, saffronBg) { onDismiss(); onOpenTool(PdfToolType.SPLIT) },
            MoreToolTile("Recognize\ntext", Icons.Rounded.DocumentScanner, emeraldFg, emeraldBg) { onDismiss(); onOpenTool(PdfToolType.OCR_SCAN) },
            MoreToolTile("Set\npassword", Icons.Rounded.Lock, amberFg, amberBg) { onDismiss(); onOpenTool(PdfToolType.PROTECT) },
            MoreToolTile("Create\nPDF", Icons.AutoMirrored.Rounded.NoteAdd, saffronFg, saffronBg) { onDismiss(); onOpenTool(PdfToolType.CREATE_PDF) },
            MoreToolTile("Text\nReflow", Icons.Rounded.TextFields, amberFg, amberBg) { onDismiss(); onToggleReflow() },
            MoreToolTile("Edit Scan\n& Filters", Icons.Rounded.CameraAlt, saffronFg, saffronBg) { onDismiss(); onOpenTool(PdfToolType.CAMERA_SCAN) },
            MoreToolTile("Read\naloud", Icons.AutoMirrored.Rounded.VolumeUp, cobaltFg, cobaltBg) { onDismiss(); onToggleReadAloud() },
            MoreToolTile("Fill &\nSign", Icons.Rounded.Draw, saffronFg, saffronBg) { onDismiss(); onOpenFillSign() },
            MoreToolTile("Form\nBuilder", Icons.Rounded.Edit, cobaltFg, cobaltBg) { onDismiss(); onOpenTool(PdfToolType.FORMS_STUDIO) },
            MoreToolTile("Watermark\nPDF", Icons.Rounded.WaterDrop, cobaltFg, cobaltBg) { onDismiss(); onOpenTool(PdfToolType.WATERMARK) },
            MoreToolTile("Bookmarks\n& TOC", Icons.Rounded.BookmarkAdd, amberFg, amberBg) { onDismiss(); onOpenContents() },
            MoreToolTile("Pages\ngrid", Icons.Rounded.AutoStories, saffronFg, saffronBg) { onDismiss(); onOpenPagesGrid() },
            MoreToolTile("Print\nPDF", Icons.Rounded.Print, Color(0xFFE6D2C5), Color(0xFF281D17)) { onDismiss(); onOpenPrint() }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "More tools",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = textColor,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 72.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
            ) {
                items(tiles) { tile ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = tile.onClick)
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (glass.isDark) tile.bgTint else tile.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.label,
                                tint = tile.accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = tile.label,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = textColor.copy(alpha = 0.90f),
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }

            Surface(
                onClick = { onCycleColorMode() },
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .border(1.dp, textColor.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Brightness4, contentDescription = null, tint = textColor, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Switch Reading Theme", fontWeight = FontWeight.SemiBold, color = textColor)
                }
            }
        }
    }
}
