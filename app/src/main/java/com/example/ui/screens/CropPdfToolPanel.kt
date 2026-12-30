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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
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
import com.example.pdf.NormalizedCropQuad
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
    var cropQuad by remember(selectedDoc?.id) {
        mutableStateOf(NormalizedCropRect(0.04f, 0.04f, 0.96f, 0.96f).toQuad())
    }
    val cropRect = cropQuad.boundingRect()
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
                cropQuad = withContext(Dispatchers.Default) {
                    DocumentEdgeDetector.detectDocumentBounds(rendered.second).toQuad()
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
            GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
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
                                    cropQuad = withContext(Dispatchers.Default) {
                                        val bmp = rotateBitmapForPreview(pageBitmap!!, rotationDeg)
                                        DocumentEdgeDetector.detectDocumentBounds(bmp).toQuad()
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

                    val currentQuad by rememberUpdatedState(cropQuad)
                    val hitRadiusPx = with(LocalDensity.current) { 32.dp.toPx() }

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
                                                val hdl = hitTestCropQuadHandle(start, currentQuad, w, h, hitRadiusPx)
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
                                                cropQuad = applyCropQuadDrag(currentQuad, hdl, dx, dy)
                                            }
                                        )
                                    }
                            ) {
                                val tl = Offset(cropQuad.tlX * size.width, cropQuad.tlY * size.height)
                                val tr = Offset(cropQuad.trX * size.width, cropQuad.trY * size.height)
                                val br = Offset(cropQuad.brX * size.width, cropQuad.brY * size.height)
                                val bl = Offset(cropQuad.blX * size.width, cropQuad.blY * size.height)

                                // Exterior dim mask around free 4-corner quad
                                val dimPath = Path().apply {
                                    fillType = PathFillType.EvenOdd
                                    addRect(Rect(0f, 0f, size.width, size.height))
                                    moveTo(tl.x, tl.y)
                                    lineTo(tr.x, tr.y)
                                    lineTo(br.x, br.y)
                                    lineTo(bl.x, bl.y)
                                    close()
                                }
                                drawPath(dimPath, color = Color.Black.copy(alpha = 0.50f))

                                // Rule-of-thirds guide lines while dragging
                                if (activeHandle != CropHandle.NONE) {
                                    val gridColor = Color.White.copy(alpha = 0.45f)
                                    val strokeW = 1.dp.toPx()
                                    for (f in listOf(1f / 3f, 2f / 3f)) {
                                        drawLine(
                                            gridColor,
                                            Offset(tl.x + (tr.x - tl.x) * f, tl.y + (tr.y - tl.y) * f),
                                            Offset(bl.x + (br.x - bl.x) * f, bl.y + (br.y - bl.y) * f),
                                            strokeW
                                        )
                                        drawLine(
                                            gridColor,
                                            Offset(tl.x + (bl.x - tl.x) * f, tl.y + (bl.y - tl.y) * f),
                                            Offset(tr.x + (br.x - tr.x) * f, tr.y + (br.y - tr.y) * f),
                                            strokeW
                                        )
                                    }
                                }

                                // Free 4-corner polygon outline
                                val quadPath = Path().apply {
                                    moveTo(tl.x, tl.y)
                                    lineTo(tr.x, tr.y)
                                    lineTo(br.x, br.y)
                                    lineTo(bl.x, bl.y)
                                    close()
                                }
                                drawPath(
                                    path = quadPath,
                                    color = MonkOrangePrimary,
                                    style = Stroke(width = 2.5.dp.toPx())
                                )

                                // Edge midpoint pill handles
                                val edgeStroke = 4.dp.toPx()
                                val topMid = Offset((tl.x + tr.x) / 2f, (tl.y + tr.y) / 2f)
                                val botMid = Offset((bl.x + br.x) / 2f, (bl.y + br.y) / 2f)
                                val leftMid = Offset((tl.x + bl.x) / 2f, (tl.y + bl.y) / 2f)
                                val rightMid = Offset((tr.x + br.x) / 2f, (tr.y + br.y) / 2f)
                                val dotR = 4.dp.toPx()
                                drawCircle(if (activeHandle == CropHandle.TOP) MonkOrangePrimary else Color.White, dotR, topMid)
                                drawCircle(if (activeHandle == CropHandle.BOTTOM) MonkOrangePrimary else Color.White, dotR, botMid)
                                drawCircle(if (activeHandle == CropHandle.LEFT) MonkOrangePrimary else Color.White, dotR, leftMid)
                                drawCircle(if (activeHandle == CropHandle.RIGHT) MonkOrangePrimary else Color.White, dotR, rightMid)
                                // subtle shadow stroke on edge midpoints
                                drawCircle(MonkOrangePrimary.copy(alpha = 0.6f), dotR, topMid, style = Stroke(edgeStroke * 0.25f))
                                drawCircle(MonkOrangePrimary.copy(alpha = 0.6f), dotR, botMid, style = Stroke(edgeStroke * 0.25f))
                                drawCircle(MonkOrangePrimary.copy(alpha = 0.6f), dotR, leftMid, style = Stroke(edgeStroke * 0.25f))
                                drawCircle(MonkOrangePrimary.copy(alpha = 0.6f), dotR, rightMid, style = Stroke(edgeStroke * 0.25f))

                                // Independent Adobe Scan-style circular corner handles
                                val outerR = 10.dp.toPx()
                                val innerR = 6.dp.toPx()
                                listOf(
                                    CropHandle.TOP_LEFT to tl,
                                    CropHandle.TOP_RIGHT to tr,
                                    CropHandle.BOTTOM_LEFT to bl,
                                    CropHandle.BOTTOM_RIGHT to br
                                ).forEach { (handle, center) ->
                                    val active = activeHandle == handle
                                    drawCircle(
                                        color = if (active) com.example.ui.theme.MonkOrangeVibrant else Color.White,
                                        radius = if (active) outerR + 2.5f else outerR,
                                        center = center
                                    )
                                    drawCircle(
                                        color = MonkOrangePrimary,
                                        radius = if (active) innerR + 1.5f else innerR,
                                        center = center
                                    )
                                }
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
                            "Drag each corner independently",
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
                                .clickable { cropQuad = NormalizedCropQuad.FULL }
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
                                        cropQuad = withContext(Dispatchers.Default) {
                                            DocumentEdgeDetector.detectDocumentBounds(
                                                rotateBitmapForPreview(bmp, rotationDeg)
                                            ).toQuad()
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
                                        .clickable { cropQuad = preset.toQuad() }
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
                            val quadSnapshot = cropQuad
                            val rectSnapshot = quadSnapshot.boundingRect()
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
                                        val isRect = isAxisAlignedQuad(quadSnapshot)

                                        if (isRightAngle && isRect) {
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
                                            // Independent 4-corner perspective warp OR arbitrary 0-360° angle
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
                                                                    val warped = DocumentEdgeDetector.warpQuadBitmap(rotated, quadSnapshot)
                                                                    if (warped !== rotated) rotated.recycle()
                                                                    warped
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

private fun isAxisAlignedQuad(q: NormalizedCropQuad, eps: Float = 0.008f): Boolean =
    abs(q.tlY - q.trY) <= eps &&
        abs(q.blY - q.brY) <= eps &&
        abs(q.tlX - q.blX) <= eps &&
        abs(q.trX - q.brX) <= eps

private fun hitTestCropQuadHandle(
    pos: Offset,
    quad: NormalizedCropQuad,
    w: Float,
    h: Float,
    radius: Float
): CropHandle {
    val tl = Offset(quad.tlX * w, quad.tlY * h)
    val tr = Offset(quad.trX * w, quad.trY * h)
    val bl = Offset(quad.blX * w, quad.blY * h)
    val br = Offset(quad.brX * w, quad.brY * h)

    // 4 independent corner dots first (closest wins within hit radius)
    val corners = listOf(
        CropHandle.TOP_LEFT to hypot(pos.x - tl.x, pos.y - tl.y),
        CropHandle.TOP_RIGHT to hypot(pos.x - tr.x, pos.y - tr.y),
        CropHandle.BOTTOM_LEFT to hypot(pos.x - bl.x, pos.y - bl.y),
        CropHandle.BOTTOM_RIGHT to hypot(pos.x - br.x, pos.y - br.y)
    )
    val bestCorner = corners.minByOrNull { it.second }
    if (bestCorner != null && bestCorner.second <= radius) return bestCorner.first

    // Edge midpoints next
    val topMid = Offset((tl.x + tr.x) / 2f, (tl.y + tr.y) / 2f)
    val botMid = Offset((bl.x + br.x) / 2f, (bl.y + br.y) / 2f)
    val leftMid = Offset((tl.x + bl.x) / 2f, (tl.y + bl.y) / 2f)
    val rightMid = Offset((tr.x + br.x) / 2f, (tr.y + br.y) / 2f)
    val mids = listOf(
        CropHandle.TOP to hypot(pos.x - topMid.x, pos.y - topMid.y),
        CropHandle.BOTTOM to hypot(pos.x - botMid.x, pos.y - botMid.y),
        CropHandle.LEFT to hypot(pos.x - leftMid.x, pos.y - leftMid.y),
        CropHandle.RIGHT to hypot(pos.x - rightMid.x, pos.y - rightMid.y)
    )
    val bestMid = mids.minByOrNull { it.second }
    if (bestMid != null && bestMid.second <= radius * 0.9f) return bestMid.first

    // Inside bounding box -> pan entire quad
    val b = quad.boundingRect()
    if (pos.x in (b.left * w)..(b.right * w) && pos.y in (b.top * h)..(b.bottom * h)) {
        return CropHandle.MOVE
    }
    return CropHandle.NONE
}

/** Moves each of the 4 corner dots strictly independently (no forced rectangle locking). */
private fun applyCropQuadDrag(
    quad: NormalizedCropQuad,
    handle: CropHandle,
    dx: Float,
    dy: Float
): NormalizedCropQuad {
    val minGap = 0.08f
    return when (handle) {
        CropHandle.TOP_LEFT -> quad.copy(
            tlX = (quad.tlX + dx).coerceIn(0f, min(quad.trX, quad.brX) - minGap),
            tlY = (quad.tlY + dy).coerceIn(0f, min(quad.blY, quad.brY) - minGap)
        )
        CropHandle.TOP_RIGHT -> quad.copy(
            trX = (quad.trX + dx).coerceIn(max(quad.tlX, quad.blX) + minGap, 1f),
            trY = (quad.trY + dy).coerceIn(0f, min(quad.brY, quad.blY) - minGap)
        )
        CropHandle.BOTTOM_RIGHT -> quad.copy(
            brX = (quad.brX + dx).coerceIn(max(quad.blX, quad.tlX) + minGap, 1f),
            brY = (quad.brY + dy).coerceIn(max(quad.trY, quad.tlY) + minGap, 1f)
        )
        CropHandle.BOTTOM_LEFT -> quad.copy(
            blX = (quad.blX + dx).coerceIn(0f, min(quad.brX, quad.trX) - minGap),
            blY = (quad.blY + dy).coerceIn(max(quad.tlY, quad.trY) + minGap, 1f)
        )
        CropHandle.TOP -> quad.copy(
            tlY = (quad.tlY + dy).coerceIn(0f, quad.blY - minGap),
            trY = (quad.trY + dy).coerceIn(0f, quad.brY - minGap)
        )
        CropHandle.BOTTOM -> quad.copy(
            blY = (quad.blY + dy).coerceIn(quad.tlY + minGap, 1f),
            brY = (quad.brY + dy).coerceIn(quad.trY + minGap, 1f)
        )
        CropHandle.LEFT -> quad.copy(
            tlX = (quad.tlX + dx).coerceIn(0f, quad.trX - minGap),
            blX = (quad.blX + dx).coerceIn(0f, quad.brX - minGap)
        )
        CropHandle.RIGHT -> quad.copy(
            trX = (quad.trX + dx).coerceIn(quad.tlX + minGap, 1f),
            brX = (quad.brX + dx).coerceIn(quad.blX + minGap, 1f)
        )
        CropHandle.MOVE -> {
            val minX = minOf(quad.tlX, quad.trX, quad.brX, quad.blX)
            val maxX = maxOf(quad.tlX, quad.trX, quad.brX, quad.blX)
            val minY = minOf(quad.tlY, quad.trY, quad.brY, quad.blY)
            val maxY = maxOf(quad.tlY, quad.trY, quad.brY, quad.blY)
            val clampedDx = dx.coerceIn(-minX, 1f - maxX)
            val clampedDy = dy.coerceIn(-minY, 1f - maxY)
            NormalizedCropQuad(
                tlX = quad.tlX + clampedDx,
                tlY = quad.tlY + clampedDy,
                trX = quad.trX + clampedDx,
                trY = quad.trY + clampedDy,
                brX = quad.brX + clampedDx,
                brY = quad.brY + clampedDy,
                blX = quad.blX + clampedDx,
                blY = quad.blY + clampedDy
            )
        }
        CropHandle.NONE -> quad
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
