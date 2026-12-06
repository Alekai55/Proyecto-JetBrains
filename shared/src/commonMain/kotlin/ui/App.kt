package com.carcheck.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carcheck.data.GarageRepository
import com.carcheck.data.today
import com.carcheck.domain.Refuel
import com.carcheck.domain.Wash
import com.carcheck.resources.Res
import com.carcheck.resources.action_add_refuel
import com.carcheck.resources.action_add_wash
import com.carcheck.resources.ic_car
import com.carcheck.resources.ic_drop
import com.carcheck.resources.ic_fuel
import com.carcheck.resources.ic_plus
import com.carcheck.resources.tab_car
import com.carcheck.resources.tab_fuel
import com.carcheck.resources.tab_washes
import com.carcheck.ui.format.Formats
import com.carcheck.ui.screens.CarScreen
import com.carcheck.ui.screens.FuelScreen
import com.carcheck.ui.screens.RefuelSheet
import com.carcheck.ui.screens.WashSheet
import com.carcheck.ui.screens.WashesScreen
import com.carcheck.ui.theme.CarCheckTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Number and date formats for the user's language, available to every screen. */
val LocalFormats = staticCompositionLocalOf { Formats.English }

private enum class Tab(val label: StringResource, val icon: DrawableResource) {
    Fuel(Res.string.tab_fuel, Res.drawable.ic_fuel),
    Washes(Res.string.tab_washes, Res.drawable.ic_drop),
    Car(Res.string.tab_car, Res.drawable.ic_car),
}

/** What the bottom sheet is editing, if anything. A `null` record means "new". */
private sealed interface Editing {
    data class RefuelEntry(val refuel: Refuel?) : Editing

    data class WashEntry(val wash: Wash?) : Editing
}

/**
 * The whole app, shared by Android, iOS and desktop. Platforms only provide the [repository]
 * (backed by a file in their own app folder) and host this composable.
 */
@Composable
fun App(repository: GarageRepository) = App(repository, initialTab = 0, dark = null)

/** [initialTab] and [dark] let the desktop screenshot tool render every tab in both themes. */
@Composable
internal fun App(repository: GarageRepository, initialTab: Int, dark: Boolean?) {
    CarCheckTheme(dark = dark ?: isSystemInDarkTheme()) {
        CompositionLocalProvider(LocalFormats provides Formats.forLanguage(Locale.current.language)) {
            val garage by repository.garage.collectAsStateWithLifecycle()
            val current = garage
            if (current == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                return@CompositionLocalProvider
            }
            var tab by rememberSaveable { mutableStateOf(Tab.entries[initialTab]) }
            var editing by remember { mutableStateOf<Editing?>(null) }
            val snackbar = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            val today = today()
            val notify: (String) -> Unit = { message -> scope.launch { snackbar.showSnackbar(message) } }

            Scaffold(
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    NavigationBar {
                        Tab.entries.forEach { entry ->
                            NavigationBarItem(
                                selected = tab == entry,
                                onClick = { tab = entry },
                                icon = { Icon(painterResource(entry.icon), contentDescription = null) },
                                label = { Text(stringResource(entry.label)) },
                            )
                        }
                    }
                },
                floatingActionButton = {
                    val (label, action) = when (tab) {
                        Tab.Fuel -> Res.string.action_add_refuel to Editing.RefuelEntry(null)
                        Tab.Washes -> Res.string.action_add_wash to Editing.WashEntry(null)
                        Tab.Car -> return@Scaffold
                    }
                    ExtendedFloatingActionButton(
                        onClick = { editing = action },
                        icon = { Icon(painterResource(Res.drawable.ic_plus), contentDescription = null) },
                        text = { Text(stringResource(label)) },
                    )
                },
            ) { padding ->
                when (tab) {
                    Tab.Fuel -> FuelScreen(
                        garage = current,
                        today = today,
                        padding = padding,
                        onAdd = { editing = Editing.RefuelEntry(null) },
                        onEdit = { editing = Editing.RefuelEntry(it) },
                        onLoadSample = { scope.launch { repository.loadSample(today) } },
                        onBackup = { tab = Tab.Car },
                    )

                    Tab.Washes -> WashesScreen(
                        garage = current,
                        today = today,
                        padding = padding,
                        onAdd = { editing = Editing.WashEntry(null) },
                        onEdit = { editing = Editing.WashEntry(it) },
                        onBackup = { tab = Tab.Car },
                    )

                    Tab.Car -> CarScreen(garage = current, today = today, padding = padding, repository = repository, notify = notify)
                }
            }

            when (val entry = editing) {
                is Editing.RefuelEntry -> RefuelSheet(
                    refuel = entry.refuel,
                    today = today,
                    onSave = { scope.launch { repository.saveRefuel(it) } },
                    onDelete = { id -> scope.launch { repository.deleteRefuel(id) } },
                    onDismiss = { editing = null },
                )

                is Editing.WashEntry -> WashSheet(
                    wash = entry.wash,
                    today = today,
                    onSave = { scope.launch { repository.saveWash(it) } },
                    onDelete = { id -> scope.launch { repository.deleteWash(id) } },
                    onDismiss = { editing = null },
                )

                null -> Unit
            }
        }
    }
}
