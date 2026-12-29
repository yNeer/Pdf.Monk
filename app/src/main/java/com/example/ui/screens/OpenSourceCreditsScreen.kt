package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkBackgroundAura
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkOneLineStat
import com.example.ui.components.MonkSearchPill
import com.example.ui.components.MonkSectionHeader
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkTagBadge
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkAmberAccent
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald

enum class OpenSourceCategory(val label: String) {
    ENGINES("PDF & OCR Engines"),
    RUST_CORE("Rust Core Crates"),
    ANDROIDX("AndroidX & Kotlin"),
    FONTS_TOOLS("Fonts, Tools & Specs")
}

data class OpenSourceProjectItem(
    val name: String,
    val version: String,
    val license: String,
    val category: OpenSourceCategory,
    val purpose: String,
    val url: String
)

data class AppInspirationItem(
    val name: String,
    val maker: String,
    val whatInspired: String,
    val url: String? = null
)

object OpenSourceCatalog {
    const val REPO_URL = "https://github.com/yNeer/Pdf.Monk"
    const val RELEASES_URL = "https://github.com/yNeer/Pdf.Monk/releases"
    const val ISSUES_URL = "https://github.com/yNeer/Pdf.Monk/issues"
    const val TELEGRAM_UPDATES_URL = "https://t.me/PDFmonk"
    const val TELEGRAM_COMMUNITY_URL = "https://t.me/PDFmonk"
    const val TELEGRAM_BOT_URL = "https://t.me/Pdfmonkbot"

