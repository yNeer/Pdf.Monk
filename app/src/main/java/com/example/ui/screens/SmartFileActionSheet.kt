package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pdf.PdfToolType
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.formatBytes
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.zip.ZipInputStream

enum class SmartFileKind(val badge: String, val accent: Color) {
    PDF("PDF", MonkOrangePrimary),
    IMAGE("IMAGE", InfoCobalt),
    ZIP("ZIP", Color(0xFF8B5CF6)),
    DOCUMENT("DOC", SuccessEmerald),
    OTHER("FILE", InfoCobalt)
}

data class SmartPickedFile(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val kind: SmartFileKind,
    val zipPdfCount: Int = 0,
    val zipImageCount: Int = 0,
    val zipTotalEntries: Int = 0
)

sealed interface SmartFileAction {
    data object OpenInReader : SmartFileAction
    data object VerifySignature : SmartFileAction
    data class OpenPdfTool(val tool: PdfToolType) : SmartFileAction
    data object ImageToPdfAutoOcr : SmartFileAction
    data object OpenImageToPdfStudio : SmartFileAction
    data object ExtractZipPdfsToVault : SmartFileAction
    data object ConvertZipImagesToPdf : SmartFileAction
    data object OpenAllTools : SmartFileAction
}

private val imageExts = setOf("jpg", "jpeg", "png", "webp", "bmp")
private val docExts = setOf("txt", "md", "csv", "json", "xml", "log", "html")

