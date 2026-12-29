package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.support.PackInstallState
import com.example.data.support.SupportPackItem
import com.example.pdf.MonkRole
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkOneLineStat
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkProgressBar
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.components.formatBytes
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.SuccessEmerald

@Composable
fun SupportPacksScreen(
    packs: List<SupportPackItem>,
    isDownloadingAll: Boolean,
    onDownloadAll: () -> Unit,
    onInstallPack: (String) -> Unit,
    onRemovePack: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val glass = LocalMonkGlass.current
    val installedCount = packs.count { it.state == PackInstallState.INSTALLED }
    val totalInstalledBytes = packs.sumOf { it.installedSizeBytes }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 100.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        item {
            GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PlayfulBabyMonkVector(role = MonkRole.PACKS_CARRIER, size = 86.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MonkTagBadge(text = "$installedCount/${packs.size} INSTALLED  |  ${formatBytes(totalInstalledBytes)}")
                        Text("One-Click Support Files", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "Install MIT/SIL OFL fonts, Markdown templates & license docs in a single tap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MonkProgressBar(
                            progress = if (packs.isEmpty()) 0f else installedCount.toFloat() / packs.size.toFloat()
                        )
                    }
                }
                MonkPrimaryButton(
                    onClick = onDownloadAll,
                    enabled = !isDownloadingAll,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .testTag("download_all_support_packs_button")
                ) {
                    if (isDownloadingAll) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Installing All Support Files...")
                    } else {
                        Icon(MonkUiIcons.ScrollDownload, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Download All Support Files (1-Click)")
                    }
                }
            }
        }

        item {
            MonkOneLineStat(
                text = "$installedCount/${packs.size} packs cached offline · ${formatBytes(totalInstalledBytes)} used · Apache-2.0 & SIL OFL",
                icon = Icons.Rounded.VerifiedUser,
                accent = SuccessEmerald,
                testTag = "packs_live_stat"
            )
        }

        items(packs, key = { it.id }) { pack ->
            val packIcon = when (pack.id) {
                "unicode_fonts" -> Icons.Rounded.FontDownload
                "templates_stamps" -> Icons.Rounded.Style
                else -> Icons.AutoMirrored.Rounded.MenuBook
            }

            GlassBentoCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                elevated = false,
                testTag = "support_pack_${pack.id}"
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MonkIconBadge(
                                icon = packIcon,
                                contentDescription = null,
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            MonkTagBadge(text = pack.license)
                        }
                        when (pack.state) {
                            PackInstallState.INSTALLED -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Installed",
                                    tint = glass.successText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    formatBytes(pack.installedSizeBytes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.successText
                                )
                            }
                            PackInstallState.ERROR -> Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = "Error",
                                tint = glass.errorText
                            )
                            else -> Unit
                        }
                    }

                    Text(pack.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = pack.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Source: ${pack.sourceRepo}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (pack.state == PackInstallState.DOWNLOADING) {
                        MonkProgressBar(progress = pack.progress)
                    } else {
                        Text(
                            text = pack.statusNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pack.state == PackInstallState.ERROR) glass.errorText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pack.state == PackInstallState.INSTALLED) {
                            IconButton(
                                onClick = { onRemovePack(pack.id) },
                                modifier = Modifier.testTag("remove_pack_${pack.id}")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove pack")
                            }
                            Spacer(Modifier.width(6.dp))
                            MonkGlassButton(
                                onClick = { onInstallPack(pack.id) },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("reinstall_pack_${pack.id}")
                            ) {
                                Text("Verify / Reinstall")
                            }
                        } else {
                            MonkPrimaryButton(
                                onClick = { onInstallPack(pack.id) },
                                enabled = pack.state != PackInstallState.DOWNLOADING,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("install_pack_${pack.id}")
                            ) {
                                Icon(MonkUiIcons.ScrollDownload, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Install Pack")
                            }
                        }
                    }
                }
            }
        }
    }
}
}
