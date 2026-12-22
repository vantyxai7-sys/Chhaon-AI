package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorWarmTint = androidx.compose.ui.graphics.Color(0xFFF6E7DB)
private val ColorWarmDark = androidx.compose.ui.graphics.Color(0xFF543018)
private val ColorContainerHigh = androidx.compose.ui.graphics.Color(0xFFE9EFE7)
private val ColorContainerHighest = androidx.compose.ui.graphics.Color(0xFFE1E8DF)
private val ColorDarkEarthContainer = androidx.compose.ui.graphics.Color(0xFF3E291C)
private val ColorDarkHighest = androidx.compose.ui.graphics.Color(0xFF284035)

private val ChhaonLightColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = PureSurface,
    primaryContainer = SoftLime,
    onPrimaryContainer = DeepForest,
    secondary = Leaf,
    onSecondary = PureSurface,
    secondaryContainer = SurfaceMuted,
    onSecondaryContainer = PrimaryText,
    tertiary = Earth,
    onTertiary = PureSurface,
    tertiaryContainer = ColorWarmTint,
    onTertiaryContainer = ColorWarmDark,
    background = WarmBackground,
    onBackground = PrimaryText,
    surface = PureSurface,
    onSurface = PrimaryText,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = SecondaryText,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder,
    error = StatusError,
    onError = PureSurface,
    surfaceContainerLowest = PureSurface,
    surfaceContainerLow = WarmBackground,
    surfaceContainer = SurfaceMuted,
    surfaceContainerHigh = ColorContainerHigh,
    surfaceContainerHighest = ColorContainerHighest
)

private val ChhaonDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSurfaceContainer,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = DarkTertiary,
    onTertiary = DarkOnPrimary,
    tertiaryContainer = ColorDarkEarthContainer,
    onTertiaryContainer = DarkTextPrimary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = StatusError,
    onError = PureSurface,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = ColorDarkHighest
)

val ChhaonShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Composable
fun ChhaonTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDark) ChhaonDarkColorScheme else ChhaonLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ChhaonTypography,
        shapes = ChhaonShapes,
        content = content
    )
}
