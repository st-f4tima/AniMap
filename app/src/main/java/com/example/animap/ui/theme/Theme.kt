package com.example.animap.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val AniMapLightColorScheme = lightColorScheme(
    primary = BrandTeal,
    onPrimary = InkBrown,
    primaryContainer = BrandTealTint,
    onPrimaryContainer = InkBrown,

    secondary = BrandOrange,
    onSecondary = InkBrown,
    secondaryContainer = BrandSand,
    onSecondaryContainer = InkBrown,

    tertiary = BrandAmber,
    onTertiary = InkBrown,
    tertiaryContainer = WarningContainer,
    onTertiaryContainer = InkBrown,

    background = Cream,
    onBackground = InkBrown,

    surface = SurfaceWhite,
    onSurface = InkBrown,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceMid,
    surfaceContainerHigh = SurfaceHigh,

    outline = OutlineBrown,
    outlineVariant = OutlineSoft,

    error = ErrorRed,
    onError = SurfaceWhite,
    errorContainer = ErrorRedTint,
    onErrorContainer = ErrorRed,
)

@Composable
fun AniMapTheme(
    content: @Composable () -> Unit
) {
    // Light only for now; dynamic color is intentionally off so the brand palette always shows.
    MaterialTheme(
        colorScheme = AniMapLightColorScheme,
        typography = Typography,
        content = content
    )
}