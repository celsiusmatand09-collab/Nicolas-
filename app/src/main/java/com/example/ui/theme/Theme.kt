package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BurgundyPrimary,
    onPrimary = Color.White,
    primaryContainer = BurgundyContainer,
    onPrimaryContainer = OnBurgundyContainer,
    secondary = SacredGoldDeep,
    onSecondary = Color.White,
    secondaryContainer = SacredGoldContainer,
    onSecondaryContainer = OnSacredGoldContainer,
    tertiary = CathedralTeal,
    onTertiary = Color.White,
    tertiaryContainer = CathedralTealContainer,
    onTertiaryContainer = Color(0xFF0A2724),
    background = ParchmentBackground,
    onBackground = InkOnParchment,
    surface = ParchmentSurface,
    onSurface = InkOnParchment,
    surfaceVariant = ParchmentSurfaceHigh,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = ParchmentSurfaceLow,
    surfaceContainer = ParchmentSurfaceLow,
    surfaceContainerHigh = ParchmentSurfaceHigh,
    surfaceContainerHighest = ParchmentSurfaceHighest,
    outline = ParchmentOutline,
    outlineVariant = Color(0xFFE7DFD2),
    error = DangerRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = BurgundyDarkPrimary,
    onPrimary = Color(0xFF4D0A14),
    primaryContainer = BurgundyDarkContainer,
    onPrimaryContainer = Color(0xFFFFDADE),
    secondary = SacredGoldDark,
    onSecondary = Color(0xFF3E2C00),
    secondaryContainer = SacredGoldDarkContainer,
    onSecondaryContainer = Color(0xFFFBE2A6),
    tertiary = CathedralTealDark,
    onTertiary = Color(0xFF083531),
    tertiaryContainer = Color(0xFF1A4B47),
    onTertiaryContainer = Color(0xFFBDEAE5),
    background = ObsidianBackground,
    onBackground = IvoryOnObsidian,
    surface = ObsidianSurface,
    onSurface = IvoryOnObsidian,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = IvoryMuted,
    surfaceContainerLowest = Color(0xFF0E0C0B),
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurfaceLow,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF39312D),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ChoraleSaintNicolasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
