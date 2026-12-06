package com.circulo.ui.components

import androidx.compose.runtime.Composable
import kotlin.math.abs
import kotlin.math.roundToLong

/** Un punto en el mapa, en grados. */
data class GeoPoint(val latitude: Double, val longitude: Double)

/** Resultado de pedir la ubicación actual una vez. */
sealed interface LocationResult {
    data class Found(val point: GeoPoint) : LocationResult

    /** La persona no ha dado permiso. */
    data object Denied : LocationResult

    /** La ubicación del móvil está apagada o no se ha podido obtener a tiempo. */
    data object Unavailable : LocationResult
}

/** Pide la ubicación actual una sola vez; la app no la sigue ni la guarda. */
interface LocationRequester {
    fun request()
}

/**
 * Ubicación de la plataforma: pide permiso en el momento (solo mientras se usa la app) y
 * devuelve un único punto a [onResult].
 */
@Composable
expect fun rememberLocationRequester(onResult: (LocationResult) -> Unit): LocationRequester

/** Enlace de mapas que se abre en cualquier móvil, con cinco decimales (un metro, más o menos). */
fun mapsLink(point: GeoPoint): String = "https://maps.google.com/?q=${coordinate(point.latitude)},${coordinate(point.longitude)}"

/** Mensaje listo para enviar: "Estoy aquí" y el enlace. */
fun locationMessage(point: GeoPoint): String = "Estoy aquí: ${mapsLink(point)}"

private const val DECIMALS = 100_000L

private fun coordinate(value: Double): String {
    val scaled = (abs(value) * DECIMALS).roundToLong()
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    return "$sign${scaled / DECIMALS}.${(scaled % DECIMALS).toString().padStart(5, '0')}"
}
