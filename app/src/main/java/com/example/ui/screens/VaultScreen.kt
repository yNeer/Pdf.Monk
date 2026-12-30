package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestorePage
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.VaultEntity
import com.example.pdf.DoodleStroke
import com.example.pdf.MonkRole
import com.example.pdf.PdfToolType
import com.example.security.FolderSanctuaryHelper
import com.example.ui.BatchFolderAction
import com.example.ui.BatchWorkflowProgress
import com.example.ui.MainViewModel
import com.example.ui.components.CreateAppFolderDialog
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkDocRowSkeleton
import com.example.ui.components.MonkEmptyStateCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkGroupedActionCard
import com.example.ui.components.MonkGroupedActionItem
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkOneLineStat
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkProgressBar
import com.example.ui.components.MonkQuickActionTile
import com.example.ui.components.MonkSearchPill
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.components.SaveToAppFolderDialog
import com.example.ui.components.formatBytes
import com.example.ui.components.formatShortDate
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultScreen(
    viewModel: MainViewModel,
    documents: List<VaultEntity>,
    folders: List<String>,
    initialSelectedFolder: String? = null,
    onConsumeInitialFolder: () -> Unit = {},
    onOpenReader: (Long) -> Unit,
    onImportPdfToFolder: (String) -> Unit,
    onShare: (VaultEntity) -> Unit,
    onSaveToDownloads: (VaultEntity) -> Unit,
    onOpenToolWithDoc: (PdfToolType, Long) -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val unlockedFolders by viewModel.unlockedFolders.collectAsStateWithLifecycle()
    val batchProgress by viewModel.batchProgress.collectAsStateWithLifecycle()
    val documentsLoaded by viewModel.documentsLoaded.collectAsStateWithLifecycle()
    val ocrProcessingDocIds by viewModel.ocrProcessingDocIds.collectAsStateWithLifecycle()

    var search by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }
    var filterTag by remember { mutableStateOf("All") }
    var vaultViewMode by remember { mutableIntStateOf(0) } // 0 = Bento Cards, 1 = Compact Finder Rows
    var twoPaneSelectedDocId by remember { mutableStateOf<Long?>(null) }

    var renameTarget by remember { mutableStateOf<VaultEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var folderAssignTarget by remember { mutableStateOf<VaultEntity?>(null) }
    var pickFolderForImport by remember { mutableStateOf(false) }
    var createFolderOpen by remember { mutableStateOf(false) }

    // Biometric Sanctuary dialogs
    var setupPinForFolder by remember { mutableStateOf<String?>(null) }
    var pinUnlockTargetFolder by remember { mutableStateOf<String?>(null) }

    // Batch Workflow & Encrypted Archive dialogs
    var batchDialogFolder by remember { mutableStateOf<String?>(null) }
    var archiveDialogMode by remember { mutableStateOf<Boolean?>(null) } // true=export, false=import
    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingImportPassphrase by remember { mutableStateOf<String?>(null) }

    val exportArchiveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        val pwd = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri != null && !pwd.isNullOrBlank()) {
            viewModel.exportMonkVaultArchive(uri, pwd)
        }
    }

    val importArchiveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val pwd = pendingImportPassphrase
        pendingImportPassphrase = null
        if (uri != null && !pwd.isNullOrBlank()) {
            viewModel.importMonkVaultArchive(uri, pwd)
        }
    }

    val exportPlainZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) viewModel.exportPlainZipBackup(uri)
    }

    val importPlainZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) viewModel.importPlainZipBackup(uri)
    }

    var ftsMatchedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    LaunchedEffect(search, documents.size) {
        ftsMatchedIds = if (search.trim().length >= 2) {
            viewModel.searchVaultWithFullText(search)
        } else {
            emptySet()
        }
    }

    fun isFolderProtected(folder: String): Boolean =
        prefs.protectedFolders.any { it.equals(folder, ignoreCase = true) }

    fun isFolderUnlocked(folder: String): Boolean =
        !isFolderProtected(folder) || unlockedFolders.any { it.equals(folder, ignoreCase = true) }

    fun requestUnlockFolder(folder: String) {
        if (prefs.biometricUnlockEnabled && FolderSanctuaryHelper.canUseBiometric(context)) {
            FolderSanctuaryHelper.launchBiometricUnlock(
                context = context,
                title = "Unlock \"$folder\"",
                subtitle = "Verify fingerprint or device biometric to open this Sanctuary folder",
                onSuccess = {
                    viewModel.markFolderUnlocked(folder)
                    selectedFolder = folder
                },
                onUsePinFallback = { pinUnlockTargetFolder = folder },
                onError = { msg -> viewModel.postMessage(msg) }
            )
        } else {
            pinUnlockTargetFolder = folder
        }
    }

    LaunchedEffect(initialSelectedFolder) {
        if (!initialSelectedFolder.isNullOrBlank()) {
            if (isFolderUnlocked(initialSelectedFolder)) {
                selectedFolder = initialSelectedFolder
            } else {
                selectedFolder = initialSelectedFolder
                requestUnlockFolder(initialSelectedFolder)
            }
            onConsumeInitialFolder()
        }
    }

    val tags = listOf("All", "Favorites", "Merged", "Split", "Converted", "Doodled", "Protected", "Designed")
    val selectedFolderLocked = selectedFolder != "All" && !isFolderUnlocked(selectedFolder)

    val visibleDocs = remember(documents, search, ftsMatchedIds, selectedFolder, filterTag, prefs.protectedFolders, unlockedFolders) {
        documents.filter { doc ->
            if (!isFolderUnlocked(doc.folderName)) return@filter false
            val matchesFolder = when (selectedFolder) {
                "All" -> true
                "Quick Access" -> doc.isFavorite || doc.folderName.equals("Quick Access", ignoreCase = true)
                else -> doc.folderName.equals(selectedFolder, ignoreCase = true)
            }
            val matchesFilter = when (filterTag) {
                "All" -> true
                "Favorites" -> doc.isFavorite
                else -> doc.actionTag.equals(filterTag, ignoreCase = true)
            }
            val q = search.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                doc.fileName.lowercase().contains(q) ||
                doc.folderName.lowercase().contains(q) ||
                doc.actionTag.lowercase().contains(q) ||
                ftsMatchedIds.contains(doc.id)
            matchesFolder && matchesFilter && matchesSearch
        }
    }

    LaunchedEffect(visibleDocs) {
        if (twoPaneSelectedDocId != null && visibleDocs.none { it.id == twoPaneSelectedDocId }) {
            twoPaneSelectedDocId = visibleDocs.firstOrNull()?.id
        } else if (twoPaneSelectedDocId == null && visibleDocs.isNotEmpty()) {
            twoPaneSelectedDocId = visibleDocs.first().id
        }
    }

    @Composable
    fun VaultListPane(isTwoPane: Boolean, modifier: Modifier = Modifier) {
        var overflowMenuOpen by remember { mutableStateOf(false) }

        LazyColumn(
            modifier = modifier.fillMaxHeight(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = if (isTwoPane) 10.dp else 20.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Flagship Header — Files + muted count + clean icon actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Files",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${documents.size}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { pickFolderForImport = true },
                            modifier = Modifier.testTag("vault_import_button")
                        ) {
                            Icon(
                                Icons.Rounded.FileUpload,
                                contentDescription = "Import PDF",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { createFolderOpen = true },
                            modifier = Modifier.testTag("vault_new_folder_chip")
                        ) {
                            Icon(
                                Icons.Rounded.CreateNewFolder,
                                contentDescription = "New Folder",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { vaultViewMode = if (vaultViewMode == 0) 1 else 0 },
                            modifier = Modifier.testTag("vault_view_mode_toggle")
                        ) {
                            Icon(
                                imageVector = if (vaultViewMode == 0) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                contentDescription = if (vaultViewMode == 0) "Compact list view" else "Comfortable card view",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { overflowMenuOpen = true },
                                modifier = Modifier.testTag("vault_backup_menu_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = "Backup & archive options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DropdownMenu(
                                expanded = overflowMenuOpen,
                                onDismissRequest = { overflowMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Export Encrypted Backup (.monkvault)") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    onClick = {
                                        overflowMenuOpen = false
                                        archiveDialogMode = true
                                    },
                                    modifier = Modifier.testTag("vault_export_archive_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text("Restore Backup (.monkvault)") },
                                    leadingIcon = { Icon(Icons.Rounded.RestorePage, contentDescription = null) },
                                    onClick = {
                                        overflowMenuOpen = false
                                        archiveDialogMode = false
                                    },
                                    modifier = Modifier.testTag("vault_import_archive_btn")
                                )
                                HorizontalDivider(thickness = 0.5.dp)
                                DropdownMenuItem(
                                    text = { Text("Export ZIP") },
                                    leadingIcon = { Icon(Icons.Rounded.Backup, contentDescription = null) },
                                    onClick = {
                                        overflowMenuOpen = false
                                        exportPlainZipLauncher.launch("PDFMonk_Files_${System.currentTimeMillis() / 1000}.zip")
                                    },
                                    modifier = Modifier.testTag("vault_export_zip_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text("Import ZIP") },
                                    leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                                    onClick = {
                                        overflowMenuOpen = false
                                        importPlainZipLauncher.launch(arrayOf("application/zip", "*/*"))
                                    },
                                    modifier = Modifier.testTag("vault_import_zip_btn")
                                )
                                if (unlockedFolders.isNotEmpty() && prefs.protectedFolders.isNotEmpty()) {
                                    HorizontalDivider(thickness = 0.5.dp)
                                    DropdownMenuItem(
                                        text = { Text("Re-Lock Protected Folders") },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        onClick = {
                                            overflowMenuOpen = false
                                            viewModel.lockAllSanctuaryFolders()
                                        },
                                        modifier = Modifier.testTag("vault_relock_folders_btn")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (batchProgress.busy) {
                item {
                    GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(batchProgress.label, style = MaterialTheme.typography.labelLarge)
                            val frac = if (batchProgress.total > 0) batchProgress.current.toFloat() / batchProgress.total else 0.3f
                            MonkProgressBar(progress = frac)
                        }
                    }
                }
            }

            // 2. Quiet Spotlight Search Pill
            item {
                MonkSearchPill(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = "Search files, folders, or text...",
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "vault_search_input"
                )
            }

            // 3. Clean Folder Pill Strip
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFolder == "All",
                            onClick = { selectedFolder = "All" },
                            label = { Text("All (${documents.count { isFolderUnlocked(it.folderName) }})") },
                            shape = RoundedCornerShape(16.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("vault_folder_all")
                        )
                    }
                    items(folders) { folder ->
                        val isQuick = folder.equals("Quick Access", ignoreCase = true)
                        val isProtected = isFolderProtected(folder)
                        val isLocked = isProtected && !isFolderUnlocked(folder)
                        val count = if (isQuick) {
                            documents.count { isFolderUnlocked(it.folderName) && (it.isFavorite || it.folderName.equals("Quick Access", ignoreCase = true)) }
                        } else {
                            documents.count { it.folderName.equals(folder, ignoreCase = true) }
                        }
                        FilterChip(
                            selected = selectedFolder.equals(folder, ignoreCase = true),
                            onClick = {
                                selectedFolder = folder
                                if (isLocked) requestUnlockFolder(folder)
                            },
                            leadingIcon = when {
                                isLocked -> { { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(15.dp)) } }
                                isProtected -> { { Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(15.dp)) } }
                                isQuick -> { { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(15.dp)) } }
                                else -> null
                            },
                            label = { Text(if (isLocked) folder else "$folder ($count)") },
                            shape = RoundedCornerShape(16.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("vault_folder_${folder.lowercase().replace(' ', '_')}")
                        )
                    }
                }
            }

            // Contextual folder actions — shown only when inside a specific unlocked folder
            if (selectedFolder != "All" && !selectedFolderLocked) {
                item {
                    val isProtected = isFolderProtected(selectedFolder)
                    val unlockedInFolder = visibleDocs.count { !it.isEncrypted }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = isProtected,
                            onClick = {
                                if (isProtected) {
                                    viewModel.toggleFolderProtected(selectedFolder, false)
                                } else {
                                    setupPinForFolder = selectedFolder
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (isProtected) "Protected (Remove Lock)" else "Lock Folder") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("vault_protect_folder_btn")
                        )
                        FilterChip(
                            selected = false,
                            onClick = { batchDialogFolder = selectedFolder },
                            leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Batch ($unlockedInFolder)") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("vault_batch_folder_btn")
                        )
                    }
                }
            }

            // Quiet tag filter chips (compact)
            if (documents.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(tags) { tag ->
                            FilterChip(
                                selected = filterTag == tag,
                                onClick = { filterTag = tag },
                                label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(14.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                border = null,
                                modifier = Modifier.testTag("vault_filter_${tag.lowercase()}")
                            )
                        }
                    }
                }
            }

            // File list — clean, calm, document-first
            if (selectedFolderLocked) {
                item {
                    GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlayfulBabyMonkVector(role = MonkRole.LOCK_GUARDIAN, size = 72.dp)
                            Text("Protected Folder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "\"$selectedFolder\" is locked. Authenticate with biometrics or your PIN to view files.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MonkPrimaryButton(
                                onClick = { requestUnlockFolder(selectedFolder) },
                                modifier = Modifier.testTag("vault_unlock_folder_cta")
                            ) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Unlock \"$selectedFolder\"")
                            }
                        }
                    }
                }
            } else if (!documentsLoaded) {
                items(4, key = { "vault_skeleton_$it" }) {
                    MonkDocRowSkeleton(compact = vaultViewMode == 1)
                }
            } else if (visibleDocs.isEmpty()) {
                item(key = "vault_empty_state") {
                    val hasActiveFilters = search.isNotBlank() || filterTag != "All" || selectedFolder != "All"
                    MonkEmptyStateCard(
                        icon = if (search.isNotBlank()) Icons.Rounded.Folder else MonkUiIcons.PdfScroll,
                        title = when {
                            search.isNotBlank() -> "No files match \"$search\""
                            selectedFolder == "All" -> "No files yet"
                            else -> "No files in \"$selectedFolder\""
                        },
                        subtitle = when {
                            hasActiveFilters -> "Try clearing your search or filter, or import a PDF."
                            else -> "Scan a document or import a PDF to keep everything offline."
                        },
                        actionLabel = if (selectedFolder == "All") "Import PDF" else "Add to $selectedFolder",
                        onAction = {
                            val target = if (selectedFolder == "All") "Quick Access" else selectedFolder
                            onImportPdfToFolder(target)
                        },
                        secondaryLabel = if (hasActiveFilters) "Clear Filters" else null,
                        onSecondary = if (hasActiveFilters) {
                            {
                                search = ""
                                filterTag = "All"
                                selectedFolder = "All"
                            }
                        } else null
                    )
                }
            } else {
                items(visibleDocs, key = { it.id }) { doc ->
                    var menuOpen by remember { mutableStateOf(false) }
                    val isSelectedInSplit = isTwoPane && twoPaneSelectedDocId == doc.id
                    GlassBentoCard(
                        onClick = {
                            if (isTwoPane) {
                                twoPaneSelectedDocId = doc.id
                            } else {
                                onOpenReader(doc.id)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .then(
                                if (isSelectedInSplit) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                                else Modifier
                            ),
                        cornerRadius = 18.dp,
                        elevated = false,
                        testTag = "vault_doc_${doc.id}"
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (vaultViewMode == 1) 12.dp else 14.dp,
                                    vertical = if (vaultViewMode == 1) 10.dp else 12.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val isOcrRunning = doc.id in ocrProcessingDocIds
                            Box {
                                MonkIconBadge(
                                    icon = if (doc.isEncrypted) MonkUiIcons.TempleLock else MonkUiIcons.PdfScroll,
                                    contentDescription = null,
                                    size = if (vaultViewMode == 1) 38.dp else 44.dp,
                                    iconSize = if (vaultViewMode == 1) 18.dp else 20.dp
                                )
                                if (isOcrRunning) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.8.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = doc.fileName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaSuffix = buildString {
                                    append("${doc.pageCount}p · ${formatBytes(doc.sizeBytes)} · ${formatShortDate(doc.createdAt)}")
                                    if (vaultViewMode == 0 && doc.folderName.isNotBlank()) append(" · ${doc.folderName}")
                                    if (isOcrRunning) append(" · OCR…")
                                }
                                Text(
                                    text = metaSuffix,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOcrRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { viewModel.toggleFavorite(doc) },
                                modifier = Modifier.testTag("vault_fav_${doc.id}")
                            ) {
                                Icon(
                                    imageVector = if (doc.isFavorite) MonkUiIcons.LotusHeartFilled else MonkUiIcons.LotusHeart,
                                    contentDescription = "Toggle Quick Access Favorite",
                                    tint = if (doc.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { menuOpen = true },
                                    modifier = Modifier.testTag("vault_menu_${doc.id}")
                                ) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Document actions")
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Save to App Folder") },
                                        leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                                        onClick = { menuOpen = false; folderAssignTarget = doc }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share PDF") },
                                        leadingIcon = { Icon(MonkUiIcons.LotusShare, contentDescription = null) },
                                        onClick = { menuOpen = false; onShare(doc) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Save to Downloads") },
                                        leadingIcon = { Icon(MonkUiIcons.ScrollDownload, contentDescription = null) },
                                        onClick = { menuOpen = false; onSaveToDownloads(doc) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Rename") },
                                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            renameTarget = doc
                                            renameInput = doc.fileName.substringBeforeLast('.')
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete") },
                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            FolderSanctuaryHelper.requireDeviceAuth(
                                                context = context,
                                                title = "Confirm Delete",
                                                subtitle = "Verify biometric or phone PIN to delete \"${doc.fileName}\"",
                                                onSuccess = { viewModel.deleteDocument(doc) },
                                                onError = { msg -> viewModel.postMessage(msg) }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Responsive Canonical List-Detail Split on Tablets & Foldables (>= 700.dp)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 700.dp
        if (isTwoPane) {
            Row(modifier = Modifier.fillMaxSize().testTag("vault_tablet_two_pane")) {
                VaultListPane(isTwoPane = true, modifier = Modifier.weight(0.45f))
                val previewDoc = visibleDocs.firstOrNull { it.id == twoPaneSelectedDocId }
                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .padding(
                            top = contentPadding.calculateTopPadding() + 8.dp,
                            end = 16.dp,
                            bottom = contentPadding.calculateBottomPadding() + 92.dp
                        )
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    if (previewDoc == null) {
                        GlassBentoCard(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PlayfulBabyMonkVector(role = MonkRole.MEDITATE_READER, size = 86.dp)
                                    Text("Select a PDF on the left to preview live", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    } else {
                        val annots by viewModel.observeAnnotationsForDoc(previewDoc.id).collectAsStateWithLifecycle(emptyList())
                        PdfReaderScreen(
                            doc = previewDoc,
                            folders = folders,
                            engine = viewModel.engine,
                            annotations = annots,
                            nightInvert = prefs.readerNightInvert,
                            colorMode = prefs.readerColorMode,
                            stylusOnlyInk = prefs.stylusOnlyInk,
                            embeddedTwoPane = true,
                            onToggleNightInvert = { viewModel.setReaderNightInvert(it) },
                            onChangeColorMode = { viewModel.setReaderColorMode(it) },
                            onToggleStylusOnly = { viewModel.setStylusOnlyInk(it) },
                            onSaveReaderState = { page, zoom, cMode, reflow ->
                                viewModel.saveReaderState(previewDoc, page, zoom, cMode, reflow)
                            },
                            onBack = {},
                            onExpandFullScreen = { onOpenReader(previewDoc.id) },
                            onShare = onShare,
                            onSaveToDownloads = onSaveToDownloads,
                            onSaveToAppFolder = { targetDoc, targetFolder, saveAsCopy ->
                                if (saveAsCopy) viewModel.saveCopyToAppFolder(targetDoc, targetFolder)
                                else viewModel.moveDocumentToAppFolder(targetDoc, targetFolder)
                            },
                            onOpenToolWithDoc = onOpenToolWithDoc,
                            onSaveDoodles = { targetDoc, strokesByPage, saveAsCopy, onComplete ->
                                viewModel.saveDoodlesToPdf(targetDoc, strokesByPage, saveAsCopy, onComplete)
                            },
                            onAddHighlight = { pIdx, l, t, r, b, text, color ->
                                viewModel.addHighlightAnnotation(previewDoc.id, pIdx, l, t, r, b, text, color)
                            },
                            onAddStickyNote = { pIdx, nx, ny, noteText, color ->
                                viewModel.addStickyNote(previewDoc.id, pIdx, nx, ny, noteText, color)
                            },
                            onUpdateStickyNote = { id, text, color -> viewModel.updateStickyNote(id, text, color) },
                            onDeleteAnnotation = { id -> viewModel.deleteAnnotation(id) },
                            signaturesStore = viewModel.signaturesStore,
                            onRememberFormSuggestion = { value -> viewModel.rememberFormSuggestion(value) },
                            onGetFormSuggestions = { prefix -> viewModel.getFormSuggestionsFor(prefix) },
                            onSaveFormsAndFillSign = { targetDoc, formUpdates, fillElements, saveAsCopy, onComplete ->
                                viewModel.saveFilledFormsAndElements(targetDoc, formUpdates, fillElements, saveAsCopy, onComplete)
                            },
                            onRename = { targetDoc, newName ->
                                viewModel.renameDocument(targetDoc, newName)
                            }
                        )
                    }
                }
            }
        } else {
            VaultListPane(isTwoPane = false, modifier = Modifier.fillMaxSize())
        }
    }

    if (pickFolderForImport) {
        SaveToAppFolderDialog(
            title = "Save PDF in App Folder",
            folders = folders,
            currentFolder = if (selectedFolder == "All") "Quick Access" else selectedFolder,
            allowCopyVsMove = false,
            onDismiss = { pickFolderForImport = false },
            onConfirm = { targetFolder, _ ->
                pickFolderForImport = false
                if (!folders.contains(targetFolder)) viewModel.createAppFolder(targetFolder)
                onImportPdfToFolder(targetFolder)
            }
        )
    }

    folderAssignTarget?.let { target ->
        SaveToAppFolderDialog(
            title = "Save in App Folder",
            fileNameHint = target.fileName,
            folders = folders,
            currentFolder = target.folderName,
            allowCopyVsMove = true,
            onDismiss = { folderAssignTarget = null },
            onConfirm = { targetFolder, saveAsCopy ->
                folderAssignTarget = null
                if (saveAsCopy) viewModel.saveCopyToAppFolder(target, targetFolder)
                else viewModel.moveDocumentToAppFolder(target, targetFolder)
            }
        )
    }

    if (createFolderOpen) {
        CreateAppFolderDialog(
            onDismiss = { createFolderOpen = false },
            onCreate = { newName ->
                createFolderOpen = false
                viewModel.createAppFolder(newName)
                selectedFolder = newName
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename PDF") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it.replace('\n', ' ').replace('\r', ' ') },
                    label = { Text("File name") },
                    singleLine = false,
                    minLines = 2,
                    maxLines = 5,
                    supportingText = {
                        Text(
                            text = if (renameInput.length > 150) {
                                "${renameInput.length} chars · scroll to view full name"
                            } else {
                                "${renameInput.length}/150"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                MonkPrimaryButton(
                    onClick = { viewModel.renameDocument(target, renameInput); renameTarget = null },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    setupPinForFolder?.let { folder ->
        SanctuaryPinSetupDialog(
            folderName = folder,
            hasExistingPin = prefs.folderPinHash.isNotBlank(),
            onDismiss = { setupPinForFolder = null },
            onConfirmPinAndProtect = { newPin ->
                if (newPin.isNotBlank()) viewModel.setSanctuaryPin(newPin)
                viewModel.toggleFolderProtected(folder, true)
                setupPinForFolder = null
            }
        )
    }

    pinUnlockTargetFolder?.let { folder ->
        SanctuaryPinUnlockDialog(
            folderName = folder,
            biometricAvailable = prefs.biometricUnlockEnabled && FolderSanctuaryHelper.canUseBiometric(context),
            onDismiss = {
                pinUnlockTargetFolder = null
                selectedFolder = "All"
            },
            onTryBiometric = {
                pinUnlockTargetFolder = null
                requestUnlockFolder(folder)
            },
            onVerifyPin = { enteredPin ->
                val ok = viewModel.verifyFolderPinAndUnlock(folder, enteredPin)
                if (ok) pinUnlockTargetFolder = null
                ok
            }
        )
    }

    batchDialogFolder?.let { folder ->
        BatchFolderWorkflowDialog(
            folderName = folder,
            unlockedDocCount = visibleDocs.count { !it.isEncrypted },
            onDismiss = { batchDialogFolder = null },
            onRunBatch = { action, quality, watermark, pwd ->
                batchDialogFolder = null
                viewModel.runBatchFolderWorkflow(folder, action, quality, watermark, pwd)
            }
        )
    }

    archiveDialogMode?.let { isExport ->
        MonkVaultArchiveDialog(
            isExportMode = isExport,
            docCount = documents.size,
            onDismiss = { archiveDialogMode = null },
            onConfirmPassphrase = { passphrase ->
                archiveDialogMode = null
                if (isExport) {
                    pendingExportPassphrase = passphrase
                    exportArchiveLauncher.launch("PDFMonk_Backup_${System.currentTimeMillis() / 1000}.monkvault")
                } else {
                    pendingImportPassphrase = passphrase
                    importArchiveLauncher.launch(arrayOf("*/*"))
                }
            }
        )
    }
}
