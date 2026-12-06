package com.circulo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.CoreLocation.kCLLocationAccuracyHundredMeters
import platform.Foundation.NSError
import platform.darwin.NSObject

/**
 * iOS: `CLLocationManager` con permiso "mientras se usa la app" y una sola lectura
 * (`requestLocation`). El permiso se pide la primera vez que se toca el botón.
 */
@Composable
actual fun rememberLocationRequester(onResult: (LocationResult) -> Unit): LocationRequester {
    val callback = rememberUpdatedState(onResult)
    return remember { IosLocationRequester { callback.value(it) } }
}

private class IosLocationRequester(private val onResult: (LocationResult) -> Unit) : LocationRequester {
    private val manager = CLLocationManager()
    private var waiting = false

    // El gestor solo guarda una referencia débil a su delegado: se conserva aquí.
    private val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            if (waiting) proceed()
        }

        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            val location = didUpdateLocations.lastOrNull() as? CLLocation ?: return
            finish(location.toResult())
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            finish(LocationResult.Unavailable)
        }
    }

    init {
        manager.delegate = delegate
        manager.desiredAccuracy = kCLLocationAccuracyHundredMeters
    }

    override fun request() {
        waiting = true
        proceed()
    }

    private fun proceed() {
        when (manager.authorizationStatus) {
            kCLAuthorizationStatusNotDetermined -> manager.requestWhenInUseAuthorization()
            kCLAuthorizationStatusAuthorizedWhenInUse, kCLAuthorizationStatusAuthorizedAlways -> manager.requestLocation()
            kCLAuthorizationStatusDenied, kCLAuthorizationStatusRestricted -> finish(LocationResult.Denied)
            else -> finish(LocationResult.Unavailable)
        }
    }

    private fun finish(result: LocationResult) {
        if (!waiting) return
        waiting = false
        onResult(result)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun CLLocation.toResult(): LocationResult = coordinate.useContents { LocationResult.Found(GeoPoint(latitude, longitude)) }
