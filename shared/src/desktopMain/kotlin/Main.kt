package com.carcheck

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.carcheck.data.FileTextStore
import com.carcheck.data.GarageRepository
import com.carcheck.resources.Res
import com.carcheck.resources.app_name
import com.carcheck.ui.App
import kotlinx.coroutines.MainScope
import org.jetbrains.compose.resources.stringResource
import java.io.File

/** Desktop entry point: the same shared UI in a window. Data goes to `~/.car-check/garage.json`. */
fun main() {
    val repository = GarageRepository(FileTextStore(File(System.getProperty("user.home"), ".car-check/garage.json")), MainScope())
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = stringResource(Res.string.app_name),
            state = rememberWindowState(width = 480.dp, height = 860.dp),
        ) {
            App(repository)
        }
    }
}
