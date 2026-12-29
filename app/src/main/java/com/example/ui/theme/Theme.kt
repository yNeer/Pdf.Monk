package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ThemeSkin(val label: String, val subtitle: String) {
    CALM_SAFFRON("Saffron", "Warm Paper"),
    ONE_UI("One UI", "Samsung"),
    IOS_HIG("iOS", "Cupertino"),
    MATERIAL_3E("M3E", "Material 3")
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
    val isDark: Boolean,
    val accentPrimary: Color = MonkOrangePrimary,
    val accentVibrant: Color = MonkOrangeVibrant,
    val cardCornerRadius: Dp = 20.dp,
    val skin: ThemeSkin = ThemeSkin.CALM_SAFFRON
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

private val SaffronLightColors = lightColorScheme(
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

private val SaffronDarkColors = darkColorScheme(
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

// Samsung One UI tokens
private val OneUiBlue = Color(0xFF0381FE)
private val OneUiBlueDark = Color(0xFF3E9BFF)

private val OneUiLightColors = lightColorScheme(
    primary = OneUiBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF004080),
    secondary = Color(0xFF2563EB),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDEDED),
    onSecondaryContainer = Color(0xFF1A1A1A),
    tertiary = Color(0xFF0072E5),
    onTertiary = Color.White,
    background = Color(0xFFF6F6F6),
    onBackground = Color(0xFF121212),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF121212),
    surfaceVariant = Color(0xFFEEEEEE),
    onSurfaceVariant = Color(0xFF636366),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF2F2F2),
    surfaceContainerHigh = Color(0xFFEBEBEB),
    surfaceContainerHighest = Color(0xFFE6E6E6),
    outline = Color(0xFFE6E6E6),
    outlineVariant = Color(0xFFE6E6E6).copy(alpha = 0.8f),
    error = ErrorCrimson,
    onError = Color.White
)

private val OneUiDarkColors = darkColorScheme(
    primary = OneUiBlueDark,
    onPrimary = Color(0xFF002045),
    primaryContainer = Color(0xFF0A3A6E),
    onPrimaryContainer = Color(0xFFD9ECFF),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF001C3A),
    secondaryContainer = Color(0xFF252525),
    onSecondaryContainer = Color(0xFFF5F5F5),
    tertiary = Color(0xFF64B5F6),
    onTertiary = Color(0xFF001E38),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF171717),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF242424),
    onSurfaceVariant = Color(0xFFAEAEB2),
    surfaceContainerLowest = Color(0xFF0B0B0B),
    surfaceContainerLow = Color(0xFF171717),
    surfaceContainer = Color(0xFF202020),
    surfaceContainerHigh = Color(0xFF282828),
    surfaceContainerHighest = Color(0xFF313131),
    outline = Color(0xFF2E2E2E),
    outlineVariant = Color(0xFF2E2E2E).copy(alpha = 0.9f),
    error = ErrorCrimsonDark,
    onError = Color(0xFF380502)
)

// Apple iOS (HIG) tokens
private val IosBlue = Color(0xFF007AFF)
private val IosBlueDark = Color(0xFF0A84FF)

private val IosLightColors = lightColorScheme(
    primary = IosBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9EBFF),
    onPrimaryContainer = Color(0xFF003B7D),
    secondary = Color(0xFF5E5CE6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E5EA),
    onSecondaryContainer = Color(0xFF1C1C1E),
    tertiary = Color(0xFF32ADE6),
    onTertiary = Color.White,
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF1C1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFEFEFF4),
    onSurfaceVariant = Color(0xFF6C6C70),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9F9FB),
    surfaceContainer = Color(0xFFF2F2F7),
    surfaceContainerHigh = Color(0xFFE5E5EA),
    surfaceContainerHighest = Color(0xFFD1D1D6),
    outline = Color(0xFFC6C6C8),
    outlineVariant = Color(0xFFC6C6C8).copy(alpha = 0.6f),
    error = Color(0xFFFF3B30),
    onError = Color.White
)

private val IosDarkColors = darkColorScheme(
    primary = IosBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF003E80),
    onPrimaryContainer = Color(0xFFD9ECFF),
    secondary = Color(0xFF7D7AFF),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2C2C2E),
    onSecondaryContainer = Color(0xFFF2F2F7),
    tertiary = Color(0xFF64D2FF),
    onTertiary = Color(0xFF002030),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFFAEAEB2),
    surfaceContainerLowest = Color(0xFF0C0C0E),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF242426),
    surfaceContainerHigh = Color(0xFF2C2C2E),
    surfaceContainerHighest = Color(0xFF3A3A3C),
    outline = Color(0xFF38383A),
    outlineVariant = Color(0xFF38383A).copy(alpha = 0.85f),
    error = Color(0xFFFF453A),
    onError = Color(0xFF3A0602)
)

