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
        glassSurface = Color.White,
        glassSurfaceElevated = Color.White,
        glassBorder = LightOutline,
        glassHighlight = Color(0xFFF5F5F7),
        warmGlow = MonkOrangePrimary.copy(alpha = 0.08f),
        navIslandSurface = Color(0xFFF5F5F7).copy(alpha = 0.88f),
        successText = SuccessEmerald,
        warningText = WarningAmber,
        errorText = ErrorCrimson,
        infoText = MonkOrangePrimary,
        isDark = false
    )
}

private val LightColors = lightColorScheme(
    primary = MonkOrangePrimary,
    onPrimary = Color.White,
    primaryContainer = MonkCoralSoft,
    onPrimaryContainer = MonkOrangeDeep,
    secondary = MonkOrangePrimary,
    onSecondary = Color.White,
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
    primaryContainer = Color(0xFF4A1D06),
    onPrimaryContainer = Color(0xFFFFEAE0),
    secondary = MonkOrangeVibrant,
    onSecondary = Color.White,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = MonkAmberAccent,
    onTertiary = Color(0xFF1D1D1F),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = DarkSurfaceContainer,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutline.copy(alpha = 0.70f),
    error = ErrorCrimsonDark,
    onError = Color(0xFF380502)
)

val MonkShapes = Shapes(
    extraSmall = RoundedCornerShape(5.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp)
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
            glassSurface = Color(0xFF272729),
            glassSurfaceElevated = Color(0xFF2A2A2C),
            glassBorder = Color.White.copy(alpha = 0.12f),
            glassHighlight = Color.White.copy(alpha = 0.06f),
            warmGlow = MonkOrangeVibrant.copy(alpha = 0.12f),
            navIslandSurface = Color(0xFF1C1C1E).copy(alpha = 0.90f),
            successText = SuccessEmeraldDark,
            warningText = WarningAmberDark,
            errorText = ErrorCrimsonDark,
            infoText = MonkOrangeVibrant,
            isDark = true
        )
    } else {
        MonkGlassPalette(
            glassSurface = Color.White,
            glassSurfaceElevated = Color.White,
            glassBorder = LightOutline,
            glassHighlight = Color(0xFFF5F5F7),
            warmGlow = MonkOrangePrimary.copy(alpha = 0.08f),
            navIslandSurface = Color(0xFFF5F5F7).copy(alpha = 0.88f),
            successText = SuccessEmerald,
            warningText = WarningAmber,
            errorText = ErrorCrimson,
            infoText = MonkOrangePrimary,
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
