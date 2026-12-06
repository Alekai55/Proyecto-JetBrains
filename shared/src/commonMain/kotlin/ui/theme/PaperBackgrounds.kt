package com.circulo.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Los materiales de la app: papel, libreta rayada, corcho, cartulina y el disco del teléfono.
 * Todo se dibuja con formas sencillas (sin imágenes) y con poco contraste, para que el texto
 * siempre se lea sobre un fondo casi liso.
 */
@Immutable
data class PaperTones(
    val page: Color,
    val grain: Color,
    val ruling: Color,
    val margin: Color,
    val cork: Color,
    val corkSpeck: Color,
    val note: Color,
    val noteYellow: Color,
    val noteMint: Color,
    val noteShadow: Color,
    val tape: Color,
    val card: Color,
    val cardEdge: Color,
    val disc: Color,
    val discEdge: Color,
    val metal: Color,
    val metalShine: Color,
    val tab: Color,
)

val LightPaper = PaperTones(
    page = CirculoPalette.Paper,
    grain = Color(0x14806A4A),
    ruling = Color(0x3D4F86B0),
    margin = Color(0x99D9533F),
    cork = Color(0xFFDCC5A0),
    corkSpeck = Color(0x26704E25),
    note = Color(0xFFFFFCF6),
    noteYellow = Color(0xFFFFF2BF),
    noteMint = Color(0xFFE6F2EC),
    noteShadow = Color(0x24000000),
    tape = Color(0xA6F7F2E8),
    card = Color(0xFFFFFDF8),
    cardEdge = Color(0x59645C50),
    disc = Color(0xFF26241F),
    discEdge = Color(0xFF0F0E0C),
    metal = Color(0xFFB8B4AA),
    metalShine = Color(0xFFEDEAE3),
    tab = CirculoPalette.PaperDeep,
)

val DarkPaper = PaperTones(
    page = CirculoPalette.Night,
    grain = Color(0x10EDE7DC),
    ruling = Color(0x337FA8C6),
    margin = Color(0x80E0705C),
    cork = Color(0xFF2B241D),
    corkSpeck = Color(0x1FD9B98B),
    note = Color(0xFF26241F),
    noteYellow = Color(0xFF332E1C),
    noteMint = Color(0xFF1E2C28),
    noteShadow = Color(0x66000000),
    tape = Color(0x40EDE7DC),
    card = Color(0xFF24231F),
    cardEdge = Color(0x52EDE7DC),
    disc = Color(0xFF3A3833),
    discEdge = Color(0xFF55524B),
    metal = Color(0xFF9C988F),
    metalShine = Color(0xFFD9D5CC),
    tab = CirculoPalette.NightRaised,
)

val LocalPaper = staticCompositionLocalOf { LightPaper }

/** Margen de la libreta: la línea roja vertical de la izquierda. */
val NotebookMargin = 52.dp

/** Distancia entre renglones de la libreta. */
val NotebookLine = 32.dp

/** Puntos de "fibra" fijos (siempre los mismos), en fracciones del ancho y alto. */
private val GrainDots: List<Triple<Float, Float, Float>> = run {
    var seed = 7L
    fun next(): Float {
        seed = (seed * 1103515245L + 12345L) and 0x7FFFFFFFL
        return (seed % 10_000L) / 10_000f
    }
    List(220) { Triple(next(), next(), next()) }
}

private fun DrawScope.speckle(color: Color, density: Float, maxRadius: Float) {
    // Repite el patrón cada 360 dp para que la densidad sea la misma en pantallas grandes.
    val tile = 360f * density
    var y = 0f
    while (y < size.height) {
        var x = 0f
        while (x < size.width) {
            GrainDots.forEach { (fx, fy, r) ->
                drawCircle(color, radius = (0.4f + r) * maxRadius * density, center = Offset(x + fx * tile, y + fy * tile))
            }
            x += tile
        }
        y += tile
    }
}

/** Papel con una fibra muy suave. Fondo general (Ajustes, fichas, diálogos a pantalla completa). */
@Composable
fun Modifier.paperGrain(): Modifier {
    val tones = LocalPaper.current
    return drawBehind {
        drawRect(tones.page)
        speckle(tones.grain, density, 0.9f)
    }
}

