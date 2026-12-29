package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkAmberAccent
import com.example.ui.theme.MonkOrangeDeep
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.MonkOrangeVibrant
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MonkBackgroundAura(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            content()
        }
    }
}

@Composable
fun GlassBentoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 18.dp,
    elevated: Boolean = false,
    testTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalMonkGlass.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed && onClick != null -> 0.975f
            isHovered && onClick != null -> 1.008f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bento_bounce"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val hairlineColor = if (isHovered && onClick != null) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.36f else 0.55f)
    }
    val cardFill = if (elevated || isHovered) glass.glassSurfaceElevated else glass.glassSurface
    val neutralShadow = Color.Black.copy(
        alpha = when {
            glass.isDark && (elevated || isHovered) -> 0.30f
            glass.isDark -> 0.16f
            elevated || isHovered -> 0.055f
            else -> 0.025f
        }
    )

    val baseModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)

    Box(
        modifier = baseModifier
            .shadow(
                elevation = if (elevated || isHovered) 2.dp else 0.dp,
                shape = shape,
                ambientColor = neutralShadow,
                spotColor = neutralShadow
            )
            .clip(shape)
            .background(cardFill)
            .border(width = 0.5.dp, color = hairlineColor, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier
                        .hoverable(interactionSource = interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick
                        )
                } else {
                    Modifier
                }
            )
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Column(content = content)
        }
    }
}

@Composable
fun MonkSearchPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val glass = LocalMonkGlass.current
    val shape = RoundedCornerShape(16.dp)
    val fill = if (glass.isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.04f)
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(
                width = 0.5.dp,
                color = if (glass.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.05f),
                shape = shape
            )
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            shape = shape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                cursorColor = MaterialTheme.colorScheme.primary,
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                unfocusedBorderColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )
    }
}

@Composable
fun MonkPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "primary_btn_bounce"
    )

    val shape = CircleShape
    val fill = if (enabled) {
        MonkOrangePrimary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    }
    val fgColor = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fill)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides fgColor) {
            ProvideTextStyle(
                value = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    content = content
                )
            }
        }
    }
}

@Composable
fun MonkGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 11.dp),
    content: @Composable RowScope.() -> Unit
) {
    val glass = LocalMonkGlass.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_btn_bounce"
    )
    val shape = CircleShape
    val accent = if (glass.isDark) MonkOrangeVibrant else MonkOrangePrimary
    val fill = Color.Transparent
    val borderColor = if (enabled) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val fgColor = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fill)
            .border(1.dp, borderColor, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides fgColor) {
            ProvideTextStyle(value = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    content = content
                )
            }
        }
    }
}

@Composable
fun MonkIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    iconSize: Dp = 22.dp,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val glass = LocalMonkGlass.current
    val readableAccent = if (glass.isDark) lerp(accent, Color.White, 0.36f) else accent
    val shape = RoundedCornerShape(size * 0.32f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = if (glass.isDark) 0.32f else 0.18f),
                        MonkAmberAccent.copy(alpha = if (glass.isDark) 0.16f else 0.08f)
                    )
                )
            )
            .border(1.dp, readableAccent.copy(alpha = if (glass.isDark) 0.42f else 0.28f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = readableAccent,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun MonkSquircleIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    active: Boolean = false,
    enabled: Boolean = true
) {
    val glass = LocalMonkGlass.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "squircle_btn"
    )
    val restFill = if (glass.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF1F1611).copy(alpha = 0.05f)
    val restBorder = if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF1F1611).copy(alpha = 0.07f)
    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.38f
            }
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = false),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    else restFill
                )
                .border(
                    width = 0.6.dp,
                    color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.36f) else restBorder,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) MaterialTheme.colorScheme.primary else tint,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

