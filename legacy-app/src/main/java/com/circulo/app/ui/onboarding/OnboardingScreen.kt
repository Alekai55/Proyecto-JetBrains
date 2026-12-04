package com.circulo.app.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.circulo.app.R
import com.circulo.app.data.Category
import com.circulo.app.ui.groups.drawCircleMark
import kotlinx.coroutines.launch

private data class Page(val title: String, val text: String, val visual: @Composable () -> Unit)

/**
 * Guía de bienvenida (primera vez y desde Ajustes): qué es Círculo, las pestañas,
 * círculos privados vs compartidos, cómo eliges qué compartes y cómo te ve cada contacto.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pages = listOf(
        Page("Bienvenido a Círculo", "Los datos de tu gente, siempre al día. Sin volver a preguntar el teléfono, la dirección o el cumpleaños.\n\nY tú decides qué ve cada uno.") { WelcomeVisual() },
        Page("Todo en 5 pestañas", "Muévete tocando la barra inferior o deslizando el dedo sobre ella.") { TabsVisual() },
        Page("Círculos privados y compartidos", "Privados: agrupan contactos y solo los ves tú.\nCompartidos: un grupo real que todos ven, como «Los 4» o la familia.") { CirclesVisual() },
        Page("Tú eliges qué compartes", "Cada círculo ve unas categorías. Si alguien está en varios, gana el más generoso, y puedes hacer excepciones por persona.") { SharingVisual() },
        Page("Así te ve cada contacto", "La misma tarjeta, distinta para cada uno. Compruébalo cuando quieras con «Ver mi tarjeta como…».") { PreviewVisual() },
        Page("Comparte tu día", "Cuenta qué has visto, jugado o leído hoy. En Novedades verás el día a día de tu círculo y un resumen de la semana.") { DailyVisual() },
    )
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages.lastIndex

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(bottom = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
                if (!last) TextButton(onClick = onFinish) { Text("Saltar") }
            }
            HorizontalPager(pager, Modifier.weight(1f)) { i ->
                val p = pages[i]
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.fillMaxWidth().heightIn(min = 220.dp), contentAlignment = Alignment.Center) { p.visual() }
                    Spacer(Modifier.height(24.dp))
                    Text(p.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(p.text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // Puntos
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
                repeat(pages.size) { i ->
                    val sel = i == pager.currentPage
                    val w by animateDpAsState(if (sel) 22.dp else 8.dp, label = "dot")
                    val c by animateColorAsState(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "dotc")
                    Box(Modifier.padding(3.dp).height(8.dp).width(w).background(c, CircleShape))
                }
            }
            Button(
                onClick = { if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp).heightIn(min = 52.dp),
            ) { Text(if (last) "Empezar" else "Siguiente") }
        }
    }
}

@Composable
private fun WelcomeVisual() {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.size(180.dp).background(
            Brush.linearGradient(listOf(Color(0xFF2EC5B4), Color(0xFF185E80), Color(0xFF050831))), CircleShape,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(R.drawable.nav_circles), null, tint = Color.White, modifier = Modifier.size(120.dp))
    }
}

@Composable
private fun TabsVisual() {
    val rows = listOf(
        "⭐" to "Novedades: el día a día de tu gente y sus cambios",
        "👥" to "Contactos: todos, con índice A-Z",
        "◎" to "Mis Círculos: el dial con tus grupos",
        "🪪" to "Yo: tu tarjeta y quién ve cada dato",
        "⚙️" to "Ajustes: apariencia, privacidad y avisos",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEachIndexed { i, (icon, text) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(if (i == 2) 44.dp else 36.dp).background(
                        if (i == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, CircleShape,
                    ),
                    contentAlignment = Alignment.Center,
                ) { Text(icon, color = if (i == 2) Color.White else Color.Unspecified, fontSize = 18.sp) }
                Spacer(Modifier.width(12.dp))
                Text(text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun CirclesVisual() {
    val color = MaterialTheme.colorScheme.primary
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.Top) {
        listOf(Triple(true, "🍻", "Compartido"), Triple(false, "💼", "Privado")).forEach { (shared, emoji, label) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) { drawCircleMark(center, size.minDimension / 2 - 8.dp.toPx(), shared, color, 30f) }
                    Box(
                        Modifier.size(76.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text(emoji, fontSize = 34.sp) }
                    if (!shared) Icon(Icons.Default.Lock, null, Modifier.align(Alignment.BottomEnd).padding(10.dp).size(20.dp), tint = color)
                }
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (shared) "Todos ven el grupo\ny quién está" else "Solo lo ves tú",
                    style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Ejemplo interactivo: toca las categorías para ver cómo se activan. */
@Composable
private fun SharingVisual() {
    var on by remember { mutableStateOf(setOf(Category.CONTACT, Category.BIRTHDAY, Category.WORK)) }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("💼 Trabajo ve de ti…", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Category.entries.forEach { c ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${c.emoji}  ${c.label}", Modifier.weight(1f))
                    Switch(c in on, { on = if (it) on + c else on - c }, modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
private fun PreviewVisual() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MiniCard("👩 Mamá", "Familia", listOf("📞 600 123 456" to true, "🏠 C/ Mayor 5" to true, "❤️ Con Sara" to true), Modifier.weight(1f))
        MiniCard("👨‍💼 Jefe", "Trabajo", listOf("📞 600 123 456" to true, "🏠 Oculto" to false, "❤️ Oculto" to false), Modifier.weight(1f))
    }
}

@Composable
private fun MiniCard(who: String, circle: String, rows: List<Pair<String, Boolean>>, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Card(modifier, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Como te ve", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Text(who, style = MaterialTheme.typography.titleSmall)
            Text(circle, style = MaterialTheme.typography.labelSmall, color = cs.primary)
            HorizontalDivider()
            rows.forEach { (t, visible) ->
                Text(
                    if (visible) t else "🔒 ${t.substringAfter(' ')}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (visible) cs.onSurface else cs.onSurface.copy(alpha = 0.4f),
                )
            }
        }
    }
}

@Composable
private fun DailyVisual() {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(
            Triple("Hoy", "Ana ha visto", "📺 The Bear ★★★★★"),
            Triple("Hoy", "Luis ha jugado a", "🎮 Zelda ★★★★"),
            Triple("Ayer", "Marta ha leído", "📚 Dune ★★★★★"),
        ).forEach { (day, who, what) ->
            Card(colors = CardDefaults.cardColors(containerColor = lerp(cs.surfaceContainerHigh, cs.primary, 0.06f))) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(day, style = MaterialTheme.typography.labelMedium, color = cs.primary, modifier = Modifier.width(44.dp))
                    Column {
                        Text(who, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Text(what, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}
