package com.circulo.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.ui.AppRoot
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.theme.CirculoTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    /** Destino pedido desde una notificación ("media" o "contact:<uid>"). */
    private val pendingOpen = mutableStateOf<String?>(null)

    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) pendingOpen.value = intent.getStringExtra(EXTRA_OPEN)
        if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            CirculoTheme(settings) {
                AppRoot(vm, pendingOpen.value, onOpenConsumed = { pendingOpen.value = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingOpen.value = intent.getStringExtra(EXTRA_OPEN)
    }

    companion object {
        const val EXTRA_OPEN = "open"
    }
}
