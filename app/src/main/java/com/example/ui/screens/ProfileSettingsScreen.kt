package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.PagePreset
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreset
import com.example.data.local.UserPresetCategory
import com.example.data.local.UserPresetScope
import com.example.data.local.UserProfileData
import com.example.data.local.UserProfileStore
import com.example.data.storage.MonkExternalStorageManager
import com.example.data.support.PackInstallState
import com.example.data.support.SupportPackItem
import com.example.pdf.ReaderColorMode
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkGroupedActionCard
import com.example.ui.components.MonkGroupedActionItem
import com.example.ui.components.MonkPillChip
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkProgressBar
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.formatBytes
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.MonkOrangeVibrant
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemeSkin
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

private enum class SettingsSubPage {
    MAIN,
    PRESETS,
    PREFERENCES,
    OFFLINE_ASSETS
}

/**
 * Multi-page Apple Settings-style Profile, Presets & Preferences hub.
 * Splits dense settings into calm, focused pages:
 *  - MAIN: Profile card + navigation rows
 *  - PRESETS: Dedicated reusable presets manager with category filters
 *  - PREFERENCES: Theme, reader mode, default page size, compression, security toggles
 *  - OFFLINE_ASSETS: OCR data, Unicode fonts, templates & license bundle
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    prefs: UserPreferences,
    packs: List<SupportPackItem>,
    isDownloadingAll: Boolean,
    documentCount: Int,
    totalBytes: Long,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetThemeSkin: (ThemeSkin) -> Unit = {},
    onSetReaderColorMode: (ReaderColorMode) -> Unit,
    onSetPagePreset: (PagePreset) -> Unit,
    onSetCompressionQuality: (Int) -> Unit,
    onSetBiometricUnlock: (Boolean) -> Unit,
    onSetStylusOnlyInk: (Boolean) -> Unit,
    onSetIncludeBrandFooter: (Boolean) -> Unit = {},
    onDownloadAllPacks: () -> Unit,
    onInstallPack: (String) -> Unit,
    onRemovePack: (String) -> Unit,
    onOpenVerifySignature: () -> Unit,
    onOpenMcpConnector: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenOpenSource: () -> Unit,
    onNotify: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val glass = LocalMonkGlass.current
    val clipboard = LocalClipboardManager.current
    val profileStore = remember(context) {
        UserProfileStore(File(context.filesDir, "pdf_monk_profile.json"))
    }

    var currentPage by remember { mutableStateOf(SettingsSubPage.MAIN) }
    var profile by remember { mutableStateOf(UserProfileData()) }
    var editProfileOpen by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<UserPreset?>(null) }
    var presetSheetOpen by remember { mutableStateOf(false) }
    var selectedPresetCategory by remember { mutableStateOf<UserPresetCategory?>(null) }
    var selectedPresetScope by remember { mutableStateOf<UserPresetScope?>(null) }
    var qualitySlider by remember(prefs.compressionQuality) {
        mutableFloatStateOf(prefs.compressionQuality.toFloat())
    }

    BackHandler(enabled = currentPage != SettingsSubPage.MAIN) {
        currentPage = SettingsSubPage.MAIN
    }

    LaunchedEffect(Unit) {
        profile = profileStore.load()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var folderStatus by remember { mutableStateOf(MonkExternalStorageManager.inspectStatus(context)) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                folderStatus = MonkExternalStorageManager.ensureFolders(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val installedCount = packs.count { it.state == PackInstallState.INSTALLED }
    val installedPackBytes = packs.sumOf { it.installedSizeBytes }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                val forward = targetState != SettingsSubPage.MAIN
                if (forward) {
                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 10 } + fadeOut(tween(160)))
                } else {
                    (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 8 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(160)))
                }
            },
            label = "settings_subpage"
        ) { page ->
            val listPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 112.dp
            )
            when (page) {
                SettingsSubPage.MAIN -> LazyColumn(
                    modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
                    contentPadding = listPadding,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        // Clean Apple / One UI Profile Header Card
                        val name = profile.displayName.ifBlank { "Offline Profile" }
                        val initials = name.split(" ")
                            .filter { it.isNotBlank() }
                            .take(2)
                            .joinToString("") { it.first().uppercase() }
                            .ifBlank { "PM" }
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initials,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$documentCount PDFs · ${formatBytes(totalBytes)} · Local",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = { editProfileOpen = true },
                                    modifier = Modifier.testTag("profile_edit_button")
                                ) {
                                    Text(
                                        "Edit",
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SettingsSectionLabel("WORKSPACE")
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val modeLabel = prefs.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }
                                SettingsLinkRow(
                                    icon = Icons.Rounded.Palette,
                                    tint = MaterialTheme.colorScheme.primary,
                                    title = "Settings",
                                    subtitle = "${prefs.themeSkin.label} · $modeLabel · OCR & defaults",
                                    onClick = { currentPage = SettingsSubPage.PREFERENCES }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                                SettingsLinkRow(
                                    icon = Icons.Rounded.Badge,
                                    tint = MaterialTheme.colorScheme.primary,
                                    title = "Presets",
                                    subtitle = "${profile.presets.size} saved · Signatures, headers & watermarks",
                                    onClick = { currentPage = SettingsSubPage.PRESETS }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                                SettingsLinkRow(
                                    icon = Icons.Rounded.Download,
                                    tint = MaterialTheme.colorScheme.primary,
                                    title = "Offline Assets",
                                    subtitle = "$installedCount/${packs.size} ready · Fonts & templates",
                                    onClick = { currentPage = SettingsSubPage.OFFLINE_ASSETS }
                                )
                            }
                        }
                    }

                    item {
                        SettingsSectionLabel("STORAGE")
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Folder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "PDF MONK Folders",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = folderStatus.rootPath,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = if (folderStatus.hasAccess) "${folderStatus.folders.count { it.exists }}/${folderStatus.folders.size} ready" else "Needs access",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (folderStatus.hasAccess) SuccessEmerald else WarningAmber
                                    )
                                }

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    folderStatus.folders.forEachIndexed { idx, folder ->
                                        val folderIcon = when (folder.name) {
                                            MonkExternalStorageManager.FOLDER_IMPORTANT -> Icons.Rounded.Star
                                            MonkExternalStorageManager.FOLDER_RECENT_30_DAYS -> Icons.Rounded.Schedule
                                            MonkExternalStorageManager.FOLDER_TRASH -> Icons.Rounded.DeleteOutline
                                            else -> Icons.Rounded.Folder
                                        }
                                        val rowNote = when (folder.name) {
                                            MonkExternalStorageManager.FOLDER_TRASH -> "Auto-deletes after 10 days"
                                            MonkExternalStorageManager.FOLDER_RECENT_30_DAYS -> "Moves to TRASH after 30 days"
                                            else -> null
                                        }
                                        if (idx > 0) {
                                            HorizontalDivider(
                                                thickness = 0.5.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                folderIcon,
                                                contentDescription = null,
                                                tint = if (folder.exists) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "/${folder.name}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (rowNote != null) {
                                                    Text(
                                                        text = rowNote,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (folder.exists) "${folder.fileCount} PDF" else "Pending",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (folder.exists) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                MonkPrimaryButton(
                                    onClick = {
                                        if (folderStatus.hasAccess) {
                                            folderStatus = MonkExternalStorageManager.ensureFolders(context)
                                            val readyCount = folderStatus.folders.count { it.exists }
                                            onNotify(
                                                folderStatus.error
                                                    ?: "Created $readyCount/${folderStatus.folders.size} folders in /storage/emulated/0/PDF MONK"
                                            )
                                        } else {
                                            val opened = runCatching {
                                                context.startActivity(MonkExternalStorageManager.buildManageAllFilesIntent(context))
                                            }.isSuccess
                                            if (!opened) {
                                                runCatching {
                                                    context.startActivity(MonkExternalStorageManager.buildFallbackManageAllFilesIntent())
                                                }
                                            }
                                            onNotify("Enable storage permission to create PDF MONK folders")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Rounded.CreateNewFolder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (folderStatus.hasAccess) "Refresh Folders" else "Grant Storage Access",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SettingsSectionLabel("TOOLS & INFO")
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                SettingsLinkRow(
                                    icon = Icons.Rounded.Verified,
                                    tint = MaterialTheme.colorScheme.primary,
                                    title = "Verify Digital Signature",
                                    subtitle = "e-Mitra, Jan Aadhaar, RajKaj & CCA India PDFs",
                                    onClick = onOpenVerifySignature
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                                SettingsLinkRow(
                                    icon = MonkUiIcons.BridgeLink,
                                    tint = MaterialTheme.colorScheme.primary,
                                    title = "MCP Connector",
                                    subtitle = "Connect local AI tools over LAN",
                                    onClick = onOpenMcpConnector
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                                SettingsLinkRow(
                                    icon = Icons.Rounded.Info,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    title = "About PDF Monk",
                                    subtitle = "100% offline · Version & links",
                                    onClick = onOpenAbout
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                                SettingsLinkRow(
                                    icon = Icons.Rounded.Memory,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    title = "Open-Source Credits",
                                    subtitle = "Licenses & libraries powering PDF Monk",
                                    onClick = onOpenOpenSource
                                )
                            }
                        }
                    }
                }

                SettingsSubPage.PRESETS -> {
                    val scoped = if (selectedPresetScope == null) profile.presets
                    else profile.presets.filter { it.scope == selectedPresetScope }
                    val filtered = if (selectedPresetCategory == null) scoped
                    else scoped.filter { it.category == selectedPresetCategory }
                    val grouped = filtered.groupBy { preset ->
                        val cleanOwner = preset.ownerName.trim()
                        if (cleanOwner.isNotEmpty()) "${preset.scope.label} + $cleanOwner"
                        else preset.scope.label
                    }
                    val scopeOptions = listOf("All", "Personal", "Organization")
                    val scopeIndex = when (selectedPresetScope) {
                        null -> 0
                        UserPresetScope.PERSONAL -> 1
                        UserPresetScope.ORGANIZATION -> 2
                    }

                    LazyColumn(
                        modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
                        contentPadding = listPadding,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            SettingsSubPageHeader(
                                title = "My Presets",
                                subtitle = "Multiple signatures, headers, footers & watermarks organized by Personal or Organization.",
                                onBack = { currentPage = SettingsSubPage.MAIN }
                            )
                        }
                        item {
                            MonkSegmentedSwitch(
                                options = scopeOptions,
                                selectedIndex = scopeIndex,
                                onSelect = { idx ->
                                    selectedPresetScope = when (idx) {
                                        1 -> UserPresetScope.PERSONAL
                                        2 -> UserPresetScope.ORGANIZATION
                                        else -> null
                                    }
                                }
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MonkPillChip(
                                    label = "All (${scoped.size})",
                                    selected = selectedPresetCategory == null,
                                    onClick = { selectedPresetCategory = null }
                                )
                                UserPresetCategory.entries.forEach { cat ->
                                    val count = scoped.count { it.category == cat }
                                    MonkPillChip(
                                        label = if (count > 0) "${cat.label} ($count)" else cat.label,
                                        selected = selectedPresetCategory == cat,
                                        onClick = { selectedPresetCategory = cat }
                                    )
                                }
                            }
                        }
                        item {
                            MonkPrimaryButton(
                                onClick = {
                                    editingPreset = null
                                    presetSheetOpen = true
                                },
                                modifier = Modifier.fillMaxWidth().testTag("profile_add_preset_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add New Preset")
                            }
                        }
                        if (grouped.isEmpty()) {
                            item {
                                GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                                        Text("No presets yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Save multiple signatures, headers, footers, or watermarks under Personal + Name or Organization + Name.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            grouped.entries.forEach { (groupHeader, groupItems) ->
                                item(key = "preset_group_$groupHeader") {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SettingsSectionLabel("${groupHeader.uppercase()} (${groupItems.size})")
                                        GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                groupItems.forEachIndexed { idx, preset ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                editingPreset = preset
                                                                presetSheetOpen = true
                                                            }
                                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                Text(preset.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                                MonkTagBadge(
                                                                    text = preset.category.label.uppercase(),
                                                                    accent = if (preset.scope == UserPresetScope.ORGANIZATION) InfoCobalt else MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                            Text(preset.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                        }
                                                        IconButton(onClick = {
                                                            clipboard.setText(AnnotatedString(preset.value))
                                                            onNotify("Copied \"${preset.label}\"")
                                                        }) {
                                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy preset", modifier = Modifier.size(18.dp))
                                                        }
                                                        IconButton(onClick = {
                                                            val updated = profile.copy(presets = profile.presets.filterNot { it.id == preset.id })
                                                            profile = updated
                                                            scope.launch { profileStore.save(updated) }
                                                            onNotify("Deleted preset \"${preset.label}\"")
                                                        }) {
                                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete preset", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                    if (idx < groupItems.lastIndex) {
                                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.6.dp, color = glass.glassBorder)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSubPage.PREFERENCES -> LazyColumn(
                    modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
                    contentPadding = listPadding,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        SettingsSubPageHeader(
                            title = "Settings",
                            subtitle = "Theme, scanner defaults, OCR languages, watermark & privacy.",
                            onBack = { currentPage = SettingsSubPage.MAIN }
                        )
                    }
                    item {
                        SettingsSectionLabel("APPEARANCE")
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SettingsHeaderRow(Icons.Rounded.Palette, "App Theme")
                                    val themeModes = ThemeMode.entries
                                    MonkSegmentedSwitch(
                                        options = themeModes.map { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                                        selectedIndex = themeModes.indexOf(prefs.themeMode).coerceAtLeast(0),
                                        onSelect = { onSetThemeMode(themeModes[it]) }
                                    )
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SettingsHeaderRow(Icons.Rounded.AutoAwesome, "Theme Skin")
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ThemeSkin.entries.forEach { skin ->
                                            val isSelected = prefs.themeSkin == skin
                                            val swatchColor = when (skin) {
                                                ThemeSkin.CALM_SAFFRON -> Color(0xFFFF5E14)
                                                ThemeSkin.ONE_UI -> Color(0xFF0381FE)
                                                ThemeSkin.IOS_HIG -> Color(0xFF007AFF)
                                                ThemeSkin.MATERIAL_3E -> Color(0xFF6750A4)
                                            }
                                            val previewBg = when (skin) {
                                                ThemeSkin.CALM_SAFFRON -> if (glass.isDark) Color(0xFF19130F) else Color(0xFFFCFAF8)
                                                ThemeSkin.ONE_UI -> if (glass.isDark) Color(0xFF171717) else Color(0xFFF6F6F6)
                                                ThemeSkin.IOS_HIG -> if (glass.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
                                                ThemeSkin.MATERIAL_3E -> if (glass.isDark) Color(0xFF1D1B20) else Color(0xFFFEF7FF)
                                            }
                                            val corner = when (skin) {
                                                ThemeSkin.CALM_SAFFRON -> 14.dp
                                                ThemeSkin.ONE_UI -> 18.dp
                                                ThemeSkin.IOS_HIG -> 10.dp
                                                ThemeSkin.MATERIAL_3E -> 16.dp
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(corner))
                                                    .background(
                                                        if (isSelected) swatchColor.copy(alpha = if (glass.isDark) 0.18f else 0.10f)
                                                        else previewBg
                                                    )
                                                    .border(
                                                        width = if (isSelected) 1.5.dp else 0.5.dp,
                                                        color = if (isSelected) swatchColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                                        shape = RoundedCornerShape(corner)
                                                    )
                                                    .clickable { onSetThemeSkin(skin) }
                                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(swatchColor),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = skin.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) swatchColor else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SettingsSectionLabel("SCAN & PDF DEFAULTS")
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SettingsHeaderRow(Icons.Rounded.Style, "Default Reader Mode")
                                    val modes = ReaderColorMode.entries
                                    MonkSegmentedSwitch(
                                        options = listOf("Light", "Sepia", "Dark"),
                                        selectedIndex = modes.indexOf(prefs.readerColorMode).coerceAtLeast(0),
                                        onSelect = { onSetReaderColorMode(modes[it]) }
                                    )
                                }
                                HorizontalDivider(thickness = 0.6.dp, color = glass.glassBorder)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SettingsHeaderRow(Icons.Rounded.Layers, "Default Scan / Export Page Size")
                                    val presets = PagePreset.entries
                                    MonkSegmentedSwitch(
                                        options = listOf("A4", "Letter", "Fit"),
                                        selectedIndex = presets.indexOf(prefs.defaultPagePreset).coerceAtLeast(0),
                                        onSelect = { onSetPagePreset(presets[it]) }
                                    )
                                }
                                HorizontalDivider(thickness = 0.6.dp, color = glass.glassBorder)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Default PDF Compression Quality", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("${qualitySlider.roundToInt()}%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Slider(
                                        value = qualitySlider,
                                        onValueChange = { qualitySlider = it },
                                        onValueChangeFinished = { onSetCompressionQuality(qualitySlider.roundToInt()) },
                                        valueRange = 20f..100f,
                                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    }
                    item {
                        SettingsSectionLabel("PRIVACY & INPUT")
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Column {
                                            Text("Biometric Vault Unlock", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text("Use fingerprint / face for locked folders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Switch(checked = prefs.biometricUnlockEnabled, onCheckedChange = onSetBiometricUnlock)
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Column {
                                            Text("Stylus-Only Ink", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text("Reject finger touches while drawing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Switch(checked = prefs.stylusOnlyInk, onCheckedChange = onSetStylusOnlyInk)
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Column {
                                            Text("PDF Monk Footer Watermark", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text("Clickable Play Store & GitHub strip below the last page. Opt out anytime.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Switch(checked = prefs.includeBrandFooter, onCheckedChange = onSetIncludeBrandFooter)
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            com.example.security.FolderSanctuaryHelper.requireDeviceAuth(
                                                context = context,
                                                title = "Confirm Clean Cache",
                                                subtitle = "Verify biometric or phone PIN to clear temporary app cache",
                                                onSuccess = {
                                                    scope.launch {
                                                        val cleared = runCatching {
                                                            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                                            true
                                                        }.getOrDefault(false)
                                                        onNotify(
                                                            if (cleared) "Temporary cache cleared. Saved & IMPORTANT PDFs untouched."
                                                            else "Could not clear cache."
                                                        )
                                                    }
                                                },
                                                onError = { msg -> onNotify(msg) }
                                            )
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                        Column {
                                            Text("Clean Temporary Cache", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text("Requires phone biometric or PIN · Keeps all PDFs safe", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item {
                        val ocrPacks = packs.filter { it.id.startsWith("tesseract_ocr_") }
                        val ocrInstalled = ocrPacks.count { it.state == PackInstallState.INSTALLED }
                        SettingsSectionLabel("OCR LANGUAGES ($ocrInstalled/${ocrPacks.size} INSTALLED)")
                        GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                ocrPacks.forEachIndexed { idx, pack ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(pack.title.removePrefix("OCR Language: "), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                            Text(pack.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        when (pack.state) {
                                            PackInstallState.INSTALLED -> IconButton(onClick = { onRemovePack(pack.id) }) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Remove language", tint = SuccessEmerald, modifier = Modifier.size(22.dp))
                                            }
                                            PackInstallState.DOWNLOADING -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                            else -> TextButton(onClick = { onInstallPack(pack.id) }) {
                                                Text("Download", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                    if (idx < ocrPacks.lastIndex) {
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.6.dp, color = glass.glassBorder)
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSubPage.OFFLINE_ASSETS -> {
                    val assetPacks = packs.filterNot { it.id.startsWith("tesseract_ocr_") }
                    val assetInstalled = assetPacks.count { it.state == PackInstallState.INSTALLED }
                    val assetBytes = assetPacks.sumOf { it.installedSizeBytes }
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
                        contentPadding = listPadding,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    item {
                        SettingsSubPageHeader(
                            title = "Offline Assets",
                            subtitle = "$assetInstalled/${assetPacks.size} bundles ready · ${formatBytes(assetBytes)} used (OCR languages are in Settings)",
                            onBack = { currentPage = SettingsSubPage.MAIN }
                        )
                    }
                    item {
                        GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                MonkProgressBar(progress = if (assetPacks.isEmpty()) 0f else assetInstalled.toFloat() / assetPacks.size.toFloat())
                                MonkPrimaryButton(
                                    onClick = onDownloadAllPacks,
                                    enabled = !isDownloadingAll,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isDownloadingAll) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Installing Assets...")
                                    } else {
                                        Icon(MonkUiIcons.ScrollDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Install All Offline Assets")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                assetPacks.forEachIndexed { idx, pack ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(pack.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                            Text(pack.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(pack.statusNote, style = MaterialTheme.typography.labelSmall, color = SuccessEmerald)
                                        }
                                        when (pack.state) {
                                            PackInstallState.INSTALLED -> IconButton(onClick = { onRemovePack(pack.id) }) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Remove pack", tint = SuccessEmerald, modifier = Modifier.size(22.dp))
                                            }
                                            PackInstallState.DOWNLOADING -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                            else -> TextButton(onClick = { onInstallPack(pack.id) }) { Text("Get", fontWeight = FontWeight.Bold) }
                                        }
                                    }
                                    if (idx < assetPacks.lastIndex) {
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.6.dp, color = glass.glassBorder)
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }

    if (editProfileOpen) {
        EditProfileSheet(
            initial = profile,
            onSave = { updated ->
                profile = updated
                scope.launch { profileStore.save(updated) }
                editProfileOpen = false
                onNotify("Profile saved offline")
            },
            onDismiss = { editProfileOpen = false }
        )
    }

    if (presetSheetOpen) {
        EditPresetSheet(
            initial = editingPreset,
            defaultPersonalName = profile.displayName,
            defaultOrgName = profile.organization,
            onSave = { saved ->
                val list = profile.presets.toMutableList()
                val idx = list.indexOfFirst { it.id == saved.id }
                if (idx >= 0) list[idx] = saved else list.add(0, saved)
                val updated = profile.copy(presets = list)
                profile = updated
                scope.launch { profileStore.save(updated) }
                presetSheetOpen = false
                onNotify("Saved preset \"${saved.label}\"")
            },
            onDismiss = { presetSheetOpen = false }
        )
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsSubPageHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MonkSquircleIconButton(
            onClick = onBack,
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back"
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsHeaderRow(icon: ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    initial: UserProfileData,
    onSave: (UserProfileData) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initial.displayName) }
    var org by remember { mutableStateOf(initial.organization) }
    var city by remember { mutableStateOf(initial.city) }
    var email by remember { mutableStateOf(initial.email) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Edit Offline Profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Stored only on this device. Never uploaded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = org, onValueChange = { org = it }, label = { Text("Organization / Office") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City / State") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            MonkPrimaryButton(
                onClick = { onSave(initial.copy(displayName = name, organization = org, city = city, email = email)) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save Profile") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditPresetSheet(
    initial: UserPreset?,
    defaultPersonalName: String,
    defaultOrgName: String,
    onSave: (UserPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember(initial?.id) { mutableStateOf(initial?.label.orEmpty()) }
    var value by remember(initial?.id) { mutableStateOf(initial?.value.orEmpty()) }
    var category by remember(initial?.id) { mutableStateOf(initial?.category ?: UserPresetCategory.CUSTOM) }
    var scope by remember(initial?.id) { mutableStateOf(initial?.scope ?: UserPresetScope.PERSONAL) }
    var ownerName by remember(initial?.id) {
        mutableStateOf(
            initial?.ownerName.orEmpty().ifBlank {
                if (scope == UserPresetScope.ORGANIZATION) defaultOrgName else defaultPersonalName
            }
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (initial == null) "New Preset" else "Edit Preset", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            MonkSegmentedSwitch(
                options = listOf("Personal", "Organization"),
                selectedIndex = if (scope == UserPresetScope.ORGANIZATION) 1 else 0,
                onSelect = { idx ->
                    val nextScope = if (idx == 1) UserPresetScope.ORGANIZATION else UserPresetScope.PERSONAL
                    if (nextScope != scope) {
                        val prevDefault = if (scope == UserPresetScope.ORGANIZATION) defaultOrgName else defaultPersonalName
                        scope = nextScope
                        if (ownerName.isBlank() || ownerName == prevDefault) {
                            ownerName = if (nextScope == UserPresetScope.ORGANIZATION) defaultOrgName else defaultPersonalName
                        }
                    }
                }
            )
            OutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                label = {
                    Text(
                        if (scope == UserPresetScope.ORGANIZATION) "Organization Name"
                        else "Personal Name"
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UserPresetCategory.entries.forEach { cat ->
                    MonkPillChip(label = cat.label, selected = category == cat, onClick = { category = cat })
                }
            }
            OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Preset Name (e.g. Office Header)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Preset Text") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
            MonkPrimaryButton(
                onClick = {
                    onSave(
                        UserPreset(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            label = label.trim(),
                            value = value.trim(),
                            category = category,
                            scope = scope,
                            ownerName = ownerName.trim()
                        )
                    )
                },
                enabled = label.isNotBlank() && value.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (initial == null) "Add Preset" else "Update Preset") }
        }
    }
}
