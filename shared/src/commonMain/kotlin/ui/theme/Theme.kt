package com.circulo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Identidad "papel y tinta": fondos cálidos de papel, texto en tinta, un solo color de marca
 * (turquesa) y un acento coral para lo importante. Sin degradados, sin sombras, bordes finos.
 */
object CirculoPalette {
    val Paper = Color(0xFFF4EFE6)
    val PaperDeep = Color(0xFFE9E1D3)
    val Ink = Color(0xFF1C1B19)
    val InkSoft = Color(0xFF5C574F)
    val Teal = Color(0xFF0B7F8A)
    val TealNight = Color(0xFF5FC4CC)
    val Coral = Color(0xFFFF7A59)
    val Night = Color(0xFF151513)
    val NightRaised = Color(0xFF22211E)
    val Chalk = Color(0xFFEDE7DC)
}

private val LightColors = lightColorScheme(
    primary = CirculoPalette.Teal,
    onPrimary = CirculoPalette.Paper,
    secondary = CirculoPalette.Coral,
    onSecondary = CirculoPalette.Ink,
    background = CirculoPalette.Paper,
    onBackground = CirculoPalette.Ink,
    surface = CirculoPalette.Paper,
    onSurface = CirculoPalette.Ink,
    surfaceVariant = CirculoPalette.PaperDeep,
    onSurfaceVariant = CirculoPalette.InkSoft,
    outline = CirculoPalette.Ink,
    outlineVariant = CirculoPalette.InkSoft.copy(alpha = 0.3f),
)

private val DarkColors = darkColorScheme(
    primary = CirculoPalette.TealNight,
    onPrimary = CirculoPalette.Night,
    secondary = CirculoPalette.Coral,
    onSecondary = CirculoPalette.Night,
    background = CirculoPalette.Night,
    onBackground = CirculoPalette.Chalk,
    surface = CirculoPalette.Night,
    onSurface = CirculoPalette.Chalk,
    surfaceVariant = CirculoPalette.NightRaised,
    onSurfaceVariant = CirculoPalette.Chalk.copy(alpha = 0.7f),
    outline = CirculoPalette.Chalk,
    outlineVariant = CirculoPalette.Chalk.copy(alpha = 0.25f),
)

// TODO: sustituir FontFamily.Serif por una tipografía OFL incluida en composeResources/font.
private val Display = FontFamily.Serif
private val Text = FontFamily.SansSerif

private val CirculoTypography = Typography(
    displayLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Normal, fontSize = 44.sp, lineHeight = 48.sp),
    headlineMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = Text, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Text, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(
        fontFamily = Text,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.2.sp,
    ),
)

private val CirculoShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(10.dp),
)

@Composable
fun CirculoTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPaper provides if (darkTheme) DarkPaper else LightPaper) {
        val colors = if (darkTheme) DarkColors else LightColors
        MaterialTheme(colorScheme = colors, typography = CirculoTypography, shapes = CirculoShapes) {
            // Sin Surface de por medio, el texto tomaría el negro por defecto también en modo oscuro.
            CompositionLocalProvider(LocalContentColor provides colors.onBackground, content = content)
        }
    }
}
