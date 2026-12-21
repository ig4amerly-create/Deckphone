package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

data class DeckExtendedColors(
    val liveGreen: Color,
    val surfaceElevated: Color,
    val borderSubtle: Color,
    val borderHighlight: Color,
    val isDark: Boolean
)

val LocalDeckColors = staticCompositionLocalOf {
    DeckExtendedColors(
        liveGreen = EmeraldLive,
        surfaceElevated = DeckSurfaceElevated,
        borderSubtle = DeckBorderSubtle,
        borderHighlight = DeckBorderHighlight,
        isDark = true
    )
}

private val DeckDarkColorScheme = darkColorScheme(
    primary = CyanGlow,
    onPrimary = CyanOnPrimary,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanOnContainer,
    secondary = AmberSignal,
    onSecondary = AmberOnSecondary,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOnContainer,
    tertiary = EmeraldLive,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = DeckSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DeckSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = Color(0xFF10141C),
    surfaceContainer = DeckSurface,
    surfaceContainerHigh = DeckSurfaceVariant,
    surfaceContainerHighest = DeckSurfaceElevated,
    outline = DeckBorderHighlight,
    outlineVariant = DeckBorderSubtle,
    error = CoralAlert,
    errorContainer = CoralContainer,
    onErrorContainer = Color(0xFFFFD9DF)
)

private val DeckLightColorScheme = lightColorScheme(
    primary = CyanDeep,
    onPrimary = Color.White,
    primaryContainer = CyanLightContainer,
    onPrimaryContainer = CyanLightOnContainer,
    secondary = AmberDeep,
    onSecondary = Color.White,
    secondaryContainer = AmberLightContainer,
    onSecondaryContainer = AmberLightOnContainer,
    tertiary = Color(0xFF059669),
    background = AluminumBg,
    onBackground = TextPrimaryLight,
    surface = AluminumSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = AluminumSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = AluminumSurface,
    surfaceContainerHigh = AluminumSurfaceVariant,
    surfaceContainerHighest = Color(0xFFDCE3ED),
    outline = AluminumBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

private val DeckShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DeckPCTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) DeckDarkColorScheme else DeckLightColorScheme
    val extendedColors = if (useDark) {
        DeckExtendedColors(
            liveGreen = EmeraldLive,
            surfaceElevated = DeckSurfaceElevated,
            borderSubtle = DeckBorderSubtle,
            borderHighlight = DeckBorderHighlight,
            isDark = true
        )
    } else {
        DeckExtendedColors(
            liveGreen = Color(0xFF059669),
            surfaceElevated = Color(0xFFF8FAFC),
            borderSubtle = Color(0xFFE2E8F0),
            borderHighlight = Color(0xFFCBD5E1),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalDeckColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DeckTypography,
            shapes = DeckShapes,
            content = content
        )
    }
}
