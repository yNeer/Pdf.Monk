package com.example.ui.navigation

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.data.local.PagePreset
import com.example.pdf.MonkRole
import com.example.pdf.PdfSignatureReport
import com.example.pdf.PdfSignatureVerifier
import com.example.pdf.PdfToolType
import com.example.ui.MainViewModel
import com.example.ui.components.FloatingIslandBottomBar
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkBackgroundAura
import androidx.compose.material3.SnackbarDuration
import com.example.ui.components.MonkGlassNavigationRail
import com.example.ui.components.MonkGlassToastPill
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.NavIslandItem
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.components.formatBytes
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.DigitalSignatureVerificationSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.McpConnectorScreen
import com.example.ui.screens.OpenSourceCreditsScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SmartFileAction
import com.example.ui.screens.SmartFileActionSheet
import com.example.ui.screens.SmartPickedFile
import com.example.ui.screens.ToolStudioScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.inspectPickedFile
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.io.File
import kotlin.math.roundToInt

@Serializable data object RouteHome
@Serializable data object RouteTools
@Serializable data object RouteVault
@Serializable data object RoutePacks
@Serializable data object RouteMcpConnector
@Serializable data object RouteAbout
@Serializable data object RouteOpenSource
@Serializable data class RouteReader(val docId: Long)
@Serializable data class RouteToolStudio(val toolName: String, val docId: Long = -1L)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfMonkAppRoot(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val appFolders by viewModel.appFolders.collectAsStateWithLifecycle()
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val supportPacks by viewModel.supportPacks.collectAsStateWithLifecycle()
    val downloadingAll by viewModel.downloadingAllPacks.collectAsStateWithLifecycle()
    val feedback by viewModel.toolFeedback.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val mcpState by viewModel.mcpServerState.collectAsStateWithLifecycle()
    val mcpLogs by viewModel.mcpServerLogs.collectAsStateWithLifecycle()
    val mcpClientBusy by viewModel.mcpClientBusy.collectAsStateWithLifecycle()
    val mcpClientResponse by viewModel.mcpClientResponse.collectAsStateWithLifecycle()

    var pendingImportFolder by remember { mutableStateOf("Quick Access") }
    var openAfterImport by remember { mutableStateOf(true) }
    var vaultInitialFolder by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg ?: return@LaunchedEffect
        viewModel.clearSnackbar()
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
        }
    }

    val lastOpenedDoc by viewModel.lastOpenedDoc.collectAsStateWithLifecycle()
    val pendingExternalUri by viewModel.pendingExternalPdfUri.collectAsStateWithLifecycle()
    LaunchedEffect(pendingExternalUri) {
        val incomingUri = pendingExternalUri ?: return@LaunchedEffect
        viewModel.consumeExternalPdfOpen()
        viewModel.importPdf(incomingUri, folderName = "Quick Access") { doc ->
            navController.navigate(RouteReader(doc.id)) {
                popUpTo<RouteHome> { saveState = false }
                launchSingleTop = true
            }
        }
    }

    val importPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val targetFolder = pendingImportFolder
            val shouldOpen = openAfterImport
            viewModel.importPdf(uri, folderName = targetFolder) { doc ->
                if (shouldOpen) navController.navigate(RouteReader(doc.id))
            }
        }
    }

    var verifiedSignatureReport by remember { mutableStateOf<PdfSignatureReport?>(null) }
    val verifyPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val report = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val tmpFile = File(context.cacheDir, "verify_${System.currentTimeMillis()}.pdf")
                    try {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            tmpFile.outputStream().use { out -> input.copyTo(out) }
                        }
                        if (tmpFile.exists() && tmpFile.length() > 0L) {
                            PdfSignatureVerifier.verifyPdf(tmpFile)
                        } else null
                    } catch (_: Exception) {
                        null
                    } finally {
                        tmpFile.delete()
                    }
                }
                if (report != null && report.hasSignatures) {
                    verifiedSignatureReport = report
                } else {
                    viewModel.postMessage("No digital signature found in this PDF.")
                }
            }
        }
    }

    var smartPickedFile by remember { mutableStateOf<SmartPickedFile?>(null) }
    val smartPickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                smartPickedFile = inspectPickedFile(context, uri)
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination

    val currentTabId = when {
        currentDest?.hasRoute<RouteTools>() == true -> "tools"
        currentDest?.hasRoute<RouteVault>() == true -> "vault"
        currentDest?.hasRoute<RoutePacks>() == true -> "packs"
        else -> "home"
    }

    val showChrome = currentDest?.hasRoute<RouteReader>() != true &&
        currentDest?.hasRoute<RouteToolStudio>() != true &&
        currentDest?.hasRoute<RouteMcpConnector>() != true &&
        currentDest?.hasRoute<RouteAbout>() != true &&
        currentDest?.hasRoute<RouteOpenSource>() != true

    val navItems = remember {
        listOf(
            NavIslandItem("home", "Home", MonkUiIcons.TempleHome, MonkUiIcons.TempleHome),
            NavIslandItem("tools", "Tools", MonkUiIcons.LotusTools, MonkUiIcons.LotusTools),
            NavIslandItem("vault", "Vault", MonkUiIcons.ScrollVault, MonkUiIcons.ScrollVault),
            NavIslandItem("packs", "Profile", Icons.Rounded.Person, Icons.Rounded.Person)
        )
    }

    fun navigateTopTab(id: String) {
        val route: Any = when (id) {
            "tools" -> RouteTools
            "vault" -> RouteVault
            "packs" -> RoutePacks
            else -> RouteHome
        }
        navController.navigate(route) {
            popUpTo<RouteHome> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun shareFile(file: File, mime: String) {
        val intent = viewModel.repository.buildShareIntent(file, mime)
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showChrome,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(312.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerContentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(
                                        com.example.ui.theme.MonkOrangeVibrant,
                                        com.example.ui.theme.MonkOrangePrimary,
                                        com.example.ui.theme.MonkOrangeDeep
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.35f),
                                RoundedCornerShape(24.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlayfulBabyMonkVector(role = MonkRole.MEDITATE_READER, size = 62.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "PDF Monk Studio",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = formatBytes(documents.sumOf { it.sizeBytes }) + " stored locally",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.22f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        "ZERO-CLOUD SANCTUARY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassBentoCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${documents.size}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                Text("Saved PDFs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        GlassBentoCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${appFolders.size}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                Text("App Folders", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Text("Appearance", style = MaterialTheme.typography.titleSmall)
                    val themeModes = ThemeMode.entries
                    MonkSegmentedSwitch(
                        options = themeModes.map { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                        selectedIndex = themeModes.indexOf(prefs.themeMode).coerceAtLeast(0),
                        onSelect = { idx -> viewModel.setThemeMode(themeModes[idx]) },
                        modifier = Modifier.fillMaxWidth(),
                        testTagPrefix = "drawer_theme"
                    )

                    Text("Default Page Size", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PagePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = prefs.defaultPagePreset == preset,
                                onClick = { viewModel.setPagePreset(preset) },
                                label = { Text(preset.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MonkOrangePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text("Default Compression: ${prefs.compressionQuality}%", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = prefs.compressionQuality.toFloat(),
                        onValueChange = { viewModel.setCompressionQuality(it.roundToInt()) },
                        valueRange = 30f..95f
                    )

                    HorizontalDivider()

                    val drawerItemColors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        unselectedContainerColor = Color.Transparent,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurface
                    )

                    NavigationDrawerItem(
                        label = { Text("Home Studio") },
                        selected = currentTabId == "home",
                        icon = { Icon(MonkUiIcons.TempleHome, contentDescription = null) },
                        colors = drawerItemColors,
                        onClick = { scope.launch { drawerState.close() }; navigateTopTab("home") }
                    )
                    NavigationDrawerItem(
                        label = { Text("All 30 PDF Tools") },
                        selected = currentTabId == "tools",
                        icon = { Icon(MonkUiIcons.LotusTools, contentDescription = null) },
                        colors = drawerItemColors,
                        onClick = { scope.launch { drawerState.close() }; navigateTopTab("tools") }
                    )
                    NavigationDrawerItem(
                        label = { Text("Offline Vault") },
                        selected = currentTabId == "vault",
                        icon = { Icon(MonkUiIcons.ScrollVault, contentDescription = null) },
                        colors = drawerItemColors,
                        onClick = { scope.launch { drawerState.close() }; navigateTopTab("vault") }
                    )
                    NavigationDrawerItem(
                        label = { Text("Profile & Settings") },
                        selected = currentTabId == "packs",
                        icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        colors = drawerItemColors,
                        onClick = { scope.launch { drawerState.close() }; navigateTopTab("packs") }
                    )
                    NavigationDrawerItem(
                        label = { Text("MCP Connector") },
                        selected = currentDest?.hasRoute<RouteMcpConnector>() == true,
                        icon = { Icon(MonkUiIcons.BridgeLink, contentDescription = null) },
                        colors = drawerItemColors,
                        badge = {
                            MonkTagBadge(
                                text = if (mcpState.isRunning) "LIVE" else "LOCAL",
                                accent = if (mcpState.isRunning) com.example.ui.theme.SuccessEmerald else com.example.ui.theme.InfoCobalt
                            )
                        },
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(RouteMcpConnector) { launchSingleTop = true }
                        },
                        modifier = Modifier.testTag("drawer_mcp_connector_item")
                    )
                    NavigationDrawerItem(
                        label = { Text("About PDF Monk") },
                        selected = currentDest?.hasRoute<RouteAbout>() == true,
                        icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        colors = drawerItemColors,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(RouteAbout) { launchSingleTop = true }
                        },
                        modifier = Modifier.testTag("drawer_about_item")
                    )

                    HorizontalDivider()
                    Text("Telegram", style = MaterialTheme.typography.titleSmall)

                    val openExternalLink: (String) -> Unit = { url ->
                        runCatching {
                            val intent = android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(url)
                            )
                            context.startActivity(intent)
                        }.onFailure {
                            viewModel.postMessage("Unable to open link.")
                        }
                    }

                    NavigationDrawerItem(
                        label = { Text("Updates Channel") },
                        selected = false,
                        icon = { Icon(Icons.Rounded.Campaign, contentDescription = null) },
                        colors = drawerItemColors,
                        badge = { MonkTagBadge(text = "@PDFmonk", accent = MonkOrangePrimary) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            openExternalLink(com.example.ui.screens.OpenSourceCatalog.TELEGRAM_UPDATES_URL)
                        },
                        modifier = Modifier.testTag("drawer_telegram_updates_item")
                    )
                    NavigationDrawerItem(
                        label = { Text("Community") },
                        selected = false,
                        icon = { Icon(Icons.Rounded.Forum, contentDescription = null) },
                        colors = drawerItemColors,
                        onClick = {
                            scope.launch { drawerState.close() }
                            openExternalLink(com.example.ui.screens.OpenSourceCatalog.TELEGRAM_COMMUNITY_URL)
                        },
                        modifier = Modifier.testTag("drawer_telegram_community_item")
                    )
                    NavigationDrawerItem(
                        label = { Text("Bug & Feature Bot") },
                        selected = false,
                        icon = { Icon(Icons.Rounded.BugReport, contentDescription = null) },
                        colors = drawerItemColors,
                        badge = { MonkTagBadge(text = "/bug", accent = com.example.ui.theme.InfoCobalt) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            openExternalLink(com.example.ui.screens.OpenSourceCatalog.TELEGRAM_BOT_URL)
                        },
                        modifier = Modifier.testTag("drawer_telegram_bot_item")
                    )

                    GlassBentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MonkIconBadge(
                                icon = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                size = 38.dp,
                                iconSize = 18.dp
                            )
                            Text(
                                "Powered locally by PdfBox-Android, Tesseract4Android, PdfRenderer & ZXing. $0 forever, zero tracking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    ) {
        MonkBackgroundAura {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 700.dp
                val glass = LocalMonkGlass.current
                Scaffold(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    contentWindowInsets = WindowInsets.statusBars,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(bottom = if (showChrome && !useRail) 88.dp else 14.dp),
                            snackbar = { data -> MonkGlassToastPill(data = data) }
                        )
                    },
                    topBar = {
                        if (showChrome) {
                            Column {
                                TopAppBar(
                                    title = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_monk_icon_fg),
                                                contentDescription = "PDF Monk Emblem",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .border(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.50f),
                                                        RoundedCornerShape(11.dp)
                                                    )
                                            )
                                            Text(
                                                text = "PDF Monk",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            MonkTagBadge(text = "OFFLINE")
                                        }
                                    },
                                    navigationIcon = {
                                        MonkSquircleIconButton(
                                            onClick = { scope.launch { drawerState.open() } },
                                            icon = MonkUiIcons.ZenMenu,
                                            contentDescription = "Open side menu",
                                            modifier = Modifier
                                                .padding(start = 6.dp)
                                                .testTag("open_side_menu_button")
                                        )
                                    },
                                    actions = {
                                        MonkSquircleIconButton(
                                            onClick = { navigateTopTab("tools") },
                                            icon = Icons.Rounded.Search,
                                            contentDescription = "Search 30 PDF Tools",
                                            modifier = Modifier
                                                .padding(end = 4.dp)
                                                .testTag("topbar_search_tools")
                                        )
                                        val nextDark = !glass.isDark
                                        MonkSquircleIconButton(
                                            onClick = {
                                                viewModel.setThemeMode(if (nextDark) ThemeMode.DARK else ThemeMode.LIGHT)
                                            },
                                            icon = if (glass.isDark) MonkUiIcons.SaffronSun else MonkUiIcons.TempleMoon,
                                            contentDescription = "Switch Theme",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .testTag("topbar_theme_toggle")
                                        )
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = glass.navIslandSurface.copy(alpha = 0.88f),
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
                    }
                ) { innerPadding ->
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (showChrome && useRail) {
                            MonkGlassNavigationRail(
                                items = navItems,
                                selectedId = currentTabId,
                                onSelect = { navigateTopTab(it) }
                            )
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            val topTabRoutes = setOf(
                                RouteHome::class.qualifiedName,
                                RouteVault::class.qualifiedName,
                                RouteTools::class.qualifiedName,
                                RoutePacks::class.qualifiedName
                            )
                            NavHost(
                                navController = navController,
                                startDestination = RouteHome,
                                enterTransition = {
                                    val isTabSwitch = initialState.destination.route in topTabRoutes &&
                                        targetState.destination.route in topTabRoutes
                                    if (isTabSwitch) {
                                        fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                            scaleIn(tween(240, easing = FastOutSlowInEasing), initialScale = 0.985f)
                                    } else {
                                        fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                            slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 14 } +
                                            scaleIn(tween(300, easing = FastOutSlowInEasing), initialScale = 0.97f)
                                    }
                                },
                                exitTransition = {
                                    val isTabSwitch = initialState.destination.route in topTabRoutes &&
                                        targetState.destination.route in topTabRoutes
                                    if (isTabSwitch) {
                                        fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                            scaleOut(tween(180, easing = FastOutSlowInEasing), targetScale = 0.99f)
                                    } else {
                                        fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                            slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 18 } +
                                            scaleOut(tween(240, easing = FastOutSlowInEasing), targetScale = 0.985f)
                                    }
                                },
                                popEnterTransition = {
                                    fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 16 } +
                                        scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.98f)
                                },
                                popExitTransition = {
                                    fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 12 } +
                                        scaleOut(tween(260, easing = FastOutSlowInEasing), targetScale = 0.965f)
                                }
                            ) {
                        composable<RouteHome> {
                            HomeScreen(
                                documents = documents,
                                folders = appFolders,
                                supportPacks = supportPacks,
                                onOpenTool = { tool ->
                                    navController.navigate(RouteToolStudio(tool.name, -1L))
                                },
                                onOpenReader = { docId ->
                                    navController.navigate(RouteReader(docId))
                                },
                                onImportPdf = {
                                    pendingImportFolder = "Quick Access"
                                    openAfterImport = true
                                    importPdfLauncher.launch(arrayOf("application/pdf"))
                                },
                                onOpenAllTools = { navigateTopTab("tools") },
                                onOpenSupportPacks = { navigateTopTab("packs") },
                                onOpenVault = { targetFolder ->
                                    vaultInitialFolder = targetFolder
                                    navigateTopTab("vault")
                                },
                                onOpenMcpConnector = {
                                    navController.navigate(RouteMcpConnector) { launchSingleTop = true }
                                },
                                onVerifySignature = {
                                    verifyPdfLauncher.launch(arrayOf("application/pdf"))
                                },
                                onSmartPickAnyFile = {
                                    smartPickLauncher.launch(arrayOf("*/*"))
                                },
                                contentPadding = innerPadding
                            )
                        }

                        composable<RouteTools> {
                            ToolsHubScreen(
                                onOpenTool = { tool ->
                                    navController.navigate(RouteToolStudio(tool.name, -1L))
                                },
                                contentPadding = innerPadding
                            )
                        }

                        composable<RouteVault> {
                            VaultScreen(
                                viewModel = viewModel,
                                documents = documents,
                                folders = appFolders,
                                initialSelectedFolder = vaultInitialFolder,
                                onConsumeInitialFolder = { vaultInitialFolder = null },
                                onOpenReader = { docId ->
                                    navController.navigate(RouteReader(docId))
                                },
                                onImportPdfToFolder = { targetFolder ->
                                    pendingImportFolder = targetFolder
                                    openAfterImport = false
                                    importPdfLauncher.launch(arrayOf("application/pdf"))
                                },
                                onShare = { doc -> shareFile(File(doc.filePath), "application/pdf") },
                                onSaveToDownloads = { doc -> viewModel.saveToDownloads(File(doc.filePath)) },
                                onOpenToolWithDoc = { tool, docId ->
                                    navController.navigate(RouteToolStudio(tool.name, docId))
                                },
                                contentPadding = innerPadding
                            )
                        }

                        composable<RoutePacks> {
                            ProfileSettingsScreen(
                                prefs = prefs,
                                packs = supportPacks,
                                isDownloadingAll = downloadingAll,
                                documentCount = documents.size,
                                totalBytes = documents.sumOf { it.sizeBytes },
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetThemeSkin = { viewModel.setThemeSkin(it) },
                                onSetReaderColorMode = { viewModel.setReaderColorMode(it) },
                                onSetPagePreset = { viewModel.setPagePreset(it) },
                                onSetCompressionQuality = { viewModel.setCompressionQuality(it) },
                                onSetBiometricUnlock = { viewModel.setBiometricUnlockEnabled(it) },
                                onSetStylusOnlyInk = { viewModel.setStylusOnlyInk(it) },
                                onSetIncludeBrandFooter = { viewModel.setIncludeBrandFooter(it) },
                                onDownloadAllPacks = { viewModel.downloadAllSupportPacks() },
                                onInstallPack = { id -> viewModel.installSinglePack(id) },
                                onRemovePack = { id -> viewModel.removeSinglePack(id) },
                                onOpenVerifySignature = { verifyPdfLauncher.launch(arrayOf("application/pdf")) },
                                onOpenMcpConnector = {
                                    navController.navigate(RouteMcpConnector) { launchSingleTop = true }
                                },
                                onOpenAbout = {
                                    navController.navigate(RouteAbout) { launchSingleTop = true }
                                },
                                onOpenOpenSource = {
                                    navController.navigate(RouteOpenSource) { launchSingleTop = true }
                                },
                                onNotify = { msg -> viewModel.postMessage(msg) },
                                contentPadding = innerPadding
                            )
                        }

                        composable<RouteReader> { backStack ->
                            val route = backStack.toRoute<RouteReader>()
                            val doc = documents.firstOrNull { it.id == route.docId }
                                ?: lastOpenedDoc?.takeIf { it.id == route.docId }
                            val annots by viewModel.observeAnnotationsForDoc(route.docId).collectAsStateWithLifecycle(emptyList())
                            var savedState by androidx.compose.runtime.remember(route.docId) {
                                androidx.compose.runtime.mutableStateOf<com.example.data.local.ReaderStateEntity?>(null)
                            }
                            LaunchedEffect(doc?.id) {
                                if (doc != null) {
                                    savedState = viewModel.loadReaderState(doc)
                                }
                            }
                            PdfReaderScreen(
                                doc = doc,
                                folders = appFolders,
                                engine = viewModel.engine,
                                annotations = annots,
                                nightInvert = prefs.readerNightInvert,
                                colorMode = prefs.readerColorMode,
                                stylusOnlyInk = prefs.stylusOnlyInk,
                                initialPage = savedState?.lastPage ?: 0,
                                initialZoom = savedState?.zoomScale ?: 1f,
                                initialReflow = savedState?.reflowMode ?: false,
                                onToggleNightInvert = { viewModel.setReaderNightInvert(it) },
                                onChangeColorMode = { viewModel.setReaderColorMode(it) },
                                onToggleStylusOnly = { viewModel.setStylusOnlyInk(it) },
                                onSaveReaderState = { page, zoom, cMode, reflow ->
                                    doc?.let { viewModel.saveReaderState(it, page, zoom, cMode, reflow) }
                                },
                                onBack = { navController.popBackStack() },
                                onShare = { d -> shareFile(File(d.filePath), "application/pdf") },
                                onSaveToDownloads = { d -> viewModel.saveToDownloads(File(d.filePath)) },
                                onSaveToAppFolder = { targetDoc, targetFolder, saveAsCopy ->
                                    if (saveAsCopy) {
                                        viewModel.saveCopyToAppFolder(targetDoc, targetFolder)
                                    } else {
                                        viewModel.moveDocumentToAppFolder(targetDoc, targetFolder)
                                    }
                                },
                                onOpenToolWithDoc = { tool, docId ->
                                    navController.navigate(RouteToolStudio(tool.name, docId))
                                },
                                onSaveDoodles = { targetDoc, strokesByPage, saveAsCopy, onComplete ->
                                    viewModel.saveDoodlesToPdf(targetDoc, strokesByPage, saveAsCopy, onComplete)
                                },
                                onAddHighlight = { pageIdx, l, t, r, b, text, colorArgb ->
                                    doc?.let { d ->
                                        viewModel.addHighlightAnnotation(d.id, pageIdx, l, t, r, b, text, colorArgb)
                                    }
                                },
                                onAddStickyNote = { pageIdx, nx, ny, noteText, colorArgb ->
                                    doc?.let { d ->
                                        viewModel.addStickyNote(d.id, pageIdx, nx, ny, noteText, colorArgb)
                                    }
                                },
                                onUpdateStickyNote = { annId, text, color ->
                                    viewModel.updateStickyNote(annId, text, color)
                                },
                                onDeleteAnnotation = { annId ->
                                    viewModel.deleteAnnotation(annId)
                                },
                                signaturesStore = viewModel.signaturesStore,
                                onRememberFormSuggestion = { value -> viewModel.rememberFormSuggestion(value) },
                                onGetFormSuggestions = { prefix -> viewModel.getFormSuggestionsFor(prefix) },
                                onSaveFormsAndFillSign = { targetDoc, formUpdates, fillElements, saveAsCopy, onComplete ->
                                    viewModel.saveFilledFormsAndElements(targetDoc, formUpdates, fillElements, saveAsCopy, onComplete)
                                }
                            )
                        }

                        composable<RouteToolStudio> { backStack ->
                            val route = backStack.toRoute<RouteToolStudio>()
                            val tool = runCatching { PdfToolType.valueOf(route.toolName) }
                                .getOrDefault(PdfToolType.MERGE)
                            val initialId = route.docId.takeIf { it > 0L }
                            ToolStudioScreen(
                                tool = tool,
                                initialDocId = initialId,
                                documents = documents,
                                folders = appFolders,
                                prefs = prefs,
                                feedback = feedback,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenReader = { docId ->
                                    navController.navigate(RouteReader(docId))
                                },
                                onShareFile = { file, mime -> shareFile(file, mime) }
                            )
                        }

                        composable<RouteMcpConnector> {
                            McpConnectorScreen(
                                serverState = mcpState,
                                toolSpecs = viewModel.mcpDispatcher.toolSpecs,
                                logs = mcpLogs,
                                clientBusy = mcpClientBusy,
                                clientResponse = mcpClientResponse,
                                onBack = { navController.popBackStack() },
                                onToggleServer = { viewModel.toggleMcpServer() },
                                onUpdateConfig = { port, mode, auth -> viewModel.updateMcpConfig(port, mode, auth) },
                                onRegenerateToken = { viewModel.regenerateMcpToken() },
                                onClearLogs = { viewModel.clearMcpLogs() },
                                onRunSelfTest = { viewModel.runMcpSelfTest() },
                                onRunClientAction = { url, token, action, tool, args ->
                                    viewModel.runMcpClientAction(url, token, action, tool, args)
                                },
                                onNotify = { msg -> viewModel.postMessage(msg) }
                            )
                        }

                        composable<RouteAbout> {
                            AboutScreen(
                                documentCount = documents.size,
                                totalPages = documents.sumOf { it.pageCount },
                                totalBytes = documents.sumOf { it.sizeBytes },
                                folderCount = appFolders.size,
                                installedPacksCount = supportPacks.count { it.state == com.example.data.support.PackInstallState.INSTALLED },
                                onOpenOpenSource = {
                                    navController.navigate(RouteOpenSource) { launchSingleTop = true }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<RouteOpenSource> {
                            OpenSourceCreditsScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                            if (showChrome && !useRail) {
                                FloatingIslandBottomBar(
                                    items = navItems,
                                    selectedId = currentTabId,
                                    onSelect = { navigateTopTab(it) },
                                    centerActionIcon = Icons.Rounded.CameraAlt,
                                    centerActionLabel = "Scan",
                                    onCenterAction = {
                                        navController.navigate(RouteToolStudio(PdfToolType.CAMERA_SCAN.name, -1L))
                                    },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    verifiedSignatureReport?.let { report ->
        DigitalSignatureVerificationSheet(
            report = report,
            onDismiss = { verifiedSignatureReport = null }
        )
    }

    smartPickedFile?.let { picked ->
        SmartFileActionSheet(
            picked = picked,
            onDismiss = { smartPickedFile = null },
            onAction = { action ->
                smartPickedFile = null
                when (action) {
                    SmartFileAction.OpenInReader -> {
                        viewModel.importPdf(picked.uri, folderName = "Quick Access") { doc ->
                            navController.navigate(RouteReader(doc.id))
                        }
                    }

                    SmartFileAction.VerifySignature -> {
                        scope.launch {
                            val report = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                val tmpFile = File(context.cacheDir, "verify_${System.currentTimeMillis()}.pdf")
                                try {
                                    context.contentResolver.openInputStream(picked.uri)?.use { input ->
                                        tmpFile.outputStream().use { out -> input.copyTo(out) }
                                    }
                                    if (tmpFile.exists() && tmpFile.length() > 0L) {
                                        PdfSignatureVerifier.verifyPdf(tmpFile)
                                    } else null
                                } catch (_: Exception) {
                                    null
                                } finally {
                                    tmpFile.delete()
                                }
                            }
                            if (report != null && report.hasSignatures) {
                                verifiedSignatureReport = report
                            } else {
                                viewModel.postMessage("No digital signature found in this PDF.")
                            }
                        }
                    }

                    is SmartFileAction.OpenPdfTool -> {
                        if (picked.kind == com.example.ui.screens.SmartFileKind.PDF) {
                            viewModel.importPdf(picked.uri, folderName = "Quick Access") { doc ->
                                navController.navigate(RouteToolStudio(action.tool.name, doc.id))
                            }
                        } else {
                            navController.navigate(RouteToolStudio(action.tool.name, -1L))
                        }
                    }

                    SmartFileAction.ImageToPdfAutoOcr -> {
                        val baseName = picked.displayName.substringBeforeLast('.').ifBlank { "Image_Scan" }
                        viewModel.runImagesToPdfWithAutoOcr(
                            uris = listOf(picked.uri),
                            outputName = baseName,
                            preset = prefs.defaultPagePreset,
                            filterMode = com.example.pdf.ScanFilterMode.MAGIC_CONTRAST,
                            quality = prefs.compressionQuality,
                            autoOcr = true,
                            onCompleted = { doc -> navController.navigate(RouteReader(doc.id)) }
                        )
                    }

                    SmartFileAction.OpenImageToPdfStudio -> {
                        navController.navigate(RouteToolStudio(PdfToolType.IMAGES_TO_PDF.name, -1L))
                    }

                    SmartFileAction.ExtractZipPdfsToVault -> {
                        scope.launch {
                            val importedCount = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                var count = 0
                                val tmpDir = File(context.cacheDir, "zip_pdfs_${System.currentTimeMillis()}").apply { mkdirs() }
                                try {
                                    context.contentResolver.openInputStream(picked.uri)?.use { stream ->
                                        java.util.zip.ZipInputStream(stream).use { zis ->
                                            var entry = zis.nextEntry
                                            while (entry != null && count < 100) {
                                                val safeName = File(entry.name).name
                                                if (!entry.isDirectory && !entry.name.startsWith("__MACOSX/") &&
                                                    safeName.lowercase().endsWith(".pdf")
                                                ) {
                                                    val outFile = viewModel.repository.createVaultFile(safeName.substringBeforeLast('.'))
                                                    outFile.outputStream().use { out -> zis.copyTo(out) }
                                                    if (outFile.length() > 0L) {
                                                        viewModel.repository.registerOutputPdf(outFile, "Unzipped")
                                                        count++
                                                    } else {
                                                        outFile.delete()
                                                    }
                                                }
                                                zis.closeEntry()
                                                entry = zis.nextEntry
                                            }
                                        }
                                    }
                                } finally {
                                    tmpDir.deleteRecursively()
                                }
                                count
                            }
                            viewModel.postMessage(
                                if (importedCount > 0) "Extracted $importedCount PDF(s) to Vault."
                                else "No valid PDFs found inside ZIP."
                            )
                            if (importedCount > 0) navigateTopTab("vault")
                        }
                    }

                    SmartFileAction.ConvertZipImagesToPdf -> {
                        scope.launch {
                            val imgUris = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                val out = mutableListOf<android.net.Uri>()
                                val tmpDir = File(context.cacheDir, "zip_imgs_${System.currentTimeMillis()}").apply { mkdirs() }
                                val exts = setOf("jpg", "jpeg", "png", "webp", "bmp")
                                context.contentResolver.openInputStream(picked.uri)?.use { stream ->
                                    java.util.zip.ZipInputStream(stream).use { zis ->
                                        var entry = zis.nextEntry
                                        var idx = 0
                                        while (entry != null && idx < 60) {
                                            val safeName = File(entry.name).name
                                            val ext = safeName.substringAfterLast('.', "").lowercase()
                                            if (!entry.isDirectory && !entry.name.startsWith("__MACOSX/") && ext in exts) {
                                                val imgFile = File(tmpDir, "z_${idx++}.$ext")
                                                imgFile.outputStream().use { fos -> zis.copyTo(fos) }
                                                if (imgFile.length() > 0L) out += android.net.Uri.fromFile(imgFile)
                                            }
                                            zis.closeEntry()
                                            entry = zis.nextEntry
                                        }
                                    }
                                }
                                out
                            }
                            if (imgUris.isNotEmpty()) {
                                val baseName = picked.displayName.substringBeforeLast('.').ifBlank { "ZIP_Images" }
                                viewModel.runImagesToPdfWithAutoOcr(
                                    uris = imgUris,
                                    outputName = baseName,
                                    preset = prefs.defaultPagePreset,
                                    filterMode = com.example.pdf.ScanFilterMode.MAGIC_CONTRAST,
                                    quality = prefs.compressionQuality,
                                    autoOcr = true,
                                    onCompleted = { doc -> navController.navigate(RouteReader(doc.id)) }
                                )
                            } else {
                                viewModel.postMessage("No images found inside ZIP.")
                            }
                        }
                    }

                    SmartFileAction.OpenAllTools -> navigateTopTab("tools")
                }
            }
        )
    }
}
