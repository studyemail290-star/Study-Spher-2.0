package com.example.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    DARK, LIGHT, SYSTEM
}

data class ExtendedColors(
    val secondarySurface: Color,
    val cardBorder: Color,
    val subtleBorder: Color,
    val mutedText: Color,
    val success: Color,
    val warning: Color,
    val cyan: Color,
    val electricBlue: Color,
    val isDark: Boolean
)

val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        secondarySurface = CosmicSecondarySurface,
        cardBorder = CosmicCardBorder,
        subtleBorder = CosmicSubtleBorder,
        mutedText = DarkOnSurfaceMuted,
        success = SemanticSuccess,
        warning = SemanticWarning,
        cyan = AccentCyan,
        electricBlue = ElectricBlue,
        isDark = true
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2D1E5F),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1A2D5A),
    onSecondaryContainer = Color(0xFFD6E4FF),
    tertiary = AccentCyan,
    onTertiary = Color(0xFF002026),
    tertiaryContainer = Color(0xFF0C3644),
    onTertiaryContainer = Color(0xFFBDF4FF),
    background = CosmicBackground,
    onBackground = DarkOnBackground,
    surface = CosmicSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = CosmicSecondarySurface,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = Color(0xFF343E63),
    outlineVariant = Color(0xFF202744),
    error = SemanticError,
    onError = Color.White,
    errorContainer = Color(0xFF4C1118),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF7C3AED),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = Color(0xFF2563EB),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFFAFE),
    onTertiaryContainer = Color(0xFF164E63),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSecondarySurface,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

val StudySphereShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object StudySphereTheme {
    val extended: ExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalExtendedColors.current
}

@Composable
fun StudySphereTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extended = if (isDark) {
        ExtendedColors(
            secondarySurface = CosmicSecondarySurface,
            cardBorder = CosmicCardBorder,
            subtleBorder = CosmicSubtleBorder,
            mutedText = DarkOnSurfaceMuted,
            success = SemanticSuccess,
            warning = SemanticWarning,
            cyan = AccentCyan,
            electricBlue = ElectricBlue,
            isDark = true
        )
    } else {
        ExtendedColors(
            secondarySurface = LightSecondarySurface,
            cardBorder = LightCardBorder,
            subtleBorder = Color(0x140F172A),
            mutedText = LightOnSurfaceMuted,
            success = Color(0xFF16A34A),
            warning = Color(0xFFD97706),
            cyan = Color(0xFF0891B2),
            electricBlue = Color(0xFF2563EB),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudySphereTypography,
            shapes = StudySphereShapes,
            content = content
        )
    }
}