data class NavIslandItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun FloatingIslandBottomBar(
    items: List<NavIslandItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    centerActionIcon: ImageVector? = null,
    centerActionLabel: String = "Scan",
    onCenterAction: (() -> Unit)? = null
) {
    val glass = LocalMonkGlass.current
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val barShadow = if (glass.isDark) Color.Black.copy(alpha = 0.42f) else Color(0xFF1F1611).copy(alpha = 0.10f)
        val barBorder = if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF1F1611).copy(alpha = 0.08f)
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = barShadow,
                        spotColor = barShadow
                    )
                    .border(0.7.dp, barBorder, RoundedCornerShape(30.dp)),
                shape = RoundedCornerShape(30.dp),
                color = glass.navIslandSurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val isSelected = item.id == selectedId
                        val tabWeight by animateFloatAsState(
                            targetValue = if (isSelected) 1.38f else 0.87f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "nav_weight"
                        )
                        val pillColor by animateColorAsState(
                            targetValue = when {
                                isSelected && glass.isDark -> glass.accentVibrant.copy(alpha = 0.22f)
                                isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                                else -> Color.Transparent
                            },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "nav_pill"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = when {
                                isSelected && glass.isDark -> glass.accentVibrant
                                isSelected -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "nav_fg"
                        )
                        val bounceScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.0f else 0.96f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "nav_scale"
                        )

                        Box(
                            modifier = Modifier
                                .weight(tabWeight)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleX = bounceScale
                                    scaleY = bounceScale
                                }
                                .clip(RoundedCornerShape(24.dp))
                                .background(pillColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            0.6.dp,
                                            contentColor.copy(alpha = if (glass.isDark) 0.28f else 0.18f),
                                            RoundedCornerShape(24.dp)
                                        )
                                    } else Modifier
                                )
                                .testTag("nav_${item.id}")
                                .clickable {
                                    if (!isSelected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(item.id)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .animateContentSize(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                    .padding(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                AnimatedVisibility(
                                    visible = isSelected,
                                    enter = fadeIn(tween(180)) + expandHorizontally(spring(dampingRatio = Spring.DampingRatioLowBouncy)),
                                    exit = fadeOut(tween(120)) + shrinkHorizontally(spring(stiffness = Spring.StiffnessMedium))
                                ) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (centerActionIcon != null && onCenterAction != null) {
                val actionInteraction = remember { MutableInteractionSource() }
                val actionPressed by actionInteraction.collectIsPressedAsState()
                val actionScale by animateFloatAsState(
                    targetValue = if (actionPressed) 0.90f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "side_scan_scale"
                )
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = actionScale
                            scaleY = actionScale
                        }
                        .shadow(
                            elevation = 14.dp,
                            shape = CircleShape,
                            ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                            spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(glass.accentVibrant, MaterialTheme.colorScheme.primary)
                            )
                        )
                        .border(
                            1.5.dp,
                            if (glass.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.85f),
                            CircleShape
                        )
                        .testTag("nav_center_scan")
                        .clickable(
                            interactionSource = actionInteraction,
                            indication = androidx.compose.material3.ripple(color = Color.White),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCenterAction()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = centerActionIcon,
                        contentDescription = centerActionLabel,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MonkProgressBar(
    progress: Float,
    modifier: Modifier = Modifier
) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape),
        color = MonkOrangePrimary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        strokeCap = StrokeCap.Round
    )
}

@Composable
fun MonkTagBadge(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val glass = LocalMonkGlass.current
    val readableText = if (glass.isDark) lerp(accent, Color.White, 0.48f) else accent
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = if (glass.isDark) 0.24f else 0.14f))
            .border(
                0.9.dp,
                readableText.copy(alpha = if (glass.isDark) 0.45f else 0.25f),
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = readableText,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MonkGlassNavigationRail(
    items: List<NavIslandItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 14.dp, top = 12.dp, bottom = 14.dp)
            .width(92.dp)
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(30.dp),
                ambientColor = MonkOrangePrimary.copy(alpha = 0.20f),
                spotColor = MonkOrangePrimary.copy(alpha = 0.24f)
            )
            .border(1.dp, glass.glassBorder, RoundedCornerShape(30.dp)),
        shape = RoundedCornerShape(30.dp),
        color = glass.navIslandSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items.forEach { item ->
                val selected = item.id == selectedId
                val bgBrush = if (selected) {
                    Brush.linearGradient(listOf(MonkOrangeVibrant, MonkOrangePrimary, MonkOrangeDeep))
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                }
                val fg = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(bgBrush)
                        .then(
                            if (selected) Modifier.border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                            else Modifier
                        )
                        .testTag("rail_${item.id}")
                        .clickable { onSelect(item.id) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = fg,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MonkSegmentedSwitch(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segment"
) {
    val glass = LocalMonkGlass.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(14.dp)
    val trackFill = if (glass.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF1F1611).copy(alpha = 0.06f)
    val thumbShadow = if (glass.isDark) Color.Black.copy(alpha = 0.36f) else Color(0xFF1F1611).copy(alpha = 0.09f)
    Row(
        modifier = modifier
            .clip(shape)
            .background(trackFill)
            .border(
                0.6.dp,
                if (glass.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1F1611).copy(alpha = 0.05f),
                shape
            )
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val bgColor by animateColorAsState(
                targetValue = when {
                    selected && glass.isDark -> Color(0xFF3E3028)
                    selected -> Color.White
                    else -> Color.Transparent
                },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "seg_bg"
            )
            val fgColor by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "seg_fg"
            )
            val segScale by animateFloatAsState(
                targetValue = if (selected) 1.0f else 0.97f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "seg_scale"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .graphicsLayer {
                        scaleX = segScale
                        scaleY = segScale
                    }
                    .then(
                        if (selected) {
                            Modifier.shadow(
                                elevation = 3.dp,
                                shape = RoundedCornerShape(11.dp),
                                ambientColor = thumbShadow,
                                spotColor = thumbShadow
                            )
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(11.dp))
                    .background(bgColor)
                    .then(
                        if (selected) Modifier.border(
                            0.6.dp,
                            if (glass.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.04f),
                            RoundedCornerShape(11.dp)
                        )
                        else Modifier
                    )
                    .clickable {
                        if (!selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(idx)
                    }
                    .testTag("${testTagPrefix}_$idx")
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MonkStepProgressHeader(
    steps: List<String>,
    activeStepIndex: Int,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(glass.glassSurface)
            .border(1.dp, glass.glassBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, label ->
            val done = idx < activeStepIndex
            val current = idx == activeStepIndex
            val pillColor = when {
                current -> MonkOrangePrimary
                done -> glass.successText
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val pillTextColor = when {
                current -> Color.White
                done -> if (glass.isDark) Color(0xFF0A2416) else Color.White
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val textColor = when {
                current -> MaterialTheme.colorScheme.onSurface
                done -> glass.successText
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(pillColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = pillTextColor
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MonkSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionTestTag: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (badgeText != null) {
                    MonkTagBadge(text = badgeText)
                }
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier
            ) {
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun MonkSelectableTile(
    selected: Boolean,
    onClick: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    badge: String? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    testTag: String? = null
) {
    val glass = LocalMonkGlass.current
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else glass.glassBorder,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tile_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = if (glass.isDark) 0.16f else 0.09f) else glass.glassSurfaceElevated,
        label = "tile_bg"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.01f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tile_scale"
    )
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor)
            .border(width = if (selected) 1.6.dp else 1.dp, color = borderColor, shape = shape)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                MonkIconBadge(
                    icon = icon,
                    contentDescription = null,
                    size = 38.dp,
                    iconSize = 18.dp,
                    accent = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (badge != null) {
                        MonkTagBadge(text = badge, accent = accent)
                    }
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = if (selected) "Selected" else null,
                tint = if (selected) accent else glass.glassBorder,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun MonkGroupedSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    showDivider: Boolean = true
) {
    val glass = LocalMonkGlass.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp)
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null) {
                MonkIconBadge(
                    icon = icon,
                    contentDescription = null,
                    size = 36.dp,
                    iconSize = 18.dp,
                    accent = accent
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.6.dp, color = glass.glassBorder.copy(alpha = 0.55f))
        }
    }
}

@Composable
fun MonkQuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    testTag: String? = null
) {
    GlassBentoCard(
        onClick = onClick,
        cornerRadius = 18.dp,
        elevated = true,
        modifier = modifier,
        testTag = testTag
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MonkIconBadge(
                icon = icon,
                contentDescription = label,
                size = 38.dp,
                iconSize = 19.dp,
                accent = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

data class MonkGroupedActionItem(
    val icon: ImageVector,
    val label: String,
    val subtitle: String? = null,
    val accent: Color,
    val testTag: String? = null,
    val onClick: () -> Unit
)

/**
 * Calm Apple-inspired grouped action card with header title, compact subtitle,
 * optional right-aligned saffron pill CTA, and a 4-up row of outlined sub-tiles.
 */
@Composable
fun MonkGroupedActionCard(
    title: String,
    subtitle: String,
    actions: List<MonkGroupedActionItem>,
    modifier: Modifier = Modifier,
    primaryCtaLabel: String? = null,
    primaryCtaIcon: ImageVector? = null,
    primaryCtaTestTag: String? = null,
    onPrimaryCta: (() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null
) {
    GlassBentoCard(
        elevated = true,
        cornerRadius = 26.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (primaryCtaLabel != null && onPrimaryCta != null) {
                    Spacer(Modifier.width(10.dp))
                    MonkPrimaryButton(
                        onClick = onPrimaryCta,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = if (primaryCtaTestTag != null) Modifier.testTag(primaryCtaTestTag) else Modifier
                    ) {
                        if (primaryCtaIcon != null) {
                            Icon(primaryCtaIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(primaryCtaLabel, maxLines = 1)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                actions.forEach { action ->
                    MonkQuickActionTile(
                        icon = action.icon,
                        label = action.label,
                        subtitle = action.subtitle,
                        accent = action.accent,
                        onClick = action.onClick,
                        modifier = Modifier.weight(1f),
                        testTag = action.testTag
                    )
                }
            }

            footer?.invoke()
        }
    }
}

@Composable
fun MonkPasswordStrengthBar(
    password: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    val score = remember(password) {
        var s = 0
        if (password.length >= 6) s++
        if (password.length >= 10) s++
        if (password.any { it.isDigit() } && password.any { it.isLetter() }) s++
        if (password.any { !it.isLetterOrDigit() }) s++
        s
    }
    val label = when {
        password.isEmpty() -> "Enter a passphrase"
        score <= 1 -> "Weak"
        score == 2 -> "Fair"
        score == 3 -> "Strong"
        else -> "Fortress"
    }
    val barColor = when {
        password.isEmpty() -> glass.glassBorder
        score <= 1 -> glass.errorText
        score == 2 -> MonkAmberAccent
        else -> glass.successText
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Encryption Strength", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = barColor)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(4) { idx ->
                val filled = password.isNotEmpty() && idx < score.coerceAtLeast(1)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(if (filled) barColor else MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }
    }
}

@Composable
fun MonkOneLineStat(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
    testTag: String? = null
) {
    val glass = LocalMonkGlass.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(shape)
            .background(glass.glassSurface.copy(alpha = if (glass.isDark) 0.58f else 0.72f))
            .border(0.7.dp, glass.glassBorder.copy(alpha = 0.6f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun MonkGlassToastPill(
    data: SnackbarData,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    val msg = data.visuals.message
    val lower = msg.lowercase()
    val isError = lower.contains("fail") || lower.contains("error") || lower.contains("unable") ||
        lower.contains("invalid") || lower.contains("wrong") || lower.contains("could not") ||
        lower.contains("couldn't") || lower.contains("missing") || lower.contains("empty")
    val isSuccess = !isError && (
        lower.contains("saved") || lower.contains("copied") || lower.contains("done") ||
            lower.contains("success") || lower.contains("created") || lower.contains("merged") ||
            lower.contains("split") || lower.contains("exported") || lower.contains("ready") ||
            lower.contains("unlocked") || lower.contains("protected") || lower.contains("encrypted") ||
            lower.contains("updated") || lower.contains("moved") || lower.contains("added") ||
            lower.contains("deleted") || lower.contains("imported")
        )
    val accent = when {
        isError -> MaterialTheme.colorScheme.error
        isSuccess -> Color(0xFF10B981)
        else -> MaterialTheme.colorScheme.primary
    }
    val icon = when {
        isError -> Icons.Rounded.ErrorOutline
        isSuccess -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.Info
    }
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = glass.navIslandSurface.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        modifier = modifier
            .padding(horizontal = 16.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = if (glass.isDark) 0.55f else 0.35f), shape)
            .clip(shape)
            .clickable { data.dismiss() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (data.visuals.actionLabel != null) {
                TextButton(
                    onClick = { data.performAction() },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = data.visuals.actionLabel.orEmpty(),
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss notification",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Quiet-luxury pill chip replacing stock Material FilterChip.
 * Soft neutral fill at rest, crisp saffron accent with haptic bounce when selected.
 */
@Composable
fun MonkPillChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val glass = LocalMonkGlass.current
    val haptic = LocalHapticFeedback.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) MonkOrangePrimary else if (glass.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF1F1611).copy(alpha = 0.05f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pill_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        label = "pill_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color.White.copy(alpha = 0.25f) else if (glass.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF1F1611).copy(alpha = 0.08f),
        label = "pill_border"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.0f else 0.98f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pill_scale"
    )
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(bgColor)
            .border(0.7.dp, borderColor, shape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Soft-filled borderless text field replacing stock boxy OutlinedTextField.
 */
@Composable
fun MonkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 8
) {
    val glass = LocalMonkGlass.current
    val shape = RoundedCornerShape(16.dp)
    val fill = if (glass.isDark) Color.White.copy(alpha = 0.06f) else Color(0xFF1F1611).copy(alpha = 0.04f)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(18.dp)) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = shape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = fill,
            unfocusedContainerColor = fill,
            focusedBorderColor = MonkOrangePrimary.copy(alpha = 0.72f),
            unfocusedBorderColor = Color.Transparent,
            cursorColor = MonkOrangePrimary
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Sleek saffron-accented slider wrapper for calm studio controls.
 */
@Composable
fun MonkSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        colors = SliderDefaults.colors(
            thumbColor = MonkOrangePrimary,
            activeTrackColor = MonkOrangePrimary,
            inactiveTrackColor = if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF1F1611).copy(alpha = 0.10f)
        ),
        modifier = modifier
    )
}

/**
 * Subtle animated shimmer placeholder for async PDF thumbnails and loading states.
 */
@Composable
fun MonkShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp
) {
    val glass = LocalMonkGlass.current
    val transition = rememberInfiniteTransition(label = "monk_shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val base = if (glass.isDark) Color.White.copy(alpha = 0.06f) else Color(0xFF1F1611).copy(alpha = 0.05f)
    val peak = if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f)
    val brush = Brush.linearGradient(
        colors = listOf(base, peak, base),
        start = Offset(shift * 600f - 200f, 0f),
        end = Offset(shift * 600f + 160f, 120f)
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

/**
 * Fixed-height document row skeleton matching Vault/Home PDF cards to prevent layout shift.
 */
@Composable
fun MonkDocRowSkeleton(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    GlassBentoCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MonkShimmerBox(
                modifier = Modifier.size(if (compact) 38.dp else 46.dp),
                cornerRadius = if (compact) 12.dp else 15.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MonkShimmerBox(
                    modifier = Modifier.fillMaxWidth(0.62f).height(14.dp),
                    cornerRadius = 7.dp
                )
                MonkShimmerBox(
                    modifier = Modifier.fillMaxWidth(0.42f).height(11.dp),
                    cornerRadius = 6.dp
                )
                if (!compact) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MonkShimmerBox(modifier = Modifier.width(64.dp).height(18.dp), cornerRadius = 9.dp)
                        MonkShimmerBox(modifier = Modifier.width(52.dp).height(18.dp), cornerRadius = 9.dp)
                    }
                }
            }
            MonkShimmerBox(modifier = Modifier.size(28.dp), cornerRadius = 10.dp)
        }
    }
}

/**
 * Calm, consistent Brand Kit empty state with clear next actions.
 */
@Composable
fun MonkEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    GlassBentoCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        elevated = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MonkIconBadge(
                icon = icon,
                contentDescription = null,
                size = 56.dp,
                iconSize = 26.dp,
                accent = MonkOrangePrimary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if ((actionLabel != null && onAction != null) || (secondaryLabel != null && onSecondary != null)) {
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (secondaryLabel != null && onSecondary != null) {
                        MonkGlassButton(
                            onClick = onSecondary,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(secondaryLabel)
                        }
                    }
                    if (actionLabel != null && onAction != null) {
                        MonkPrimaryButton(
                            onClick = onAction,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(actionLabel)
                        }
                    }
                }
            }
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}

fun formatShortDate(millis: Long): String {
    val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}

