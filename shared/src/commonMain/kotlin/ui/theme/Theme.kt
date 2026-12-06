package com.carcheck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * "Dashboard" look: racing green on warm paper, with an amber needle colour taken from
 * fuel gauges. Flat surfaces with hairline borders, big tabular numbers.
 */
@Immutable
data class GaugeColors(val needle: Color, val track: Color, val good: Color, val warning: Color)

val LocalGaugeColors = staticCompositionLocalOf {
    GaugeColors(needle = Color(0xFFE09A1A), track = Color(0xFFE6E0D2), good = Color(0xFF1F5C3F), warning = Color(0xFFB5462D))
}

private val Light = lightColorScheme(
    primary = Color(0xFF1F5C3F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5E8DB),
    onPrimaryContainer = Color(0xFF0B2A1B),
    secondary = Color(0xFFB87A0E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF7E3BC),
    onSecondaryContainer = Color(0xFF3A2600),
    background = Color(0xFFF5F2EA),
    onBackground = Color(0xFF1B1F1C),
    surface = Color(0xFFF5F2EA),
    onSurface = Color(0xFF1B1F1C),
    surfaceVariant = Color(0xFFEAE5D9),
    onSurfaceVariant = Color(0xFF5B6259),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFBF9F4),
    outline = Color(0xFFCFC8B8),
    outlineVariant = Color(0xFFE3DDD0),
    error = Color(0xFFB5462D),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8ED3A9),
    onPrimary = Color(0xFF0A2617),
    primaryContainer = Color(0xFF1F4A33),
    onPrimaryContainer = Color(0xFFCDEBD8),
    secondary = Color(0xFFF2B84B),
    onSecondary = Color(0xFF2E1E00),
    secondaryContainer = Color(0xFF4A3608),
    onSecondaryContainer = Color(0xFFFBE3B2),
    background = Color(0xFF0F1411),
    onBackground = Color(0xFFE4E8E3),
    surface = Color(0xFF0F1411),
    onSurface = Color(0xFFE4E8E3),
    surfaceVariant = Color(0xFF1E2621),
    onSurfaceVariant = Color(0xFFA4ADA5),
    surfaceContainer = Color(0xFF171E1A),
    surfaceContainerLow = Color(0xFF171E1A),
    surfaceContainerHigh = Color(0xFF1C241F),
    outline = Color(0xFF39433C),
    outlineVariant = Color(0xFF2A322D),
    error = Color(0xFFFF8A70),
)

private val DarkGauge =
    GaugeColors(needle = Color(0xFFF2B84B), track = Color(0xFF2A322D), good = Color(0xFF8ED3A9), warning = Color(0xFFFF8A70))

private val typography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = labelMedium.copy(letterSpacing = 0.8.sp),
    )
}

/** Figures that line up in columns, like on an instrument cluster. */
val TabularNumbers = TextStyle(fontFeatureSettings = "tnum")

private val shapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun CarCheckTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalGaugeColors provides if (dark) DarkGauge else LocalGaugeColors.current) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, typography = typography, shapes = shapes, content = content)
    }
}
