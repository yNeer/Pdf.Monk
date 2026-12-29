package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.pdf.MonkRole
import com.example.pdf.PdfMonkCoreBridge
import com.example.pdf.PdfToolType
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkBackgroundAura
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkOneLineStat
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSectionHeader
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.components.formatBytes
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkAmberAccent
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    documentCount: Int,
    totalPages: Int,
    totalBytes: Long,
    folderCount: Int,
    installedPacksCount: Int,
    onOpenOpenSource: () -> Unit,
    onBack: () -> Unit
) {
    val glass = LocalMonkGlass.current
    val context = LocalContext.current
    val rustNative = PdfMonkCoreBridge.isNativeRustAvailable
    val engineLabel = if (rustNative) "Rust Native Active" else "Rust Ready • Kotlin Core"

    fun openUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }
    }

    fun copyRepoUrl() {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("PDF Monk GitHub", OpenSourceCatalog.REPO_URL))
            Toast.makeText(context, "GitHub link copied", Toast.LENGTH_SHORT).show()
        }
    }

    MonkBackgroundAura {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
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
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = innerPadding.calculateTopPadding() + 18.dp,
                        bottom = innerPadding.calculateBottomPadding() + 44.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Hero App Emblem Card
                    item {
                        GlassBentoCard(elevated = false, cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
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
                                            .shadow(14.dp, RoundedCornerShape(26.dp), spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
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
                                    MonkTagBadge(text = "${PdfToolType.entries.size} TOOLS", accent = MaterialTheme.colorScheme.primary)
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

                    // Subtle live one-line workspace stat
                    item {
                        MonkOneLineStat(
                            text = "$documentCount PDFs · $totalPages pages · ${formatBytes(totalBytes)} local · $engineLabel",
                            icon = Icons.Rounded.VerifiedUser,
                            accent = SuccessEmerald,
                            testTag = "about_live_stat"
                        )
                    }

                    // Local Workspace Snapshot
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AboutMetricTile(value = "$documentCount", label = "Vault PDFs", accent = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                            AboutMetricTile(value = "$folderCount", label = "App Folders", accent = InfoCobalt, modifier = Modifier.weight(1f))
                            AboutMetricTile(value = "$installedPacksCount", label = "Offline Packs", accent = SuccessEmerald, modifier = Modifier.weight(1f))
                        }
                    }

                    // GitHub Repository & Community Links
                    item {
                        MonkSectionHeader(
                            title = "GitHub & Downloads",
                            subtitle = "Source code, public APK releases, and issue tracker"
                        )
                    }

                    item {
                        GlassBentoCard(elevated = false, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MonkIconBadge(
                                        icon = Icons.Rounded.Code,
                                        contentDescription = null,
                                        size = 42.dp,
                                        iconSize = 21.dp,
                                        accent = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "PDF Monk on GitHub",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = OpenSourceCatalog.REPO_URL,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InfoCobalt,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    MonkSquircleIconButton(
                                        onClick = { copyRepoUrl() },
                                        icon = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy GitHub link",
                                        modifier = Modifier.testTag("about_copy_github_button")
                                    )
                                }

                                MonkPrimaryButton(
                                    onClick = { openUrl(OpenSourceCatalog.REPO_URL) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("about_github_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("View yNeer/Pdf.Monk on GitHub")
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MonkGlassButton(
                                        onClick = { openUrl(OpenSourceCatalog.RELEASES_URL) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("about_releases_button")
                                    ) {
                                        Icon(Icons.Rounded.NewReleases, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Releases", maxLines = 1)
                                    }
                                    MonkGlassButton(
                                        onClick = { openUrl(OpenSourceCatalog.ISSUES_URL) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("about_issues_button")
                                    ) {
                                        Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Issues", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    // Telegram Community, Updates Channel & Bug/Feature Bot
                    item {
                        MonkSectionHeader(
                            title = "Telegram",
                            subtitle = "Release updates, community help, bug reports, and feature requests"
                        )
                    }

                    item {
                        GlassBentoCard(elevated = false, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MonkGlassButton(
                                        onClick = { openUrl(OpenSourceCatalog.TELEGRAM_UPDATES_URL) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("about_telegram_updates_button")
                                    ) {
                                        Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Updates", maxLines = 1)
                                    }
                                    MonkGlassButton(
                                        onClick = { openUrl(OpenSourceCatalog.TELEGRAM_COMMUNITY_URL) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("about_telegram_community_button")
                                    ) {
                                        Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Community", maxLines = 1)
                                    }
                                }
                                MonkPrimaryButton(
                                    onClick = { openUrl(OpenSourceCatalog.TELEGRAM_BOT_URL) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("about_telegram_bot_button")
                                ) {
                                    Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Report Bug or Request Feature (@Pdfmonkbot)")
                                }
                            }
                        }
                    }

                    // Dedicated button to separate Open-Source & Inspirations page
                    item {
                        GlassBentoCard(
                            onClick = onOpenOpenSource,
                            elevated = false,
                            cornerRadius = 22.dp,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "about_open_source_button"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MonkIconBadge(
                                    icon = Icons.Rounded.Gavel,
                                    contentDescription = null,
                                    size = 44.dp,
                                    iconSize = 22.dp,
                                    accent = SuccessEmerald
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Open-Source & Inspirations",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${OpenSourceCatalog.libraries.size} libraries, Rust crates & tools · ${OpenSourceCatalog.inspirations.size} inspired apps",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open licenses and inspirations",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // App & Runtime Details
                    item {
                        MonkSectionHeader(
                            title = "App Information",
                            subtitle = "Build identity, runtime engine, and compatibility"
                        )
                    }

                    item {
                        GlassBentoCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                AboutInfoKeyValue("Package ID", BuildConfig.APPLICATION_ID, showDivider = true)
                                AboutInfoKeyValue("Version", "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", showDivider = true)
                                AboutInfoKeyValue("Engine Status", engineLabel, showDivider = true)
                                AboutInfoKeyValue("Android Device", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", showDivider = true)
                                AboutInfoKeyValue("Supported Range", "Android 7.0 – 16+ (API 24–37)", showDivider = true)
                                AboutInfoKeyValue("License", "Apache-2.0 • Permissive Open Source", showDivider = false)
                            }
                        }
                    }

                    // Architecture & Privacy Guarantees
                    item {
                        MonkSectionHeader(
                            title = "Sanctuary Promises",
                            subtitle = "Why PDF Monk runs strictly on your silicon"
                        )
                    }

                    item {
                        GlassBentoCard(elevated = false, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                AboutFeatureRow(
                                    icon = Icons.Rounded.Lock,
                                    title = "Zero-Cloud Architecture",
                                    detail = "Every merge, split, scan, signature, form fill, and OCR pass runs inside local device memory.",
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
                                    accent = MaterialTheme.colorScheme.primary,
                                    showDivider = true
                                )
                                AboutFeatureRow(
                                    icon = Icons.Rounded.Bolt,
                                    title = "Rust-Ready Core + Native Android",
                                    detail = "Atomic temp-file saves, PdfRenderer bitmaps, Room FTS4, pure-Kotlin ServerSocket MCP bridge, and pdf_monk_core (Rust).",
                                    accent = MonkAmberAccent,
                                    showDivider = false
                                )
                            }
                        }
                    }

                    // Subtle bottom one-line signature
                    item {
                        Text(
                            text = "PDF Monk v${BuildConfig.VERSION_NAME} · Made for calm, offline document work",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .clickable { onOpenOpenSource() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutInfoKeyValue(
    label: String,
    value: String,
    showDivider: Boolean
) {
    val glass = LocalMonkGlass.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.6.dp, color = glass.glassBorder.copy(alpha = 0.55f))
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
    val glass = LocalMonkGlass.current
    val readableAccent = if (glass.isDark) lerp(accent, Color.White, 0.36f) else accent
    GlassBentoCard(elevated = false, cornerRadius = 18.dp, modifier = modifier) {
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
                color = readableAccent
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
