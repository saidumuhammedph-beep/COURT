package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOutlineSubtle = androidx.compose.ui.graphics.Color(0xFFCBD5E1)

private val CourtPulseLightScheme = lightColorScheme(
    primary = DeepCourtNavy,
    onPrimary = CrispWhite,
    primaryContainer = ElevatedNavy,
    onPrimaryContainer = NeonCourtLime,
    secondary = NeonCourtLime,
    onSecondary = DeepCourtNavy,
    secondaryContainer = NeonLimeSoft,
    onSecondaryContainer = DeepCourtNavy,
    tertiary = PadelCyan,
    onTertiary = CrispWhite,
    tertiaryContainer = PadelCyanSoft,
    onTertiaryContainer = DeepCourtNavy,
    background = AthleticMist,
    onBackground = InkPrimary,
    surface = CrispWhite,
    onSurface = InkPrimary,
    surfaceVariant = AthleticMist,
    onSurfaceVariant = InkSecondary,
    outline = BorderHairline,
    outlineVariant = ColorOutlineSubtle,
    error = StatusBlockedRose,
    onError = CrispWhite,
    errorContainer = StatusBlockedSoft,
    onErrorContainer = StatusBlockedRose
)

val CourtPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CourtPulseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CourtPulseLightScheme,
        typography = CourtPulseTypography,
        shapes = CourtPulseShapes,
        content = content
    )
}
