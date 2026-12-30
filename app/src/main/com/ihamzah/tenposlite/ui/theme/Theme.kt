package com.ihamzah.tenposlite.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TenPosLightScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = CardWhite,
    primaryContainer = MintSoft,
    onPrimaryContainer = MintText,
    secondary = ForestGreenLight,
    onSecondary = CardWhite,
    secondaryContainer = SurfaceMuted,
    onSecondaryContainer = TextPrimary,
    tertiary = AccentOrange,
    onTertiary = CardWhite,
    tertiaryContainer = AccentOrangeSoft,
    onTertiaryContainer = AccentOrangeText,
    background = CanvasBg,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    outline = BorderHairline,
    outlineVariant = BorderHairline,
    error = StatusError,
    onError = CardWhite,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusError
)

private val TenPosShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun TenPosTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TenPosLightScheme,
        typography = TenPosTypography,
        shapes = TenPosShapes,
        content = content
    )
}
