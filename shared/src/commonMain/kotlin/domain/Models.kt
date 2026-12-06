package com.carcheck.domain

import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The car being tracked. Every field is user-editable; [currentKm] is unknown until the first reading. */
@Serializable
data class Vehicle(val plate: String = "", val model: String = "", val currentKm: Int? = null)

/**
 * One visit to the pump.
 *
 * Consumption can only be measured between two full tanks, so [isFullTank] matters for the stats.
 */
@Serializable
data class Refuel(
    val id: Long = 0,
    val date: LocalDate,
    val liters: Double,
    val pricePerLiter: Double,
    val odometerKm: Int,
    val isFullTank: Boolean,
) {
    /** Amount paid, rounded to cents. */
    val total: Double get() = refuelTotal(liters, pricePerLiter)
}

@Serializable
enum class WashType {
    @SerialName("exterior")
    Exterior,

    @SerialName("interior")
    Interior,

    @SerialName("full")
    Full,
}

@Serializable
enum class WashPlace {
    @SerialName("tunnel")
    Tunnel,

    @SerialName("self_service")
    SelfService,

    @SerialName("hand")
    Hand,
}

@Serializable
data class Wash(
    val id: Long = 0,
    val date: LocalDate,
    val type: WashType,
    val place: WashPlace,
    val price: Double? = null,
    val notes: String? = null,
)

/** Everything the app stores. It is saved as a single JSON document (see [Backup]). */
@Serializable
data class Garage(
    val vehicle: Vehicle = Vehicle(),
    val refuels: List<Refuel> = emptyList(),
    val washes: List<Wash> = emptyList(),
    val lastBackup: LocalDate? = null,
) {
    /** Newest first, by date and then by odometer. */
    val refuelsNewestFirst: List<Refuel>
        get() = refuels.sortedWith(compareByDescending<Refuel> { it.date }.thenByDescending { it.odometerKm })

    /** Newest first, by date and then by insertion order. */
    val washesNewestFirst: List<Wash>
        get() = washes.sortedWith(compareByDescending<Wash> { it.date }.thenByDescending { it.id })

    val recordCount: Int get() = refuels.size + washes.size

    val isEmpty: Boolean get() = recordCount == 0
}

/** Amount paid for [liters] at [pricePerLiter], rounded to cents. */
fun refuelTotal(liters: Double, pricePerLiter: Double): Double = kotlin.math.round(liters * pricePerLiter * 100) / 100
