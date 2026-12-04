package com.circulo.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Iconos propios de trazo fino, dibujados a mano sobre una rejilla de 24 × 24 para no depender
 * del juego de iconos de Material y que la app tenga su propio carácter.
 */
enum class InkIcon(private val path: String) {
    BACK("M15 5 L8 12 L15 19"),
    CHEVRON("M9.5 5 L16.5 12 L9.5 19"),
    PLUS("M12 5 V19 M5 12 H19"),
    CLOSE("M6.5 6.5 L17.5 17.5 M17.5 6.5 L6.5 17.5"),
    CHECK("M5 12.5 L10 17 L19 7"),
    SEARCH("M4.5 10.5 A6 6 0 1 1 16.5 10.5 A6 6 0 1 1 4.5 10.5 M15 15 L20 20"),
    PHONE(
        "M7.5 3.5 L10 3.5 L11.2 8 L9 9.5 C10 12 12 14 14.5 15 L16 12.8 L20.5 14 L20.5 16.5 " +
            "C20.5 18.7 18.7 20.5 16.5 20.5 C9.5 20 4 14.5 3.5 7.5 C3.5 5.3 5.3 3.5 7.5 3.5 Z",
    ),
    MAIL("M3.5 6.5 H20.5 V17.5 H3.5 Z M3.5 6.5 L12 13 L20.5 6.5"),
    PIN(
        "M12 20.5 C12 20.5 5.5 14.5 5.5 9.5 A6.5 6.5 0 0 1 18.5 9.5 C18.5 14.5 12 20.5 12 20.5 Z M10 9.5 A2 2 0 1 1 14 9.5 A2 2 0 1 1 10 9.5",
    ),
    TRASH("M4.5 7 H19.5 M9.5 7 V4.5 H14.5 V7 M6.5 7 L7.5 20 H16.5 L17.5 7 M10 10.5 V16.5 M14 10.5 V16.5"),
    LOCK("M6 11 H18 V20 H6 Z M8.5 11 V8 A3.5 3.5 0 0 1 15.5 8 V11"),
    PENCIL("M4.5 19.5 L5.5 15 L15.5 5 L19 8.5 L9 18.5 Z M13.5 7 L17 10.5"),
    STAR("M12 4 L14.3 9 L19.6 9.5 L15.6 13 L16.8 18.3 L12 15.5 L7.2 18.3 L8.4 13 L4.4 9.5 L9.7 9 Z"),
    EYE(
        "M2.5 12 C5 7 8.5 5 12 5 C15.5 5 19 7 21.5 12 C19 17 15.5 19 12 19 C8.5 19 5 17 2.5 12 Z M9.5 12 A2.5 2.5 0 1 1 14.5 12 A2.5 2.5 0 1 1 9.5 12",
    ),
    CAKE("M4.5 20 H19.5 M5.5 20 V12.5 H18.5 V20 M5.5 15.5 C8 17 10 14 12 15.5 C14 17 16 14 18.5 15.5 M12 12.5 V9.5 M12 7.5 L12 6"),
    PERSON_ADD(
        "M6.5 7.5 A3.5 3.5 0 1 1 13.5 7.5 A3.5 3.5 0 1 1 6.5 7.5 M3.5 19.5 C4 16 6.5 14.5 10 14.5 C11.5 14.5 12.8 14.8 13.8 15.4 M18 13 V20 M14.5 16.5 H21.5",
    ),
    SELECT("M4.5 6 L6 7.5 L8.5 5 M11 6.5 H19.5 M4.5 12 L6 13.5 L8.5 11 M11 12.5 H19.5 M11 18.5 H19.5 M5 18 H8"),
    LEAVE("M14 4.5 H19.5 V19.5 H14 M10 8 L6 12 L10 16 M6 12 H16"),
    SHARE(
        "M8 12 L16 8 M8 12 L16 16 M16 7 A2 2 0 1 1 20 7 A2 2 0 1 1 16 7 M4 12 A2 2 0 1 1 8 12 A2 2 0 1 1 4 12 M16 17 A2 2 0 1 1 20 17 A2 2 0 1 1 16 17",
    ),
    BELL("M6 16.5 V11 A6 6 0 0 1 18 11 V16.5 L19.5 18 H4.5 Z M10 20.5 H14"),
    FILE("M6.5 3.5 H14 L18.5 8 V20.5 H6.5 Z M14 3.5 V8 H18.5"),
    WAVE("M3.5 12 H6 L8 7 L11 17 L14 5 L16.5 14 L18 12 H20.5"),
    MESSAGE("M4.5 5.5 H19.5 V15.5 H10.5 L6.5 19 V15.5 H4.5 Z M8 9.5 H16 M8 12.5 H13"),
    BOOK("M5.5 4.5 H17.5 V19.5 H5.5 Z M8.5 4.5 V19.5 M11 9 H15 M11 12 H15"),
    ;

    val vector: ImageVector by lazy {
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
    }
}

@Composable
fun InkGlyph(
    icon: InkIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = LocalContentColor.current,
) {
    Icon(
        imageVector = icon.vector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}
