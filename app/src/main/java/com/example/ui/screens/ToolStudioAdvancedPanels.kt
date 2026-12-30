package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VaultEntity
import com.example.pdf.PageNumberPosition
import com.example.pdf.PdfColorTransformMode
import com.example.pdf.PdfDocumentDetails
import com.example.pdf.PdfDocumentInspector
import com.example.pdf.PdfSignatureReport
import com.example.pdf.PdfSignatureVerifier
import com.example.pdf.PdfToolType
import com.example.ui.MainViewModel
import com.example.ui.ToolUiFeedback
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkGroupedSwitchRow
import com.example.ui.components.MonkPasswordStrengthBar
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkSelectableTile
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.PdfToolIcons
import com.example.ui.components.formatBytes
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.MonkInkDark
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald
import java.io.File
import kotlin.math.roundToInt

private enum class SignInputMode(val label: String) {
    DRAW("Draw"),
    TYPE("Type"),
    IMAGE("Upload Photo")
}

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
    val context = LocalContext.current

    when (tool) {
        PdfToolType.COMPRESS -> {
            var quality by remember { mutableFloatStateOf(68f) }
            var dpiWidth by remember { mutableFloatStateOf(1100f) }
            var presetTier by remember { mutableIntStateOf(1) } // 0=Compact, 1=Balanced, 2=Print Crisp
            val estRatio = when {
                quality <= 48f -> 0.34f
                quality <= 72f -> 0.56f
                else -> 0.80f
            }
            val savedPct = ((1f - estRatio) * 100f).roundToInt().coerceIn(5, 85)
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                VaultPdfPickerCard("PDF to Compress", selectedDoc, documents, onSelectDoc, onImportExternal)

                // Live File Size Savings Card (Orion Store-inspired)
                selectedDoc?.let { doc ->
                    val estBytes = (doc.sizeBytes * estRatio).toLong().coerceAtLeast(1024L)
                    GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Estimated Output", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                MonkTagBadge(text = "−$savedPct% SMALLER", accent = SuccessEmerald)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text("Original", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatBytes(doc.sizeBytes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Compressed", style = MaterialTheme.typography.labelSmall, color = SuccessEmerald)
                                    Text(
                                        "≈ ${formatBytes(estBytes)}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SuccessEmerald
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(estRatio.coerceIn(0.12f, 0.96f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(SuccessEmerald)
                                )
                            }
                        }
                    }
                }

                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Compression Preset", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        MonkSelectableTile(
                            selected = presetTier == 0,
                            onClick = { presetTier = 0; quality = 42f; dpiWidth = 820f },
                            title = "Maximum Shrink",
                            subtitle = "Smallest file size for email & messaging",
                            badge = "SMALLEST",
                            icon = Icons.Rounded.Compress,
                            accent = SuccessEmerald
                        )
                        MonkSelectableTile(
                            selected = presetTier == 1,
                            onClick = { presetTier = 1; quality = 68f; dpiWidth = 1100f },
                            title = "Balanced Clarity",
                            subtitle = "Sharp readable text with strong byte savings",
                            badge = "RECOMMENDED",
                            icon = Icons.Rounded.AutoFixHigh,
                            accent = MaterialTheme.colorScheme.primary
                        )
                        MonkSelectableTile(
                            selected = presetTier == 2,
                            onClick = { presetTier = 2; quality = 86f; dpiWidth = 1520f },
                            title = "Print Crisp",
                            subtitle = "Preserve crisp photos and vector sharpness",
                            badge = "HIGH DPI",
                            icon = Icons.Rounded.HighQuality,
                            accent = InfoCobalt
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Compression Quality", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            MonkTagBadge(text = "${quality.roundToInt()}%", accent = MaterialTheme.colorScheme.primary)
                        }
                        Slider(value = quality, onValueChange = { quality = it; presetTier = -1 }, valueRange = 25f..92f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Low", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Good", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            Text("High", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Target Resolution Width: ${dpiWidth.roundToInt()} px", style = MaterialTheme.typography.labelLarge)
                        Slider(value = dpiWidth, onValueChange = { dpiWidth = it; presetTier = -1 }, valueRange = 650f..1650f)
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runCompress(it, quality.roundToInt(), dpiWidth.roundToInt()) } },
                    enabled = selectedDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_compress")
                ) {
                    Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Compress PDF Offline")
                }
            }
        }

        PdfToolType.FLATTEN -> {
            var mode by remember { mutableStateOf(PdfColorTransformMode.GRAYSCALE) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultPdfPickerCard("PDF for Color Mode / Flatten", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Select Processing Mode (4)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        PdfColorTransformMode.entries.forEach { m ->
                            val (modeIcon, modeAccent) = PdfToolIcons.forColorMode(m)
                            MonkSelectableTile(
                                selected = mode == m,
                                onClick = { mode = m },
                                title = m.label,
                                subtitle = m.subtitle,
                                icon = modeIcon,
                                accent = modeAccent
                            )
                        }
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runFlattenWithMode(it, mode) } },
                    enabled = selectedDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_flatten")
                ) {
                    Icon(PdfToolIcons.forColorMode(mode).first, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Apply ${mode.label}")
                }
            }
        }

        PdfToolType.PROTECT -> {
            var userPwd by remember { mutableStateOf("") }
            var ownerPwd by remember { mutableStateOf("") }
            var allowPrint by remember { mutableStateOf(true) }
            var allowCopy by remember { mutableStateOf(false) }
            var allowModify by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultPdfPickerCard("PDF to Encrypt", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AES-128 Credentials", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = userPwd,
                            onValueChange = { userPwd = it },
                            label = { Text("Open Password (Required)") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        MonkPasswordStrengthBar(password = userPwd)
                        OutlinedTextField(
                            value = ownerPwd,
                            onValueChange = { ownerPwd = it },
                            label = { Text("Owner Password (Optional)") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Document Permissions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        MonkGroupedSwitchRow(
                            title = "Allow Printing",
                            subtitle = "Permit physical or virtual printing",
                            icon = Icons.Rounded.Print,
                            checked = allowPrint,
                            onCheckedChange = { allowPrint = it },
                            accent = InfoCobalt
                        )
                        MonkGroupedSwitchRow(
                            title = "Allow Text Copy",
                            subtitle = "Permit clipboard text & image extraction",
                            icon = Icons.Rounded.ContentCopy,
                            checked = allowCopy,
                            onCheckedChange = { allowCopy = it },
                            accent = SuccessEmerald
                        )
                        MonkGroupedSwitchRow(
                            title = "Allow Editing",
                            subtitle = "Permit modifying annotations or forms",
                            icon = Icons.Rounded.Edit,
                            checked = allowModify,
                            onCheckedChange = { allowModify = it },
                            accent = MaterialTheme.colorScheme.primary,
                            showDivider = false
                        )
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runProtect(it, userPwd, ownerPwd, allowPrint, allowCopy, allowModify) } },
                    enabled = selectedDoc != null && userPwd.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("execute_protect")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Encrypt with AES-128")
                }
            }
        }

        PdfToolType.UNLOCK -> {
            var password by remember { mutableStateOf("") }
            var showPassword by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultPdfPickerCard("Locked PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Authorize Decryption", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Current PDF Password") },
                            leadingIcon = { Icon(Icons.Rounded.LockOpen, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Removes password protection locally after validating your authorized password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runUnlock(it, password) } },
                    enabled = selectedDoc != null && password.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("execute_unlock")
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Decrypt & Remove Lock")
                }
            }
        }

        PdfToolType.SIGN -> {
            var signMode by remember { mutableStateOf(SignInputMode.DRAW) }
            var inkColor by remember { mutableStateOf(MonkInkDark) }
            var typedText by remember { mutableStateOf("A. Sharma") }
            var serifTyped by remember { mutableStateOf(true) }
            var uploadedBmp by remember { mutableStateOf<Bitmap?>(null) }
            var pageIdx by remember { mutableFloatStateOf(0f) }
            var applyAllPages by remember { mutableStateOf(false) }
            var posX by remember { mutableFloatStateOf(0.72f) }
            var posY by remember { mutableFloatStateOf(0.84f) }
            var widthFrac by remember { mutableFloatStateOf(0.28f) }

            val sigImagePicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    uploadedBmp = runCatching {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultPdfPickerCard("PDF to Sign", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Signature Input Method", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SignInputMode.entries.forEach { m ->
                                val chipIcon = when (m) {
                                    SignInputMode.DRAW -> Icons.Rounded.Draw
                                    SignInputMode.TYPE -> Icons.Rounded.Keyboard
                                    SignInputMode.IMAGE -> Icons.Rounded.PhotoLibrary
                                }
                                FilterChip(
                                    selected = signMode == m,
                                    onClick = { signMode = m },
                                    leadingIcon = { Icon(chipIcon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(m.label) }
                                )
                            }
                        }
                        if (signMode != SignInputMode.IMAGE) {
                            Text("Ink Color", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = inkColor == MonkInkDark, onClick = { inkColor = MonkInkDark }, label = { Text("Charcoal") })
                                FilterChip(selected = inkColor == Color(0xFF1447B8), onClick = { inkColor = Color(0xFF1447B8) }, label = { Text("Royal Blue") })
                                FilterChip(selected = inkColor == MonkOrangePrimary, onClick = { inkColor = MonkOrangePrimary }, label = { Text("Monk Orange") })
                            }
                        }

                        if ((selectedDoc?.pageCount ?: 1) > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Copy signature to ALL ${selectedDoc?.pageCount} pages", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = applyAllPages, onCheckedChange = { applyAllPages = it })
                            }
                            if (!applyAllPages) {
                                Text("Target Page: ${pageIdx.roundToInt() + 1}", style = MaterialTheme.typography.titleSmall)
                                Slider(
                                    value = pageIdx,
                                    onValueChange = { pageIdx = it },
                                    valueRange = 0f..(selectedDoc?.pageCount?.minus(1)?.coerceAtLeast(1)?.toFloat() ?: 1f)
                                )
                            }
                        }

                        Text("Horizontal: ${(posX * 100).roundToInt()}% | Vertical: ${(posY * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(value = posX, onValueChange = { posX = it }, valueRange = 0f..1f)
                        Slider(value = posY, onValueChange = { posY = it }, valueRange = 0f..1f)
                        Text("Signature Width: ${(widthFrac * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(value = widthFrac, onValueChange = { widthFrac = it }, valueRange = 0.14f..0.55f)

                        when (signMode) {
                            SignInputMode.DRAW -> {
                                SignatureDrawPad(inkColor = inkColor) { bmp ->
                                    selectedDoc?.let {
                                        viewModel.runSignPdf(it, bmp, pageIdx.roundToInt(), posX, posY, widthFrac, applyAllPages)
                                    }
                                }
                            }
                            SignInputMode.TYPE -> {
                                val typedPreview = remember(typedText, inkColor, serifTyped) {
                                    viewModel.advancedEngine.renderTypedSignatureBitmap(typedText, inkColor.toArgb(), serifTyped)
                                }
                                OutlinedTextField(
                                    value = typedText,
                                    onValueChange = { typedText = it },
                                    label = { Text("Type Signature Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = serifTyped, onClick = { serifTyped = true }, label = { Text("Classic Serif") })
                                    FilterChip(selected = !serifTyped, onClick = { serifTyped = false }, label = { Text("Modern Italic") })
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(bitmap = typedPreview.asImageBitmap(), contentDescription = "Typed signature preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                }
                                MonkPrimaryButton(
                                    onClick = {
                                        selectedDoc?.let {
                                            viewModel.runSignPdf(it, typedPreview, pageIdx.roundToInt(), posX, posY, widthFrac, applyAllPages)
                                        }
                                    },
                                    enabled = selectedDoc != null && typedText.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth().testTag("execute_typed_sign")
                                ) {
                                    Text(if (applyAllPages) "Stamp Typed Signature on All Pages" else "Stamp Typed Signature")
                                }
                            }
                            SignInputMode.IMAGE -> {
                                MonkGlassButton(
                                    onClick = { sigImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (uploadedBmp == null) "Pick Signature Image" else "Change Signature Image")
                                }
                                uploadedBmp?.let { bmp ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(100.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White)
                                            .padding(6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "Uploaded signature preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                    }
                                    MonkPrimaryButton(
                                        onClick = {
                                            selectedDoc?.let {
                                                viewModel.runSignPdf(it, bmp, pageIdx.roundToInt(), posX, posY, widthFrac, applyAllPages)
                                            }
                                        },
                                        enabled = selectedDoc != null,
                                        modifier = Modifier.fillMaxWidth().testTag("execute_image_sign")
                                    ) {
                                        Text(if (applyAllPages) "Stamp Signature Image on All Pages" else "Stamp Signature Image")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        PdfToolType.WATERMARK -> {
            val context = androidx.compose.ui.platform.LocalContext.current
            var imageMode by remember { mutableStateOf(false) }
            var text by remember { mutableStateOf("CONFIDENTIAL") }
            var captionText by remember { mutableStateOf("") }
            var opacity by remember { mutableFloatStateOf(0.28f) }
            var angle by remember { mutableFloatStateOf(40f) }
            var fontSize by remember { mutableFloatStateOf(52f) }
            var imageScale by remember { mutableFloatStateOf(0.55f) }
            var tiledImage by remember { mutableStateOf(false) }
            var borderStyle by remember { mutableStateOf(com.example.pdf.WatermarkBorderStyle.NONE) }
            var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
            var pickedPreviewBmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

            val imagePicker = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    pickedImageUri = uri
                    imageMode = true
                }
            }

            androidx.compose.runtime.LaunchedEffect(pickedImageUri) {
                val uri = pickedImageUri
                if (uri == null) {
                    pickedPreviewBmp = null
                    return@LaunchedEffect
                }
                pickedPreviewBmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
                        var sample = 1
                        val maxSide = maxOf(opts.outWidth, opts.outHeight)
                        while (maxSide / sample > 640 && sample < 16) sample *= 2
                        val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, decodeOpts) }
                    }.getOrNull()
                }
            }

            val colorSwatches = remember {
                listOf(
                    "Saffron" to Triple(0.85f, 0.33f, 0.06f),
                    "Slate" to Triple(0.32f, 0.34f, 0.38f),
                    "Crimson" to Triple(0.76f, 0.16f, 0.18f),
                    "Cobalt" to Triple(0.14f, 0.38f, 0.78f),
                    "Ink" to Triple(0.12f, 0.12f, 0.14f)
                )
            }
            var selectedSwatchIdx by remember { mutableIntStateOf(0) }
            val activeRgb = colorSwatches[selectedSwatchIdx].second
            val activeColor = Color(activeRgb.first, activeRgb.second, activeRgb.third)
            val presets = listOf("CONFIDENTIAL", "DRAFT", "APPROVED", "COPY", "SAMPLE")
            val anglePresets = listOf("Diagonal" to 42f, "Flat" to 0f, "Steep" to 60f, "Reverse" to -42f)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultPdfPickerCard("PDF to Watermark", selectedDoc, documents, onSelectDoc, onImportExternal)

                // Live A4 Page Preview (Text or Lighted Image + optional Border)
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Live Page Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            MonkTagBadge(
                                text = "${angle.roundToInt()}° · ${(opacity * 100).roundToInt()}%" +
                                    if (borderStyle != com.example.pdf.WatermarkBorderStyle.NONE) " · ${borderStyle.label}" else "",
                                accent = activeColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .aspectRatio(0.74f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Subtle mock document lines
                            Column(
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(Modifier.fillMaxWidth(0.45f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFE0DDD8)))
                                Spacer(Modifier.height(4.dp))
                                listOf(0.95f, 0.88f, 0.92f, 0.72f, 0.96f, 0.85f, 0.90f, 0.65f, 0.94f, 0.82f).forEach { w ->
                                    Box(Modifier.fillMaxWidth(w).height(3.5.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFECEAE6)))
                                }
                            }

                            // Optional live page border
                            when (borderStyle) {
                                com.example.pdf.WatermarkBorderStyle.NONE -> Unit
                                com.example.pdf.WatermarkBorderStyle.THIN -> Box(
                                    Modifier.fillMaxSize().border(1.2.dp, activeColor.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                )
                                com.example.pdf.WatermarkBorderStyle.BOLD -> Box(
                                    Modifier.fillMaxSize().border(3.dp, activeColor.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                )
                                com.example.pdf.WatermarkBorderStyle.DOUBLE -> Box(
                                    Modifier.fillMaxSize()
                                        .border(1.8.dp, activeColor.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                        .padding(4.dp)
                                        .border(0.8.dp, activeColor.copy(alpha = 0.85f), RoundedCornerShape(2.dp))
                                )
                            }

                            if (imageMode) {
                                val previewBmp = pickedPreviewBmp
                                if (previewBmp != null) {
                                    if (tiledImage) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            repeat(3) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceEvenly
                                                ) {
                                                    repeat(2) {
                                                        Image(
                                                            bitmap = previewBmp.asImageBitmap(),
                                                            contentDescription = null,
                                                            modifier = Modifier
                                                                .fillMaxWidth(0.32f * imageScale.coerceIn(0.4f, 1f))
                                                                .graphicsLayer {
                                                                    alpha = opacity.coerceIn(0.08f, 0.95f)
                                                                    rotationZ = -angle
                                                                }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.graphicsLayer {
                                                alpha = opacity.coerceIn(0.08f, 0.95f)
                                                rotationZ = -angle
                                            }
                                        ) {
                                            Image(
                                                bitmap = previewBmp.asImageBitmap(),
                                                contentDescription = "Image watermark preview",
                                                modifier = Modifier.fillMaxWidth(imageScale.coerceIn(0.20f, 0.92f))
                                            )
                                            if (captionText.isNotBlank()) {
                                                Text(
                                                    text = captionText,
                                                    color = activeColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        "Pick an image below",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF777777)
                                    )
                                }
                            } else {
                                // Tiled diagonal text watermark preview
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationZ = -angle },
                                    verticalArrangement = Arrangement.SpaceEvenly,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val wmLabel = text.ifBlank { "PREVIEW" }
                                    val wmColor = activeColor.copy(alpha = opacity.coerceIn(0.10f, 0.90f))
                                    val wmSize = (fontSize * 0.28f).coerceIn(10f, 22f).sp
                                    repeat(3) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            Text(wmLabel, color = wmColor, fontWeight = FontWeight.ExtraBold, fontSize = wmSize, maxLines = 1)
                                            Text(wmLabel, color = wmColor, fontWeight = FontWeight.ExtraBold, fontSize = wmSize, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Controls card
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Mode switcher: Text vs Image Watermark
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !imageMode,
                                onClick = { imageMode = false },
                                leadingIcon = { Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                label = { Text("Text Watermark") }
                            )
                            FilterChip(
                                selected = imageMode,
                                onClick = { imageMode = true },
                                leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                label = { Text("Image Watermark") }
                            )
                        }

                        if (imageMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MonkGlassButton(
                                    onClick = {
                                        imagePicker.launch(
                                            androidx.activity.result.PickVisualMediaRequest(
                                                androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (pickedImageUri == null) "Pick Watermark Image" else "Change Image")
                                }
                                if (pickedImageUri != null) {
                                    androidx.compose.material3.TextButton(onClick = { pickedImageUri = null }) {
                                        Text("Clear")
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !tiledImage,
                                    onClick = { tiledImage = false },
                                    label = { Text("Center") }
                                )
                                FilterChip(
                                    selected = tiledImage,
                                    onClick = { tiledImage = true },
                                    label = { Text("Tiled Grid") }
                                )
                            }
                            OutlinedTextField(
                                value = captionText,
                                onValueChange = { captionText = it },
                                label = { Text("Optional Caption Under Image") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text("Quick Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                presets.forEach { p ->
                                    FilterChip(
                                        selected = text.equals(p, ignoreCase = true),
                                        onClick = { text = p },
                                        leadingIcon = { Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                        label = { Text(p) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = text,
                                onValueChange = { text = it },
                                label = { Text("Watermark Text") },
                                leadingIcon = { Icon(Icons.Rounded.WaterDrop, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Border Frame (works for both Text & Image watermarks)
                        Text("Page Border", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            com.example.pdf.WatermarkBorderStyle.entries.forEach { bStyle ->
                                FilterChip(
                                    selected = borderStyle == bStyle,
                                    onClick = { borderStyle = bStyle },
                                    label = { Text(bStyle.label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Color", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                colorSwatches[selectedSwatchIdx].first,
                                style = MaterialTheme.typography.labelMedium,
                                color = activeColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            colorSwatches.forEachIndexed { idx, (label, rgb) ->
                                val c = Color(rgb.first, rgb.second, rgb.third)
                                val selected = selectedSwatchIdx == idx
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (selected) Modifier.border(2.5.dp, c, CircleShape).padding(3.dp)
                                            else Modifier.padding(2.dp)
                                        )
                                        .clip(CircleShape)
                                        .background(c)
                                        .clickable { selectedSwatchIdx = idx },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = label,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Text("Angle Presets", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            anglePresets.forEach { (label, deg) ->
                                FilterChip(
                                    selected = kotlin.math.abs(angle - deg) < 2f,
                                    onClick = { angle = deg },
                                    label = { Text("$label ${deg.roundToInt()}°") }
                                )
                            }
                        }
                        Text(
                            if (imageMode) "Lighted / Opacity: ${(opacity * 100).roundToInt()}%" else "Opacity: ${(opacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.05f..0.85f)
                        Text("Angle: ${angle.roundToInt()}°", style = MaterialTheme.typography.labelLarge)
                        Slider(value = angle, onValueChange = { angle = it }, valueRange = -60f..60f)
                        if (imageMode) {
                            Text("Image Size: ${(imageScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
                            Slider(value = imageScale, onValueChange = { imageScale = it }, valueRange = 0.20f..0.95f)
                        } else {
                            Text("Font Size: ${fontSize.roundToInt()} pt", style = MaterialTheme.typography.labelLarge)
                            Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 22f..86f)
                        }
                    }
                }
                MonkPrimaryButton(
                    onClick = {
                        selectedDoc?.let { doc ->
                            if (imageMode) {
                                val uri = pickedImageUri ?: return@let
                                viewModel.runImageWatermark(
                                    doc = doc,
                                    imageUri = uri,
                                    opacity = opacity,
                                    angle = angle,
                                    scaleFraction = imageScale,
                                    tiled = tiledImage,
                                    captionText = captionText,
                                    borderStyle = borderStyle,
                                    colorRgb = activeRgb
                                )
                            } else {
                                viewModel.runWatermark(doc, text, opacity, angle, fontSize, activeRgb, borderStyle)
                            }
                        }
                    },
                    enabled = selectedDoc != null && if (imageMode) pickedImageUri != null else text.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("execute_watermark")
                ) {
                    Icon(if (imageMode) Icons.Rounded.Image else Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (imageMode) "Stamp Image Watermark" else "Stamp Watermark")
                }
            }
        }

        PdfToolType.PAGE_NUMBERS -> HeaderFooterStudioPanel(
            selectedDoc = selectedDoc,
            documents = documents,
            onSelectDoc = onSelectDoc,
            onImportExternal = onImportExternal,
            viewModel = viewModel
        )

        PdfToolType.QR_STAMP -> {
            var upiMode by remember { mutableStateOf(false) }
            var qrContent by remember { mutableStateOf("https://pdfmonk.local/verified") }
            var upiId by remember { mutableStateOf("merchant@upi") }
            var upiName by remember { mutableStateOf("PDF Monk") }
            var upiAmount by remember { mutableStateOf("") }
            var pageIdx by remember { mutableFloatStateOf(0f) }

            val effectivePayload = remember(upiMode, qrContent, upiId, upiName, upiAmount) {
                if (!upiMode) qrContent
                else buildString {
                    append("upi://pay?pa=${upiId.trim()}&pn=${upiName.trim().replace(" ", "%20")}")
                    if (upiAmount.trim().isNotEmpty()) append("&am=${upiAmount.trim()}&cu=INR")
                }
            }
            val previewBmp = remember(effectivePayload) {
                if (effectivePayload.isNotBlank()) viewModel.engine.generateQrBitmap(effectivePayload, 240) else null
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultPdfPickerCard("Target PDF (Optional for Standalone PNG)", selectedDoc, documents, onSelectDoc, onImportExternal)
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MonkSegmentedSwitch(
                            options = listOf("URL / Text QR", "UPI Payment QR"),
                            selectedIndex = if (upiMode) 1 else 0,
                            onSelect = { upiMode = it == 1 },
                            modifier = Modifier.fillMaxWidth(),
                            testTagPrefix = "qr_mode"
                        )
                        if (!upiMode) {
                            OutlinedTextField(
                                value = qrContent,
                                onValueChange = { qrContent = it },
                                label = { Text("QR Code URL or Text") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID (e.g. name@bank)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = upiName, onValueChange = { upiName = it }, label = { Text("Payee Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = upiAmount, onValueChange = { upiAmount = it }, label = { Text("Amount (INR, optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        previewBmp?.let {
                            Box(
                                modifier = Modifier
                                    .size(128.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .padding(8.dp)
                            ) {
                                Image(bitmap = it.asImageBitmap(), contentDescription = "QR Preview", modifier = Modifier.fillMaxSize())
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonkGlassButton(
                        onClick = { viewModel.runExportQrPng(effectivePayload, if (upiMode) "UPI_QR" else "Monk_QR") },
                        enabled = effectivePayload.isNotBlank(),
                        modifier = Modifier.weight(0.46f).testTag("execute_qr_png")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save PNG")
                    }
                    MonkPrimaryButton(
                        onClick = { selectedDoc?.let { viewModel.runQrStamp(it, effectivePayload, pageIdx.roundToInt(), 0.90f, 0.88f, 0.16f) } },
                        enabled = selectedDoc != null && effectivePayload.isNotBlank(),
                        modifier = Modifier.weight(0.54f).testTag("execute_qr_stamp")
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Stamp onto PDF")
                    }
                }
            }
        }

        PdfToolType.METADATA -> {
            var details by remember(selectedDoc?.id) { mutableStateOf<PdfDocumentDetails?>(null) }
            var signatureReport by remember(selectedDoc?.id) { mutableStateOf<PdfSignatureReport?>(null) }
            LaunchedEffect(selectedDoc?.id) {
                selectedDoc?.let {
                    viewModel.loadMetadata(it)
                    val targetFile = File(it.filePath)
                    details = PdfDocumentInspector.inspectDetails(targetFile)
                    signatureReport = if (!it.isEncrypted) {
                        runCatching { PdfSignatureVerifier.verifyPdf(targetFile) }.getOrNull()
                    } else {
                        null
                    }
                }
            }
            var title by remember(feedback.metadata) { mutableStateOf(feedback.metadata?.title.orEmpty()) }
            var author by remember(feedback.metadata) { mutableStateOf(feedback.metadata?.author.orEmpty()) }
            var subject by remember(feedback.metadata) { mutableStateOf(feedback.metadata?.subject.orEmpty()) }
            var keywords by remember(feedback.metadata) { mutableStateOf(feedback.metadata?.keywords.orEmpty()) }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultPdfPickerCard("Inspect & Edit PDF", selectedDoc, documents, onSelectDoc, onImportExternal)
                signatureReport?.takeIf { it.hasSignatures }?.let { report ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (report.signatures.size == 1) "Digital Signature Verification" else "Digital Signatures (${report.signatures.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        report.signatures.forEach { sig ->
                            SignatureCertificateCard(sig = sig)
                        }
                    }
                }
                feedback.metadata?.let { meta ->
                    GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = InfoCobalt, modifier = Modifier.size(18.dp))
                                Text("PDF Internals & Inspector", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text("Version: PDF ${meta.pdfVersion}  |  Pages: ${meta.pageCount}  |  Size: ${formatBytes(meta.fileSizeBytes)}", style = MaterialTheme.typography.bodySmall)
                            Text("Page Box: ${meta.pageWidthPt.roundToInt()} x ${meta.pageHeightPt.roundToInt()} pt  |  Encrypted: ${meta.isEncrypted}", style = MaterialTheme.typography.bodySmall)
                            details?.let { d ->
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MonkTagBadge(text = "SHA ${d.sha256Short}", accent = InfoCobalt)
                                    MonkTagBadge(text = "${d.formFieldCount} Forms", accent = MaterialTheme.colorScheme.primary)
                                    MonkTagBadge(text = "${d.attachments.size} Files", accent = SuccessEmerald)
                                    if (d.hasOutline) MonkTagBadge(text = "Outline", accent = InfoCobalt)
                                    if (d.isTagged) MonkTagBadge(text = "Tagged", accent = SuccessEmerald)
                                }
                            }
                            if (meta.creator.isNotBlank()) {
                                Text("Creator: ${meta.creator}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Edit Document Info Tags", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = keywords, onValueChange = { keywords = it }, label = { Text("Keywords") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
                MonkPrimaryButton(
                    onClick = { selectedDoc?.let { viewModel.runUpdateMetadata(it, title, author, subject, keywords) } },
                    enabled = selectedDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_metadata_save")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save Metadata to New PDF")
                }
            }
        }

        PdfToolType.COMPARE -> {
            var rightDoc by remember(documents) { mutableStateOf(documents.getOrNull(1) ?: documents.firstOrNull()) }
            var diffPageIdx by remember { mutableIntStateOf(0) }
            var visualTriple by remember(selectedDoc?.id, rightDoc?.id, diffPageIdx) {
                mutableStateOf<Triple<Bitmap?, Bitmap?, Bitmap?>?>(null)
            }

            LaunchedEffect(selectedDoc?.id, rightDoc?.id, diffPageIdx) {
                val left = selectedDoc
                val right = rightDoc
                if (left != null && right != null && !left.isEncrypted && !right.isEncrypted) {
                    visualTriple = viewModel.advancedEngine.renderVisualDiffOverlay(
                        File(left.filePath),
                        File(right.filePath),
                        diffPageIdx
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultPdfPickerCard("Baseline PDF (Left)", selectedDoc, documents, onSelectDoc, onImportExternal)
                VaultPdfPickerCard("Revised PDF (Right)", rightDoc, documents, { rightDoc = it }, onImportExternal)

                visualTriple?.let { (leftBmp, rightBmp, diffBmp) ->
                    val maxPages = maxOf(selectedDoc?.pageCount ?: 1, rightDoc?.pageCount ?: 1)
                    GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Side-by-Side Visual Diff (Page ${diffPageIdx + 1}/$maxPages)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(selected = false, onClick = { if (diffPageIdx > 0) diffPageIdx-- }, label = { Text("Prev") })
                                    FilterChip(selected = false, onClick = { if (diffPageIdx < maxPages - 1) diffPageIdx++ }, label = { Text("Next") })
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Left" to leftBmp, "Right" to rightBmp, "Diff Overlay" to diffBmp).forEach { (title, bmp) ->
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(title, style = MaterialTheme.typography.labelSmall)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(0.72f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (bmp != null) {
                                                Image(bitmap = bmp.asImageBitmap(), contentDescription = title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                            } else {
                                                Text("N/A", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MonkPrimaryButton(
                    onClick = {
                        val left = selectedDoc
                        val right = rightDoc
                        if (left != null && right != null) {
                            viewModel.runCompare(left, right)
                        }
                    },
                    enabled = selectedDoc != null && rightDoc != null,
                    modifier = Modifier.fillMaxWidth().testTag("execute_compare")
                ) {
                    Text("Run Visual + Text Diff")
                }
            }
        }

        else -> UtilityToolPanels(
            tool = tool,
            selectedDoc = selectedDoc,
            documents = documents,
            onSelectDoc = onSelectDoc,
            onImportExternal = onImportExternal,
            viewModel = viewModel
        )
    }
}
