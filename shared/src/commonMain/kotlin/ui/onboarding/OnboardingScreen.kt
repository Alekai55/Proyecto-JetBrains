package com.circulo.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.Orbit
import com.circulo.ui.components.OrbitRing
import com.circulo.ui.theme.CirculoPalette
import kotlinx.coroutines.launch

private data class GuidePage(val eyebrow: String, val title: String, val text: String, val rings: List<OrbitRingSpec>)

/** Anillos de la ilustración de cada página, sin colores para poder usar los del tema. */
private data class OrbitRingSpec(val members: Int, val accent: Boolean, val isPrivate: Boolean = false)

private val Pages = listOf(
    GuidePage(
        "Bienvenida",
        "Tu gente, siempre al día",
        "Los datos de las personas que te importan, sin volver a preguntar el teléfono, la dirección o el cumpleaños. Y tú decides qué ve cada uno.",
        listOf(OrbitRingSpec(3, accent = true), OrbitRingSpec(6, accent = false)),
    ),
    GuidePage(
        "Navegación",
        "Todo en cinco pestañas",
        "Novedades, Contactos, Círculos en el centro, Yo y Ajustes. El cambio es instantáneo.",
        listOf(OrbitRingSpec(5, accent = false)),
    ),
    GuidePage(
        "Círculos",
        "Privados y compartidos",
        "Los privados agrupan contactos y solo los ves tú: van con aro discontinuo. Los compartidos son grupos reales que todos ven, como la familia.",
        listOf(OrbitRingSpec(4, accent = true), OrbitRingSpec(7, accent = false, isPrivate = true)),
    ),
    GuidePage(
        "Privacidad",
        "Tú eliges qué compartes",
        "Cada círculo ve unas categorías. Si alguien está en varios, gana el más generoso, y puedes hacer excepciones por persona.",
        listOf(OrbitRingSpec(2, accent = true), OrbitRingSpec(4, accent = false), OrbitRingSpec(6, accent = false, isPrivate = true)),
    ),
    GuidePage(
        "Tu tarjeta",
        "Así te ve cada contacto",
        "La misma tarjeta, distinta para cada uno. Compruébalo cuando quieras con «Ver mi tarjeta como…».",
        listOf(OrbitRingSpec(1, accent = true), OrbitRingSpec(8, accent = false)),
    ),
    GuidePage(
        "Mi día",
        "Comparte tu día",
        "Cuenta qué has visto, jugado o leído hoy. En Novedades verás el día a día de tu gente y un resumen de la semana.",
        listOf(OrbitRingSpec(6, accent = true), OrbitRingSpec(3, accent = false)),
    ),
)

/** Guía de bienvenida de seis páginas. Se puede volver a ver desde Ajustes → Ayuda. */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState { Pages.size }
    val scope = rememberCoroutineScope()
    val isLast = pager.currentPage == Pages.lastIndex
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("${pager.currentPage + 1} de ${Pages.size}", Modifier.weight(1f))
            if (!isLast) InkButton("Saltar", onClick = onFinish, style = InkButtonStyle.TEXT)
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { index ->
            val page = Pages[index]
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Orbit(
                    rings = page.rings.map { spec ->
                        OrbitRing(
                            members = spec.members,
                            color = if (spec.accent) CirculoPalette.Coral else MaterialTheme.colorScheme.primary,
                            isPrivate = spec.isPrivate,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(0.6f).aspectRatio(1f).align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(32.dp))
                Eyebrow(page.eyebrow)
                Text(page.title, style = MaterialTheme.typography.displayLarge, modifier = Modifier.padding(top = 6.dp))
                Text(
                    page.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 14.dp),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
            Pages.indices.forEach { index ->
                val isCurrent = index == pager.currentPage
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(8.dp)
                        .border(1.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                        .background(if (isCurrent) MaterialTheme.colorScheme.onBackground else Color.Transparent, CircleShape),
                )
            }
        }
        InkButton(
            text = if (isLast) "Empezar" else "Siguiente",
            onClick = { if (isLast) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
