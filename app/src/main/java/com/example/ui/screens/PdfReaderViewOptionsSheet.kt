package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassBentoCard
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald

data class ReaderViewOptions(
    val horizontalScroll: Boolean = false,
    val twoPageLayout: Boolean = false,
    val twoPageCoverPage: Boolean = true,
    val alignment: Int = 1, // 0=Left, 1=Center, 2=Right
    val snapToPage: Boolean = false,
    val autoHideToolbar: Boolean = false
)

/**
 * Clean Orion-inspired View Options sheet using official PDF Monk Brand Kit colors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderViewOptionsSheet(
    options: ReaderViewOptions,
    onUpdate: (ReaderViewOptions) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ViewAgenda, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Column {
                    Text("View Options", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Customize your reading layout", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Scroll Direction
            Text("Scroll Direction", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ViewOptionTile(
                    icon = Icons.Rounded.SwapVert,
                    label = "Vertical",
                    selected = !options.horizontalScroll,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                ) { onUpdate(options.copy(horizontalScroll = false)) }
                ViewOptionTile(
                    icon = Icons.Rounded.SwapHoriz,
                    label = "Horizontal",
                    selected = options.horizontalScroll,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                ) { onUpdate(options.copy(horizontalScroll = true)) }
            }

            // Page Layout
            Text("Page Layout", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ViewOptionTile(
                    icon = Icons.Rounded.ViewAgenda,
                    label = "Single",
                    selected = !options.twoPageLayout,
                    accent = InfoCobalt,
                    modifier = Modifier.weight(1f)
                ) { onUpdate(options.copy(twoPageLayout = false)) }
                ViewOptionTile(
                    icon = Icons.Rounded.GridView,
                    label = "Two-Page",
                    selected = options.twoPageLayout,
                    accent = InfoCobalt,
                    modifier = Modifier.weight(1f)
                ) { onUpdate(options.copy(twoPageLayout = true)) }
            }
            if (options.twoPageLayout) {
                GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Cover Page Alone", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Display page 1 solo, then pages 2–3, 4–5…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = options.twoPageCoverPage, onCheckedChange = { onUpdate(options.copy(twoPageCoverPage = it)) })
                    }
                }
            }

            // Page Alignment
            Text("Page Alignment", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ViewOptionTile(
                    icon = Icons.AutoMirrored.Rounded.FormatAlignLeft,
                    label = "Left",
                    selected = options.alignment == 0,
                    accent = SuccessEmerald,
                    compact = true,
                    modifier = Modifier.weight(1f)
                ) { onUpdate(options.copy(alignment = 0)) }
                ViewOptionTile(
                    icon = Icons.Rounded.FormatAlignCenter,
                    label = "Center",
                    selected = options.alignment == 1,
                    accent = SuccessEmerald,
                    compact = true,
                    modifier = Modifier.weight(1f)
                ) { onUpdate(options.copy(alignment = 1)) }
                ViewOptionTile(
                    icon = Icons.AutoMirrored.Rounded.FormatAlignRight,
                    label = "Right",
                    selected = options.alignment == 2,
                    accent = SuccessEmerald,
                    compact = true,
                    modifier = Modifier.weight(1f)
                ) { onUpdate(options.copy(alignment = 2)) }
            }

            // Toggle Rows
            GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Snap to Page", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Align neatly to page boundaries", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = options.snapToPage, onCheckedChange = { onUpdate(options.copy(snapToPage = it)) })
                }
            }
            GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Auto-Hide Toolbar", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Hide chrome after 5 seconds", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = options.autoHideToolbar, onCheckedChange = { onUpdate(options.copy(autoHideToolbar = it)) })
                }
            }
        }
    }
}

@Composable
private fun ViewOptionTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val glass = LocalMonkGlass.current
    val shape = RoundedCornerShape(16.dp)
    val bg = if (selected) accent.copy(alpha = 0.14f) else glass.glassSurface
    val border = if (selected) accent else glass.glassBorder
    val fg = if (selected) accent else MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(if (selected) 1.5.dp else 0.8.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = if (compact) 10.dp else 13.dp),
        contentAlignment = Alignment.Center
    ) {
        if (compact) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(18.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = fg)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = fg)
                if (selected) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