// Android Material 3 Expressive fallback (Android 12+ uses live dynamic colors)
private val M3eFallbackLightColors = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF7D5260),
    onTertiary = Color.White,
    background = Color(0xFFFEF7FF),
    onBackground = Color(0xFF1D1B20),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1D1B20),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF3EDF7),
    surfaceContainerHigh = Color(0xFFECE6F0),
    surfaceContainerHighest = Color(0xFFE6E0E9),
    outline = Color(0xFFCAC4D0),
    outlineVariant = Color(0xFFCAC4D0).copy(alpha = 0.7f),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val M3eFallbackDarkColors = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8),
    onTertiary = Color(0xFF492532),
    background = Color(0xFF141218),
    onBackground = Color(0xFFE6E0E9),
    surface = Color(0xFF1D1B20),
    onSurface = Color(0xFFE6E0E9),
    surfaceVariant = Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
    surfaceContainerLowest = Color(0xFF0F0D13),
    surfaceContainerLow = Color(0xFF1D1B20),
    surfaceContainer = Color(0xFF211F26),
    surfaceContainerHigh = Color(0xFF2B2930),
    surfaceContainerHighest = Color(0xFF36343B),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

val MonkShapes = Shapes(
    extraSmall = RoundedCornerShape(5.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

private fun shapesForSkin(skin: ThemeSkin): Shapes = when (skin) {
    ThemeSkin.CALM_SAFFRON -> MonkShapes
    ThemeSkin.ONE_UI -> Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(30.dp)
    )
    ThemeSkin.IOS_HIG -> Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(20.dp)
    )
    ThemeSkin.MATERIAL_3E -> Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )
}

@Composable
fun PdfMonkTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeSkin: ThemeSkin = ThemeSkin.CALM_SAFFRON,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current

    val colorScheme = when (themeSkin) {
        ThemeSkin.CALM_SAFFRON -> if (isDark) SaffronDarkColors else SaffronLightColors
        ThemeSkin.ONE_UI -> if (isDark) OneUiDarkColors else OneUiLightColors
        ThemeSkin.IOS_HIG -> if (isDark) IosDarkColors else IosLightColors
        ThemeSkin.MATERIAL_3E -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (isDark) M3eFallbackDarkColors else M3eFallbackLightColors
            }
        }
    }

    val cardRadius = when (themeSkin) {
        ThemeSkin.CALM_SAFFRON -> 20.dp
        ThemeSkin.ONE_UI -> 26.dp
        ThemeSkin.IOS_HIG -> 14.dp
        ThemeSkin.MATERIAL_3E -> 24.dp
    }

    val vibrantAccent = when (themeSkin) {
        ThemeSkin.CALM_SAFFRON -> MonkOrangeVibrant
        ThemeSkin.ONE_UI -> OneUiBlueDark
        ThemeSkin.IOS_HIG -> IosBlueDark
        ThemeSkin.MATERIAL_3E -> colorScheme.primary.copy(alpha = 0.88f)
    }

    val glassPalette = if (isDark) {
        MonkGlassPalette(
            glassSurface = colorScheme.surface.copy(alpha = 0.92f),
            glassSurfaceElevated = colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            glassBorder = colorScheme.outline.copy(alpha = 0.42f),
            glassHighlight = colorScheme.primary.copy(alpha = 0.14f),
            warmGlow = colorScheme.primary.copy(alpha = 0.16f),
            navIslandSurface = colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
            successText = SuccessEmeraldDark,
            warningText = WarningAmberDark,
            errorText = ErrorCrimsonDark,
            infoText = InfoCobaltDark,
            isDark = true,
            accentPrimary = colorScheme.primary,
            accentVibrant = vibrantAccent,
            cardCornerRadius = cardRadius,
            skin = themeSkin
        )
    } else {
        MonkGlassPalette(
            glassSurface = colorScheme.surface.copy(alpha = 0.94f),
            glassSurfaceElevated = colorScheme.surface.copy(alpha = 0.99f),
            glassBorder = colorScheme.outline.copy(alpha = 0.62f),
            glassHighlight = colorScheme.primaryContainer.copy(alpha = 0.45f),
            warmGlow = colorScheme.primary.copy(alpha = 0.08f),
            navIslandSurface = colorScheme.surface.copy(alpha = 0.97f),
            successText = SuccessEmerald,
            warningText = WarningAmber,
            errorText = ErrorCrimson,
            infoText = InfoCobalt,
            isDark = false,
            accentPrimary = colorScheme.primary,
            accentVibrant = vibrantAccent,
            cardCornerRadius = cardRadius,
            skin = themeSkin
        )
    }

    CompositionLocalProvider(
        LocalMonkGlass provides glassPalette,
        LocalContentColor provides colorScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MonkTypography,
            shapes = shapesForSkin(themeSkin),
            content = {
                CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                    content()
                }
            }
        )
    }
}
