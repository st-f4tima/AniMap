package com.example.animap.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = BrandOrange,
    onPrimary = Color(0xFF2B1600),
    primaryContainer = Color(0xFFFFDCC2),
    onPrimaryContainer = Color(0xFF3A1B00),
    secondary = BrandTeal,
    onSecondary = Color(0xFF00201E),
    secondaryContainer = Color(0xFFCBEFEC),
    onSecondaryContainer = Color(0xFF00201E),
    tertiary = BrandYellow,
    onTertiary = Color(0xFF2E2200),
    tertiaryContainer = Color(0xFFFFEFC2),
    onTertiaryContainer = Color(0xFF2E2200),
    background = Cream,
    onBackground = InkBrown,
    surface = Cream,
    onSurface = InkBrown,
    onSurfaceVariant = InkBrownSoft,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceMid,
    surfaceContainerHigh = SurfaceHigh,
    outline = OutlineBrown,
    outlineVariant = OutlineSoft,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainer,
    onErrorContainer = Color(0xFF410002),
)

@Composable
fun AniMapTheme(content: @Composable () -> Unit) {
    // Light only for now; dynamic color is intentionally off so the brand palette always shows.
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}