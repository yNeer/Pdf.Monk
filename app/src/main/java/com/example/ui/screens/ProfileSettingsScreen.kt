package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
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
import com.example.data.local.PagePreset
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreset
import com.example.data.local.UserPresetCategory
import com.example.data.local.UserProfileData
import com.example.data.local.UserProfileStore
import com.example.data.support.PackInstallState
import com.example.data.support.SupportPackItem
import com.example.pdf.ReaderColorMode
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkPillChip
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.formatBytes
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.MonkOrangeVibrant
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Apple-style quiet-luxury Profile, Presets & Settings screen.
 * Replaces the standalone One-Click Support Packs page while keeping OCR/asset packs
 * neatly accessible under "Offline Assets".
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
    onSetReaderColorMode: (ReaderColorMode) -> Unit,
    onSetPagePreset: (PagePreset) -> Unit,
    onSetCompressionQuality: (Int) -> Unit,
    onSetBiometricUnlock: (Boolean) -> Unit,
    onSetStylusOnlyInk: (Boolean) -> Unit,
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

    var profile by remember { mutableStateOf(UserProfileData()) }
    var editProfileOpen by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<UserPreset?>(null) }
    var presetSheetOpen by remember { mutableStateOf(false) }
    var showOfflineAssets by remember { mutableStateOf(false) }
    var qualitySlider by remember(prefs.compressionQuality) {
        mutableFloatStateOf(prefs.compressionQuality.toFloat())
    }

    LaunchedEffect(Unit) {
        profile = profileStore.load()
    }

    val installedCount = packs.count { it.state == PackInstallState.INSTALLED }
    val installedPackBytes = packs.sumOf { it.installedSizeBytes }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Profile Hero Card
            item {
                GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(MonkOrangeVibrant, MonkOrangePrimary)
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (profile.displayName.isBlank()) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            } else {
                                Text(
                                    text = profile.initials,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = profile.displayName.ifBlank { "Your Offline Profile" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = listOf(profile.organization, profile.city, profile.email)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            Text(
                                text = subtitle.ifBlank { "Add name, organization & city for quick presets" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            MonkTagBadge(
                                text = "$documentCount PDFs · ${formatBytes(totalBytes)} on device",
                                accent = SuccessEmerald
                            )
                        }

                        MonkGlassButton(
                            onClick = { editProfileOpen = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("profile_edit_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // 2. Reusable User Presets Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MY PRESETS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                editingPreset = null
                                presetSheetOpen = true
                            },
                            modifier = Modifier.testTag("profile_add_preset_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Preset", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        if (profile.presets.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Badge,
                                    contentDescription = null,
                                    tint = MonkOrangePrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "Save reusable text presets",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Store your name, office header, watermark text, or address locally to copy anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                MonkPrimaryButton(
                                    onClick = {
                                        editingPreset = null
                                        presetSheetOpen = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Create First Preset")
                                }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                profile.presets.forEachIndexed { idx, preset ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                editingPreset = preset
                                                presetSheetOpen = true
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = preset.label,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                MonkTagBadge(
                                                    text = preset.category.label.uppercase(),
                                                    accent = InfoCobalt
                                                )
                                            }
                                            Text(
                                                text = preset.value,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(preset.value))
                                                onNotify("Copied \"${preset.label}\"")
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy preset",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val updated = profile.copy(
                                                    presets = profile.presets.filterNot { it.id == preset.id }
                                                )
                                                profile = updated
                                                scope.launch { profileStore.save(updated) }
                                                onNotify("Deleted preset \"${preset.label}\"")
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete preset",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (idx < profile.presets.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 0.6.dp,
                                            color = glass.glassBorder
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Appearance & Defaults (Grouped Apple Settings Style)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "APPEARANCE & DEFAULTS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SettingsHeaderRow(Icons.Rounded.Palette, "App Theme")
                                val themeModes = ThemeMode.entries
                                MonkSegmentedSwitch(
                                    options = themeModes.map { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                                    selectedIndex = themeModes.indexOf(prefs.themeMode).coerceAtLeast(0),
                                    onSelect = { onSetThemeMode(themeModes[it]) }
                                )
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = glass.glassBorder)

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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Default PDF Compression Quality",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${qualitySlider.roundToInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MonkOrangePrimary
                                    )
                                }
                                Slider(
                                    value = qualitySlider,
                                    onValueChange = { qualitySlider = it },
                                    onValueChangeFinished = { onSetCompressionQuality(qualitySlider.roundToInt()) },
                                    valueRange = 20f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MonkOrangePrimary,
                                        activeTrackColor = MonkOrangePrimary
                                    )
                                )
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = glass.glassBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = MonkOrangePrimary, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text("Biometric Vault Unlock", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("Use fingerprint / face for locked folders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Switch(
                                    checked = prefs.biometricUnlockEnabled,
                                    onCheckedChange = onSetBiometricUnlock
                                )
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = glass.glassBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = InfoCobalt, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text("Stylus-Only Ink", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("Reject finger touches while drawing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Switch(
                                    checked = prefs.stylusOnlyInk,
                                    onCheckedChange = onSetStylusOnlyInk
                                )
                            }
                        }
                    }
                }
            }

            // 4. Compact Offline Assets (replaces standalone One-Click Support Packs page)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "OFFLINE ASSETS & OCR DATA",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showOfflineAssets = !showOfflineAssets }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(22.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("OCR Data, Fonts & Templates", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "$installedCount/${packs.size} installed · ${formatBytes(installedPackBytes)} cached offline",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (showOfflineAssets) "Hide" else "Manage",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MonkOrangePrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (showOfflineAssets) {
                                HorizontalDivider(thickness = 0.6.dp, color = glass.glassBorder)
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MonkGlassButton(
                                        onClick = onDownloadAllPacks,
                                        enabled = !isDownloadingAll,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (isDownloadingAll) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Downloading...")
                                        } else {
                                            Icon(MonkUiIcons.ScrollDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Install All Offline Assets")
                                        }
                                    }
                                    packs.forEach { pack ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pack.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(pack.statusNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            when (pack.state) {
                                                PackInstallState.INSTALLED -> IconButton(onClick = { onRemovePack(pack.id) }) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Installed (tap to remove)", tint = SuccessEmerald, modifier = Modifier.size(20.dp))
                                                }
                                                PackInstallState.DOWNLOADING -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                                else -> TextButton(onClick = { onInstallPack(pack.id) }) { Text("Get") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Security, Connections & About
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MORE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsLinkRow(
                                icon = Icons.Rounded.Verified,
                                tint = SuccessEmerald,
                                title = "Verify Digital Signature",
                                subtitle = "Check e-Mitra, Jan Aadhaar & CCA India PDFs offline",
                                onClick = onOpenVerifySignature
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.6.dp, color = glass.glassBorder)
                            SettingsLinkRow(
                                icon = MonkUiIcons.BridgeLink,
                                tint = InfoCobalt,
                                title = "MCP Connector",
                                subtitle = "Connect local AI tools over LAN",
                                onClick = onOpenMcpConnector
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.6.dp, color = glass.glassBorder)
                            SettingsLinkRow(
                                icon = Icons.Rounded.Info,
                                tint = MonkOrangePrimary,
                                title = "About PDF Monk",
                                subtitle = "100% offline · Rust core · Version & links",
                                onClick = onOpenAbout
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.6.dp, color = glass.glassBorder)
                            SettingsLinkRow(
                                icon = Icons.Rounded.Memory,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                title = "Open-Source Credits",
                                subtitle = "Licenses & tools powering PDF Monk",
                                onClick = onOpenOpenSource
                            )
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
private fun SettingsHeaderRow(icon: ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MonkOrangePrimary, modifier = Modifier.size(18.dp))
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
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
                onClick = {
                    onSave(
                        initial.copy(
                            displayName = name,
                            organization = org,
                            city = city,
                            email = email
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Profile")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditPresetSheet(
    initial: UserPreset?,
    onSave: (UserPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember { mutableStateOf(initial?.label.orEmpty()) }
    var value by remember { mutableStateOf(initial?.value.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: UserPresetCategory.CUSTOM) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "New Preset" else "Edit Preset",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UserPresetCategory.entries.forEach { cat ->
                    MonkPillChip(
                        label = cat.label,
                        selected = category == cat,
                        onClick = { category = cat }
                    )
                }
            }
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Preset Name (e.g. Office Header)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text("Preset Text") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            MonkPrimaryButton(
                onClick = {
                    onSave(
                        UserPreset(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            label = label.trim(),
                            value = value.trim(),
                            category = category
                        )
                    )
                },
                enabled = label.isNotBlank() && value.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (initial == null) "Add Preset" else "Update Preset")
            }
        }
    }
}
