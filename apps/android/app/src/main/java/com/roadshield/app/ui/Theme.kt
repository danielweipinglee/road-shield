package com.roadshield.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object RoadShieldColors {
    val Background = Color(0xFF0B0F14)
    val Surface = Color(0xFF131A22)
    val SurfaceElevated = Color(0xFF1B2530)
    val AccentPrimary = Color(0xFF14B8A6)
    val AlertCamera = Color(0xFFF59E0B)
    val AlertMySpot = Color(0xFF38BDF8)
    val StatusActive = Color(0xFF10B981)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val BorderSubtle = Color(0xFF24303F)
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
