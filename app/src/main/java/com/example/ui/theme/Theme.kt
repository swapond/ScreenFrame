package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ScreenFrameColorScheme = darkColorScheme(
    primary = IceBlue,
    onPrimary = ObsidianDeep,
    primaryContainer = SurfaceElevated,
    onPrimaryContainer = IceBlue,
    secondary = VioletAccent,
    onSecondary = ObsidianDeep,
    secondaryContainer = SurfaceCard,
    onSecondaryContainer = VioletAccent,
    tertiary = SuccessMint,
    onTertiary = ObsidianDeep,
    background = Obsidian,
    onBackground = PlatinumWhite,
    surface = SurfaceObsidian,
    onSurface = PlatinumWhite,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = SilverText,
    outline = GlassRimBright,
    outlineVariant = GlassRimSubtle,
    error = DangerCoral,
    onError = ObsidianDeep
)

val ScreenFrameShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun ScreenFrameTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ScreenFrameColorScheme,
        typography = ScreenFrameTypography,
        shapes = ScreenFrameShapes,
        content = content
    )
}