    val libraries: List<OpenSourceProjectItem> = listOf(
        // PDF, OCR & Document Engines
        OpenSourceProjectItem(
            name = "PdfBox-Android",
            version = "2.0.27.0",
            license = "Apache-2.0",
            category = OpenSourceCategory.ENGINES,
            purpose = "Merge, split, rotate, AcroForms, redaction, watermarks, metadata, and AES-128 PDF crypto.",
            url = "https://github.com/TomRoush/PdfBox-Android"
        ),
        OpenSourceProjectItem(
            name = "Tesseract4Android",
            version = "4.9.0",
            license = "Apache-2.0",
            category = OpenSourceCategory.ENGINES,
            purpose = "On-device multi-language OCR engine producing searchable invisible PDF text layers.",
            url = "https://github.com/adaptech-cz/Tesseract4Android"
        ),
        OpenSourceProjectItem(
            name = "Tesseract tessdata_fast",
            version = "4.x",
            license = "Apache-2.0",
            category = OpenSourceCategory.ENGINES,
            purpose = "Optional fast offline trained language models downloaded on demand for OCR.",
            url = "https://github.com/tesseract-ocr/tessdata_fast"
        ),
        OpenSourceProjectItem(
            name = "ZXing Core",
            version = "3.5.4",
            license = "Apache-2.0",
            category = OpenSourceCategory.ENGINES,
            purpose = "Offline QR code and UPI payment badge generation & stamping onto PDFs.",
            url = "https://github.com/zxing/zxing"
        ),
        OpenSourceProjectItem(
            name = "Android PdfRenderer & Print APIs",
            version = "AOSP",
            license = "Apache-2.0",
            category = OpenSourceCategory.ENGINES,
            purpose = "Hardware-accelerated page rasterization, Storage Access Framework, and vector printing.",
            url = "https://source.android.com"
        ),

        // Pure-Rust Core Crates (rust/pdf_monk_core)
        OpenSourceProjectItem(
            name = "UniFFI",
            version = "0.28",
            license = "MPL-2.0",
            category = OpenSourceCategory.RUST_CORE,
            purpose = "Kotlin ↔ Rust bindings generator bridging pdf_monk_core cleanly across ABIs.",
            url = "https://github.com/mozilla/uniffi-rs"
        ),
        OpenSourceProjectItem(
            name = "lopdf",
            version = "0.34",
            license = "MIT",
            category = OpenSourceCategory.RUST_CORE,
            purpose = "Pure-Rust PDF structural parsing, inspection, metadata, and stream manipulation.",
            url = "https://github.com/J-F-Liu/lopdf"
        ),
        OpenSourceProjectItem(
            name = "jni (optional)",
            version = "0.21",
            license = "MIT / Apache-2.0",
            category = OpenSourceCategory.RUST_CORE,
            purpose = "Direct Android JNI bridge for zero-overhead Kotlin ↔ Rust calls.",
            url = "https://github.com/jni-rs/jni-rs"
        ),
        OpenSourceProjectItem(
            name = "image",
            version = "0.25",
            license = "MIT / Apache-2.0",
            category = OpenSourceCategory.RUST_CORE,
            purpose = "Rust JPEG/PNG decoding and image buffers for scan pre-processing and tiles.",
            url = "https://github.com/image-rs/image"
        ),
        OpenSourceProjectItem(
            name = "imageproc",
            version = "0.25",
            license = "MIT",
            category = OpenSourceCategory.RUST_CORE,
            purpose = "Pure-Rust scan analytics including Laplacian blur scoring and edge helpers.",
            url = "https://github.com/image-rs/imageproc"
        ),
        OpenSourceProjectItem(
            name = "serde & serde_json",
            version = "1.0",
            license = "MIT / Apache-2.0",
            category = OpenSourceCategory.RUST_CORE,
            purpose = "Fast serialization for Vault catalog, bookmarks, forms, and reading state.",
            url = "https://github.com/serde-rs/serde"
        ),
        OpenSourceProjectItem(
            name = "flate2",
            version = "1.0",
            license = "MIT / Apache-2.0",
            category = OpenSourceCategory.RUST_CORE,
            purpose = "Deflate stream compression and decompression in the Rust core.",
            url = "https://github.com/rust-lang/flate2-rs"
        ),
        OpenSourceProjectItem(
            name = "sha2",
            version = "0.10",
            license = "MIT / Apache-2.0",
            category = OpenSourceCategory.RUST_CORE,
            purpose = "Fast SHA-256 content fingerprinting for document identity and verification.",
            url = "https://github.com/RustCrypto/hashes"
        ),
        OpenSourceProjectItem(
            name = "thiserror",
            version = "2.0",
            license = "MIT / Apache-2.0",
            category = OpenSourceCategory.RUST_CORE,
            purpose = "Typed error definitions shared across Rust core APIs and UniFFI.",
            url = "https://github.com/dtolnay/thiserror"
        ),
        OpenSourceProjectItem(
            name = "pdfium-render (optional)",
            version = "0.8",
            license = "MIT / Apache-2.0",
            category = OpenSourceCategory.RUST_CORE,
            purpose = "Optional Rust feature bindings for BSD-3 libpdfium tiled rendering when bundled.",
            url = "https://github.com/ajrcarey/pdfium-render"
        ),

        // AndroidX, Kotlin & Networking
        OpenSourceProjectItem(
            name = "Kotlin, Coroutines & Serialization",
            version = "2.4.21 / 1.10.2 / 1.8.0",
            license = "Apache-2.0",
            category = OpenSourceCategory.ANDROIDX,
            purpose = "Primary Android language, structured concurrency, and type-safe route/JSON serialization.",
            url = "https://github.com/JetBrains/kotlin"
        ),
        OpenSourceProjectItem(
            name = "Jetpack Compose & Material 3",
            version = "BOM 2026.06.01",
            license = "Apache-2.0",
            category = OpenSourceCategory.ANDROIDX,
            purpose = "Declarative glassmorphic UI, Material icons, spring animations, and Navigation Compose 2.8.9.",
            url = "https://developer.android.com/compose"
        ),
        OpenSourceProjectItem(
            name = "AndroidX Room (FTS4) & DataStore",
            version = "2.7.0 / 1.1.7",
            license = "Apache-2.0",
            category = OpenSourceCategory.ANDROIDX,
            purpose = "Offline SQLite vault catalog, full-text FTS4 search, annotations, and user preferences.",
            url = "https://developer.android.com/jetpack/androidx/releases/room"
        ),
        OpenSourceProjectItem(
            name = "CameraX",
            version = "1.5.0",
            license = "Apache-2.0",
            category = OpenSourceCategory.ANDROIDX,
            purpose = "Live camera viewfinder, torch control, and capture pipeline for the document scanner.",
            url = "https://developer.android.com/training/camerax"
        ),
        OpenSourceProjectItem(
            name = "WorkManager, Lifecycle & Biometric",
            version = "2.11.0 / 2.8.7 / 1.1.0",
            license = "Apache-2.0",
            category = OpenSourceCategory.ANDROIDX,
            purpose = "Background batch jobs, lifecycle-aware state flows, and BiometricPrompt folder locking.",
            url = "https://developer.android.com/jetpack/androidx"
        ),
        OpenSourceProjectItem(
            name = "Coil Compose",
            version = "2.7.0",
            license = "Apache-2.0",
            category = OpenSourceCategory.ANDROIDX,
            purpose = "Fast asynchronous image loading and caching for studio assets and thumbnails.",
            url = "https://github.com/coil-kt/coil"
        ),
        OpenSourceProjectItem(
            name = "OkHttp",
            version = "4.10.0",
            license = "Apache-2.0",
            category = OpenSourceCategory.ANDROIDX,
            purpose = "Explicit user-triggered downloads for optional support packs and MCP client requests.",
            url = "https://github.com/square/okhttp"
        ),

        // Fonts, Tooling & Protocols
        OpenSourceProjectItem(
            name = "JetBrains Mono",
            version = "Support Pack",
            license = "SIL OFL 1.1",
            category = OpenSourceCategory.FONTS_TOOLS,
            purpose = "Optional crisp monospace typeface installed via the one-click Support Packs screen.",
            url = "https://github.com/JetBrains/JetBrainsMono"
        ),
        OpenSourceProjectItem(
            name = "Model Context Protocol (MCP)",
            version = "2024-11-05",
            license = "MIT Spec",
            category = OpenSourceCategory.FONTS_TOOLS,
            purpose = "Open JSON-RPC 2.0 specification implemented natively in pure Kotlin over ServerSocket.",
            url = "https://github.com/modelcontextprotocol/specification"
        ),
        OpenSourceProjectItem(
            name = "Gradle, AGP & KSP",
            version = "9.3.1 / 9.1.1 / 2.3.14",
            license = "Apache-2.0",
            category = OpenSourceCategory.FONTS_TOOLS,
            purpose = "Build automation, Android compilation, and Kotlin Symbol Processing for Room.",
            url = "https://github.com/google/ksp"
        ),
        OpenSourceProjectItem(
            name = "Rust & Cargo Toolchain",
            version = "Edition 2021",
            license = "MIT / Apache-2.0",
            category = OpenSourceCategory.FONTS_TOOLS,
            purpose = "Memory-safe native compiler powering tests and future NDK builds for pdf_monk_core.",
            url = "https://www.rust-lang.org"
        ),
        OpenSourceProjectItem(
            name = "JUnit 4 & Robolectric",
            version = "4.13.2 / 4.16.1",
            license = "EPL-1.0 / MIT",
            category = OpenSourceCategory.FONTS_TOOLS,
            purpose = "Local JVM unit testing for search, AcroForms, ShapeSnap, inspection, and modular tools.",
            url = "https://github.com/robolectric/robolectric"
        )
    )

