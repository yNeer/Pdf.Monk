package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.PagePreset
import com.example.pdf.DocumentEdgeDetector
import com.example.pdf.MonkRole
import com.example.pdf.NormalizedCropQuad
import com.example.pdf.NormalizedCropRect
import com.example.pdf.ScanFilterMode
import com.example.ui.MainViewModel
import com.example.ui.ToolUiFeedback
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.MonkOrangeVibrant
import com.example.ui.theme.SuccessEmeraldDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class AdobeScanMode(val label: String, val defaultFilter: ScanFilterMode) {
    WHITEBOARD("Whiteboard", ScanFilterMode.WHITEBOARD),
    BOOK("Book", ScanFilterMode.MAGIC_CONTRAST),
    DOCUMENT("Document", ScanFilterMode.MAGIC_CONTRAST),
    ID_CARD("ID Card", ScanFilterMode.MAGIC_CONTRAST),
    BUSINESS_CARD("Business Card", ScanFilterMode.MAGIC_CONTRAST),
    RECEIPT("Receipt", ScanFilterMode.RECEIPT)
}

private enum class ScannerStage {
    CAMERA,
    CROP,
    REVIEW
}

private data class ScannedPageItem(
    val uri: Uri,
    val previewBmp: Bitmap
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CameraScannerScreen(
    folders: List<String>,
    defaultPreset: PagePreset,
    defaultQuality: Int,
    feedback: ToolUiFeedback,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenReader: (Long) -> Unit,
    onShareFile: (File, String) -> Unit,
    initialEditDoc: com.example.data.local.VaultEntity? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var stage by remember { mutableStateOf(ScannerStage.CAMERA) }
    var scanMode by remember { mutableStateOf(AdobeScanMode.DOCUMENT) }
    var autoOcrEnabled by remember { mutableStateOf(true) }
    var torchEnabled by remember { mutableStateOf(false) }
    var attachedCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureUseCase by remember { mutableStateOf<ImageCapture?>(null) }
    var capturing by remember { mutableStateOf(false) }

    // Live Files-by-Google-style page detection & auto-capture state
    var autoCaptureEnabled by remember { mutableStateOf(true) }
    var liveDetectedBounds by remember { mutableStateOf(NormalizedCropRect(0.08f, 0.14f, 0.92f, 0.86f)) }
    var livePageDetected by remember { mutableStateOf(false) }
    var autoHoldProgress by remember { mutableFloatStateOf(0f) }
    var lastAutoScanMs by remember { mutableStateOf(0L) }

    // Pending edge-crop stage after snapping a frame (or re-cropping from Review)
    var pendingRawBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCropQuad by remember { mutableStateOf(NormalizedCropQuad()) }
    var pendingBlurScore by remember { mutableFloatStateOf(100f) }
    var pendingCropIsAuto by remember { mutableStateOf(true) }
    var editingPageIndex by remember { mutableStateOf<Int?>(null) }

    val scannedPages = remember { mutableStateListOf<ScannedPageItem>() }
    val defaultDateLabel = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
    }
    var outName by remember {
        mutableStateOf(initialEditDoc?.fileName?.removeSuffix(".pdf") ?: "Scan $defaultDateLabel")
    }
    var filterMode by remember { mutableStateOf(ScanFilterMode.MAGIC_CONTRAST) }
    var preset by remember { mutableStateOf(defaultPreset) }
    var jpegQuality by remember { mutableFloatStateOf(defaultQuality.coerceAtLeast(92).toFloat()) }
    var hqSaveEnabled by remember { mutableStateOf(true) }
    val effectiveQuality = if (hqSaveEnabled) 98 else jpegQuality.roundToInt().coerceIn(72, 92)
    var filtersSheetOpen by remember { mutableStateOf(false) }
    var savingPdf by remember { mutableStateOf(false) }
    var saveNameDialogOpen by remember { mutableStateOf(false) }

    // Preload saved PDF pages when opening scanner in post-save Edit mode (like Adobe Scan)
    androidx.compose.runtime.LaunchedEffect(initialEditDoc?.id) {
        val docToEdit = initialEditDoc ?: return@LaunchedEffect
        val srcFile = File(docToEdit.filePath)
        if (!srcFile.exists() || docToEdit.isEncrypted) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val count = viewModel.engine.getPageCount(srcFile).coerceIn(0, 30)
                (0 until count).mapNotNull { idx ->
                    val bmp = viewModel.engine.renderPageBitmap(srcFile, idx, 1280) ?: return@mapNotNull null
                    val uri = DocumentEdgeDetector.saveCroppedScanUri(
                        context = context,
                        bitmap = bmp,
                        crop = NormalizedCropRect(),
                        index = idx
                    )
                    val maxThumb = 900
                    val thumb = if (maxOf(bmp.width, bmp.height) > maxThumb) {
                        val ratio = maxThumb.toFloat() / maxOf(bmp.width, bmp.height)
                        Bitmap.createScaledBitmap(
                            bmp,
                            (bmp.width * ratio).toInt().coerceAtLeast(1),
                            (bmp.height * ratio).toInt().coerceAtLeast(1),
                            true
                        ).also { if (it !== bmp) bmp.recycle() }
                    } else bmp
                    ScannedPageItem(uri = uri, previewBmp = thumb)
                }
            }.getOrDefault(emptyList())
        }
        if (loaded.isNotEmpty()) {
            scannedPages.clear()
            scannedPages.addAll(loaded)
            filterMode = ScanFilterMode.ORIGINAL
            stage = ScannerStage.REVIEW
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        runCatching {
                            val bmp = context.contentResolver.openInputStream(uri)?.use { stream ->
                                val tmp = File(context.cacheDir, "gal_${System.nanoTime()}.jpg")
                                tmp.outputStream().use { out -> stream.copyTo(out) }
                                val decoded = DocumentEdgeDetector.loadBitmapOriented(tmp)
                                tmp.delete()
                                decoded
                            } ?: return@runCatching null
                            val maxThumb = 720
                            val thumb = if (maxOf(bmp.width, bmp.height) > maxThumb) {
                                val ratio = maxThumb.toFloat() / maxOf(bmp.width, bmp.height)
                                Bitmap.createScaledBitmap(
                                    bmp,
                                    (bmp.width * ratio).toInt().coerceAtLeast(1),
                                    (bmp.height * ratio).toInt().coerceAtLeast(1),
                                    true
                                )
                            } else bmp
                            ScannedPageItem(uri = uri, previewBmp = thumb)
                        }.getOrNull()
                    }
                }
                if (imported.isNotEmpty()) {
                    scannedPages.addAll(imported)
                    stage = ScannerStage.REVIEW
                } else {
                    viewModel.postMessage("Could not load selected image(s).")
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingRawBitmap = null
        }
    }

    fun rotateBitmap90(src: Bitmap): Bitmap {
        val m = Matrix().apply { postRotate(90f) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    }

    fun snapPage() {
        val capture = imageCaptureUseCase ?: return
        if (capturing) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        capturing = true
        val scanTmp = File(context.cacheDir, "raw_cam_${System.currentTimeMillis()}.jpg")
        val opts = ImageCapture.OutputFileOptions.Builder(scanTmp).build()
        capture.takePicture(
            opts,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                val bmp = DocumentEdgeDetector.loadBitmapOriented(scanTmp)
                                scanTmp.delete()
                                bmp?.let {
                                    Triple(
                                        it,
                                        DocumentEdgeDetector.detectDocumentBounds(it),
                                        DocumentEdgeDetector.estimateBlurScore(it)
                                    )
                                }
                            }.getOrNull()
                        }
                        capturing = false
                        if (result != null) {
                            pendingRawBitmap = result.first
                            pendingCropQuad = result.second.toQuad()
                            pendingBlurScore = result.third
                            stage = ScannerStage.CROP
                        } else {
                            viewModel.postMessage("Could not decode camera frame.")
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    capturing = false
                    scanTmp.delete()
                    viewModel.postMessage(exception.message ?: "Camera capture failed")
                }
            }
        )
    }

    // Full-screen dark studio background (Adobe Scan 1-to-1 feel)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0C))
    ) {
        when {
            !hasCameraPermission -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlayfulBabyMonkVector(role = MonkRole.CAMERA_SCANNER, size = 92.dp)
                            Text("Enable Camera Scanner", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "Adobe Scan-style edge detection, multi-page capture, and automatic offline OCR — 100% on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            MonkPrimaryButton(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.fillMaxWidth().testTag("grant_camera_permission_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Allow Camera Access")
                            }
                            MonkGlassButton(
                                onClick = {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Import Photos from Gallery")
                            }
                            TextButton(onClick = onBack) { Text("Back") }
                        }
                    }
                }
            }

            stage == ScannerStage.CROP && pendingRawBitmap != null -> {
                val rawBmp = pendingRawBitmap!!
                val aspect = (rawBmp.width.toFloat() / rawBmp.height.coerceAtLeast(1)).coerceIn(0.45f, 1.8f)
                var savingPage by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    // Top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                pendingRawBitmap = null
                                stage = ScannerStage.CAMERA
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Retake", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Adjust Borders", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            val isBlurry = pendingBlurScore < 18f
                            Text(
                                text = if (isBlurry) "Slightly blurry · Consider retaking" else "Sharp focus detected",
                                color = if (isBlurry) Color(0xFFFFB74D) else SuccessEmeraldDark,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        IconButton(
                            onClick = {
                                val rotated = rotateBitmap90(rawBmp)
                                pendingRawBitmap = rotated
                                pendingCropQuad = DocumentEdgeDetector.detectDocumentBounds(rotated).toQuad()
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate 90°", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Preview with crop overlay
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(aspect)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black)
                        ) {
                            Image(
                                bitmap = rawBmp.asImageBitmap(),
                                contentDescription = "Captured page preview",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                            val currentQuad by androidx.compose.runtime.rememberUpdatedState(pendingCropQuad)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                        var activeCorner = -1 // 0=TL, 1=TR, 2=BR, 3=BL
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                val q = currentQuad
                                                val corners = listOf(
                                                    Offset(q.tlX * w, q.tlY * h),
                                                    Offset(q.trX * w, q.trY * h),
                                                    Offset(q.brX * w, q.brY * h),
                                                    Offset(q.blX * w, q.blY * h)
                                                )
                                                var bestIdx = -1
                                                var bestDist = 120f * 120f
                                                corners.forEachIndexed { idx, pt ->
                                                    val dx = pt.x - start.x
                                                    val dy = pt.y - start.y
                                                    val d2 = dx * dx + dy * dy
                                                    if (d2 < bestDist) {
                                                        bestDist = d2
                                                        bestIdx = idx
                                                    }
                                                }
                                                activeCorner = bestIdx
                                                if (bestIdx >= 0) pendingCropIsAuto = false
                                            },
                                            onDragEnd = { activeCorner = -1 },
                                            onDragCancel = { activeCorner = -1 },
                                            onDrag = { change, _ ->
                                                if (activeCorner < 0) return@detectDragGestures
                                                change.consume()
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                val nx = (change.position.x / w).coerceIn(0f, 1f)
                                                val ny = (change.position.y / h).coerceIn(0f, 1f)
                                                val q = currentQuad
                                                val minGap = 0.08f
                                                pendingCropQuad = when (activeCorner) {
                                                    0 -> q.copy(
                                                        tlX = nx.coerceAtMost(q.trX - minGap),
                                                        tlY = ny.coerceAtMost(q.blY - minGap)
                                                    )
                                                    1 -> q.copy(
                                                        trX = nx.coerceAtLeast(q.tlX + minGap),
                                                        trY = ny.coerceAtMost(q.brY - minGap)
                                                    )
                                                    2 -> q.copy(
                                                        brX = nx.coerceAtLeast(q.blX + minGap),
                                                        brY = ny.coerceAtLeast(q.trY + minGap)
                                                    )
                                                    else -> q.copy(
                                                        blX = nx.coerceAtMost(q.brX - minGap),
                                                        blY = ny.coerceAtLeast(q.tlY + minGap)
                                                    )
                                                }
                                            }
                                        )
                                    }
                            ) {
                                val w = size.width
                                val h = size.height
                                val tl = Offset(pendingCropQuad.tlX * w, pendingCropQuad.tlY * h)
                                val tr = Offset(pendingCropQuad.trX * w, pendingCropQuad.trY * h)
                                val br = Offset(pendingCropQuad.brX * w, pendingCropQuad.brY * h)
                                val bl = Offset(pendingCropQuad.blX * w, pendingCropQuad.blY * h)

                                val maskPath = androidx.compose.ui.graphics.Path().apply {
                                    fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                                    addRect(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
                                    moveTo(tl.x, tl.y)
                                    lineTo(tr.x, tr.y)
                                    lineTo(br.x, br.y)
                                    lineTo(bl.x, bl.y)
                                    close()
                                }
                                drawPath(maskPath, color = Color.Black.copy(alpha = 0.45f))

                                val quadPath = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(tl.x, tl.y)
                                    lineTo(tr.x, tr.y)
                                    lineTo(br.x, br.y)
                                    lineTo(bl.x, bl.y)
                                    close()
                                }
                                drawPath(quadPath, color = MonkOrangeVibrant, style = Stroke(width = 5f))

                                listOf(tl, tr, br, bl).forEach { corner ->
                                    drawCircle(color = Color.White, radius = 17f, center = corner)
                                    drawCircle(color = MonkOrangePrimary, radius = 10.5f, center = corner)
                                }
                            }
                        }
                    }

                    // Compact Edge Fine-Tune Panel (Auto Crop / Manual Crop / No Crop)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF141418))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isNoCrop = pendingCropQuad.isFullFrame()
                            val pillBg: (Boolean) -> Color = { active ->
                                if (active) MonkOrangePrimary else Color.White.copy(alpha = 0.09f)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pillBg(pendingCropIsAuto && !isNoCrop))
                                    .clickable {
                                        pendingCropIsAuto = true
                                        pendingCropQuad = DocumentEdgeDetector.detectDocumentBounds(rawBmp).toQuad()
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Text("Auto Crop", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pillBg(!pendingCropIsAuto && !isNoCrop))
                                    .clickable { pendingCropIsAuto = false }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Crop, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Text("Manual Crop", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(0.78f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pillBg(isNoCrop))
                                    .clickable {
                                        pendingCropIsAuto = false
                                        pendingCropQuad = NormalizedCropQuad.FULL
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No Crop", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                        if (pendingCropIsAuto) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MonkOrangePrimary.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val br = pendingCropQuad.boundingRect()
                                val lPct = (br.left * 100).toInt()
                                val tPct = (br.top * 100).toInt()
                                val rPct = ((1f - br.right) * 100).toInt()
                                val bPct = ((1f - br.bottom) * 100).toInt()
                                Text(
                                    "Auto-detected (L $lPct% · T $tPct% · R $rPct% · B $bPct%)",
                                    color = Color.White.copy(alpha = 0.9f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    "Adjust",
                                    color = MonkOrangeVibrant,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { pendingCropIsAuto = false }
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val br = pendingCropQuad.boundingRect()
                                val lPct = (br.left * 100).toInt()
                                val tPct = (br.top * 100).toInt()
                                val rPct = ((1f - br.right) * 100).toInt()
                                val bPct = ((1f - br.bottom) * 100).toInt()
                                Text(
                                    "Drag each corner independently",
                                    color = Color.White.copy(alpha = 0.90f),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "L $lPct% · T $tPct% · R $rPct% · B $bPct%",
                                    color = MonkOrangeVibrant,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MonkGlassButton(
                                onClick = {
                                    val returnToReview = editingPageIndex != null
                                    editingPageIndex = null
                                    pendingRawBitmap = null
                                    stage = if (returnToReview && scannedPages.isNotEmpty()) ScannerStage.REVIEW else ScannerStage.CAMERA
                                },
                                modifier = Modifier.weight(0.45f)
                            ) { Text(if (editingPageIndex != null) "Cancel" else "Retake", color = Color.White) }
                            MonkPrimaryButton(
                                enabled = !savingPage,
                                onClick = {
                                    if (savingPage) return@MonkPrimaryButton
                                    savingPage = true
                                    val quadSnapshot = pendingCropQuad
                                    val editIdx = editingPageIndex
                                    val pageIdx = editIdx ?: scannedPages.size
                                    val isCardPairMode = scanMode == AdobeScanMode.ID_CARD || scanMode == AdobeScanMode.BUSINESS_CARD
                                    val isBookSplitMode = scanMode == AdobeScanMode.BOOK && editIdx == null
                                    scope.launch {
                                        val savedItems = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val flatBmp = DocumentEdgeDetector.warpQuadBitmap(rawBmp, quadSnapshot)
                                                if (isBookSplitMode) {
                                                    val topHalf = NormalizedCropRect(0f, 0f, 1f, 0.5f)
                                                    val botHalf = NormalizedCropRect(0f, 0.5f, 1f, 1f)
                                                    listOf(topHalf, botHalf).mapIndexed { offset, subCrop ->
                                                        val uri = DocumentEdgeDetector.saveCroppedScanUri(
                                                            context = context,
                                                            bitmap = flatBmp,
                                                            crop = subCrop,
                                                            index = pageIdx + offset
                                                        )
                                                        val thumb = DocumentEdgeDetector.cropBitmap(flatBmp, subCrop)
                                                        val maxThumb = 900
                                                        val scaled = if (maxOf(thumb.width, thumb.height) > maxThumb) {
                                                            val ratio = maxThumb.toFloat() / maxOf(thumb.width, thumb.height)
                                                            Bitmap.createScaledBitmap(
                                                                thumb,
                                                                (thumb.width * ratio).toInt().coerceAtLeast(1),
                                                                (thumb.height * ratio).toInt().coerceAtLeast(1),
                                                                true
                                                            )
                                                        } else thumb
                                                        ScannedPageItem(uri = uri, previewBmp = scaled)
                                                    }.also { if (flatBmp !== rawBmp) flatBmp.recycle() }
                                                } else {
                                                    val croppedUri = DocumentEdgeDetector.saveCroppedQuadScanUri(
                                                        context = context,
                                                        bitmap = rawBmp,
                                                        quad = quadSnapshot,
                                                        index = pageIdx
                                                    )
                                                    val maxThumb = 900
                                                    val scaledThumb = if (maxOf(flatBmp.width, flatBmp.height) > maxThumb) {
                                                        val ratio = maxThumb.toFloat() / maxOf(flatBmp.width, flatBmp.height)
                                                        Bitmap.createScaledBitmap(
                                                            flatBmp,
                                                            (flatBmp.width * ratio).toInt().coerceAtLeast(1),
                                                            (flatBmp.height * ratio).toInt().coerceAtLeast(1),
                                                            true
                                                        ).also { if (flatBmp !== rawBmp) flatBmp.recycle() }
                                                    } else flatBmp
                                                    listOf(ScannedPageItem(uri = croppedUri, previewBmp = scaledThumb))
                                                }
                                            }
                                        }
                                        savingPage = false
                                        savedItems.onSuccess { items ->
                                            if (editIdx != null && editIdx in scannedPages.indices) {
                                                scannedPages[editIdx] = items.first()
                                                editingPageIndex = null
                                                pendingRawBitmap = null
                                                stage = ScannerStage.REVIEW
                                            } else {
                                                scannedPages.addAll(items)
                                                pendingRawBitmap = null
                                                if (isBookSplitMode) {
                                                    viewModel.postMessage("Split book spread into 2 pages.")
                                                    stage = ScannerStage.REVIEW
                                                } else if (isCardPairMode && scannedPages.size == 2) {
                                                    val label = scanMode.label
                                                    val front = scannedPages[0].uri
                                                    val back = scannedPages[1].uri
                                                    val outLabel = if (scanMode == AdobeScanMode.BUSINESS_CARD) "Business_Card" else "ID_Card"
                                                    viewModel.runIdCardTwoUpPdf(
                                                        frontUri = front,
                                                        backUri = back,
                                                        outputName = "${outLabel}_${System.currentTimeMillis() / 1000}",
                                                        filterMode = filterMode,
                                                        label = label,
                                                        onCompleted = { savedDoc ->
                                                            scannedPages.clear()
                                                            onOpenReader(savedDoc.id)
                                                        }
                                                    )
                                                } else {
                                                    stage = ScannerStage.CAMERA
                                                }
                                            }
                                        }.onFailure { err ->
                                            viewModel.postMessage(err.message ?: "Could not save scanned page.")
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("accept_cropped_scan_btn")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                val isCardPairMode = scanMode == AdobeScanMode.ID_CARD || scanMode == AdobeScanMode.BUSINESS_CARD
                                val ctaText = when {
                                    savingPage -> "Saving..."
                                    editingPageIndex != null -> "Apply Crop"
                                    scanMode == AdobeScanMode.BOOK -> "Split into 2 Pages"
                                    isCardPairMode && scannedPages.isEmpty() -> "Keep Front · Next Back"
                                    isCardPairMode && scannedPages.size == 1 -> "Combine on 1 Page"
                                    else -> "Keep Page (${scannedPages.size + 1})"
                                }
                                Text(ctaText)
                            }
                        }
                        if ((scanMode == AdobeScanMode.ID_CARD || scanMode == AdobeScanMode.BUSINESS_CARD) &&
                            editingPageIndex == null && scannedPages.isEmpty()
                        ) {
                            MonkGlassButton(
                                enabled = !savingPage,
                                onClick = {
                                    if (savingPage) return@MonkGlassButton
                                    savingPage = true
                                    val quadSnapshot = pendingCropQuad
                                    val outLabel = if (scanMode == AdobeScanMode.BUSINESS_CARD) "Business_Card" else "ID_Card"
                                    scope.launch {
                                        val savedUri = withContext(Dispatchers.IO) {
                                            runCatching {
                                                DocumentEdgeDetector.saveCroppedQuadScanUri(
                                                    context = context,
                                                    bitmap = rawBmp,
                                                    quad = quadSnapshot,
                                                    index = 0
                                                )
                                            }.getOrNull()
                                        }
                                        savingPage = false
                                        if (savedUri != null) {
                                            pendingRawBitmap = null
                                            viewModel.runImagesToPdfWithAutoOcr(
                                                uris = listOf(savedUri),
                                                outputName = "${outLabel}_${System.currentTimeMillis() / 1000}",
                                                preset = preset,
                                                filterMode = filterMode,
                                                quality = effectiveQuality,
                                                autoOcr = autoOcrEnabled,
                                                onCompleted = { savedDoc ->
                                                    scannedPages.clear()
                                                    onOpenReader(savedDoc.id)
                                                }
                                            )
                                        } else {
                                            viewModel.postMessage("Could not save single card page.")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("save_single_card_btn")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Single Page PDF (Skip Back Side)", color = Color.White)
                            }
                        }
                    }
                }
            }

            stage == ScannerStage.REVIEW && scannedPages.isNotEmpty() -> {
                val pagerState = rememberPagerState(
                    initialPage = (scannedPages.size - 1).coerceAtLeast(0),
                    pageCount = { scannedPages.size }
                )
                val currentIdx = pagerState.currentPage.coerceIn(0, scannedPages.lastIndex)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    // Adobe Scan-style Review Top Bar: Back | Editable Name | Save PDF
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF141418))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = { stage = ScannerStage.CAMERA }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to camera", tint = Color.White)
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BasicTextField(
                                value = outName,
                                onValueChange = { outName = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                cursorBrush = SolidColor(MonkOrangeVibrant),
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit file name",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(16.dp).clickable { saveNameDialogOpen = true }
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (hqSaveEnabled) MonkOrangeVibrant.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(
                                1.dp,
                                if (hqSaveEnabled) MonkOrangeVibrant else Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { hqSaveEnabled = !hqSaveEnabled }
                                .testTag("toggle_hq_scan_btn")
                        ) {
                            Text(
                                text = "HQ",
                                color = if (hqSaveEnabled) MonkOrangeVibrant else Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (savingPdf) MonkOrangePrimary.copy(alpha = 0.5f) else MonkOrangePrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(enabled = !savingPdf) {
                                    savingPdf = true
                                    viewModel.runImagesToPdfWithAutoOcr(
                                        uris = scannedPages.map { it.uri },
                                        outputName = outName,
                                        preset = preset,
                                        filterMode = filterMode,
                                        quality = effectiveQuality,
                                        autoOcr = autoOcrEnabled,
                                        onCompleted = { savedDoc ->
                                            savingPdf = false
                                            onOpenReader(savedDoc.id)
                                        }
                                    )
                                }
                                .testTag("build_scanned_pdf_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (savingPdf) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = if (savingPdf) "OCR..." else "Save PDF",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Page Counter + Auto-OCR Status Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Page ${currentIdx + 1} of ${scannedPages.size} · ${filterMode.label}",
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (autoOcrEnabled) SuccessEmeraldDark.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { autoOcrEnabled = !autoOcrEnabled }
                        ) {
                            Text(
                                text = if (autoOcrEnabled) "OCR ON · Searchable" else "OCR OFF",
                                color = if (autoOcrEnabled) SuccessEmeraldDark else Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Full-width Swipeable Scanned Pages Pager
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                        pageSpacing = 14.dp
                    ) { pageIndex ->
                        val pageItem = scannedPages[pageIndex]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF1F1713))
                                .border(0.7.dp, Color(0xFFFFC29E).copy(alpha = 0.24f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = pageItem.previewBmp.asImageBitmap(),
                                contentDescription = "Scanned page ${pageIndex + 1}",
                                contentScale = ContentScale.Fit,
                                colorFilter = filterMode.toPreviewColorFilter(),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Live Filter Thumbnail Filmstrip (Orion/Adobe Scan-inspired)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val activeThumb = scannedPages[currentIdx].previewBmp.asImageBitmap()
                        ScanFilterMode.entries.forEach { mode ->
                            val selected = mode == filterMode
                            val shortLabel = when (mode) {
                                ScanFilterMode.ORIGINAL -> "Original"
                                ScanFilterMode.MAGIC_CONTRAST -> "Magic"
                                ScanFilterMode.GRAYSCALE -> "Gray"
                                ScanFilterMode.BLACK_WHITE -> "B&W"
                                ScanFilterMode.WHITEBOARD -> "Clean"
                                ScanFilterMode.RECEIPT -> "Receipt"
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(62.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (selected) 2.dp else 0.8.dp,
                                        color = if (selected) MonkOrangePrimary else Color(0xFF836350).copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .background(if (selected) MonkOrangePrimary.copy(alpha = 0.16f) else Color(0xFF1F1713))
                                    .clickable { filterMode = mode }
                                    .padding(3.dp)
                            ) {
                                Image(
                                    bitmap = activeThumb,
                                    contentDescription = shortLabel,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = mode.toPreviewColorFilter(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = shortLabel,
                                    color = if (selected) MonkOrangeVibrant else Color(0xFFE6D2C5),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Optional 2-Up ID / Business Card button when 2 pages captured
                    AnimatedVisibility(visible = scannedPages.size == 2) {
                        val isBizCard = scanMode == AdobeScanMode.BUSINESS_CARD
                        val cardLabel = if (isBizCard) "Business Card" else "ID Card"
                        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                            MonkGlassButton(
                                onClick = {
                                    viewModel.runIdCardTwoUpPdf(
                                        frontUri = scannedPages[0].uri,
                                        backUri = scannedPages[1].uri,
                                        outputName = "${outName}_${if (isBizCard) "Card" else "ID"}_2Up",
                                        filterMode = filterMode,
                                        label = cardLabel,
                                        onCompleted = { savedDoc ->
                                            scannedPages.clear()
                                            onOpenReader(savedDoc.id)
                                        }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("build_id_card_twoup_btn")
                            ) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = MonkOrangeVibrant, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Combine Front + Back $cardLabel on 1 Page", color = Color.White)
                            }
                        }
                    }

                    // Adobe Scan Bottom Edit Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF140F0C))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ScannerActionButton(Icons.Rounded.AddAPhoto, "Add Page") {
                            stage = ScannerStage.CAMERA
                        }
                        ScannerActionButton(Icons.Rounded.Crop, "Crop") {
                            val item = scannedPages.getOrNull(currentIdx) ?: return@ScannerActionButton
                            editingPageIndex = currentIdx
                            pendingRawBitmap = item.previewBmp
                            pendingCropIsAuto = true
                            pendingCropQuad = DocumentEdgeDetector.detectDocumentBounds(item.previewBmp).toQuad()
                            stage = ScannerStage.CROP
                        }
                        ScannerActionButton(Icons.Rounded.Tune, "Filters") {
                            filtersSheetOpen = true
                        }
                        ScannerActionButton(Icons.AutoMirrored.Rounded.RotateRight, "Rotate") {
                            val item = scannedPages[currentIdx]
                            scope.launch {
                                val updated = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val rotated = rotateBitmap90(item.previewBmp)
                                        val newUri = DocumentEdgeDetector.saveCroppedScanUri(
                                            context = context,
                                            bitmap = rotated,
                                            crop = NormalizedCropRect(),
                                            index = currentIdx
                                        )
                                        ScannedPageItem(uri = newUri, previewBmp = rotated)
                                    }.getOrNull()
                                }
                                if (updated != null && currentIdx in scannedPages.indices) {
                                    scannedPages[currentIdx] = updated
                                }
                            }
                        }
                        ScannerActionButton(Icons.Rounded.DeleteOutline, "Delete") {
                            if (currentIdx in scannedPages.indices) {
                                scannedPages.removeAt(currentIdx)
                                if (scannedPages.isEmpty()) stage = ScannerStage.CAMERA
                            }
                        }
                    }
                }
            }

            else -> {
                // Auto-capture hold countdown when paper corners stay steady (Files by Google style)
                val currentBounds by androidx.compose.runtime.rememberUpdatedState(liveDetectedBounds)
                val currentCapturing by androidx.compose.runtime.rememberUpdatedState(capturing)
                val currentAutoCap by androidx.compose.runtime.rememberUpdatedState(autoCaptureEnabled)
                androidx.compose.runtime.LaunchedEffect(livePageDetected, autoCaptureEnabled, stage) {
                    if (!livePageDetected || !autoCaptureEnabled || stage != ScannerStage.CAMERA) {
                        autoHoldProgress = 0f
                        return@LaunchedEffect
                    }
                    var anchor = currentBounds
                    var elapsedMs = 0L
                    val holdTargetMs = 1050L
                    while (livePageDetected && currentAutoCap && stage == ScannerStage.CAMERA) {
                        kotlinx.coroutines.delay(55L)
                        if (currentCapturing || System.currentTimeMillis() - lastAutoScanMs < 1800L) {
                            autoHoldProgress = 0f
                            elapsedMs = 0L
                            continue
                        }
                        val b = currentBounds
                        val drift = maxOf(
                            kotlin.math.abs(b.left - anchor.left),
                            kotlin.math.abs(b.top - anchor.top),
                            kotlin.math.abs(b.right - anchor.right),
                            kotlin.math.abs(b.bottom - anchor.bottom)
                        )
                        if (drift > 0.055f) {
                            anchor = b
                            elapsedMs = 0L
                            autoHoldProgress = 0f
                        } else {
                            elapsedMs += 55L
                            autoHoldProgress = (elapsedMs.toFloat() / holdTargetMs).coerceIn(0f, 1f)
                            if (elapsedMs >= holdTargetMs) {
                                lastAutoScanMs = System.currentTimeMillis()
                                autoHoldProgress = 0f
                                snapPage()
                                break
                            }
                        }
                    }
                    autoHoldProgress = 0f
                }

                val analysisExecutor = remember { java.util.concurrent.Executors.newSingleThreadExecutor() }
                DisposableEffect(Unit) {
                    onDispose { analysisExecutor.shutdownNow() }
                }

                // Full-screen Live CameraX Adobe Scan + Files-by-Google Auto-Detect Viewfinder
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                            val providerFuture = ProcessCameraProvider.getInstance(ctx)
                            providerFuture.addListener({
                                runCatching {
                                    val provider = providerFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val imgCap = ImageCapture.Builder()
                                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                                        .setJpegQuality(98)
                                        .build()
                                    var lastAnalyzeMs = 0L
                                    val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
                                    val analysis = androidx.camera.core.ImageAnalysis.Builder()
                                        .setBackpressureStrategy(androidx.camera.core.ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                        .also { ia ->
                                            ia.setAnalyzer(analysisExecutor) { imageProxy ->
                                                try {
                                                    val now = System.currentTimeMillis()
                                                    if (now - lastAnalyzeMs < 110L) return@setAnalyzer
                                                    lastAnalyzeMs = now
                                                    val yPlane = imageProxy.planes[0]
                                                    val buf = yPlane.buffer
                                                    val rowStride = yPlane.rowStride
                                                    val pixStride = yPlane.pixelStride
                                                    val srcW = imageProxy.width
                                                    val srcH = imageProxy.height
                                                    val rot = imageProxy.imageInfo.rotationDegrees

                                                    val sampleW = 72
                                                    val sampleH = 96
                                                    val luma = FloatArray(sampleW * sampleH)
                                                    val bytes = ByteArray(buf.remaining())
                                                    buf.get(bytes)

                                                    for (oy in 0 until sampleH) {
                                                        val ny = oy.toFloat() / sampleH
                                                        for (ox in 0 until sampleW) {
                                                            val nx = ox.toFloat() / sampleW
                                                            val (snx, sny) = when (rot) {
                                                                90 -> ny to (1f - nx)
                                                                180 -> (1f - nx) to (1f - ny)
                                                                270 -> (1f - ny) to nx
                                                                else -> nx to ny
                                                            }
                                                            val sx = (snx * (srcW - 1)).toInt().coerceIn(0, srcW - 1)
                                                            val sy = (sny * (srcH - 1)).toInt().coerceIn(0, srcH - 1)
                                                            val offset = sy * rowStride + sx * pixStride
                                                            val yByte = if (offset in bytes.indices) (bytes[offset].toInt() and 0xFF) else 0
                                                            luma[oy * sampleW + ox] = yByte.toFloat()
                                                        }
                                                    }

                                                    val det = DocumentEdgeDetector.detectLiveFromLuma(luma, sampleW, sampleH)
                                                    mainHandler.post {
                                                        livePageDetected = det.detected
                                                        if (det.detected) {
                                                            liveDetectedBounds = det.bounds
                                                        }
                                                    }
                                                } finally {
                                                    imageProxy.close()
                                                }
                                            }
                                        }
                                    imageCaptureUseCase = imgCap
                                    provider.unbindAll()
                                    attachedCamera = provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        imgCap,
                                        analysis
                                    )
                                }.onFailure { err ->
                                    viewModel.postMessage(err.message ?: "Camera unavailable on this device.")
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Smooth Animated Live Paper Overlay (Files by Google style adapted to Calm Saffron)
                    val animL by animateFloatAsState(liveDetectedBounds.left, spring(stiffness = Spring.StiffnessMediumLow), label = "det_l")
                    val animT by animateFloatAsState(liveDetectedBounds.top, spring(stiffness = Spring.StiffnessMediumLow), label = "det_t")
                    val animR by animateFloatAsState(liveDetectedBounds.right, spring(stiffness = Spring.StiffnessMediumLow), label = "det_r")
                    val animB by animateFloatAsState(liveDetectedBounds.bottom, spring(stiffness = Spring.StiffnessMediumLow), label = "det_b")

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val accent = if (livePageDetected) MonkOrangeVibrant else Color.White.copy(alpha = 0.55f)
                        if (livePageDetected) {
                            val left = animL * w
                            val top = animT * h
                            val right = animR * w
                            val bottom = animB * h
                            val bw = (right - left).coerceAtLeast(12f)
                            val bh = (bottom - top).coerceAtLeast(12f)
                            // Translucent glowing highlight fill over the detected paper
                            drawRect(
                                color = MonkOrangeVibrant.copy(alpha = 0.20f),
                                topLeft = Offset(left, top),
                                size = Size(bw, bh)
                            )
                            drawRect(
                                color = accent,
                                topLeft = Offset(left, top),
                                size = Size(bw, bh),
                                style = Stroke(width = 5f)
                            )
                            val c = 34f
                            drawLine(Color.White, Offset(left, top), Offset(left + c, top), strokeWidth = 7f)
                            drawLine(Color.White, Offset(left, top), Offset(left, top + c), strokeWidth = 7f)
                            drawLine(Color.White, Offset(right, top), Offset(right - c, top), strokeWidth = 7f)
                            drawLine(Color.White, Offset(right, top), Offset(right, top + c), strokeWidth = 7f)
                            drawLine(Color.White, Offset(left, bottom), Offset(left + c, bottom), strokeWidth = 7f)
                            drawLine(Color.White, Offset(left, bottom), Offset(left, bottom - c), strokeWidth = 7f)
                            drawLine(Color.White, Offset(right, bottom), Offset(right - c, bottom), strokeWidth = 7f)
                            drawLine(Color.White, Offset(right, bottom), Offset(right, bottom - c), strokeWidth = 7f)
                        } else {
                            val padX = 28.dp.toPx()
                            val padTop = 148.dp.toPx()
                            val padBot = 176.dp.toPx()
                            val fl = padX
                            val ft = padTop
                            val fr = w - padX
                            val fb = (h - padBot).coerceAtLeast(ft + 100f)
                            val corner = 44f
                            drawRect(Color.White.copy(alpha = 0.16f), Offset(fl, ft), Size(fr - fl, fb - ft), style = Stroke(width = 2f))
                            drawLine(accent, Offset(fl, ft), Offset(fl + corner, ft), strokeWidth = 5f)
                            drawLine(accent, Offset(fl, ft), Offset(fl, ft + corner), strokeWidth = 5f)
                            drawLine(accent, Offset(fr, ft), Offset(fr - corner, ft), strokeWidth = 5f)
                            drawLine(accent, Offset(fr, ft), Offset(fr, ft + corner), strokeWidth = 5f)
                            drawLine(accent, Offset(fl, fb), Offset(fl + corner, fb), strokeWidth = 5f)
                            drawLine(accent, Offset(fl, fb), Offset(fl, fb - corner), strokeWidth = 5f)
                            drawLine(accent, Offset(fr, fb), Offset(fr - corner, fb), strokeWidth = 5f)
                            drawLine(accent, Offset(fr, fb), Offset(fr, fb - corner), strokeWidth = 5f)
                        }
                        if (scanMode == AdobeScanMode.BOOK) {
                            drawLine(
                                color = MonkOrangeVibrant.copy(alpha = 0.90f),
                                start = Offset(28.dp.toPx(), h / 2f),
                                end = Offset(w - 28.dp.toPx(), h / 2f),
                                strokeWidth = 5f,
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(22f, 16f), 0f)
                            )
                        }
                    }

                    // Contextual mode + live auto-scan status pill (Files by Google style)
                    val modeHint = when {
                        capturing -> "Scanning..."
                        autoHoldProgress > 0.05f && autoCaptureEnabled -> "Hold steady... Scanning automatically"
                        livePageDetected && autoCaptureEnabled -> "Page detected · Hold steady"
                        scanMode == AdobeScanMode.BOOK -> "Align book spine with dotted line · splits into 2 pages"
                        scanMode == AdobeScanMode.ID_CARD -> when (scannedPages.size) {
                            0 -> "Step 1/2: Scan ID Front"
                            1 -> "Step 2/2: Scan ID Back → auto-combines on 1 page"
                            else -> "Front & Back captured · tap thumbnail to combine"
                        }
                        scanMode == AdobeScanMode.BUSINESS_CARD -> when (scannedPages.size) {
                            0 -> "Step 1/2: Scan Business Card Front"
                            1 -> "Step 2/2: Scan Business Card Back → auto-combines on 1 page"
                            else -> "Front & Back captured · tap thumbnail to combine"
                        }
                        else -> "Looking for page..."
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 172.dp)
                            .border(
                                0.9.dp,
                                if (livePageDetected) MonkOrangeVibrant.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
                                RoundedCornerShape(999.dp)
                            )
                    ) {
                        Text(
                            text = modeHint,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }

                    // Top Matte-Black Adobe Scan Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(Color.Black)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("scanner_back")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close scanner", tint = Color.White, modifier = Modifier.size(24.dp))
                        }

                        // Auto-Capture + Auto-OCR compact status toggles
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (autoCaptureEnabled) MonkOrangePrimary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f))
                                    .border(
                                        0.8.dp,
                                        if (autoCaptureEnabled) MonkOrangeVibrant.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.20f),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable { autoCaptureEnabled = !autoCaptureEnabled }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = if (autoCaptureEnabled) MonkOrangeVibrant else Color.White.copy(alpha = 0.70f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (autoCaptureEnabled) "AUTO" else "MANUAL",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (autoOcrEnabled) MonkOrangePrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f))
                                    .border(
                                        0.8.dp,
                                        if (autoOcrEnabled) MonkOrangeVibrant.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.20f),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable { autoOcrEnabled = !autoOcrEnabled }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DocumentScanner,
                                    contentDescription = null,
                                    tint = if (autoOcrEnabled) MonkOrangeVibrant else Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (autoOcrEnabled) "OCR ON" else "OCR OFF",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (scannedPages.isNotEmpty()) stage = ScannerStage.REVIEW
                            },
                            enabled = scannedPages.isNotEmpty()
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = "Edit scans",
                                tint = if (scannedPages.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.30f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Bottom Matte-Black Adobe Scan Control Deck
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(Color.Black)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(top = 12.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Horizontal Mode Carousel (Whiteboard · Book · Document · ID Card · Business Card · Receipt)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AdobeScanMode.entries.forEach { mode ->
                                val active = mode == scanMode
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            scanMode = mode
                                            filterMode = mode.defaultFilter
                                        }
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = mode.label,
                                        color = if (active) MonkOrangeVibrant else Color.White.copy(alpha = 0.78f),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (active) {
                                        Spacer(Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(width = 20.dp, height = 2.5.dp)
                                                .clip(CircleShape)
                                                .background(MonkOrangeVibrant)
                                        )
                                    }
                                }
                            }
                        }

                        // Authentic Adobe Scan 5-Control Shutter Row: Gallery | Enhance | Ring Shutter | Flash | Stack
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Gallery Import
                            IconButton(
                                onClick = {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Import from Gallery", tint = Color.White, modifier = Modifier.size(26.dp))
                            }

                            // 2. Quick Auto-Enhance / Magic Filter Toggle
                            val magicOn = filterMode != ScanFilterMode.ORIGINAL
                            IconButton(
                                onClick = {
                                    filterMode = if (magicOn) ScanFilterMode.ORIGINAL else ScanFilterMode.MAGIC_CONTRAST
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoFixHigh,
                                    contentDescription = "Auto enhance",
                                    tint = if (magicOn) MonkOrangeVibrant else Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(25.dp)
                                )
                            }

                            // 3. Signature Adobe Scan Hollow Ring Shutter with Saffron Arc
                            val shutterInteraction = remember { MutableInteractionSource() }
                            val shutterPressed by shutterInteraction.collectIsPressedAsState()
                            val shutterScale by animateFloatAsState(
                                targetValue = if (shutterPressed) 0.90f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "shutter_scale"
                            )
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .graphicsLayer {
                                        scaleX = shutterScale
                                        scaleY = shutterScale
                                    }
                                    .minimumInteractiveComponentSize()
                                    .testTag("camera_shutter_button")
                                    .clickable(
                                        interactionSource = shutterInteraction,
                                        indication = null,
                                        onClick = ::snapPage
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeW = 3.5.dp.toPx()
                                    val inset = strokeW / 2f + 2f
                                    drawArc(
                                        color = Color.White,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                        style = Stroke(width = strokeW)
                                    )
                                    drawArc(
                                        color = MonkOrangeVibrant,
                                        startAngle = -90f,
                                        sweepAngle = if (autoHoldProgress > 0.01f) autoHoldProgress * 360f else 84f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                        style = Stroke(width = strokeW + 1.dp.toPx())
                                    )
                                }
                                if (capturing) {
                                    CircularProgressIndicator(
                                        color = MonkOrangeVibrant,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            // 4. Flash Toggle (right next to shutter for one-hand reach)
                            IconButton(
                                onClick = {
                                    torchEnabled = !torchEnabled
                                    attachedCamera?.cameraControl?.enableTorch(torchEnabled)
                                },
                                modifier = Modifier.size(48.dp).testTag("scanner_torch_toggle")
                            ) {
                                Icon(
                                    if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                    contentDescription = "Toggle Flash",
                                    tint = if (torchEnabled) MonkOrangeVibrant else Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            // 5. Captured Page Stack Thumbnail (always keeps shutter dead-center)
                            if (scannedPages.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable { stage = ScannerStage.REVIEW }
                                        .testTag("open_scan_review_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = scannedPages.last().previewBmp.asImageBitmap(),
                                        contentDescription = "Review scanned pages",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.5.dp, Color.White, RoundedCornerShape(8.dp))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(MonkOrangePrimary)
                                            .border(1.5.dp, Color.Black, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${scannedPages.size}",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(width = 36.dp, height = 46.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (saveNameDialogOpen) {
        AlertDialog(
            onDismissRequest = { if (!savingPdf) saveNameDialogOpen = false },
            containerColor = Color(0xFF1F1713),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFE6D2C5),
            title = {
                Text("Save Scanned PDF", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${scannedPages.size} page(s) · ${filterMode.label} · ${if (autoOcrEnabled) "Auto OCR ON" else "No OCR"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE6D2C5)
                    )
                    OutlinedTextField(
                        value = outName,
                        onValueChange = { outName = it },
                        label = { Text("File name") },
                        singleLine = true,
                        suffix = { Text(".pdf", color = MonkOrangeVibrant) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "HQ Quality",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                if (hqSaveEnabled) "Lossless · Best text sharpness" else "Standard (${jpegQuality.roundToInt()}%) · Smaller file",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE6D2C5)
                            )
                        }
                        Switch(
                            checked = hqSaveEnabled,
                            onCheckedChange = { hqSaveEnabled = it }
                        )
                    }
                }
            },
            confirmButton = {
                MonkPrimaryButton(
                    enabled = !savingPdf,
                    onClick = {
                        val finalName = outName.trim().removeSuffix(".pdf").ifBlank { "Scan $defaultDateLabel" }
                        outName = finalName
                        saveNameDialogOpen = false
                        savingPdf = true
                        viewModel.runImagesToPdfWithAutoOcr(
                            uris = scannedPages.map { it.uri },
                            outputName = finalName,
                            preset = preset,
                            filterMode = filterMode,
                            quality = effectiveQuality,
                            autoOcr = autoOcrEnabled,
                            onCompleted = { savedDoc ->
                                savingPdf = false
                                onOpenReader(savedDoc.id)
                            }
                        )
                    }
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save PDF")
                }
            },
            dismissButton = {
                TextButton(onClick = { saveNameDialogOpen = false }) {
                    Text("Cancel", color = Color(0xFFE6D2C5))
                }
            }
        )
    }

    if (filtersSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { filtersSheetOpen = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Scan Filter & Page Options", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Color Filter", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScanFilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { filterMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text("Page Size", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PagePreset.entries.forEach { p ->
                        FilterChip(
                            selected = preset == p,
                            onClick = { preset = p },
                            label = { Text(p.name) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-OCR (Searchable PDF)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Embeds selectable text automatically on save", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = autoOcrEnabled, onCheckedChange = { autoOcrEnabled = it })
                }
                MonkPrimaryButton(
                    onClick = { filtersSheetOpen = false },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Done") }
            }
        }
    }
}

@Composable
private fun ScannerActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.88f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactDarkSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = modifier) {
        Text(
            text = "$label ${(value * 100).roundToInt()}%",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MonkOrangeVibrant,
                activeTrackColor = MonkOrangePrimary,
                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
            )
        )
    }
}

private fun ScanFilterMode.toPreviewColorFilter(): androidx.compose.ui.graphics.ColorFilter? {
    val cm = androidx.compose.ui.graphics.ColorMatrix()
    return when (this) {
        ScanFilterMode.ORIGINAL -> null
        ScanFilterMode.MAGIC_CONTRAST -> {
            cm.set(
                androidx.compose.ui.graphics.ColorMatrix(
                    floatArrayOf(
                        1.22f, 0f, 0f, 0f, 12f,
                        0f, 1.22f, 0f, 0f, 12f,
                        0f, 0f, 1.22f, 0f, 12f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            androidx.compose.ui.graphics.ColorFilter.colorMatrix(cm)
        }
        ScanFilterMode.GRAYSCALE -> {
            cm.setToSaturation(0f)
            androidx.compose.ui.graphics.ColorFilter.colorMatrix(cm)
        }
        ScanFilterMode.BLACK_WHITE -> {
            cm.set(
                androidx.compose.ui.graphics.ColorMatrix(
                    floatArrayOf(
                        0.55f, 0.55f, 0.55f, 0f, -110f,
                        0.55f, 0.55f, 0.55f, 0f, -110f,
                        0.55f, 0.55f, 0.55f, 0f, -110f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            androidx.compose.ui.graphics.ColorFilter.colorMatrix(cm)
        }
        ScanFilterMode.WHITEBOARD -> {
            cm.set(
                androidx.compose.ui.graphics.ColorMatrix(
                    floatArrayOf(
                        1.35f, 0f, 0f, 0f, 22f,
                        0f, 1.35f, 0f, 0f, 22f,
                        0f, 0f, 1.35f, 0f, 22f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            androidx.compose.ui.graphics.ColorFilter.colorMatrix(cm)
        }
        ScanFilterMode.RECEIPT -> {
            cm.set(
                androidx.compose.ui.graphics.ColorMatrix(
                    floatArrayOf(
                        0.48f, 0.48f, 0.48f, 0f, -85f,
                        0.48f, 0.48f, 0.48f, 0f, -85f,
                        0.48f, 0.48f, 0.48f, 0f, -85f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            androidx.compose.ui.graphics.ColorFilter.colorMatrix(cm)
        }
    }
}
