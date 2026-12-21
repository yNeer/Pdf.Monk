package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.pdf.MonkRole
import com.example.pdf.PdfToolType
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkBackgroundAura
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkSectionHeader
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkAmberAccent
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    documentCount: Int,
    folderCount: Int,
    installedPacksCount: Int,
    onBack: () -> Unit
) {
    val glass = LocalMonkGlass.current

    MonkBackgroundAura {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                Column {
                    TopAppBar(
                        title = { Text("About PDF Monk", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            MonkSquircleIconButton(
                                onClick = onBack,
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .testTag("about_back_button")
                            )
                        },
                        actions = {
                            MonkTagBadge(text = "v${BuildConfig.VERSION_NAME}", accent = SuccessEmerald)
                            Spacer(Modifier.width(12.dp))
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = glass.navIslandSurface.copy(alpha = 0.90f)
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
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = innerPadding.calculateTopPadding() + 14.dp,
                        bottom = innerPadding.calculateBottomPadding() + 36.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Apple "About" Hardware/App Emblem Hero Card
                    item {
                        GlassBentoCard(elevated = true, cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_monk_icon_fg),
                                        contentDescription = "PDF Monk Emblem",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(92.dp)
                                            .shadow(14.dp, RoundedCornerShape(26.dp), spotColor = MonkOrangePrimary.copy(alpha = 0.35f))
                                            .clip(RoundedCornerShape(26.dp))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(26.dp))
                                    )
                                    PlayfulBabyMonkVector(
                                        role = MonkRole.MEDITATE_READER,
                                        size = 42.dp,
                                        animate = false
                                    )
                                }
                                Text(
                                    text = "PDF Monk Studio",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MonkTagBadge(text = "100% OFFLINE", accent = SuccessEmerald)
                                    MonkTagBadge(text = "${PdfToolType.entries.size} TOOLS", accent = MonkOrangePrimary)
                                    MonkTagBadge(text = "$0 FOREVER", accent = InfoCobalt)
                                }
                                Text(
                                    text = "Engineered for private document craft on Android with zero cloud uploads, zero telemetry, zero ads, and standard portable ISO 32000 PDF output.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Local Workspace Snapshot
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AboutMetricTile(value = "$documentCount", label = "Vault PDFs", accent = MonkOrangePrimary, modifier = Modifier.weight(1f))
                            AboutMetricTile(value = "$folderCount", label = "App Folders", accent = InfoCobalt, modifier = Modifier.weight(1f))
                            AboutMetricTile(value = "$installedPacksCount", label = "Offline Packs", accent = SuccessEmerald, modifier = Modifier.weight(1f))
                        }
                    }

                    // Architecture & Privacy Guarantees (Inset Grouped Apple Settings Style)
                    item {
                        MonkSectionHeader(
                            title = "Sanctuary Promises",
                            subtitle = "Why PDF Monk runs strictly on your silicon"
                        )
                    }

                    item {
                        GlassBentoCard(elevated = true, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                AboutFeatureRow(
                                    icon = Icons.Rounded.Lock,
                                    title = "Zero-Cloud Architecture",
                                    detail = "Every merge, split, scan, signature, and OCR pass runs inside local device memory.",
                                    accent = SuccessEmerald,
                                    showDivider = true
                                )
                                AboutFeatureRow(
                                    icon = Icons.Rounded.VerifiedUser,
                                    title = "No Telemetry or Tracking",
                                    detail = "No analytics SDKs, no crash uploaders, and zero background polling.",
                                    accent = InfoCobalt,
                                    showDivider = true
                                )
                                AboutFeatureRow(
                                    icon = Icons.Rounded.Shield,
                                    title = "Hardware Biometric Vault",
                                    detail = "Optional BiometricPrompt and SHA-256 salted PIN guard private App Folders.",
                                    accent = MonkOrangePrimary,
                                    showDivider = true
                                )
                                AboutFeatureRow(
                                    icon = Icons.Rounded.Bolt,
                                    title = "Native Kotlin + JNI Acceleration",
                                    detail = "PdfRenderer hardware bitmaps paired with streaming PdfBox-Android and Room FTS4.",
                                    accent = MonkAmberAccent,
                                    showDivider = false
                                )
                            }
                        }
                    }

                    // Permissive Open-Source Stack
                    item {
                        MonkSectionHeader(
                            title = "Permissive Open-Source Stack",
                            badgeText = "AUDIT CLEAN",
                            subtitle = "Only Apache 2.0, BSD-3, MIT & SIL OFL engines"
                        )
                    }

                    item {
                        GlassBentoCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                AboutFeatureRow(
                                    icon = Icons.Rounded.Code,
                                    title = "Apache PdfBox-Android",
                                    detail = "Apache 2.0 • Document merge, split, flatten, forms, metadata, AES-128 crypto",
                                    accent = MonkOrangePrimary,
                                    showDivider = true
                                )
                                AboutFeatureRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = "Tesseract4Android",
                                    detail = "Apache 2.0 • On-device multi-language OCR & searchable PDF text layers",
                                    accent = SuccessEmerald,
                                    showDivider = true
                                )
                                AboutFeatureRow(
                                    icon = Icons.Rounded.Memory,
                                    title = "Android PdfRenderer & CameraX",
                                    detail = "Apache 2.0 • Crisp hardware page tiles and real-time document edge capture",
                                    accent = InfoCobalt,
                                    showDivider = true
                                )
                                AboutFeatureRow(
                                    icon = Icons.Rounded.Gavel,
                                    title = "ZXing & NanoHttpd",
                                    detail = "Apache 2.0 / BSD-3 • Offline QR/UPI stamping & loopback MCP connector",
                                    accent = MonkAmberAccent,
                                    showDivider = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutMetricTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassBentoCard(elevated = true, cornerRadius = 18.dp, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AboutFeatureRow(
    icon: ImageVector,
    title: String,
    detail: String,
    accent: Color,
    showDivider: Boolean
) {
    val glass = LocalMonkGlass.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MonkIconBadge(
                icon = icon,
                contentDescription = null,
                size = 38.dp,
                iconSize = 19.dp,
                accent = accent
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.6.dp, color = glass.glassBorder.copy(alpha = 0.55f))
        }
    }
}
