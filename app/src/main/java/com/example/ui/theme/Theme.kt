package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Immutable
data class MonkGlassPalette(
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val warmGlow: Color,
    val navIslandSurface: Color,
    val successText: Color,
    val warningText: Color,
    val errorText: Color,
    val infoText: Color,
    val isDark: Boolean
)

val LocalMonkGlass = staticCompositionLocalOf {
    MonkGlassPalette(
        glassSurface = Color.White.copy(alpha = 0.82f),
        glassSurfaceElevated = Color.White.copy(alpha = 0.95f),
        glassBorder = Color(0xFFFFAE82).copy(alpha = 0.36f),
        glassHighlight = Color(0xFFFFE5D6).copy(alpha = 0.55f),
        warmGlow = MonkOrangePrimary.copy(alpha = 0.15f),
        navIslandSurface = Color(0xFFFFFFFF).copy(alpha = 0.95f),
        successText = SuccessEmerald,
        warningText = WarningAmber,
        errorText = ErrorCrimson,
        infoText = InfoCobalt,
        isDark = false
    )
}

private val LightColors = lightColorScheme(
    primary = MonkOrangePrimary,
    onPrimary = Color.White,
    primaryContainer = MonkCoralSoft,
    onPrimaryContainer = MonkOrangeDeep,
    secondary = MonkAmberAccent,
    onSecondary = LightTextPrimary,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightTextPrimary,
    tertiary = MonkOrangeDeep,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceContainer,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutline.copy(alpha = 0.65f),
    error = ErrorCrimson,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = MonkOrangeVibrant,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF6B2806),
    onPrimaryContainer = Color(0xFFFFE7D9),
    secondary = MonkAmberAccent,
    onSecondary = Color(0xFF241100),
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = MonkAmberAccent,
    onTertiary = Color(0xFF241100),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = Color(0xFF110C09),
    surfaceContainerLow = DarkSurfaceContainer,
    surfaceContainer = Color(0xFF2D211B),
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutline.copy(alpha = 0.70f),
    error = ErrorCrimsonDark,
    onError = Color(0xFF380502)
)

val MonkShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PdfMonkTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColors else LightColors
    val glassPalette = if (isDark) {
        MonkGlassPalette(
            glassSurface = Color(0xFF2C201A).copy(alpha = 0.90f),
            glassSurfaceElevated = Color(0xFF392921).copy(alpha = 0.95f),
            glassBorder = Color(0xFFFFC29E).copy(alpha = 0.36f),
            glassHighlight = Color(0xFFFF9655).copy(alpha = 0.18f),
            warmGlow = MonkOrangePrimary.copy(alpha = 0.24f),
            navIslandSurface = Color(0xFF261B15).copy(alpha = 0.96f),
            successText = SuccessEmeraldDark,
            warningText = WarningAmberDark,
            errorText = ErrorCrimsonDark,
            infoText = InfoCobaltDark,
            isDark = true
        )
    } else {
        MonkGlassPalette(
            glassSurface = Color.White.copy(alpha = 0.82f),
            glassSurfaceElevated = Color.White.copy(alpha = 0.95f),
            glassBorder = Color(0xFFFFAE82).copy(alpha = 0.36f),
            glassHighlight = Color(0xFFFFE5D6).copy(alpha = 0.55f),
            warmGlow = MonkOrangePrimary.copy(alpha = 0.15f),
            navIslandSurface = Color(0xFFFFFFFF).copy(alpha = 0.95f),
            successText = SuccessEmerald,
            warningText = WarningAmber,
            errorText = ErrorCrimson,
            infoText = InfoCobalt,
            isDark = false
        )
    }

    CompositionLocalProvider(
        LocalMonkGlass provides glassPalette,
        LocalContentColor provides colorScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MonkTypography,
            shapes = MonkShapes,
            content = {
                CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                    content()
                }
            }
        )
    }
}
