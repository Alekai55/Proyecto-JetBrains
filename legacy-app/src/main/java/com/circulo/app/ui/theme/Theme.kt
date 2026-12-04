package com.circulo.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.circulo.app.data.AppSettings
import com.circulo.app.data.ThemeMode

data class Accent(val name: String, val seed: Color, val second: Color)

val Palettes = listOf(
    Accent("Turquesa", Color(0xFF0B7F8A), Color(0xFFFF7A59)),
    Accent("Índigo", Color(0xFF5B5BD6), Color(0xFFE5737E)),
    Accent("Océano", Color(0xFF1E88B5), Color(0xFF26A69A)),
    Accent("Bosque", Color(0xFF2E7D4F), Color(0xFFC0A030)),
    Accent("Atardecer", Color(0xFFE0663A), Color(0xFF8E5BD6)),
    Accent("Frambuesa", Color(0xFFC2185B), Color(0xFFF5A623)),
    Accent("Grafito", Color(0xFF455A64), Color(0xFF00897B)),
)

private fun schemeFrom(a: Accent, dark: Boolean): ColorScheme {
    val w = Color.White
    val b = Color(0xFF121216)
    return if (!dark) lightColorScheme(
        primary = a.seed,
        onPrimary = w,
        primaryContainer = lerp(a.seed, w, 0.82f),
        onPrimaryContainer = lerp(a.seed, Color.Black, 0.55f),
        secondary = a.second,
        onSecondary = w,
        secondaryContainer = lerp(a.second, w, 0.82f),
        onSecondaryContainer = lerp(a.second, Color.Black, 0.6f),
        tertiary = lerp(a.seed, a.second, 0.5f),
        background = lerp(a.seed, w, 0.97f),
        surface = lerp(a.seed, w, 0.97f),
        surfaceVariant = lerp(a.seed, w, 0.9f),
        surfaceContainer = lerp(a.seed, w, 0.93f),
        surfaceContainerLow = lerp(a.seed, w, 0.95f),
        surfaceContainerHigh = lerp(a.seed, w, 0.90f),
        surfaceContainerHighest = lerp(a.seed, w, 0.87f),
    ) else darkColorScheme(
        primary = lerp(a.seed, w, 0.35f),
        onPrimary = lerp(a.seed, Color.Black, 0.6f),
        primaryContainer = lerp(a.seed, b, 0.45f),
        onPrimaryContainer = lerp(a.seed, w, 0.85f),
        secondary = lerp(a.second, w, 0.3f),
        onSecondary = lerp(a.second, Color.Black, 0.65f),
        secondaryContainer = lerp(a.second, b, 0.55f),
        onSecondaryContainer = lerp(a.second, w, 0.85f),
        tertiary = lerp(lerp(a.seed, a.second, 0.5f), w, 0.3f),
        background = lerp(a.seed, b, 0.94f),
        surface = lerp(a.seed, b, 0.94f),
        surfaceVariant = lerp(a.seed, b, 0.8f),
        surfaceContainer = lerp(a.seed, b, 0.88f),
        surfaceContainerLow = lerp(a.seed, b, 0.91f),
        surfaceContainerHigh = lerp(a.seed, b, 0.85f),
        surfaceContainerHighest = lerp(a.seed, b, 0.8f),
    )
}

@Composable
fun CirculoTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val ctx = LocalContext.current
    val scheme = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= 31 ->
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        else -> schemeFrom(Palettes.getOrElse(settings.accent) { Palettes[0] }, dark)
    }
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * settings.fontScale),
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
