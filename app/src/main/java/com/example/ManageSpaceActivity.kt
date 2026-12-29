package com.example

import android.app.ActivityManager
import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.MonkPreferences
import com.example.data.local.UserPreferences
import com.example.data.storage.MonkExternalStorageManager
import com.example.security.FolderSanctuaryHelper
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkBackgroundAura
import com.example.ui.components.formatBytes
import com.example.ui.theme.PdfMonkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Official Android `android:manageSpaceActivity` destination.
 * When a user taps "Manage space" / "Clear storage" from OS Settings → Apps → PDF Monk → Storage,
 * Android launches this screen directly so destructive actions can require phone biometric or PIN.
 */
class ManageSpaceActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefsRepo = MonkPreferences(applicationContext)

        setContent {
            val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = UserPreferences())
            PdfMonkTheme(themeMode = prefs.themeMode, themeSkin = prefs.themeSkin) {
                ManageSpaceScreen(
                    context = this,
                    onClose = { finish() }
                )
            }
        }
    }
}

@Composable
private fun ManageSpaceScreen(
    context: Context,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var cacheBytes by remember { mutableLongStateOf(0L) }
    var filesBytes by remember { mutableLongStateOf(0L) }
    var importantBytes by remember { mutableLongStateOf(0L) }
    var confirmClearAllOpen by remember { mutableStateOf(false) }

    suspend fun refreshSizes() {
        withContext(Dispatchers.IO) {
            cacheBytes = dirSizeBytes(context.cacheDir)
            filesBytes = dirSizeBytes(context.filesDir)
            val importantDir = MonkExternalStorageManager.subDirectory(
                MonkExternalStorageManager.FOLDER_IMPORTANT,
                context
            )
            importantBytes = dirSizeBytes(importantDir)
        }
    }

    LaunchedEffect(Unit) { refreshSizes() }

    fun notify(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun guardAndRun(title: String, subtitle: String, action: () -> Unit) {
        FolderSanctuaryHelper.requireDeviceAuth(
            context = context,
            title = title,
            subtitle = subtitle,
            onSuccess = action,
            onError = { err -> notify(err) }
        )
    }

    MonkBackgroundAura {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = innerPadding.calculateTopPadding() + 12.dp,
                        bottom = innerPadding.calculateBottomPadding() + 36.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(onClick = onClose) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Clear Data & Storage",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Protected by phone biometric or device PIN",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Protection status banner
                    item {
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Fingerprint,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Biometric / PIN Lock Active",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Every cleanup or data reset action below asks for your phone fingerprint, face, or screen lock PIN first.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Live storage breakdown
                    item {
                        Text(
                            text = "STORAGE USED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                StorageStatRow(
                                    icon = Icons.Rounded.CleaningServices,
                                    title = "Temporary Cache",
                                    subtitle = "Scans & thumbnails safe to clear",
                                    sizeLabel = formatBytes(cacheBytes)
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                                StorageStatRow(
                                    icon = Icons.Rounded.Storage,
                                    title = "App Data & Offline Assets",
                                    subtitle = "Database, OCR packs, fonts & local PDFs",
                                    sizeLabel = formatBytes(filesBytes)
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                                StorageStatRow(
                                    icon = Icons.Rounded.Folder,
                                    title = "IMPORTANT (Star Marked)",
                                    subtitle = "Never deleted automatically",
                                    sizeLabel = formatBytes(importantBytes)
                                )
                            }
                        }
                    }

                    // Protected actions
                    item {
                        Text(
                            text = "ACTIONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                ManageActionRow(
                                    icon = Icons.Rounded.CleaningServices,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    title = "Clean Temporary Cache",
                                    subtitle = "Keeps all saved & IMPORTANT PDFs untouched",
                                    onClick = {
                                        guardAndRun(
                                            title = "Confirm Clean Cache",
                                            subtitle = "Verify biometric or phone PIN to clear temporary cache"
                                        ) {
                                            scope.launch {
                                                withContext(Dispatchers.IO) {
                                                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                                }
                                                refreshSizes()
                                                notify("Temporary cache cleared. All PDFs are safe.")
                                            }
                                        }
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                                ManageActionRow(
                                    icon = Icons.Rounded.RestartAlt,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    title = "Reset Preferences & Settings",
                                    subtitle = "Resets theme, defaults & switches; keeps PDFs safe",
                                    onClick = {
                                        guardAndRun(
                                            title = "Confirm Reset Settings",
                                            subtitle = "Verify biometric or phone PIN to reset app preferences"
                                        ) {
                                            scope.launch {
                                                withContext(Dispatchers.IO) {
                                                    val dsDir = File(context.filesDir, "datastore")
                                                    if (dsDir.exists()) dsDir.deleteRecursively()
                                                }
                                                notify("Settings reset to defaults. All PDFs are safe.")
                                            }
                                        }
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                                ManageActionRow(
                                    icon = Icons.Rounded.DeleteForever,
                                    iconTint = MaterialTheme.colorScheme.error,
                                    title = "Clear All App Data",
                                    subtitle = "Permanently deletes app database, cache & local storage",
                                    titleColor = MaterialTheme.colorScheme.error,
                                    onClick = {
                                        guardAndRun(
                                            title = "Confirm Clear All Data",
                                            subtitle = "Verify biometric or phone PIN to proceed"
                                        ) {
                                            confirmClearAllOpen = true
                                        }
                                    }
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Note: Android launches this page when you tap \"Manage space\" in OS App Info. Uninstalling the app itself is always controlled by the Android operating system.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (confirmClearAllOpen) {
        AlertDialog(
            onDismissRequest = { confirmClearAllOpen = false },
            title = { Text("Clear All App Data?", fontWeight = FontWeight.SemiBold) },
            text = {
                Text("This will permanently erase PDF Monk's local database, cache, settings, and app-internal files. Make sure any important PDFs are backed up first.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearAllOpen = false
                        guardAndRun(
                            title = "Final Confirmation",
                            subtitle = "Verify biometric or phone PIN to clear all app data"
                        ) {
                            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                            val cleared = runCatching { am?.clearApplicationUserData() ?: false }.getOrDefault(false)
                            if (!cleared) {
                                scope.launch(Dispatchers.IO) {
                                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                    context.filesDir.listFiles()?.forEach { it.deleteRecursively() }
                                }
                                notify("App data cleared.")
                            }
                        }
                    }
                ) {
                    Text("Clear Everything", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAllOpen = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StorageStatRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    sizeLabel: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = sizeLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ManageActionRow(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    titleColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = titleColor)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun dirSizeBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    var total = 0L
    dir.listFiles()?.forEach { child ->
        total += dirSizeBytes(child)
    }
    return total
}