suspend fun inspectPickedFile(context: Context, uri: Uri): SmartPickedFile = withContext(Dispatchers.IO) {
    var name = "Selected File"
    var size = 0L
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx).orEmpty().ifBlank { name }
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
    }
    val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)

    val kind = when {
        mime == "application/pdf" || ext == "pdf" -> SmartFileKind.PDF
        mime.startsWith("image/") || ext in imageExts -> SmartFileKind.IMAGE
        mime == "application/zip" || mime == "application/x-zip-compressed" || ext == "zip" -> SmartFileKind.ZIP
        mime.startsWith("text/") || ext in docExts -> SmartFileKind.DOCUMENT
        else -> SmartFileKind.OTHER
    }

    var zipPdfs = 0
    var zipImages = 0
    var zipTotal = 0
    if (kind == SmartFileKind.ZIP) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null && zipTotal < 250) {
                        if (!entry.isDirectory && !entry.name.startsWith("__MACOSX/")) {
                            zipTotal++
                            val eExt = entry.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                            if (eExt == "pdf") zipPdfs++
                            else if (eExt in imageExts) zipImages++
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
        }
    }

    SmartPickedFile(
        uri = uri,
        displayName = name,
        mimeType = mime,
        sizeBytes = size,
        kind = kind,
        zipPdfCount = zipPdfs,
        zipImageCount = zipImages,
        zipTotalEntries = zipTotal
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartFileActionSheet(
    picked: SmartPickedFile,
    onAction: (SmartFileAction) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalMonkGlass.current
    val headerIcon = when (picked.kind) {
        SmartFileKind.PDF -> Icons.Rounded.PictureAsPdf
        SmartFileKind.IMAGE -> Icons.Rounded.Image
        SmartFileKind.ZIP -> Icons.Rounded.FolderZip
        else -> Icons.Rounded.Description
    }

    val actions: List<Triple<String, String, SmartFileAction>?> = when (picked.kind) {
        SmartFileKind.PDF -> listOf(
            Triple("Open in Reader", "Read, search, highlight & annotate", SmartFileAction.OpenInReader),
            Triple("Verify Digital Signature", "Offline PKCS#7 / green tick check (e-Mitra, CCA)", SmartFileAction.VerifySignature),
            Triple("Compress PDF", "Shrink file size for email & WhatsApp", SmartFileAction.OpenPdfTool(PdfToolType.COMPRESS)),
            Triple("Fill & Sign", "Add text, dates, checkboxes & signature", SmartFileAction.OpenPdfTool(PdfToolType.FORMS_STUDIO)),
            Triple("Merge or Combine", "Join with other PDFs into one file", SmartFileAction.OpenPdfTool(PdfToolType.MERGE)),
            Triple("Organize / Split Pages", "Reorder, rotate, delete or extract pages", SmartFileAction.OpenPdfTool(PdfToolType.ORGANIZE)),
            Triple("Make Searchable (OCR)", "Embed offline selectable text layer", SmartFileAction.OpenPdfTool(PdfToolType.OCR_SCAN)),
            Triple("Protect / Lock PDF", "Encrypt with password & permissions", SmartFileAction.OpenPdfTool(PdfToolType.PROTECT))
        )

        SmartFileKind.IMAGE -> listOf(
            Triple("Convert to PDF + Auto-OCR", "Create searchable A4 PDF offline", SmartFileAction.ImageToPdfAutoOcr),
            Triple("Open Images to PDF Studio", "Add more photos, filters, margins & crop", SmartFileAction.OpenImageToPdfStudio)
        )

        SmartFileKind.ZIP -> buildList {
            if (picked.zipPdfCount > 0) {
                add(
                    Triple(
                        "Extract & Import ${picked.zipPdfCount} PDF${if (picked.zipPdfCount > 1) "s" else ""}",
                        "Unzip PDFs straight into your offline Vault",
                        SmartFileAction.ExtractZipPdfsToVault
                    )
                )
            }
            if (picked.zipImageCount > 0) {
                add(
                    Triple(
                        "Combine ${picked.zipImageCount} Image${if (picked.zipImageCount > 1) "s" else ""} → PDF + OCR",
                        "Build a single searchable PDF from ZIP images",
                        SmartFileAction.ConvertZipImagesToPdf
                    )
                )
            }
            if (picked.zipPdfCount == 0 && picked.zipImageCount == 0) {
                add(
                    Triple(
                        "No PDFs or Images Found",
                        "Archive has ${picked.zipTotalEntries} other file(s) — browse Tools",
                        SmartFileAction.OpenAllTools
                    )
                )
            }
        }

        SmartFileKind.DOCUMENT, SmartFileKind.OTHER -> listOf(
            Triple("Convert in Letter / Doc Studio", "Format text cleanly & export as PDF", SmartFileAction.OpenPdfTool(PdfToolType.LETTER_STUDIO)),
            Triple("Browse All PDF Tools", "See every offline tool available", SmartFileAction.OpenAllTools)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(picked.kind.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(headerIcon, contentDescription = null, tint = picked.kind.accent, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = picked.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonkTagBadge(text = picked.kind.badge, accent = picked.kind.accent)
                        val meta = buildString {
                            if (picked.sizeBytes > 0L) append(formatBytes(picked.sizeBytes))
                            if (picked.kind == SmartFileKind.ZIP && picked.zipTotalEntries > 0) {
                                if (isNotEmpty()) append(" · ")
                                append("${picked.zipPdfCount} PDF · ${picked.zipImageCount} img")
                            }
                        }
                        if (meta.isNotEmpty()) {
                            Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Text(
                text = "Related Actions",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    actions.filterNotNull().forEachIndexed { idx, (title, subtitle, action) ->
                        val (icon, tint) = smartActionVisual(action)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAction(action) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("smart_action_${idx}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (idx < actions.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                thickness = 0.6.dp,
                                color = glass.glassBorder
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun smartActionVisual(action: SmartFileAction): Pair<ImageVector, Color> = when (action) {
    SmartFileAction.OpenInReader -> Icons.Rounded.AutoStories to MaterialTheme.colorScheme.primary
    SmartFileAction.VerifySignature -> Icons.Rounded.Verified to SuccessEmerald
    is SmartFileAction.OpenPdfTool -> when (action.tool) {
        PdfToolType.COMPRESS -> Icons.Rounded.Compress to InfoCobalt
        PdfToolType.FORMS_STUDIO -> Icons.Rounded.Draw to MaterialTheme.colorScheme.primary
        PdfToolType.MERGE -> Icons.AutoMirrored.Rounded.MergeType to InfoCobalt
        PdfToolType.OCR_SCAN -> Icons.Rounded.DocumentScanner to SuccessEmerald
        PdfToolType.PROTECT -> Icons.Rounded.Lock to Color(0xFFEF4444)
        else -> Icons.Rounded.PictureAsPdf to MaterialTheme.colorScheme.primary
    }
    SmartFileAction.ImageToPdfAutoOcr -> Icons.Rounded.DocumentScanner to SuccessEmerald
    SmartFileAction.OpenImageToPdfStudio -> Icons.Rounded.Image to InfoCobalt
    SmartFileAction.ExtractZipPdfsToVault -> Icons.Rounded.Unarchive to Color(0xFF8B5CF6)
    SmartFileAction.ConvertZipImagesToPdf -> Icons.Rounded.DocumentScanner to SuccessEmerald
    SmartFileAction.OpenAllTools -> Icons.Rounded.Description to InfoCobalt
}
