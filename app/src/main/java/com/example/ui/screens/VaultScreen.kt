package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.VaultEntity
import com.example.pdf.MonkRole
import com.example.ui.components.CreateAppFolderDialog
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSearchPill
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.components.SaveToAppFolderDialog
import com.example.ui.components.formatBytes
import com.example.ui.components.formatShortDate

@Composable
fun VaultScreen(
    documents: List<VaultEntity>,
    folders: List<String>,
    initialSelectedFolder: String? = null,
    onConsumeInitialFolder: () -> Unit = {},
    onOpenReader: (Long) -> Unit,
    onImportPdfToFolder: (String) -> Unit,
    onToggleFavorite: (VaultEntity) -> Unit,
    onRename: (VaultEntity, String) -> Unit,
    onMoveToAppFolder: (VaultEntity, String) -> Unit,
    onSaveCopyToAppFolder: (VaultEntity, String) -> Unit,
    onCreateAppFolder: (String) -> Unit,
    onDelete: (VaultEntity) -> Unit,
    onShare: (VaultEntity) -> Unit,
    onSaveToDownloads: (VaultEntity) -> Unit,
    contentPadding: PaddingValues
) {
    var search by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }
    var filterTag by remember { mutableStateOf("All") }
    var renameTarget by remember { mutableStateOf<VaultEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var folderAssignTarget by remember { mutableStateOf<VaultEntity?>(null) }
    var pickFolderForImport by remember { mutableStateOf(false) }
    var createFolderOpen by remember { mutableStateOf(false) }

    LaunchedEffect(initialSelectedFolder) {
        if (!initialSelectedFolder.isNullOrBlank()) {
            selectedFolder = initialSelectedFolder
            onConsumeInitialFolder()
        }
    }

    val tags = listOf("All", "Favorites", "Merged", "Split", "Converted", "Doodled", "Protected", "Designed")

    val visibleDocs = remember(documents, search, selectedFolder, filterTag) {
        documents.filter { doc ->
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
                doc.actionTag.lowercase().contains(q)
            matchesFolder && matchesFilter && matchesSearch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 100.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("App Folders & Vault", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${documents.size} PDFs  •  ${folders.size} Folders  •  ${formatBytes(documents.sumOf { it.sizeBytes })}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    MonkPrimaryButton(
                        onClick = { pickFolderForImport = true },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("vault_import_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save File")
                    }
                }
            }
        }

        item {
            MonkSearchPill(
                value = search,
                onValueChange = { search = it },
                placeholder = "Search file name, folder, or tool...",
                modifier = Modifier.fillMaxWidth(),
                testTag = "vault_search_input"
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("App Folders", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFolder == "All",
                            onClick = { selectedFolder = "All" },
                            leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("All (${documents.size})") },
                            shape = RoundedCornerShape(16.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("vault_folder_all")
                        )
                    }
                    items(folders) { folder ->
                        val isQuick = folder.equals("Quick Access", ignoreCase = true)
                        val count = if (isQuick) {
                            documents.count { it.isFavorite || it.folderName.equals("Quick Access", ignoreCase = true) }
                        } else {
                            documents.count { it.folderName.equals(folder, ignoreCase = true) }
                        }
                        FilterChip(
                            selected = selectedFolder.equals(folder, ignoreCase = true),
                            onClick = { selectedFolder = folder },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isQuick) Icons.Rounded.Star else Icons.Rounded.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("$folder ($count)") },
                            shape = RoundedCornerShape(16.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("vault_folder_${folder.lowercase().replace(' ', '_')}")
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { createFolderOpen = true },
                            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("New Folder") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("vault_new_folder_chip")
                        )
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tags) { tag ->
                    FilterChip(
                        selected = filterTag == tag,
                        onClick = { filterTag = tag },
                        label = { Text(tag) },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("vault_filter_${tag.lowercase()}")
                    )
                }
            }
        }

        if (visibleDocs.isEmpty()) {
            item {
                GlassBentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_vault),
                            contentDescription = "Empty vault illustration",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(18.dp)),
                            contentScale = ContentScale.Crop
                        )
                        PlayfulBabyMonkVector(role = MonkRole.MEDITATE_READER, size = 68.dp)
                        Text(
                            text = if (selectedFolder == "All") "No matching PDFs found" else "No files in \"$selectedFolder\" yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Save a PDF into an in-app folder for instant search and quick access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MonkGlassButton(
                            onClick = {
                                val target = if (selectedFolder == "All") "Quick Access" else selectedFolder
                                onImportPdfToFolder(target)
                            }
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (selectedFolder == "All") "Save PDF to App"
                                else "Save PDF into $selectedFolder"
                            )
                        }
                    }
                }
            }
        } else {
            items(visibleDocs, key = { it.id }) { doc ->
                var menuOpen by remember { mutableStateOf(false) }
                GlassBentoCard(
                    onClick = { onOpenReader(doc.id) },
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    testTag = "vault_doc_${doc.id}"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MonkIconBadge(
                            icon = if (doc.isEncrypted) MonkUiIcons.TempleLock else MonkUiIcons.PdfScroll,
                            contentDescription = null,
                            size = 48.dp,
                            iconSize = 23.dp
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = doc.fileName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${doc.pageCount}p  |  ${formatBytes(doc.sizeBytes)}  |  ${formatShortDate(doc.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MonkTagBadge(text = doc.folderName)
                                MonkTagBadge(text = doc.actionTag)
                            }
                        }

                        IconButton(
                            onClick = { onToggleFavorite(doc) },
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
                                    onClick = {
                                        menuOpen = false
                                        folderAssignTarget = doc
                                    }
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
                                    onClick = { menuOpen = false; onDelete(doc) }
                                )
                            }
                        }
                    }
                }
            }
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
                if (!folders.contains(targetFolder)) onCreateAppFolder(targetFolder)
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
                if (saveAsCopy) {
                    onSaveCopyToAppFolder(target, targetFolder)
                } else {
                    onMoveToAppFolder(target, targetFolder)
                }
            }
        )
    }

    if (createFolderOpen) {
        CreateAppFolderDialog(
            onDismiss = { createFolderOpen = false },
            onCreate = { newName ->
                createFolderOpen = false
                onCreateAppFolder(newName)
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
                    onValueChange = { renameInput = it },
                    label = { Text("File name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                MonkPrimaryButton(
                    onClick = {
                        onRename(target, renameInput)
                        renameTarget = null
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}
