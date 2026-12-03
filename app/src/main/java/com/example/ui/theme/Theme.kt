package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VrataDarkColorScheme = darkColorScheme(
    primary = MoltenAmber,
    onPrimary = ObsidianVoid,
    primaryContainer = ColorTokens.AmberContainer,
    onPrimaryContainer = ParchmentIvory,
    secondary = SpectralCyan,
    onSecondary = ObsidianVoid,
    secondaryContainer = ColorTokens.CyanContainer,
    onSecondaryContainer = ParchmentIvory,
    tertiary = ChronoViolet,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = ParchmentIvory,
    surface = ObsidianSurface,
    onSurface = ParchmentIvory,
    surfaceVariant = CharcoalStone,
    onSurfaceVariant = MistGray,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = CharcoalStone,
    surfaceContainerHigh = AshSlate,
    outline = BorderRune,
    outlineVariant = ColorTokens.SubtleOutline,
    error = CrimsonEmber,
    onError = ParchmentIvory
)

private object ColorTokens {
    val AmberContainer = androidx.compose.ui.graphics.Color(0xFF3B2810)
    val CyanContainer = androidx.compose.ui.graphics.Color(0xFF103234)
    val SubtleOutline = androidx.compose.ui.graphics.Color(0xFF282A38)
}

val VrataShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun VrataPeplaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VrataDarkColorScheme,
        typography = VrataTypography,
        shapes = VrataShapes,
        content = content
    )
}
