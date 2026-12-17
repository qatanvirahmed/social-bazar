package com.socialbazar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = BrandOrange,
    onPrimary = SurfaceWhite,
    primaryContainer = BrandOrangeContainer,
    onPrimaryContainer = BrandOrangeDark,
    secondary = BrandTeal,
    onSecondary = SurfaceWhite,
    secondaryContainer = BrandTealContainer,
    onSecondaryContainer = BrandTealDark,
    background = SurfaceOffWhite,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceOffWhite,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceBorder,
    error = StatusDanger,
    errorContainer = StatusDangerContainer
)

@Composable
fun SocialBazarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = SocialBazarTypography,
        content = content
    )
}
