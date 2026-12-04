package com.roadshield.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object RoadShieldColors {
    val Background = Color(0xFF070B11)
    val Surface = Color(0xFF101722)
    val SurfaceElevated = Color(0xFF172233)
    val AccentPrimary = Color(0xFF14B8A6)
    val AccentGlow = Color(0xFF2DD4BF)
    val AlertCamera = Color(0xFFF59E0B)
    val AlertOverSpeed = Color(0xFFEF4444)
    val AlertMySpot = Color(0xFF38BDF8)
    val StatusActive = Color(0xFF10B981)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val BorderSubtle = Color(0xFF1E293B)
}

private val AutomotiveDarkColors = darkColorScheme(
    primary = RoadShieldColors.AccentPrimary,
    background = RoadShieldColors.Background,
    surface = RoadShieldColors.Surface,
    surfaceVariant = RoadShieldColors.SurfaceElevated,
    onPrimary = Color(0xFF042F2E),
    onBackground = RoadShieldColors.TextPrimary,
    onSurface = RoadShieldColors.TextPrimary,
    onSurfaceVariant = RoadShieldColors.TextSecondary,
)

@Composable
fun RoadShieldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AutomotiveDarkColors,
        content = content,
    )
}
