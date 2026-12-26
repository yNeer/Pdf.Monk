package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.VaultEntity
import com.example.pdf.DocumentEdgeDetector
import com.example.pdf.NormalizedCropRect
import com.example.ui.MainViewModel
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkTagBadge
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CropPdfToolPanel(
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit,
    onOpenReader: (Long) -> Unit,
    viewModel: MainViewModel
) {
    val scope = rememberCoroutineScope()
    var pageIndex by remember(selectedDoc?.id) { mutableIntStateOf(0) }
    var pageBitmap by remember(selectedDoc?.id, pageIndex) { mutableStateOf<Bitmap?>(null) }
    var totalPages by remember(selectedDoc?.id) { mutableIntStateOf(selectedDoc?.pageCount?.coerceAtLeast(1) ?: 1) }
    var loadingPreview by remember(selectedDoc?.id, pageIndex) { mutableStateOf(false) }

    var cropModeIndex by remember { mutableIntStateOf(0) } // 0 = Auto Crop, 1 = Manual Crop
    var scopeIndex by remember { mutableIntStateOf(1) } // 0 = Current Page, 1 = All Pages
    var cropRect by remember(selectedDoc?.id) { mutableStateOf(NormalizedCropRect(0.04f, 0.04f, 0.96f, 0.96f)) }
    var processing by remember { mutableStateOf(false) }
    var lastOutputDoc by remember(selectedDoc?.id) { mutableStateOf<VaultEntity?>(null) }

    LaunchedEffect(selectedDoc?.filePath, pageIndex) {
        val doc = selectedDoc ?: return@LaunchedEffect
        val file = File(doc.filePath)
        if (!file.exists()) return@LaunchedEffect
        loadingPreview = true
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val count = renderer.pageCount.coerceAtLeast(1)
                        val safeIdx = pageIndex.coerceIn(0, count - 1)
                        renderer.openPage(safeIdx).use { page ->
                            val targetW = 720
                            val targetH = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * targetW)
                                .toInt().coerceIn(320, 1100)
                            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            count to bmp
                        }
                    }
                }
            }.getOrNull()
        }
        loadingPreview = false
        if (rendered != null) {
            totalPages = rendered.first
            pageBitmap = rendered.second
            if (cropModeIndex == 0) {
                cropRect = withContext(Dispatchers.Default) {
                    DocumentEdgeDetector.detectDocumentBounds(rendered.second)
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VaultPdfPickerCard(
            label = "Select PDF to Crop",
            selectedDoc = selectedDoc,
            documents = documents,
            onSelectDoc = onSelectDoc,
            onImportExternal = onImportExternal
        )

        if (selectedDoc != null) {
            GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Crop, contentDescription = null, tint = MonkOrangePrimary, modifier = Modifier.size(18.dp))
                            Text("Crop Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        MonkTagBadge(
                            text = if (cropModeIndex == 0) "Auto Detect" else "Manual",
                            accent = MonkOrangePrimary
                        )
                    }

                    MonkSegmentedSwitch(
                        options = listOf("Auto Crop", "Manual Crop"),
                        selectedIndex = cropModeIndex,
                        onSelect = { idx ->
                            cropModeIndex = idx
                            if (idx == 0 && pageBitmap != null) {
                                scope.launch {
                                    cropRect = withContext(Dispatchers.Default) {
                                        DocumentEdgeDetector.detectDocumentBounds(pageBitmap!!)
                                    }
                                }
                            }
                        }
                    )

                    // Live Page Preview with Crop Overlay
                    val previewAspect = pageBitmap?.let {
                        (it.width.toFloat() / it.height.coerceAtLeast(1)).coerceIn(0.55f, 1.5f)
                    } ?: 0.72f

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(previewAspect)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1F1713)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (pageBitmap != null) {
                            Image(
                                bitmap = pageBitmap!!.asImageBitmap(),
                                contentDescription = "Crop preview",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val l = cropRect.left * size.width
                                val t = cropRect.top * size.height
                                val r = cropRect.right * size.width
                                val b = cropRect.bottom * size.height
                                val dim = Color.Black.copy(alpha = 0.48f)
                                drawRect(dim, Offset.Zero, Size(size.width, t))
                                drawRect(dim, Offset(0f, b), Size(size.width, size.height - b))
                                drawRect(dim, Offset(0f, t), Size(l, b - t))
                                drawRect(dim, Offset(r, t), Size(size.width - r, b - t))
                                drawRect(
                                    color = MonkOrangePrimary,
                                    topLeft = Offset(l, t),
                                    size = Size(r - l, b - t),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                                val cornerLen = 18.dp.toPx()
                                val cs = 5.dp.toPx()
                                val c = Color.White
                                drawLine(c, Offset(l, t), Offset(l + cornerLen, t), cs)
                                drawLine(c, Offset(l, t), Offset(l, t + cornerLen), cs)
                                drawLine(c, Offset(r, t), Offset(r - cornerLen, t), cs)
                                drawLine(c, Offset(r, t), Offset(r, t + cornerLen), cs)
                                drawLine(c, Offset(l, b), Offset(l + cornerLen, b), cs)
                                drawLine(c, Offset(l, b), Offset(l, b - cornerLen), cs)
                                drawLine(c, Offset(r, b), Offset(r - cornerLen, b), cs)
                                drawLine(c, Offset(r, b), Offset(r, b - cornerLen), cs)
                            }
                        } else if (loadingPreview) {
                            CircularProgressIndicator(color = MonkOrangePrimary, modifier = Modifier.size(28.dp))
                        }
                    }

                    // Page navigation
                    if (totalPages > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                enabled = pageIndex > 0,
                                onClick = { if (pageIndex > 0) pageIndex-- }
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous page")
                            }
                            Text(
                                "Page ${pageIndex + 1} of $totalPages",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(
                                enabled = pageIndex < totalPages - 1,
                                onClick = { if (pageIndex < totalPages - 1) pageIndex++ }
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next page")
                            }
                        }
                    }

                    val lPct = (cropRect.left * 100).roundToInt()
                    val tPct = (cropRect.top * 100).roundToInt()
                    val rPct = ((1f - cropRect.right) * 100).roundToInt()
                    val bPct = ((1f - cropRect.bottom) * 100).roundToInt()

                    if (cropModeIndex == 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MonkOrangePrimary.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Auto margins: L $lPct% · T $tPct% · R $rPct% · B $bPct%",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Re-Detect",
                                style = MaterialTheme.typography.labelMedium,
                                color = MonkOrangePrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable {
                                    val bmp = pageBitmap ?: return@clickable
                                    scope.launch {
                                        cropRect = withContext(Dispatchers.Default) {
                                            DocumentEdgeDetector.detectDocumentBounds(bmp)
                                        }
                                    }
                                }
                            )
                        }
                    } else {
                        // Quick margin presets
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "Full" to NormalizedCropRect(0f, 0f, 1f, 1f),
                                "Tight 4%" to NormalizedCropRect(0.04f, 0.04f, 0.96f, 0.96f),
                                "Book 10%" to NormalizedCropRect(0.10f, 0.08f, 0.90f, 0.92f)
                            ).forEach { (label, preset) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { cropRect = preset }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        CropEdgeSlider("Left", lPct, cropRect.left, 0f..0.42f) {
                            cropRect = cropRect.copy(left = min(it, cropRect.right - 0.15f))
                        }
                        CropEdgeSlider("Top", tPct, cropRect.top, 0f..0.42f) {
                            cropRect = cropRect.copy(top = min(it, cropRect.bottom - 0.15f))
                        }
                        CropEdgeSlider("Right", rPct, 1f - cropRect.right, 0f..0.42f) {
                            val newRight = 1f - it
                            cropRect = cropRect.copy(right = max(newRight, cropRect.left + 0.15f))
                        }
                        CropEdgeSlider("Bottom", bPct, 1f - cropRect.bottom, 0f..0.42f) {
                            val newBottom = 1f - it
                            cropRect = cropRect.copy(bottom = max(newBottom, cropRect.top + 0.15f))
                        }
                    }

                    MonkSegmentedSwitch(
                        options = listOf("Current Page (${pageIndex + 1})", "All Pages ($totalPages)"),
                        selectedIndex = scopeIndex,
                        onSelect = { scopeIndex = it }
                    )

                    MonkPrimaryButton(
                        enabled = !processing,
                        onClick = {
                            if (processing) return@MonkPrimaryButton
                            processing = true
                            val target = selectedDoc
                            val rectSnapshot = cropRect
                            val applyAll = scopeIndex == 1
                            val targetIdx = pageIndex
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val srcFile = File(target.filePath)
                                        val base = srcFile.nameWithoutExtension
                                        val outFile = viewModel.repository.createVaultFile("${base}_cropped")
                                        val nativeCropped = com.example.pdf.PdfMonkCoreBridge.cropPagesNative(
                                            inputPath = srcFile.absolutePath,
                                            outputPath = outFile.absolutePath,
                                            left = rectSnapshot.left,
                                            top = rectSnapshot.top,
                                            right = rectSnapshot.right,
                                            bottom = rectSnapshot.bottom,
                                            targetPage0Based = if (applyAll) -1 else targetIdx
                                        )
                                        if (nativeCropped < 0) {
                                            PDDocument.load(srcFile).use { pdf ->
                                                val indices = if (applyAll) {
                                                    0 until pdf.numberOfPages
                                                } else {
                                                    targetIdx.coerceIn(0, pdf.numberOfPages - 1)..targetIdx.coerceIn(0, pdf.numberOfPages - 1)
                                                }
                                                for (i in indices) {
                                                    val page = pdf.getPage(i)
                                                    val box = page.cropBox ?: page.mediaBox
                                                    val x0 = box.lowerLeftX + box.width * rectSnapshot.left
                                                    val x1 = box.lowerLeftX + box.width * rectSnapshot.right
                                                    // PDF Y-axis runs bottom-up while NormalizedCropRect runs top-down.
                                                    val yTop = box.upperRightY - box.height * rectSnapshot.top
                                                    val yBottom = box.upperRightY - box.height * rectSnapshot.bottom
                                                    page.cropBox = PDRectangle(
                                                        x0,
                                                        yBottom,
                                                        (x1 - x0).coerceAtLeast(10f),
                                                        (yTop - yBottom).coerceAtLeast(10f)
                                                    )
                                                }
                                                pdf.save(outFile)
                                            }
                                        }
                                        viewModel.repository.registerOutputPdf(
                                            file = outFile,
                                            actionTag = if (cropModeIndex == 0) "Auto-Cropped" else "Cropped",
                                            folderName = target.folderName
                                        )
                                    }
                                }
                                processing = false
                                result.onSuccess { saved ->
                                    lastOutputDoc = saved
                                    viewModel.postMessage("Saved cropped PDF: ${saved.fileName}")
                                }.onFailure { err ->
                                    viewModel.postMessage(err.message ?: "Failed to crop PDF.")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (processing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(
                                if (cropModeIndex == 0) Icons.Rounded.AutoFixHigh else Icons.Rounded.Crop,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                processing -> "Cropping PDF..."
                                cropModeIndex == 0 -> "Apply Auto Crop & Save"
                                else -> "Apply Manual Crop & Save"
                            }
                        )
                    }

                    lastOutputDoc?.let { out ->
                        Spacer(Modifier.height(2.dp))
                        MonkGlassButton(
                            onClick = { onOpenReader(out.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Preview ${out.fileName}", color = SuccessEmerald, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CropEdgeSlider(
    label: String,
    percent: Int,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
            Text("$percent%", style = MaterialTheme.typography.labelSmall, color = MonkOrangePrimary, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MonkOrangePrimary,
                activeTrackColor = MonkOrangePrimary
            )
        )
    }
}
