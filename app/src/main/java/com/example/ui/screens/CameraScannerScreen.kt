package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.PagePreset
import com.example.pdf.DocumentEdgeDetector
import com.example.pdf.MonkRole
import com.example.pdf.NormalizedCropRect
import com.example.pdf.ScanFilterMode
import com.example.ui.MainViewModel
import com.example.ui.ToolUiFeedback
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkBackgroundAura
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkOrangePrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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
    onShareFile: (File, String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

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

    var torchEnabled by remember { mutableStateOf(false) }
    var attachedCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureUseCase by remember { mutableStateOf<ImageCapture?>(null) }
    var capturing by remember { mutableStateOf(false) }

    // Pending edge-crop stage after snapping a frame
    var pendingRawBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCropRect by remember { mutableStateOf(NormalizedCropRect()) }
    var pendingBlurScore by remember { mutableFloatStateOf(100f) }

    val scannedPages = remember { mutableStateListOf<ScannedPageItem>() }
    var outName by remember { mutableStateOf("Camera_Scan_${System.currentTimeMillis() % 10000}") }
    var filterMode by remember { mutableStateOf(ScanFilterMode.MAGIC_CONTRAST) }
    var preset by remember { mutableStateOf(defaultPreset) }
    var jpegQuality by remember { mutableFloatStateOf(defaultQuality.toFloat()) }

    DisposableEffect(Unit) {
        onDispose {
            pendingRawBitmap = null
        }
    }

    fun snapPage() {
        val capture = imageCaptureUseCase ?: return
        if (capturing) return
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
                            pendingCropRect = result.second
                            pendingBlurScore = result.third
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

    val glass = LocalMonkGlass.current
    MonkBackgroundAura {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                Column {
                    TopAppBar(
                        title = { Text("Live Camera Page Scanner", maxLines = 1) },
                        navigationIcon = {
                            MonkSquircleIconButton(
                                onClick = onBack,
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.padding(start = 6.dp).testTag("scanner_back")
                            )
                        },
                        actions = {
                            if (hasCameraPermission && pendingRawBitmap == null) {
                                MonkSquircleIconButton(
                                    onClick = {
                                        torchEnabled = !torchEnabled
                                        attachedCamera?.cameraControl?.enableTorch(torchEnabled)
                                    },
                                    icon = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                    contentDescription = "Toggle Flash Torch",
                                    active = torchEnabled,
                                    modifier = Modifier.padding(end = 6.dp).testTag("scanner_torch_toggle")
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = glass.navIslandSurface.copy(alpha = 0.90f),
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                            actionIconContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = glass.glassBorder.copy(alpha = 0.65f)
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            bottom = innerPadding.calculateBottomPadding() + 28.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                if (!hasCameraPermission) {
                    GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PlayfulBabyMonkVector(role = MonkRole.CAMERA_SCANNER, size = 86.dp)
                            Text("Camera Permission Needed", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "PDF Monk uses CameraX locally to capture documents and auto-detect page edges before building a clean offline PDF.",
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
                                Text("Enable Live Scanner")
                            }
                        }
                    }
                } else if (pendingRawBitmap != null) {
                    // Auto-Detected Document Edge Crop & Fine-Tune UI
                    val rawBmp = pendingRawBitmap ?: return@Column
                    val aspect = (rawBmp.width.toFloat() / rawBmp.height.coerceAtLeast(1)).coerceIn(0.45f, 1.8f)

                    GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Crop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Auto Edge Crop", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = { pendingCropRect = DocumentEdgeDetector.detectDocumentBounds(rawBmp) }) {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Auto Fit")
                                }
                            }
                            val isBlurry = pendingBlurScore < 18f
                            val blurAccent = if (isBlurry) glass.errorText else glass.successText
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = blurAccent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (isBlurry) {
                                        "Motion blur detected (score ${pendingBlurScore.roundToInt()}). Consider retaking for sharper OCR."
                                    } else {
                                        "Focus sharpness verified (score ${pendingBlurScore.roundToInt()})"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = blurAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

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
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val l = pendingCropRect.left * size.width
                                    val t = pendingCropRect.top * size.height
                                    val r = pendingCropRect.right * size.width
                                    val b = pendingCropRect.bottom * size.height
                                    drawRect(
                                        color = MonkOrangePrimary,
                                        topLeft = Offset(l, t),
                                        size = Size((r - l).coerceAtLeast(4f), (b - t).coerceAtLeast(4f)),
                                        style = Stroke(width = 6f)
                                    )
                                    listOf(
                                        Offset(l, t),
                                        Offset(r, t),
                                        Offset(l, b),
                                        Offset(r, b)
                                    ).forEach { corner ->
                                        drawCircle(color = Color.White, radius = 12f, center = corner)
                                        drawCircle(color = MonkOrangePrimary, radius = 8f, center = corner)
                                    }
                                }
                            }

                            Text("Trim Edges: Left ${(pendingCropRect.left * 100).roundToInt()}% | Top ${(pendingCropRect.top * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Left", style = MaterialTheme.typography.labelSmall)
                                    Slider(
                                        value = pendingCropRect.left,
                                        onValueChange = { v ->
                                            pendingCropRect = pendingCropRect.copy(left = min(v, pendingCropRect.right - 0.2f))
                                        },
                                        valueRange = 0f..0.45f
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Right", style = MaterialTheme.typography.labelSmall)
                                    Slider(
                                        value = pendingCropRect.right,
                                        onValueChange = { v ->
                                            pendingCropRect = pendingCropRect.copy(right = max(v, pendingCropRect.left + 0.2f))
                                        },
                                        valueRange = 0.55f..1f
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Top", style = MaterialTheme.typography.labelSmall)
                                    Slider(
                                        value = pendingCropRect.top,
                                        onValueChange = { v ->
                                            pendingCropRect = pendingCropRect.copy(top = min(v, pendingCropRect.bottom - 0.2f))
                                        },
                                        valueRange = 0f..0.45f
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Bottom", style = MaterialTheme.typography.labelSmall)
                                    Slider(
                                        value = pendingCropRect.bottom,
                                        onValueChange = { v ->
                                            pendingCropRect = pendingCropRect.copy(bottom = max(v, pendingCropRect.top + 0.2f))
                                        },
                                        valueRange = 0.55f..1f
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                MonkGlassButton(
                                    onClick = {
                                        pendingRawBitmap = null
                                    },
                                    modifier = Modifier.weight(0.45f)
                                ) { Text("Retake") }
                                var savingPage by remember { mutableStateOf(false) }
                                MonkPrimaryButton(
                                    enabled = !savingPage,
                                    onClick = {
                                        if (savingPage) return@MonkPrimaryButton
                                        savingPage = true
                                        val cropSnapshot = pendingCropRect
                                        val pageIdx = scannedPages.size
                                        scope.launch {
                                            val saved = withContext(Dispatchers.IO) {
                                                runCatching {
                                                    val croppedUri = DocumentEdgeDetector.saveCroppedScanUri(
                                                        context = context,
                                                        bitmap = rawBmp,
                                                        crop = cropSnapshot,
                                                        index = pageIdx
                                                    )
                                                    val thumb = DocumentEdgeDetector.cropBitmap(rawBmp, cropSnapshot)
                                                    val maxThumb = 480
                                                    val scaledThumb = if (maxOf(thumb.width, thumb.height) > maxThumb) {
                                                        val ratio = maxThumb.toFloat() / maxOf(thumb.width, thumb.height)
                                                        Bitmap.createScaledBitmap(
                                                            thumb,
                                                            (thumb.width * ratio).toInt().coerceAtLeast(1),
                                                            (thumb.height * ratio).toInt().coerceAtLeast(1),
                                                            true
                                                        )
                                                    } else {
                                                        thumb
                                                    }
                                                    ScannedPageItem(uri = croppedUri, previewBmp = scaledThumb)
                                                }
                                            }
                                            savingPage = false
                                            saved.onSuccess { item ->
                                                scannedPages.add(item)
                                                pendingRawBitmap = null
                                            }.onFailure { err ->
                                                viewModel.postMessage(err.message ?: "Could not save scanned page.")
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("accept_cropped_scan_btn")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (savingPage) "Saving..." else "Keep Page #${scannedPages.size + 1}")
                                }
                            }
                        }
                    }
                } else {
                    // Live CameraX Viewfinder + Page Guide Overlay
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.Black)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                    ) {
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
                                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                            .build()
                                        imageCaptureUseCase = imgCap
                                        provider.unbindAll()
                                        attachedCamera = provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            imgCap
                                        )
                                    }.onFailure { err ->
                                        viewModel.postMessage(err.message ?: "Camera unavailable on this device.")
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Corner Framing Guide Overlay
                        Canvas(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                            val pad = 4f
                            val corner = 36f
                            val w = size.width
                            val h = size.height
                            val color = Color(0xFFFF8F4D)
                            val stroke = Stroke(width = 6f)
                            drawLine(color, Offset(pad, pad), Offset(pad + corner, pad), strokeWidth = 5f)
                            drawLine(color, Offset(pad, pad), Offset(pad, pad + corner), strokeWidth = 5f)
                            drawLine(color, Offset(w - pad, pad), Offset(w - pad - corner, pad), strokeWidth = 5f)
                            drawLine(color, Offset(w - pad, pad), Offset(w - pad, pad + corner), strokeWidth = 5f)
                            drawLine(color, Offset(pad, h - pad), Offset(pad + corner, h - pad), strokeWidth = 5f)
                            drawLine(color, Offset(pad, h - pad), Offset(pad, h - pad - corner), strokeWidth = 5f)
                            drawLine(color, Offset(w - pad, h - pad), Offset(w - pad - corner, h - pad), strokeWidth = 5f)
                            drawLine(color, Offset(w - pad, h - pad), Offset(w - pad, h - pad - corner), strokeWidth = 5f)
                            drawRect(Color.White.copy(alpha = 0.25f), style = stroke)
                        }

                        // Frosted Top HUD Pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.52f),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp)
                                .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                        ) {
                            Text(
                                text = if (scannedPages.isEmpty()) "AUTO EDGE DETECT • READY" else "${scannedPages.size} PAGE(S) CAPTURED",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        // Apple Camera Double-Ring Shutter
                        Surface(
                            onClick = ::snapPage,
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp)
                                .minimumInteractiveComponentSize()
                                .size(72.dp)
                                .border(3.5.dp, Color.White, CircleShape)
                                .padding(5.dp)
                                .testTag("camera_shutter_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(MonkOrangePrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                if (capturing) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(26.dp)
                                    )
                                } else {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = "Capture page", tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                            }
                        }
                    }
                }

                // Scanned Pages Strip + Direct Export to IMAGES_TO_PDF Pipeline
                if (scannedPages.isNotEmpty()) {
                    GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Scanned Pages (${scannedPages.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(scannedPages) { idx, item ->
                                    Box(
                                        modifier = Modifier
                                            .size(width = 96.dp, height = 128.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                    ) {
                                        Image(
                                            bitmap = item.previewBmp.asImageBitmap(),
                                            contentDescription = "Scanned page ${idx + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        IconButton(
                                            onClick = {
                                                if (idx in scannedPages.indices) {
                                                    scannedPages.removeAt(idx)
                                                }
                                            },
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.62f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove page",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ScanFilterMode.entries.forEach { mode ->
                                    FilterChip(selected = filterMode == mode, onClick = { filterMode = mode }, label = { Text(mode.label) })
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PagePreset.entries.forEach { p ->
                                    FilterChip(selected = preset == p, onClick = { preset = p }, label = { Text(p.name) })
                                }
                            }
                            OutlinedTextField(
                                value = outName,
                                onValueChange = { outName = it },
                                label = { Text("Output PDF Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            MonkPrimaryButton(
                                onClick = {
                                    viewModel.runImagesToPdf(
                                        uris = scannedPages.map { it.uri },
                                        outputName = outName,
                                        preset = preset,
                                        filterMode = filterMode,
                                        quality = jpegQuality.roundToInt()
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("build_scanned_pdf_btn")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Build ${scannedPages.size}-Page PDF Offline")
                            }
                            if (scannedPages.size == 2) {
                                MonkGlassButton(
                                    onClick = {
                                        viewModel.runIdCardTwoUpPdf(
                                            frontUri = scannedPages[0].uri,
                                            backUri = scannedPages[1].uri,
                                            outputName = "${outName}_ID_2Up",
                                            filterMode = filterMode
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("build_id_card_twoup_btn")
                                ) {
                                    Text("Build 2-Up ID Card A4 (Front + Back)")
                                }
                            }
                        }
                    }
                }

                ToolResultFeedbackCard(
                    feedback = feedback,
                    folders = folders,
                    onOpenReader = onOpenReader,
                    onShareFile = onShareFile,
                    onSaveToDownloads = { file, mime -> viewModel.saveToDownloads(file, mime) },
                    onSaveToAppFolder = { doc, targetFolder -> viewModel.moveDocumentToAppFolder(doc, targetFolder) }
                )
            }
        }
        }
    }
}
