package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestorePage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.BatchFolderAction
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkPrimaryButton
import kotlin.math.roundToInt

@Composable
fun SanctuaryPinSetupDialog(
    folderName: String,
    hasExistingPin: Boolean,
    onDismiss: () -> Unit,
    onConfirmPinAndProtect: (pin: String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(if (hasExistingPin) "Lock \"$folderName\"" else "Create Sanctuary PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasExistingPin) {
                        "Protect \"$folderName\" with BiometricPrompt and your Sanctuary PIN."
                    } else {
                        "Set a 4+ digit fallback PIN before locking \"$folderName\". Biometric unlock is also enabled."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!hasExistingPin) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { s -> pin = s.filter { it.isDigit() }.take(8); errorMsg = null },
                        label = { Text("PIN (4-8 digits)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().testTag("sanctuary_pin_input")
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { s -> confirmPin = s.filter { it.isDigit() }.take(8); errorMsg = null },
                        label = { Text("Confirm PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                errorMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            MonkPrimaryButton(
                onClick = {
                    if (hasExistingPin) {
                        onConfirmPinAndProtect("")
                    } else {
                        when {
                            pin.length < 4 -> errorMsg = "Enter at least 4 digits."
                            pin != confirmPin -> errorMsg = "PIN entries do not match."
                            else -> onConfirmPinAndProtect(pin)
                        }
                    }
                },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.testTag("sanctuary_pin_confirm")
            ) { Text("Lock Folder") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SanctuaryPinUnlockDialog(
    folderName: String,
    biometricAvailable: Boolean,
    onDismiss: () -> Unit,
    onTryBiometric: () -> Unit,
    onVerifyPin: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Unlock \"$folderName\"") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter your Folder Sanctuary PIN to view documents in \"$folderName\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { s -> pin = s.filter { it.isDigit() }.take(8); errorMsg = null },
                    label = { Text("Sanctuary PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("sanctuary_unlock_pin_input")
                )
                errorMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }
                if (biometricAvailable) {
                    TextButton(onClick = onTryBiometric) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Use Fingerprint / Biometric")
                    }
                }
            }
        },
        confirmButton = {
            MonkPrimaryButton(
                onClick = {
                    if (!onVerifyPin(pin)) {
                        errorMsg = "Incorrect PIN. Please try again."
                    }
                },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.testTag("sanctuary_unlock_confirm")
            ) { Text("Unlock") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchFolderWorkflowDialog(
    folderName: String,
    unlockedDocCount: Int,
    onDismiss: () -> Unit,
    onRunBatch: (
        action: BatchFolderAction,
        quality: Int,
        watermarkText: String,
        encryptPassword: String
    ) -> Unit
) {
    var selectedAction by remember { mutableStateOf(BatchFolderAction.COMPRESS) }
    var compressQuality by remember { mutableFloatStateOf(72f) }
    var watermarkText by remember { mutableStateOf("CONFIDENTIAL") }
    var encryptPassword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Batch Folder Workflow") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Run one-tap batch processing across $unlockedDocCount unlocked PDF(s) in \"$folderName\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BatchFolderAction.entries.forEach { act ->
                        FilterChip(
                            selected = selectedAction == act,
                            onClick = { selectedAction = act },
                            label = { Text(act.label) },
                            modifier = Modifier.testTag("batch_action_${act.name.lowercase()}")
                        )
                    }
                }
                when (selectedAction) {
                    BatchFolderAction.COMPRESS -> {
                        Text("Target JPEG Quality: ${compressQuality.roundToInt()}%", style = MaterialTheme.typography.labelLarge)
                        Slider(value = compressQuality, onValueChange = { compressQuality = it }, valueRange = 35f..92f)
                    }
                    BatchFolderAction.WATERMARK -> {
                        OutlinedTextField(
                            value = watermarkText,
                            onValueChange = { watermarkText = it },
                            label = { Text("Watermark Stamp Text") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("batch_watermark_input")
                        )
                    }
                    BatchFolderAction.ENCRYPT -> {
                        OutlinedTextField(
                            value = encryptPassword,
                            onValueChange = { encryptPassword = it },
                            label = { Text("AES-128 Password for All PDFs") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("batch_encrypt_password")
                        )
                    }
                }
            }
        },
        confirmButton = {
            val enabled = unlockedDocCount > 0 && when (selectedAction) {
                BatchFolderAction.COMPRESS -> true
                BatchFolderAction.WATERMARK -> watermarkText.isNotBlank()
                BatchFolderAction.ENCRYPT -> encryptPassword.length >= 2
            }
            MonkPrimaryButton(
                onClick = {
                    onRunBatch(
                        selectedAction,
                        compressQuality.roundToInt(),
                        watermarkText,
                        encryptPassword
                    )
                },
                enabled = enabled,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.testTag("batch_run_confirm")
            ) { Text("Run Batch ($unlockedDocCount)") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun MonkVaultArchiveDialog(
    isExportMode: Boolean,
    docCount: Int,
    onDismiss: () -> Unit,
    onConfirmPassphrase: (String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isExportMode) Icons.Rounded.Backup else Icons.Rounded.RestorePage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(if (isExportMode) "Export .monkvault Archive" else "Restore .monkvault Archive")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassBentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
                    Text(
                        text = if (isExportMode) {
                            "Bundles all $docCount Vault PDFs, App Folders, highlights, and sticky notes into one AES-256-GCM encrypted .monkvault file."
                        } else {
                            "Enter the passphrase used when this .monkvault archive was exported to decrypt & restore all PDFs, folders, and notes offline."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it; err = null },
                    label = { Text("Archive Passphrase (4+ chars)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().testTag("monkvault_passphrase_input")
                )
                if (isExportMode) {
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it; err = null },
                        label = { Text("Confirm Passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                err?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            MonkPrimaryButton(
                onClick = {
                    when {
                        passphrase.length < 4 -> err = "Use at least 4 characters."
                        isExportMode && passphrase != confirm -> err = "Passphrases do not match."
                        else -> onConfirmPassphrase(passphrase)
                    }
                },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.testTag("monkvault_confirm_button")
            ) { Text(if (isExportMode) "Choose Save Location" else "Decrypt & Restore") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