    val inspirations: List<AppInspirationItem> = listOf(
        AppInspirationItem(
            name = "PdfCraft for Android",
            maker = "bearcraft-studios",
            whatInspired = "Reader top/bottom toolbar grouping, Fill & Sign editing dock, ShapeSnap geometry recognition, saved signatures, user bookmarks, and rich document properties.",
            url = "https://github.com/bearcraft-studios/pdfcraft-android"
        ),
        AppInspirationItem(
            name = "PdfCraft (Rust)",
            maker = "storytold",
            whatInspired = "Pure-Rust reliability mindset, atomic temp-write + fsync + rename saves to prevent file corruption, and fast offline-first document engineering.",
            url = "https://github.com/storytold/pdfcraft"
        ),
        AppInspirationItem(
            name = "Google Drive PDF Viewer",
            maker = "Google",
            whatInspired = "Calm continuous-scroll reader ergonomics, case-insensitive highlighted in-PDF search with snippet navigation, fast-scroll thumb, and live doodle overlay flow.",
            url = "https://drive.google.com"
        ),
        AppInspirationItem(
            name = "Canva & Microsoft Word",
            maker = "Canva / Microsoft",
            whatInspired = "Offline Word & Canvas Studio with draggable text frames, letterhead borders, image embeds, signatures, and direct PDF/DOCX export."
        ),
        AppInspirationItem(
            name = "Apple iOS / macOS Finder & Settings",
            maker = "Apple",
            whatInspired = "Frosted glass bento cards, inset-grouped About & Settings rows, Spotlight-style search pill, and two-pane tablet Vault layout."
        ),
        AppInspirationItem(
            name = "Stirling-PDF & iLovePDF Workflows",
            maker = "Community / Ecosystem",
            whatInspired = "Focused single-purpose tools chained cleanly with zero re-uploads (Merge → Compress → Sign → Protect), reimagined 100% locally offline on Android.",
            url = "https://github.com/Stirling-Tools/Stirling-PDF"
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenSourceCreditsScreen(
    onBack: () -> Unit
) {
    val glass = LocalMonkGlass.current
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<OpenSourceCategory?>(null) }

    fun openUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }
    }

