package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.VaultEntity
import com.example.pdf.PageNumberPosition
import com.example.pdf.PdfToolType
import com.example.ui.MainViewModel
import com.example.ui.ToolUiFeedback
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.formatBytes
import com.example.ui.theme.MonkInkDark
import com.example.ui.theme.MonkOrangePrimary
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdvancedToolPanels(
    tool: PdfToolType,
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    feedback: ToolUiFeedback,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit,
    viewModel: MainViewModel
) {
    when (tool) {
        PdfToolType.COMPRESS -> {
            var quality by remember { mutableFloatStateOf(68f) }
            var dpiWidth by remember { mutableFloatStateOf(1100f) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("PDF to Compress", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("JPEG Compression Quality: ${quality.roundToInt()}%", style = MaterialTheme.typography.titleSmall)
                        Slider(value = quality, onValueChange = { quality = it }, valueRange = 25f..92f)
                        Text("Target Resolution Width: ${dpiWidth.roundToInt()} px", style = MaterialTheme.typography.titleSmall)
                        Slider(value = dpiWidth, onValueChange = { dpiWidth = it }, valueRange = 650f..1650f)
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runCompress(it, quality.roundToInt(), dpiWidth.roundToInt()) } },
                    enabled = selectedDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_compress")
                ) {
                    Text("Compress PDF Offline")
                }
            }
        }

        PdfToolType.FLATTEN -> {
            var grayscale by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("PDF to Flatten", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Convert to Print Grayscale", style = MaterialTheme.typography.titleSmall)
                            Text("Saves ink & enforces uniform B&W output", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = grayscale, onCheckedChange = { grayscale = it })
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runFlatten(it, grayscale) } },
                    enabled = selectedDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_flatten")
                ) {
                    Text(if (grayscale) "Flatten & Convert Grayscale" else "Flatten PDF Layers")
                }
            }
        }

        PdfToolType.PROTECT -> {
            var userPwd by remember { mutableStateOf("") }
            var ownerPwd by remember { mutableStateOf("") }
            var allowPrint by remember { mutableStateOf(true) }
            var allowCopy by remember { mutableStateOf(false) }
            var allowModify by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("PDF to Encrypt", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = userPwd,
                            onValueChange = { userPwd = it },
                            label = { Text("Open Password (Required)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = ownerPwd,
                            onValueChange = { ownerPwd = it },
                            label = { Text("Owner Password (Optional)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Allow Printing")
                            Switch(checked = allowPrint, onCheckedChange = { allowPrint = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Allow Text Copy")
                            Switch(checked = allowCopy, onCheckedChange = { allowCopy = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Allow Editing")
                            Switch(checked = allowModify, onCheckedChange = { allowModify = it })
                        }
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runProtect(it, userPwd, ownerPwd, allowPrint, allowCopy, allowModify) } },
                    enabled = selectedDoc != null && userPwd.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("execute_protect")
                ) {
                    Text("Encrypt with AES-128")
                }
            }
        }

        PdfToolType.UNLOCK -> {
            var password by remember { mutableStateOf("") }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("Locked PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Current PDF Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runUnlock(it, password) } },
                    enabled = selectedDoc != null && password.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("execute_unlock")
                ) {
                    Text("Decrypt & Remove Lock")
                }
            }
        }

        PdfToolType.SIGN -> {
            var inkColor by remember { mutableStateOf(MonkInkDark) }
            var pageIdx by remember { mutableFloatStateOf(0f) }
            var posX by remember { mutableFloatStateOf(0.72f) }
            var posY by remember { mutableFloatStateOf(0.84f) }
            var widthFrac by remember { mutableFloatStateOf(0.28f) }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("PDF to Sign", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ink Color", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = inkColor == MonkInkDark, onClick = { inkColor = MonkInkDark }, label = { Text("Charcoal") })
                            FilterChip(selected = inkColor == Color(0xFF1447B8), onClick = { inkColor = Color(0xFF1447B8) }, label = { Text("Royal Blue") })
                            FilterChip(selected = inkColor == MonkOrangePrimary, onClick = { inkColor = MonkOrangePrimary }, label = { Text("Monk Orange") })
                        }
                        if ((selectedDoc?.pageCount ?: 1) > 1) {
                            Text("Target Page: ${pageIdx.roundToInt() + 1}", style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = pageIdx,
                                onValueChange = { pageIdx = it },
                                valueRange = 0f..(selectedDoc?.pageCount?.minus(1)?.coerceAtLeast(1)?.toFloat() ?: 1f)
                            )
                        }
                        Text("Horizontal Position: ${(posX * 100).roundToInt()}% | Vertical: ${(posY * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(value = posX, onValueChange = { posX = it }, valueRange = 0f..1f)
                        Slider(value = posY, onValueChange = { posY = it }, valueRange = 0f..1f)
                        Text("Signature Width: ${(widthFrac * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(value = widthFrac, onValueChange = { widthFrac = it }, valueRange = 0.14f..0.55f)

                        SignatureDrawPad(inkColor = inkColor) { bmp ->
                            selectedDoc?.let {
                                viewModel.runSignPdf(it, bmp, pageIdx.roundToInt(), posX, posY, widthFrac)
                            }
                        }
                    }
                }
            }
        }

        PdfToolType.WATERMARK -> {
            var text by remember { mutableStateOf("CONFIDENTIAL") }
            var opacity by remember { mutableFloatStateOf(0.28f) }
            var angle by remember { mutableFloatStateOf(40f) }
            var fontSize by remember { mutableFloatStateOf(52f) }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("PDF to Watermark", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            label = { Text("Watermark Text") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Opacity: ${(opacity * 100).roundToInt()}%")
                        Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.10f..0.85f)
                        Text("Angle: ${angle.roundToInt()}°")
                        Slider(value = angle, onValueChange = { angle = it }, valueRange = -60f..60f)
                        Text("Font Size: ${fontSize.roundToInt()} pt")
                        Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 22f..86f)
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runWatermark(it, text, opacity, angle, fontSize) } },
                    enabled = selectedDoc != null && text.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("execute_watermark")
                ) {
                    Text("Stamp Watermark")
                }
            }
        }

        PdfToolType.PAGE_NUMBERS -> {
            var headerText by remember { mutableStateOf("PDF Monk Verified") }
            var position by remember { mutableStateOf(PageNumberPosition.BOTTOM_CENTER) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("Target PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = headerText,
                            onValueChange = { headerText = it },
                            label = { Text("Optional Top Header Text") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PageNumberPosition.entries.forEach { pos ->
                                FilterChip(selected = position == pos, onClick = { position = pos }, label = { Text(pos.label) })
                            }
                        }
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runPageNumbers(it, headerText, position) } },
                    enabled = selectedDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_page_numbers")
                ) {
                    Text("Stamp Page Numbers")
                }
            }
        }

        PdfToolType.QR_STAMP -> {
            var qrContent by remember { mutableStateOf("https://pdfmonk.local/verified") }
            var pageIdx by remember { mutableFloatStateOf(0f) }
            val previewBmp = remember(qrContent) {
                if (qrContent.isNotBlank()) viewModel.engine.generateQrBitmap(qrContent, 240) else null
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("Target PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        OutlinedTextField(
                            value = qrContent,
                            onValueChange = { qrContent = it },
                            label = { Text("QR Code URL or Text") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        previewBmp?.let {
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .padding(8.dp)
                            ) {
                                Image(bitmap = it.asImageBitmap(), contentDescription = "QR Preview")
                            }
                        }
                        if ((selectedDoc?.pageCount ?: 1) > 1) {
                            Text("Target Page: ${pageIdx.roundToInt() + 1}")
                            Slider(
                                value = pageIdx,
                                onValueChange = { pageIdx = it },
                                valueRange = 0f..(selectedDoc?.pageCount?.minus(1)?.coerceAtLeast(1)?.toFloat() ?: 1f)
                            )
                        }
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runQrStamp(it, qrContent, pageIdx.roundToInt(), 0.90f, 0.88f, 0.16f) } },
                    enabled = selectedDoc != null && qrContent.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("execute_qr_stamp")
                ) {
                    Text("Stamp QR Code on Bottom-Right")
                }
            }
        }

        PdfToolType.METADATA -> {
            LaunchedEffect(selectedDoc?.id) {
                selectedDoc?.let { viewModel.loadMetadata(it) }
            }
            var title by remember(feedback.metadata) { mutableStateOf(feedback.metadata?.title.orEmpty()) }
            var author by remember(feedback.metadata) { mutableStateOf(feedback.metadata?.author.orEmpty()) }
            var subject by remember(feedback.metadata) { mutableStateOf(feedback.metadata?.subject.orEmpty()) }
            var keywords by remember(feedback.metadata) { mutableStateOf(feedback.metadata?.keywords.orEmpty()) }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("Inspect & Edit PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
                feedback.metadata?.let { meta ->
                    GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("PDF Internals", style = MaterialTheme.typography.titleSmall)
                            Text("Version: PDF ${meta.pdfVersion}  |  Pages: ${meta.pageCount}  |  Size: ${formatBytes(meta.fileSizeBytes)}", style = MaterialTheme.typography.bodySmall)
                            Text("Page Box: ${meta.pageWidthPt.roundToInt()} x ${meta.pageHeightPt.roundToInt()} pt  |  Encrypted: ${meta.isEncrypted}", style = MaterialTheme.typography.bodySmall)
                            if (meta.creator.isNotBlank()) {
                                Text("Creator: ${meta.creator}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = keywords, onValueChange = { keywords = it }, label = { Text("Keywords") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runUpdateMetadata(it, title, author, subject, keywords) } },
                    enabled = selectedDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_metadata_save")
                ) {
                    Text("Save Metadata to New PDF")
                }
            }
        }

        PdfToolType.COMPARE -> {
            var rightDoc by remember(documents) { mutableStateOf(documents.getOrNull(1) ?: documents.firstOrNull()) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VaultPdfPickerCard("Baseline PDF (Left)", selectedDoc, documents, onSelectDoc, onImportExternal)
                VaultPdfPickerCard("Revised PDF (Right)", rightDoc, documents, { rightDoc = it }, onImportExternal)
                MonkPrimaryButton(
                    onClick = {
                        if (selectedDoc != null && rightDoc != null) {
                            viewModel.runCompare(selectedDoc, rightDoc!!)
                        }
                    },
                    enabled = selectedDoc != null && rightDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_compare")
                ) {
                    Text("Run Offline Text & Page Diff")
                }
            }
        }

        else -> Unit
    }
}
