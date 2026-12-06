package com.circulo.android.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.lifecycleScope
import com.circulo.android.BuildConfig
import com.circulo.android.MainActivity
import com.circulo.android.circles.CallableCircle
import com.circulo.android.circles.callableCircles
import com.circulo.data.Repositories
import com.circulo.ui.components.EmptyState
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkListRow
import com.circulo.ui.components.Rule
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.theme.CirculoTheme
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Se abre al añadir el widget: elige qué círculo enseña. */
class CircleWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_CANCELED, resultIntent(appWidgetId))
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val loaded = callableCircles(Repositories.get(BuildConfig.USE_FIREBASE)).map(::Loaded)
        setContent {
            // `null` mientras carga.
            val current by remember { loaded }.collectAsState(initial = null)
            CirculoTheme {
                CirclePicker(
                    loaded = current,
                    onChoose = { choose(appWidgetId, it.id) },
                    onOpenApp = { startActivity(Intent(this, MainActivity::class.java)) },
                )
            }
        }
    }

    private fun choose(appWidgetId: Int, circleId: String) {
        lifecycleScope.launch {
            val glanceId = GlanceAppWidgetManager(this@CircleWidgetConfigActivity).getGlanceIdBy(appWidgetId)
            updateAppWidgetState(this@CircleWidgetConfigActivity, glanceId) { it[CircleWidget.CIRCLE_KEY] = circleId }
            CircleWidget().update(this@CircleWidgetConfigActivity, glanceId)
            setResult(RESULT_OK, resultIntent(appWidgetId))
            finish()
        }
    }

    private fun resultIntent(appWidgetId: Int) = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}

/** `circles` es `null` sin sesión. */
private data class Loaded(val circles: List<CallableCircle>?)

@Composable
private fun CirclePicker(loaded: Loaded?, onChoose: (CallableCircle) -> Unit, onOpenApp: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()) {
        ScreenHeader(eyebrow = "Widget", title = "¿Qué círculo quieres a mano?")
        if (loaded == null) return@Column
        val circles = loaded.circles
        when {
            circles == null -> EmptyState("Sin sesión", "Abre Círculo e inicia sesión; después vuelve a añadir el widget.") {
                InkButton("Abrir Círculo", onClick = onOpenApp)
            }

            circles.isEmpty() -> EmptyState(
                "Nada que enseñar todavía",
                "El widget muestra la gente con teléfono de un círculo. Crea uno o añade a alguien desde la app.",
            ) {
                InkButton("Abrir Círculo", onClick = onOpenApp)
            }

            else -> LazyColumn(Modifier.padding(horizontal = 20.dp)) {
                items(circles, key = { it.id }) { circle ->
                    InkListRow(
                        title = circle.name,
                        subtitle = "${if (circle.isShared) "Compartido" else "Privado"} · ${circle.people.joinToString { it.displayName }}",
                        onClick = { onChoose(circle) },
                    )
                    Rule()
                }
            }
        }
    }
}
