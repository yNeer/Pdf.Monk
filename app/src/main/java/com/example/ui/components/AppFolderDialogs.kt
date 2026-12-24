package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MonkOrangePrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaveToAppFolderDialog(
    title: String = "Save to App Folder",
    fileNameHint: String? = null,
    folders: List<String>,
    currentFolder: String = "Quick Access",
    allowCopyVsMove: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (folderName: String, saveAsCopy: Boolean) -> Unit
) {
    var selectedFolder by remember(currentFolder, folders) {
        mutableStateOf(
            if (folders.contains(currentFolder)) currentFolder else folders.firstOrNull() ?: "Quick Access"
        )
    }
    var newFolderInput by remember { mutableStateOf("") }
    var saveAsCopy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!fileNameHint.isNullOrBlank()) {
                    Text(
                        text = fileNameHint,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text("Choose an in-app folder for quick access & search:", style = MaterialTheme.typography.bodySmall)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    folders.forEach { folder ->
                        val isQuick = folder.equals("Quick Access", ignoreCase = true)
                        val isSelected = newFolderInput.isBlank() && selectedFolder == folder
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedFolder = folder
                                newFolderInput = ""
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isQuick) Icons.Rounded.Star else Icons.Rounded.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(folder) },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MonkOrangePrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("folder_chip_${folder.lowercase().replace(' ', '_')}")
                        )
                    }
                }

                OutlinedTextField(
                    value = newFolderInput,
                    onValueChange = { newFolderInput = it },
                    label = { Text("Or create new app folder") },
                    placeholder = { Text("e.g. Invoices, Exams, Travel") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_app_folder_input")
                )

                if (allowCopyVsMove) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !saveAsCopy,
                            onClick = { saveAsCopy = false },
                            label = { Text("Move to Folder") }
                        )
                        FilterChip(
                            selected = saveAsCopy,
                            onClick = { saveAsCopy = true },
                            label = { Text("Save Copy in Folder") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            MonkPrimaryButton(
                onClick = {
                    val target = newFolderInput.trim().ifBlank { selectedFolder }
                    onConfirm(target, saveAsCopy)
                },
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier.testTag("confirm_save_app_folder")
            ) {
                Text("Save in App")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CreateAppFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("New App Folder")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Files inside app folders stay organized locally for instant search and quick access.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder Name") },
                    placeholder = { Text("e.g. Contracts, Class Notes") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_folder_name_input")
                )
            }
        },
        confirmButton = {
            MonkPrimaryButton(
                enabled = name.trim().isNotEmpty(),
                onClick = { onCreate(name.trim()) },
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier.testTag("confirm_create_folder")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
