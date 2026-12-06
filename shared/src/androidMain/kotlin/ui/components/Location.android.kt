package com.circulo.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

private val LocationPermissions = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)

/** Si no llega un punto nuevo en este tiempo, se usa el último conocido. */
private const val TIMEOUT_MS = 15_000L

/** Un punto de hace menos de dos minutos vale como "ahora". */
private const val FRESH_MS = 120_000L

/**
 * Android: `LocationManager` del sistema, sin Google Play Services. Pide permiso de ubicación
 * aproximada o precisa solo al tocar el botón.
 */
@Composable
actual fun rememberLocationRequester(onResult: (LocationResult) -> Unit): LocationRequester {
    val context = LocalContext.current
    val callback = rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) currentLocation(context) { callback.value(it) } else callback.value(LocationResult.Denied)
    }
    return remember(launcher) {
        object : LocationRequester {
            override fun request() {
                val hasPermission = LocationPermissions.any {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }
                if (hasPermission) currentLocation(context) { callback.value(it) } else launcher.launch(LocationPermissions)
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun currentLocation(context: Context, onResult: (LocationResult) -> Unit) {
    val manager = context.getSystemService(LocationManager::class.java)
    val candidates = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        add(LocationManager.GPS_PROVIDER)
    }
    val providers = candidates.filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
    if (providers.isEmpty()) {
        onResult(LocationResult.Unavailable)
        return
    }
    val last = providers.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
    var done = false
    fun finish(location: Location?) {
        if (done) return
        done = true
        onResult(location?.let { LocationResult.Found(GeoPoint(it.latitude, it.longitude)) } ?: LocationResult.Unavailable)
    }
    if (last != null && System.currentTimeMillis() - last.time < FRESH_MS) {
        finish(last)
        return
    }
    val handler = Handler(Looper.getMainLooper())
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val cancel = CancellationSignal()
        handler.postDelayed({
            cancel.cancel()
            finish(last)
        }, TIMEOUT_MS)
        manager.getCurrentLocation(providers.first(), cancel, context.mainExecutor) { location ->
            handler.removeCallbacksAndMessages(null)
            finish(location ?: last)
        }
    } else {
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                manager.removeUpdates(this)
                handler.removeCallbacksAndMessages(null)
                finish(location)
            }

            @Deprecated("Solo para versiones antiguas de Android")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
        }
        handler.postDelayed({
            manager.removeUpdates(listener)
            finish(last)
        }, TIMEOUT_MS)
        manager.requestLocationUpdates(providers.first(), 0L, 0f, listener, Looper.getMainLooper())
    }
}
