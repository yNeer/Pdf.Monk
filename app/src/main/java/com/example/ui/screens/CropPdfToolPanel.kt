package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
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
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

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
    var rotationDeg by remember(selectedDoc?.id) { mutableFloatStateOf(0f) }
    var activeHandle by remember { mutableStateOf(CropHandle.NONE) }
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
            if (cropModeIndex == 0 && rotationDeg == 0f) {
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
                    val frameWPct = ((cropRect.right - cropRect.left) * 100).roundToInt()
                    val frameHPct = ((cropRect.bottom - cropRect.top) * 100).roundToInt()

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
                            Text("Crop & Rotate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonkTagBadge(text = "${frameWPct}% × ${frameHPct}%", accent = SuccessEmerald)
                            MonkTagBadge(
                                text = if (cropModeIndex == 0) "Auto Detect" else "Touch Crop",
                                accent = MonkOrangePrimary
                            )
                        }
                    }

                    MonkSegmentedSwitch(
                        options = listOf("Auto Crop", "Manual Crop"),
                        selectedIndex = cropModeIndex,
                        onSelect = { idx ->
                            cropModeIndex = idx
                            if (idx == 0 && pageBitmap != null) {
                                scope.launch {
                                    cropRect = withContext(Dispatchers.Default) {
                                        val bmp = rotateBitmapForPreview(pageBitmap!!, rotationDeg)
                                        DocumentEdgeDetector.detectDocumentBounds(bmp)
                                    }
                                }
                            }
                        }
                    )

                    // Live Touch-Screen Page Preview with Crop Overlay & Rotation
                    val rawAspect = pageBitmap?.let {
                        val rad = Math.toRadians(rotationDeg.toDouble())
                        val c = abs(cos(rad)).toFloat()
                        val s = abs(sin(rad)).toFloat()
                        val rw = it.width * c + it.height * s
                        val rh = it.width * s + it.height * c
                        (rw / rh.coerceAtLeast(1f)).coerceIn(0.55f, 1.55f)
                    } ?: 0.72f

                    val currentCrop by rememberUpdatedState(cropRect)
                    val hitRadiusPx = with(LocalDensity.current) { 30.dp.toPx() }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(rawAspect)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1F1713)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (pageBitmap != null) {
                            val bmp = pageBitmap!!
                            val rad = Math.toRadians(rotationDeg.toDouble())
                            val c = abs(cos(rad)).toFloat()
                            val s = abs(sin(rad)).toFloat()
                            val rotW = (bmp.width * c + bmp.height * s).coerceAtLeast(1f)
                            val rotH = (bmp.width * s + bmp.height * c).coerceAtLeast(1f)
                            val cwDp = maxWidth.value.coerceAtLeast(1f)
                            val chDp = maxHeight.value.coerceAtLeast(1f)
                            val fitFactor = min(cwDp / rotW, chDp / rotH)
                            val imgWDp = (bmp.width * fitFactor).dp
                            val imgHDp = (bmp.height * fitFactor).dp

                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Crop preview",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .requiredSize(width = imgWDp, height = imgHDp)
                                    .graphicsLayer {
                                        rotationZ = rotationDeg
                                    }
                            )

                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(pageBitmap) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                val hdl = hitTestCropHandle(start, currentCrop, w, h, hitRadiusPx)
                                                activeHandle = hdl
                                                if (hdl != CropHandle.NONE && cropModeIndex == 0) {
                                                    cropModeIndex = 1
                                                }
                                            },
                                            onDragEnd = { activeHandle = CropHandle.NONE },
                                            onDragCancel = { activeHandle = CropHandle.NONE },
                                            onDrag = { change, dragAmount ->
                                                val hdl = activeHandle
                                                if (hdl == CropHandle.NONE) return@detectDragGestures
                                                change.consume()
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                val dx = dragAmount.x / w
                                                val dy = dragAmount.y / h
                                                cropRect = applyCropDrag(currentCrop, hdl, dx, dy)
                                            }
                                        )
                                    }
                            ) {
                                val l = cropRect.left * size.width
                                val t = cropRect.top * size.height
                                val r = cropRect.right * size.width
                                val b = cropRect.bottom * size.height
                                val boxW = (r - l).coerceAtLeast(0f)
                                val boxH = (b - t).coerceAtLeast(0f)
                                val dim = Color.Black.copy(alpha = 0.50f)

                                drawRect(dim, Offset.Zero, Size(size.width, t))
                                drawRect(dim, Offset(0f, b), Size(size.width, (size.height - b).coerceAtLeast(0f)))
                                drawRect(dim, Offset(0f, t), Size(l, boxH))
                                drawRect(dim, Offset(r, t), Size((size.width - r).coerceAtLeast(0f), boxH))

                                // Rule-of-thirds grid while dragging for precise alignment
                                if (activeHandle != CropHandle.NONE) {
                                    val gridColor = Color.White.copy(alpha = 0.45f)
                                    val strokeW = 1.dp.toPx()
                                    drawLine(gridColor, Offset(l + boxW / 3f, t), Offset(l + boxW / 3f, b), strokeW)
                                    drawLine(gridColor, Offset(l + boxW * 2f / 3f, t), Offset(l + boxW * 2f / 3f, b), strokeW)
                                    drawLine(gridColor, Offset(l, t + boxH / 3f), Offset(r, t + boxH / 3f), strokeW)
                                    drawLine(gridColor, Offset(l, t + boxH * 2f / 3f), Offset(r, t + boxH * 2f / 3f), strokeW)
                                }

                                // Outer Saffron frame
                                drawRect(
                                    color = MonkOrangePrimary,
                                    topLeft = Offset(l, t),
                                    size = Size(boxW, boxH),
                                    style = Stroke(width = 2.5.dp.toPx())
                                )

                                // Edge midpoint pill handles
                                val edgeLen = 22.dp.toPx()
                                val edgeStroke = 4.dp.toPx()
                                val midX = (l + r) / 2f
                                val midY = (t + b) / 2f
                                drawLine(
                                    color = if (activeHandle == CropHandle.TOP) MonkOrangePrimary else Color.White,
                                    start = Offset(midX - edgeLen / 2f, t),
                                    end = Offset(midX + edgeLen / 2f, t),
                                    strokeWidth = edgeStroke
                                )
                                drawLine(
                                    color = if (activeHandle == CropHandle.BOTTOM) MonkOrangePrimary else Color.White,
                                    start = Offset(midX - edgeLen / 2f, b),
                                    end = Offset(midX + edgeLen / 2f, b),
                                    strokeWidth = edgeStroke
                                )
                                drawLine(
                                    color = if (activeHandle == CropHandle.LEFT) MonkOrangePrimary else Color.White,
                                    start = Offset(l, midY - edgeLen / 2f),
                                    end = Offset(l, midY + edgeLen / 2f),
                                    strokeWidth = edgeStroke
                                )
                                drawLine(
                                    color = if (activeHandle == CropHandle.RIGHT) MonkOrangePrimary else Color.White,
                                    start = Offset(r, midY - edgeLen / 2f),
                                    end = Offset(r, midY + edgeLen / 2f),
                                    strokeWidth = edgeStroke
                                )

                                // Thick L-shaped corner handles
                                val cornerLen = 22.dp.toPx()
                                val cs = 5.dp.toPx()
                                val tlColor = if (activeHandle == CropHandle.TOP_LEFT) MonkOrangePrimary else Color.White
                                val trColor = if (activeHandle == CropHandle.TOP_RIGHT) MonkOrangePrimary else Color.White
                                val blColor = if (activeHandle == CropHandle.BOTTOM_LEFT) MonkOrangePrimary else Color.White
                                val brColor = if (activeHandle == CropHandle.BOTTOM_RIGHT) MonkOrangePrimary else Color.White
                                drawLine(tlColor, Offset(l, t), Offset(l + cornerLen, t), cs)
                                drawLine(tlColor, Offset(l, t), Offset(l, t + cornerLen), cs)
                                drawLine(trColor, Offset(r, t), Offset(r - cornerLen, t), cs)
                                drawLine(trColor, Offset(r, t), Offset(r, t + cornerLen), cs)
                                drawLine(blColor, Offset(l, b), Offset(l + cornerLen, b), cs)
                                drawLine(blColor, Offset(l, b), Offset(l, b - cornerLen), cs)
                                drawLine(brColor, Offset(r, b), Offset(r - cornerLen, b), cs)
                                drawLine(brColor, Offset(r, b), Offset(r, b - cornerLen), cs)
                            }
                        } else if (loadingPreview) {
                            CircularProgressIndicator(color = MonkOrangePrimary, modifier = Modifier.size(28.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Drag corners, edges, or inside frame",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Reset Frame",
                            style = MaterialTheme.typography.labelSmall,
                            color = MonkOrangePrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { cropRect = NormalizedCropRect(0f, 0f, 1f, 1f) }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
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

                    // Rotation 0° to 360° with 0, 90, 180, 270, 360 markers
                    RotationDialControl(
                        rotationDeg = rotationDeg,
                        onRotationChange = { rotationDeg = it }
                    )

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
                                            DocumentEdgeDetector.detectDocumentBounds(
                                                rotateBitmapForPreview(bmp, rotationDeg)
                                            )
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Drag corners or edges directly on the page",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "L $lPct% · T $tPct% · R $rPct% · B $bPct%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MonkOrangePrimary
                            )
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
                            val degSnapshot = ((rotationDeg % 360f) + 360f) % 360f
                            val roundedDeg = degSnapshot.roundToInt() % 360
                            val applyAll = scopeIndex == 1
                            val targetIdx = pageIndex
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val srcFile = File(target.filePath)
                                        val base = srcFile.nameWithoutExtension
                                        val outFile = viewModel.repository.createVaultFile("${base}_cropped")
                                        val isRightAngle = (roundedDeg % 90 == 0)

                                        if (isRightAngle) {
                                            val quarterTurns = (roundedDeg / 90) % 4
                                            val unrotRect = unrotateCropRect(rectSnapshot, quarterTurns)
                                            val nativeCropped = com.example.pdf.PdfMonkCoreBridge.cropPagesNative(
                                                inputPath = srcFile.absolutePath,
                                                outputPath = outFile.absolutePath,
                                                left = unrotRect.left,
                                                top = unrotRect.top,
                                                right = unrotRect.right,
                                                bottom = unrotRect.bottom,
                                                targetPage0Based = if (applyAll) -1 else targetIdx
                                            )
                                            if (nativeCropped < 0) {
                                                PDDocument.load(srcFile).use { pdf ->
                                                    val indices = if (applyAll) {
                                                        0 until pdf.numberOfPages
                                                    } else {
                                                        val s = targetIdx.coerceIn(0, pdf.numberOfPages - 1)
                                                        s..s
                                                    }
                                                    for (i in indices) {
                                                        val page = pdf.getPage(i)
                                                        val box = page.cropBox ?: page.mediaBox
                                                        val x0 = box.lowerLeftX + box.width * unrotRect.left
                                                        val x1 = box.lowerLeftX + box.width * unrotRect.right
                                                        val yTop = box.upperRightY - box.height * unrotRect.top
                                                        val yBottom = box.upperRightY - box.height * unrotRect.bottom
                                                        page.cropBox = PDRectangle(
                                                            x0,
                                                            yBottom,
                                                            (x1 - x0).coerceAtLeast(10f),
                                                            (yTop - yBottom).coerceAtLeast(10f)
                                                        )
                                                        if (roundedDeg != 0) {
                                                            page.rotation = (page.rotation + roundedDeg) % 360
                                                        }
                                                    }
                                                    pdf.save(outFile)
                                                }
                                            } else if (roundedDeg != 0) {
                                                // Apply lossless /Rotate metadata on top of Rust-cropped PDF
                                                PDDocument.load(outFile).use { pdf ->
                                                    val indices = if (applyAll) {
                                                        0 until pdf.numberOfPages
                                                    } else {
                                                        val s = targetIdx.coerceIn(0, pdf.numberOfPages - 1)
                                                        s..s
                                                    }
                                                    for (i in indices) {
                                                        val page = pdf.getPage(i)
                                                        page.rotation = (page.rotation + roundedDeg) % 360
                                                    }
                                                    pdf.save(outFile)
                                                }
                                            }
                                        } else {
                                            // Arbitrary 0-360° angle: render, rotate, crop to match preview exactly.
                                            ParcelFileDescriptor.open(srcFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                                                PdfRenderer(pfd).use { renderer ->
                                                    PDDocument().use { outPdf ->
                                                        val count = renderer.pageCount
                                                        for (i in 0 until count) {
                                                            renderer.openPage(i).use { page ->
                                                                val ptW = page.width.toFloat().coerceAtLeast(1f)
                                                                val ptH = page.height.toFloat().coerceAtLeast(1f)
                                                                val scale = (1440f / max(ptW, ptH)).coerceIn(1.2f, 2.5f)
                                                                val bmpW = (ptW * scale).roundToInt().coerceAtLeast(64)
                                                                val bmpH = (ptH * scale).roundToInt().coerceAtLeast(64)
                                                                val rendered = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                                                rendered.eraseColor(android.graphics.Color.WHITE)
                                                                page.render(rendered, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                                                                val shouldTransform = applyAll || i == targetIdx
                                                                val finalBmp = if (shouldTransform) {
                                                                    val rotated = rotateBitmapForPreview(rendered, degSnapshot)
                                                                    if (rotated !== rendered) rendered.recycle()
                                                                    val cl = (rectSnapshot.left * rotated.width).roundToInt().coerceIn(0, rotated.width - 10)
                                                                    val ct = (rectSnapshot.top * rotated.height).roundToInt().coerceIn(0, rotated.height - 10)
                                                                    val cw = ((rectSnapshot.right - rectSnapshot.left) * rotated.width).roundToInt().coerceIn(10, rotated.width - cl)
                                                                    val ch = ((rectSnapshot.bottom - rectSnapshot.top) * rotated.height).roundToInt().coerceIn(10, rotated.height - ct)
                                                                    val cropped = Bitmap.createBitmap(rotated, cl, ct, cw, ch)
                                                                    if (cropped !== rotated) rotated.recycle()
                                                                    cropped
                                                                } else {
                                                                    rendered
                                                                }

                                                                val pageW = if (shouldTransform) (finalBmp.width / scale).coerceAtLeast(36f) else ptW
                                                                val pageH = if (shouldTransform) (finalBmp.height / scale).coerceAtLeast(36f) else ptH
                                                                val outPage = PDPage(PDRectangle(pageW, pageH))
                                                                outPdf.addPage(outPage)
                                                                val pdImg = JPEGFactory.createFromImage(outPdf, finalBmp, 0.90f)
                                                                PDPageContentStream(outPdf, outPage).use { cs ->
                                                                    cs.drawImage(pdImg, 0f, 0f, pageW, pageH)
                                                                }
                                                                finalBmp.recycle()
                                                            }
                                                        }
                                                        outPdf.save(outFile)
                                                    }
                                                }
                                            }
                                        }

                                        viewModel.repository.registerOutputPdf(
                                            file = outFile,
                                            actionTag = if (roundedDeg != 0) "Cropped & Rotated" else if (cropModeIndex == 0) "Auto-Cropped" else "Cropped",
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

private enum class CropHandle {
    NONE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    LEFT,
    TOP,
    RIGHT,
    BOTTOM,
    MOVE
}

private fun hitTestCropHandle(
    pos: Offset,
    rect: NormalizedCropRect,
    w: Float,
    h: Float,
    radius: Float
): CropHandle {
    val l = rect.left * w
    val t = rect.top * h
    val r = rect.right * w
    val b = rect.bottom * h

    // Corners first (highest priority)
    if (hypot(pos.x - l, pos.y - t) <= radius) return CropHandle.TOP_LEFT
    if (hypot(pos.x - r, pos.y - t) <= radius) return CropHandle.TOP_RIGHT
    if (hypot(pos.x - l, pos.y - b) <= radius) return CropHandle.BOTTOM_LEFT
    if (hypot(pos.x - r, pos.y - b) <= radius) return CropHandle.BOTTOM_RIGHT

    // Edges next
    if (abs(pos.x - l) <= radius && pos.y in (t - radius)..(b + radius)) return CropHandle.LEFT
    if (abs(pos.x - r) <= radius && pos.y in (t - radius)..(b + radius)) return CropHandle.RIGHT
    if (abs(pos.y - t) <= radius && pos.x in (l - radius)..(r + radius)) return CropHandle.TOP
    if (abs(pos.y - b) <= radius && pos.x in (l - radius)..(r + radius)) return CropHandle.BOTTOM

    // Inside box -> pan whole frame
    if (pos.x in l..r && pos.y in t..b) return CropHandle.MOVE
    return CropHandle.NONE
}

private fun applyCropDrag(
    rect: NormalizedCropRect,
    handle: CropHandle,
    dx: Float,
    dy: Float
): NormalizedCropRect {
    val minSize = 0.15f
    return when (handle) {
        CropHandle.TOP_LEFT -> rect.copy(
            left = (rect.left + dx).coerceIn(0f, rect.right - minSize),
            top = (rect.top + dy).coerceIn(0f, rect.bottom - minSize)
        )
        CropHandle.TOP_RIGHT -> rect.copy(
            right = (rect.right + dx).coerceIn(rect.left + minSize, 1f),
            top = (rect.top + dy).coerceIn(0f, rect.bottom - minSize)
        )
        CropHandle.BOTTOM_LEFT -> rect.copy(
            left = (rect.left + dx).coerceIn(0f, rect.right - minSize),
            bottom = (rect.bottom + dy).coerceIn(rect.top + minSize, 1f)
        )
        CropHandle.BOTTOM_RIGHT -> rect.copy(
            right = (rect.right + dx).coerceIn(rect.left + minSize, 1f),
            bottom = (rect.bottom + dy).coerceIn(rect.top + minSize, 1f)
        )
        CropHandle.LEFT -> rect.copy(left = (rect.left + dx).coerceIn(0f, rect.right - minSize))
        CropHandle.RIGHT -> rect.copy(right = (rect.right + dx).coerceIn(rect.left + minSize, 1f))
        CropHandle.TOP -> rect.copy(top = (rect.top + dy).coerceIn(0f, rect.bottom - minSize))
        CropHandle.BOTTOM -> rect.copy(bottom = (rect.bottom + dy).coerceIn(rect.top + minSize, 1f))
        CropHandle.MOVE -> {
            val bw = rect.right - rect.left
            val bh = rect.bottom - rect.top
            val nl = (rect.left + dx).coerceIn(0f, 1f - bw)
            val nt = (rect.top + dy).coerceIn(0f, 1f - bh)
            NormalizedCropRect(nl, nt, nl + bw, nt + bh)
        }
        CropHandle.NONE -> rect
    }
}

private fun unrotateCropRect(rect: NormalizedCropRect, quarterTurnsCw: Int): NormalizedCropRect {
    return when (((quarterTurnsCw % 4) + 4) % 4) {
        1 -> NormalizedCropRect(rect.top, 1f - rect.right, rect.bottom, 1f - rect.left)
        2 -> NormalizedCropRect(1f - rect.right, 1f - rect.bottom, 1f - rect.left, 1f - rect.top)
        3 -> NormalizedCropRect(1f - rect.bottom, rect.left, 1f - rect.top, rect.right)
        else -> rect
    }
}

private fun rotateBitmapForPreview(src: Bitmap, degrees: Float): Bitmap {
    val norm = ((degrees % 360f) + 360f) % 360f
    if (norm < 0.01f) return src
    val matrix = android.graphics.Matrix().apply { postRotate(norm) }
    val out = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    return out
}

@Composable
private fun RotationDialControl(
    rotationDeg: Float,
    onRotationChange: (Float) -> Unit
) {
    val degInt = rotationDeg.roundToInt().coerceIn(0, 360)
    val markers = listOf(0, 90, 180, 270, 360)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                Icon(
                    Icons.AutoMirrored.Rounded.RotateRight,
                    contentDescription = null,
                    tint = MonkOrangePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    "Rotation",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (degInt != 0 && degInt != 360) {
                    Text(
                        "Reset",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { onRotationChange(0f) }
                    )
                }
                MonkTagBadge(text = "${degInt}°", accent = MonkOrangePrimary)
            }
        }

        Slider(
            value = rotationDeg.coerceIn(0f, 360f),
            onValueChange = onRotationChange,
            valueRange = 0f..360f,
            colors = SliderDefaults.colors(
                thumbColor = MonkOrangePrimary,
                activeTrackColor = MonkOrangePrimary
            )
        )

        // Visual tick marks and tappable 0°, 90°, 180°, 270°, 360° markers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            markers.forEach { mark ->
                val isSelected = abs(degInt - mark) <= 2
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) MonkOrangePrimary else Color.Transparent)
                        .clickable { onRotationChange(mark.toFloat()) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 2.dp, height = 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) Color.White
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${mark}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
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