    val filteredLibraries = remember(search, selectedCategory) {
        val q = search.trim().lowercase()
        OpenSourceCatalog.libraries.filter { item ->
            val matchesCat = selectedCategory == null || item.category == selectedCategory
            val matchesQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.license.lowercase().contains(q) ||
                item.purpose.lowercase().contains(q) ||
                item.version.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    val filteredInspirations = remember(search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) OpenSourceCatalog.inspirations
        else OpenSourceCatalog.inspirations.filter {
            it.name.lowercase().contains(q) ||
                it.maker.lowercase().contains(q) ||
                it.whatInspired.lowercase().contains(q)
        }
    }

    val distinctLicenses = remember {
        OpenSourceCatalog.libraries.map { it.license }.distinct().size
    }

    MonkBackgroundAura {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                Column {
                    TopAppBar(
                        title = { Text("Open Source & Credits", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            MonkSquircleIconButton(
                                onClick = onBack,
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .testTag("oss_back_button")
                            )
                        },
                        actions = {
                            MonkTagBadge(
                                text = "${OpenSourceCatalog.libraries.size} ITEMS",
                                accent = SuccessEmerald
                            )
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
                        start = 20.dp,
                        end = 20.dp,
                        top = innerPadding.calculateTopPadding() + 18.dp,
                        bottom = innerPadding.calculateBottomPadding() + 48.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        GlassBentoCard(elevated = false, cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MonkIconBadge(
                                        icon = Icons.Rounded.Gavel,
                                        contentDescription = null,
                                        size = 42.dp,
                                        iconSize = 21.dp,
                                        accent = SuccessEmerald
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Built on Open Source",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Every library, Rust crate, font, tool, and app that shaped PDF Monk.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MonkTagBadge(text = "ZERO AGPL", accent = SuccessEmerald)
                                    MonkTagBadge(text = "NO TRACKERS", accent = InfoCobalt)
                                    MonkTagBadge(text = "RUST + KOTLIN", accent = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    item {
                        MonkOneLineStat(
                            text = "${OpenSourceCatalog.libraries.size} open-source packages · ${OpenSourceCatalog.inspirations.size} inspirations · $distinctLicenses license families",
                            icon = Icons.Rounded.VerifiedUser,
                            accent = SuccessEmerald,
                            testTag = "oss_summary_stat"
                        )
                    }

                    item {
                        MonkSearchPill(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = "Filter libraries, Rust crates, licenses, or inspirations...",
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "oss_search_input"
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text("All (${OpenSourceCatalog.libraries.size})") },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            items(OpenSourceCategory.entries) { cat ->
                                val count = OpenSourceCatalog.libraries.count { it.category == cat }
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = {
                                        selectedCategory = if (selectedCategory == cat) null else cat
                                    },
                                    label = { Text("${cat.label} ($count)") },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    val grouped = filteredLibraries.groupBy { it.category }
                    OpenSourceCategory.entries.forEach { category ->
                        val itemsInCat = grouped[category].orEmpty()
                        if (itemsInCat.isNotEmpty()) {
                            item(key = "header_${category.name}") {
                                MonkSectionHeader(
                                    title = category.label,
                                    badgeText = "${itemsInCat.size}",
                                    subtitle = when (category) {
                                        OpenSourceCategory.ENGINES -> "Core document rendering, forms, OCR & QR engines"
                                        OpenSourceCategory.RUST_CORE -> "Pure-Rust crate dependencies inside rust/pdf_monk_core"
                                        OpenSourceCategory.ANDROIDX -> "UI, storage, camera, background work & concurrency"
                                        OpenSourceCategory.FONTS_TOOLS -> "Typefaces, open specifications & build/test toolchain"
                                    }
                                )
                            }
                            item(key = "card_${category.name}") {
                                GlassBentoCard(elevated = false, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        itemsInCat.forEachIndexed { idx, lib ->
                                            val iconAndColor = categoryIconAndAccent(lib.category)
                                            OpenSourceRow(
                                                icon = iconAndColor.first,
                                                accent = iconAndColor.second,
                                                item = lib,
                                                showDivider = idx < itemsInCat.lastIndex,
                                                onOpenUrl = { openUrl(lib.url) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredInspirations.isNotEmpty()) {
                        item(key = "inspirations_header") {
                            MonkSectionHeader(
                                title = "Apps & Projects That Inspired PDF Monk",
                                badgeText = "${filteredInspirations.size}",
                                subtitle = "Grateful acknowledgment of thoughtful design and engineering"
                            )
                        }

                        item(key = "inspirations_card") {
                            GlassBentoCard(elevated = false, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    filteredInspirations.forEachIndexed { idx, insp ->
                                        InspirationRow(
                                            item = insp,
                                            showDivider = idx < filteredInspirations.lastIndex,
                                            onOpenUrl = insp.url?.let { url -> { openUrl(url) } }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredLibraries.isEmpty() && filteredInspirations.isEmpty()) {
                        item {
                            GlassBentoCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No libraries or inspirations matched \"$search\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    }

                    item {
                        GlassBentoCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Independent Project Notice",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "PDF Monk is an independent open-source app with zero proprietary SDK fees and zero copied closed-source code. All trademarks and upstream names belong to their respective authors and remain governed by their own licenses. Optional downloads in Support Packs install only permissive Apache-2.0, MIT, or SIL OFL assets.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun categoryIconAndAccent(category: OpenSourceCategory): Pair<ImageVector, Color> = when (category) {
    OpenSourceCategory.ENGINES -> Icons.Rounded.AutoAwesome to MaterialTheme.colorScheme.primary
    OpenSourceCategory.RUST_CORE -> Icons.Rounded.Memory to MaterialTheme.colorScheme.primary
    OpenSourceCategory.ANDROIDX -> Icons.Rounded.Code to MaterialTheme.colorScheme.onSurfaceVariant
    OpenSourceCategory.FONTS_TOOLS -> Icons.Rounded.Build to MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun OpenSourceRow(
    icon: ImageVector,
    accent: Color,
    item: OpenSourceProjectItem,
    showDivider: Boolean,
    onOpenUrl: () -> Unit
) {
    val glass = LocalMonkGlass.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenUrl)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MonkIconBadge(
                icon = if (item.name.contains("Mono")) Icons.Rounded.FontDownload else icon,
                contentDescription = null,
                size = 38.dp,
                iconSize = 18.dp,
                accent = accent
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    MonkTagBadge(text = item.license, accent = accent)
                }
                Text(
                    text = if (item.version.firstOrNull()?.isDigit() == true) "v${item.version}" else item.version,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
                Text(
                    text = item.purpose,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open ${item.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(16.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.6.dp, color = glass.glassBorder.copy(alpha = 0.55f))
        }
    }
}

@Composable
private fun InspirationRow(
    item: AppInspirationItem,
    showDivider: Boolean,
    onOpenUrl: (() -> Unit)?
) {
    val glass = LocalMonkGlass.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onOpenUrl != null) Modifier.clickable(onClick = onOpenUrl) else Modifier)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MonkIconBadge(
                icon = Icons.Rounded.Lightbulb,
                contentDescription = null,
                size = 38.dp,
                iconSize = 18.dp,
                accent = MonkAmberAccent
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    MonkTagBadge(text = item.maker, accent = MonkAmberAccent)
                }
                Text(
                    text = item.whatInspired,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (onOpenUrl != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open ${item.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(16.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.6.dp, color = glass.glassBorder.copy(alpha = 0.55f))
        }
    }
}
