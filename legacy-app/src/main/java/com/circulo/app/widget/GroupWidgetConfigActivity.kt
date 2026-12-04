package com.circulo.app.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.lifecycleScope
import com.circulo.app.data.ContactGroup
import com.circulo.app.data.ServiceLocator
import com.circulo.app.ui.theme.CirculoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Se abre al añadir el widget: elige qué grupo mostrar. */
class GroupWidgetConfigActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ServiceLocator.init(this)
        val appWidgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        setContent {
            var settings by remember { mutableStateOf(com.circulo.app.data.AppSettings()) }
            var groups by remember { mutableStateOf<List<ContactGroup>?>(null) }
            LaunchedEffect(Unit) {
                settings = ServiceLocator.settings.settings.first()
                groups = runCatching { ServiceLocator.repo.groups().sortedBy { it.name } }.getOrDefault(emptyList())
            }
            CirculoTheme(settings) {
                Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text("Elige un grupo") }) }) { pad ->
                    val list = groups
                    when {
                        list == null -> Box(Modifier.padding(pad).fillMaxSize()) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                        list.isEmpty() -> Text(
                            "Aún no tienes grupos. Abre Círculo → Mis Círculos para crear uno.",
                            Modifier.padding(pad).padding(24.dp),
                        )
                        else -> LazyColumn(Modifier.padding(pad)) {
                            items(list, key = { it.id }) { g ->
                                ListItem(
                                    modifier = Modifier.clickable { choose(appWidgetId, g.id) },
                                    leadingContent = { Text(g.emoji, fontSize = 28.sp) },
                                    headlineContent = { Text(g.name) },
                                    supportingContent = { Text("${g.memberIds.size} personas") },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun choose(appWidgetId: Int, groupId: String) = lifecycleScope.launch {
        val glanceId = GlanceAppWidgetManager(this@GroupWidgetConfigActivity).getGlanceIdBy(appWidgetId)
        updateAppWidgetState(this@GroupWidgetConfigActivity, glanceId) { it[GroupWidget.GROUP_KEY] = groupId }
        GroupWidget().update(this@GroupWidgetConfigActivity, glanceId)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        finish()
    }
}
