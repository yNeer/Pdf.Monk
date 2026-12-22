package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.local.AnnotationKind
import com.example.data.local.PdfAnnotationEntity
import com.example.pdf.PdfDocumentDetails
import com.example.pdf.PdfDocumentInspector
import com.example.pdf.PdfOutlineBookmark
import com.example.pdf.UserPageBookmark
import com.example.ui.components.formatBytes
import com.example.ui.theme.LocalMonkGlass
import kotlinx.coroutines.launch
import java.io.File

/**
 * Beautiful PdfCraft-inspired Document Properties, Permissions & Embedded Attachments Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfPropertiesSheet(
    sourceFile: File,
    details: PdfDocumentDetails?,
    loading: Boolean,
    isNativeRustCore: Boolean = false,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalMonkGlass.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetBg = if (glass.isDark) Color(0xFF1C1C20) else glass.navIslandSurface
    val textColor = if (glass.isDark) Color(0xFFECECEE) else MaterialTheme.colorScheme.onSurface
    var exportStatus by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Document Properties", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = textColor)
                    Text(
                        text = if (isNativeRustCore) "Engine: Rust Core (pdf_monk_core)" else "Engine: Offline PDF Core (Rust-ready)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (loading || details == null) {
                Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Quick Stats Pills
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PropertyStatChip(details.pdfVersion, Color(0xFF42A5F5))
                            PropertyStatChip("${details.pageCount} pages", Color(0xFFFF9800))
                            PropertyStatChip(formatBytes(details.fileSizeBytes), Color(0xFF26A69A))
                            if (details.firstPageSizeLabel.isNotBlank()) {
                                PropertyStatChip(details.firstPageSizeLabel, Color(0xFF8C7AE6))
                            }
                            if (details.isTagged) {
                                PropertyStatChip("Tagged A11y", Color(0xFF66BB6A))
                            }
                            if (details.formFieldCount > 0) {
                                PropertyStatChip("${details.formFieldCount} fields", Color(0xFFEC407A))
                            }
                        }

                        PropertySectionCard("File & Fingerprint") {
                            PropertyRow("File name", details.fileName)
                            if (details.sha256Short.isNotBlank()) {
                                PropertyRow("SHA-256", "${details.sha256Short}…", mono = true)
                            }
                            if (details.creationDate.isNotBlank()) PropertyRow("Created", details.creationDate)
                            if (details.modDate.isNotBlank()) PropertyRow("Modified", details.modDate)
                        }

                        val hasMeta = details.title.isNotBlank() || details.author.isNotBlank() ||
                            details.subject.isNotBlank() || details.keywords.isNotBlank() ||
                            details.creator.isNotBlank() || details.producer.isNotBlank()
                        if (hasMeta) {
                            PropertySectionCard("Metadata") {
                                if (details.title.isNotBlank()) PropertyRow("Title", details.title)
                                if (details.author.isNotBlank()) PropertyRow("Author", details.author)
                                if (details.subject.isNotBlank()) PropertyRow("Subject", details.subject)
                                if (details.keywords.isNotBlank()) PropertyRow("Keywords", details.keywords)
                                if (details.creator.isNotBlank()) PropertyRow("Creator", details.creator)
                                if (details.producer.isNotBlank()) PropertyRow("Producer", details.producer)
                            }
                        }

                        PropertySectionCard("Security & Permissions") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (details.isEncrypted) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = if (details.isEncrypted) MaterialTheme.colorScheme.error else Color(0xFF4CAF50),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (details.isEncrypted) "Encrypted PDF" else "Unencrypted (Open)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                PermissionBadge("Print", details.allowsPrint)
                                PermissionBadge("Copy Text", details.allowsCopy)
                                PermissionBadge("Annotate", details.allowsAnnotate)
                                PermissionBadge("Fill Forms", details.allowsFillForms)
                                PermissionBadge("Organize", details.allowsAssemble)
                            }
                        }

                        // Embedded PDF Attachments
                        if (details.attachments.isNotEmpty()) {
                            PropertySectionCard("Embedded Attachments (${details.attachments.size})") {
                                details.attachments.forEach { att ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                scope.launch {
                                                    val outDir = File(context.cacheDir, "pdf_attachments")
                                                    val saved = PdfDocumentInspector.extractAttachment(sourceFile, att.name, outDir)
                                                    if (saved != null) {
                                                        val uri = FileProvider.getUriForFile(
                                                            context,
                                                            "${context.packageName}.fileprovider",
                                                            saved
                                                        )
                                                        val share = Intent(Intent.ACTION_SEND).apply {
                                                            type = "*/*"
                                                            putExtra(Intent.EXTRA_STREAM, uri)
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        }
                                                        context.startActivity(Intent.createChooser(share, "Share ${att.name}"))
                                                        exportStatus = "Extracted ${att.name}"
                                                    } else {
                                                        exportStatus = "Could not extract ${att.name}"
                                                    }
                                                }
                                            }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(att.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            if (att.sizeBytes > 0L) {
                                                Text(formatBytes(att.sizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Icon(Icons.Rounded.Share, contentDescription = "Extract & share", modifier = Modifier.size(18.dp))
                                    }
                                }
                                exportStatus?.let { msg ->
                                    Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertyStatChip(label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.14f)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PropertySectionCard(title: String, content: @Composable () -> Unit) {
    val glass = LocalMonkGlass.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(glass.glassSurface)
            .border(0.8.dp, glass.glassBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun PropertyRow(label: String, value: String, mono: Boolean = false) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun PermissionBadge(label: String, allowed: Boolean) {
    val color = if (allowed) Color(0xFF4CAF50) else Color(0xFFEF5350)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.13f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (allowed) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

/**
 * Unified 3-tab PdfCraft sheet combining:
 * 1. Table of Contents (embedded PDF outline)
 * 2. Your Bookmarks (starred pages persisted atomically on device)
 * 3. Notes & Highlights (annotations list)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfContentsBookmarksSheet(
    outline: List<PdfOutlineBookmark>,
    outlineLoading: Boolean,
    bookmarks: List<UserPageBookmark>,
    annotations: List<PdfAnnotationEntity>,
    currentPage: Int,
    pageLabels: List<String>,
    isCurrentBookmarked: Boolean,
    onToggleCurrentBookmark: () -> Unit,
    onRenameBookmark: (UserPageBookmark, String) -> Unit,
    onRemoveBookmark: (UserPageBookmark) -> Unit,
    onJumpToPage: (Int) -> Unit,
    onEditNote: (PdfAnnotationEntity) -> Unit,
    onDeleteAnnotation: (Long) -> Unit,
    onOpenBookmarksTool: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalMonkGlass.current
    val sheetBg = if (glass.isDark) Color(0xFF1C1C20) else glass.navIslandSurface
    var selectedTab by remember {
        mutableIntStateOf(
            when {
                outline.isNotEmpty() -> 0
                bookmarks.isNotEmpty() -> 1
                annotations.isNotEmpty() -> 2
                else -> 0
            }
        )
    }
    var renamingBookmark by remember { mutableStateOf<UserPageBookmark?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 300.dp, max = 560.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Contents & Bookmarks",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onToggleCurrentBookmark) {
                    Icon(
                        imageVector = if (isCurrentBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isCurrentBookmarked) "Saved" else "Bookmark p.${currentPage + 1}")
                }
            }

            androidx.compose.material3.PrimaryTabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Contents") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Bookmarks (${bookmarks.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Notes (${annotations.size})") })
            }

            when (selectedTab) {
                0 -> {
                    when {
                        outlineLoading -> Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                        outline.isEmpty() -> Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("No embedded Table of Contents in this PDF.", style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { onDismiss(); onOpenBookmarksTool() }) {
                                Text("Build Outline with Bookmarks Tool")
                            }
                        }
                        else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(outline) { item ->
                                val label = pageLabels.getOrNull(item.pageIndex) ?: "${item.pageIndex + 1}"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onJumpToPage(item.pageIndex); onDismiss() }
                                        .padding(start = (8 + item.level.coerceIn(0, 4) * 14).dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (item.level == 0) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("p.$label", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (bookmarks.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("No bookmarked pages yet.", style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = onToggleCurrentBookmark) {
                                Text("Bookmark Page ${currentPage + 1}")
                            }
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(bookmarks) { bm ->
                                val label = pageLabels.getOrNull(bm.pageIndex) ?: "${bm.pageIndex + 1}"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(glass.glassSurface)
                                        .clickable { onJumpToPage(bm.pageIndex); onDismiss() }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bm.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text("Page $label", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { renamingBookmark = bm }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Rename", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onRemoveBookmark(bm) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (annotations.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No highlights or sticky notes yet.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(annotations, key = { it.id }) { ann ->
                                val isNote = ann.kind == AnnotationKind.NOTE
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(glass.glassSurface)
                                        .clickable {
                                            onJumpToPage(ann.pageIndex)
                                            onDismiss()
                                            if (isNote) onEditNote(ann)
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(ann.colorArgb)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isNote) Icons.AutoMirrored.Rounded.StickyNote2 else Icons.Rounded.FormatColorFill,
                                            contentDescription = null,
                                            tint = Color(0xFF281D18),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isNote) ann.noteText else "\"${ann.selectedText}\"",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Page ${ann.pageIndex + 1} · ${if (isNote) "Sticky Note" else "Highlight"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteAnnotation(ann.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renamingBookmark?.let { target ->
        var text by remember(target) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renamingBookmark = null },
            title = { Text("Rename Bookmark") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameBookmark(target, text)
                    renamingBookmark = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renamingBookmark = null }) { Text("Cancel") } }
        )
    }
}