/** Papel de puntos, como un cuaderno de notas: para Ajustes, sin renglones que estorben al texto. */
@Composable
fun Modifier.dotGrid(spacing: Dp = 22.dp): Modifier {
    val tones = LocalPaper.current
    return drawBehind {
        drawRect(tones.page)
        val step = spacing.toPx()
        val radius = 1.1f * density
        var y = step / 2
        while (y < size.height) {
            var x = step / 2
            while (x < size.width) {
                drawCircle(tones.ruling, radius = radius, center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

/**
 * Hoja de libreta: renglones horizontales finos y la doble línea roja del margen. Los renglones
 * empiezan en [firstLine] para cuadrar con las filas que van encima.
 */
@Composable
fun Modifier.ruledPage(margin: Dp = NotebookMargin, spacing: Dp = NotebookLine, firstLine: Dp = spacing): Modifier {
    val tones = LocalPaper.current
    return drawBehind {
        drawRect(tones.page)
        val step = spacing.toPx()
        var y = firstLine.toPx()
        while (y < size.height) {
            drawLine(tones.ruling, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            y += step
        }
        marginLines(tones, margin.toPx())
    }
}

/** Una fila de la libreta: papel opaco, su renglón abajo y el margen, para que encaje con la hoja. */
@Composable
fun Modifier.notebookRow(margin: Dp = NotebookMargin, ruled: Boolean = true): Modifier {
    val tones = LocalPaper.current
    return drawBehind {
        drawRect(tones.page)
        if (ruled) {
            val y = size.height - 0.5f
            drawLine(tones.ruling, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        marginLines(tones, margin.toPx())
    }
}

private fun DrawScope.marginLines(tones: PaperTones, x: Float) {
    drawLine(tones.margin, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
    drawLine(tones.margin, Offset(x + 3.dp.toPx(), 0f), Offset(x + 3.dp.toPx(), size.height), strokeWidth = 1.dp.toPx())
}

/** Tablón de corcho, con motas muy suaves para no competir con las notas. */
@Composable
fun Modifier.corkBoard(): Modifier {
    val tones = LocalPaper.current
    return drawBehind {
        drawRect(tones.cork)
        speckle(tones.corkSpeck, density, 1.6f)
    }
}

enum class NoteHolder { PIN, TAPE }

/**
 * Nota de papel colgada en el tablón: un poco girada (alterna según [index]), con una sombra
 * plana mínima y sujeta con una chincheta o un trozo de cinta.
 */
@Composable
fun PinnedNote(
    index: Int,
    modifier: Modifier = Modifier,
    color: Color = LocalPaper.current.note,
    holder: NoteHolder = if (index % 3 == 2) NoteHolder.TAPE else NoteHolder.PIN,
    pinColor: Color = CirculoPalette.Coral,
    content: @Composable BoxScope.() -> Unit,
) {
    val tones = LocalPaper.current
    val tilt = when (index % 4) {
        0 -> -1.2f
        1 -> 0.9f
        2 -> -0.5f
        else -> 1.4f
    }
    Box(
        modifier
            .padding(top = 8.dp)
            .graphicsLayer { rotationZ = tilt }
            .drawBehind {
                val shadow = 3.dp.toPx()
                drawRect(tones.noteShadow, topLeft = Offset(shadow * 0.6f, shadow), size = size)
                drawRect(color)
            },
    ) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 14.dp), content = content)
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .drawBehind {
                    when (holder) {
                        NoteHolder.PIN -> {
                            val r = 7.dp.toPx()
                            val c = Offset(0f, 2.dp.toPx())
                            drawCircle(tones.noteShadow, radius = r, center = c + Offset(2.dp.toPx(), 2.dp.toPx()))
                            drawCircle(pinColor, radius = r, center = c)
                            drawCircle(Color.White.copy(alpha = 0.55f), radius = r * 0.35f, center = c - Offset(r * 0.3f, r * 0.3f))
                        }

                        NoteHolder.TAPE -> rotate(-4f, pivot = Offset.Zero) {
                            val w = 64.dp.toPx()
                            val h = 18.dp.toPx()
                            drawRect(tones.tape, topLeft = Offset(-w / 2, -h / 2), size = Size(w, h))
                        }
                    }
                },
        )
    }
}

/** Cartulina de tarjeta de contacto, con el borde fino y las esquinas apenas redondeadas. */
@Composable
fun Modifier.cardStock(): Modifier {
    val tones = LocalPaper.current
    return drawBehind {
        val radius = CornerRadius(6.dp.toPx())
        drawRoundRect(tones.noteShadow, topLeft = Offset(0f, 3.dp.toPx()), size = size, cornerRadius = radius)
        drawRoundRect(tones.card, size = size, cornerRadius = radius)
        drawRoundRect(
            tones.cardEdge,
            size = size,
            cornerRadius = radius,
            style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()),
        )
    }
}

/** Fondo de pestaña de agenda (índice A-Z) pegada al borde derecho. */
@Composable
fun Modifier.indexTabs(): Modifier = background(LocalPaper.current.tab)

/** Colores de las tapas de los libritos de círculos: apagados, con texto sobre etiqueta de papel. */
val CoverColors = listOf(
    Color(0xFF0B6F78),
    Color(0xFFB8563A),
    Color(0xFF9A7428),
    Color(0xFF56724F),
    Color(0xFF66496B),
    Color(0xFF2F4B6E),
)

/** Color de tapa estable para un círculo. */
fun coverColorFor(id: String): Color = CoverColors[(id.hashCode() and 0x7FFFFFFF) % CoverColors.size]
