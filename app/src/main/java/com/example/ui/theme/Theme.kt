package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val MotorsportDarkColorScheme = darkColorScheme(
    primary = CorsaRosso,
    onPrimary = Color.White,
    primaryContainer = CorsaRossoContainer,
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = PitAmber,
    onSecondary = Color(0xFF1E1300),
    secondaryContainer = PitAmberContainer,
    onSecondaryContainer = Color(0xFFFFE0A3),
    tertiary = TelemetryEmerald,
    onTertiary = Color(0xFF002116),
    tertiaryContainer = TelemetryEmeraldContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = CarbonVoid,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CarbonVoid,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonElevated,
    surfaceContainerHigh = CarbonHighlight,
    surfaceContainerHighest = Color(0xFF2A3447),
    outline = CarbonBorder,
    outlineVariant = Color(0xFF1F2737),
    error = Color(0xFFEF4444),
    onError = Color.White
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AcLauncherTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = MotorsportDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
