package com.circulo.android

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import com.circulo.android.notify.BirthdayReminder
import com.circulo.android.widget.CircleWidget
import com.circulo.data.Repositories
import com.circulo.data.SettingsStore
import com.circulo.ui.App
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { App(Repositories.get(BuildConfig.USE_FIREBASE)) }
        BirthdayReminder.schedule(this)
        askForNotifications()
    }

    // Al salir de la app, los widgets se redibujan con lo último que haya cambiado.
    override fun onStop() {
        super.onStop()
        lifecycleScope.launch { CircleWidget().updateAll(applicationContext) }
    }

    /** Se pide después de la guía de bienvenida, no en la primera pantalla que ve la persona. */
    private fun askForNotifications() {
        val settings = SettingsStore().appSettings.value
        val wanted = settings.onboardingDone && settings.notifyBirthdays
        if (wanted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !BirthdayReminder.canNotify(this)) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
