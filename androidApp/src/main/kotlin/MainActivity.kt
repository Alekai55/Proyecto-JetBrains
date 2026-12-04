package com.circulo.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import com.circulo.android.widget.CircleWidget
import com.circulo.data.Repositories
import com.circulo.ui.App
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { App(Repositories.get(BuildConfig.USE_FIREBASE)) }
    }

    // Al salir de la app, los widgets se redibujan con lo último que haya cambiado.
    override fun onStop() {
        super.onStop()
        lifecycleScope.launch { CircleWidget().updateAll(applicationContext) }
    }
}
