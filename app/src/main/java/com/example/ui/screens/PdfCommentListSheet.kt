package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AnnotationKind
import com.example.data.local.PdfAnnotationEntity
import com.example.pdf.VoiceCommentPlayer
import com.example.ui.theme.LocalMonkGlass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * PdfCraft-inspired Comment List & Threaded Replies sheet grouped by page.
 * Displays Notes, Highlights, Underlines, Strikethroughs, Voice Comments, and Reply threads.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfCommentListSheet(
    annotations: List<PdfAnnotationEntity>,
    onJumpToPage: (Int) -> Unit,
    onAddReply: (parentAnnotation: PdfAnnotationEntity, replyText: String) -> Unit,
    onDeleteAnnotation: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalMonkGlass.current
    val player = remember { VoiceCommentPlayer() }
    var playingPath by remember { mutableStateOf<String?>(null) }
    var replyingToId by remember { mutableStateOf<Long?>(null) }
    var replyDraft by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
    }

    val topLevel = remember(annotations) {
        annotations.filter { it.kind != AnnotationKind.REPLY }
    }
    val repliesByParent = remember(annotations) {
        annotations
            .filter { it.kind == AnnotationKind.REPLY }
            .groupBy { AnnotationKind.parseReplyParent(it.selectedText) }
    }
    val groupedByPage = remember(topLevel) {
        topLevel.groupBy { it.pageIndex }.toSortedMap()
    }
    val timeFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${topLevel.size} comment thread${if (topLevel.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Grouped by page · tap any item to jump",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
            Spacer(Modifier.height(10.dp))

            if (topLevel.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No comments, highlights, or voice notes yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 500.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    groupedByPage.forEach { (pageIdx, itemsOnPage) ->
                        item(key = "hdr_$pageIdx") {
                            Text(
                                text = "Page ${pageIdx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(itemsOnPage, key = { it.id }) { ann ->
                            val replies = repliesByParent[ann.id].orEmpty()
                            val accent = Color(ann.colorArgb)
                            val (label, icon) = commentBadge(ann.kind)
                            val isVoice = ann.kind == AnnotationKind.VOICE
                            val isThisPlaying = isVoice && playingPath == ann.selectedText

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = glass.glassSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, glass.glassBorder, RoundedCornerShape(16.dp))
                                    .clickable {
                                        onJumpToPage(ann.pageIndex)
                                        onDismiss()
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            text = timeFmt.format(Date(ann.createdAt)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        IconButton(
                                            onClick = { onDeleteAnnotation(ann.id) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete comment",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }

                                    if (isVoice) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                                .clickable {
                                                    if (isThisPlaying) {
                                                        player.stop()
                                                        playingPath = null
                                                    } else {
                                                        val ok = player.play(
                                                            path = ann.selectedText,
                                                            onComplete = { playingPath = null },
                                                            onError = { playingPath = null }
                                                        )
                                                        if (ok) playingPath = ann.selectedText
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isThisPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isThisPlaying) "Stop" else "Play voice note",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = ann.noteText.ifBlank { "Voice comment" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        if (ann.selectedText.isNotBlank()) {
                                            Text(
                                                text = "“${ann.selectedText}”",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (ann.noteText.isNotBlank()) {
                                            Text(
                                                text = ann.noteText,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }

                                    // Replies thread
                                    if (replies.isNotEmpty()) {
                                        HorizontalDivider(color = glass.glassBorder)
                                        Column(
                                            modifier = Modifier.padding(start = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            replies.forEach { reply ->
                                                Column {
                                                    Text(
                                                        text = reply.noteText,
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                    Text(
                                                        text = timeFmt.format(Date(reply.createdAt)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Inline Reply toggle & composer
                                    if (replyingToId == ann.id) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = replyDraft,
                                                onValueChange = { replyDraft = it },
                                                placeholder = { Text("Write a reply…") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                enabled = replyDraft.isNotBlank(),
                                                onClick = {
                                                    onAddReply(ann, replyDraft.trim())
                                                    replyDraft = ""
                                                    replyingToId = null
                                                }
                                            ) {
                                                Text("Send")
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    replyingToId = ann.id
                                                    replyDraft = ""
                                                }
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Reply,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Reply",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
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
    }
}

private fun commentBadge(kind: String): Pair<String, ImageVector> = when (kind) {
    AnnotationKind.HIGHLIGHT -> "Highlight" to Icons.Rounded.FormatColorText
    AnnotationKind.UNDERLINE -> "Underline" to Icons.Rounded.FormatUnderlined
    AnnotationKind.STRIKETHROUGH -> "Strikethrough" to Icons.Rounded.FormatStrikethrough
    AnnotationKind.VOICE -> "Voice comment" to Icons.Rounded.GraphicEq
    else -> "Sticky note" to Icons.AutoMirrored.Rounded.StickyNote2
}
