package com.carcheck.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** Distance and fuel between two full tanks. */
data class ConsumptionSegment(val endDate: LocalDate, val km: Int, val liters: Double) {
    val litersPer100Km: Double get() = liters / km * 100
}

/**
 * Splits the refuel history into full-tank-to-full-tank segments, ordered by odometer.
 *
 * Each segment adds the liters of the closing full tank and of any partial refuel in between,
 * and divides them by the km driven. Partial refuels before the first full tank are ignored.
 */
fun consumptionSegments(refuels: List<Refuel>): List<ConsumptionSegment> {
    val sorted = refuels.sortedWith(compareBy<Refuel> { it.odometerKm }.thenBy { it.date })
    val segments = mutableListOf<ConsumptionSegment>()
    var startKm: Int? = null
    var liters = 0.0

    for (refuel in sorted) {
        val start = startKm
        if (start == null) {
            if (refuel.isFullTank) startKm = refuel.odometerKm
            continue
        }
        liters += refuel.liters
        if (refuel.isFullTank) {
            val km = refuel.odometerKm - start
            if (km > 0) segments += ConsumptionSegment(refuel.date, km, liters)
            startKm = refuel.odometerKm
            liters = 0.0
        }
    }
    return segments
}

/** Average L/100 km over every segment, weighted by distance. `null` until there are two full tanks. */
fun averageConsumption(segments: List<ConsumptionSegment>): Double? {
    val km = segments.sumOf { it.km }
    if (km == 0) return null
    return segments.sumOf { it.liters } / km * 100
}

/** Average €/L weighted by liters. */
fun averagePricePerLiter(refuels: List<Refuel>): Double? {
    val liters = refuels.sumOf { it.liters }
    if (liters == 0.0) return null
    return refuels.sumOf { it.liters * it.pricePerLiter } / liters
}

/** Calendar months from [from] to [today], both included (at least 1). */
fun monthsSpanned(from: LocalDate, today: LocalDate): Int = maxOf(
    1,
    (today.year - from.year) * 12 + (today.month.ordinal - from.month.ordinal) + 1,
)

data class FuelSpending(val thisMonth: Double, val monthlyAverage: Double?, val total: Double)

/** Fuel spending this calendar month, and the monthly average since the first refuel. */
fun fuelSpending(refuels: List<Refuel>, today: LocalDate): FuelSpending {
    if (refuels.isEmpty()) return FuelSpending(thisMonth = 0.0, monthlyAverage = null, total = 0.0)
    val total = refuels.sumOf { it.total }
    val thisMonth = refuels.filter { it.date.year == today.year && it.date.month == today.month }.sumOf { it.total }
    val first = refuels.minOf { it.date }
    return FuelSpending(thisMonth, total / monthsSpanned(first, today), total)
}

/**
 * Fuel cost per kilometre over the measured segments: what each km really costs at the pump.
 * Uses the average price, so it stays meaningful even with a few partial refuels.
 */
fun costPerKm(refuels: List<Refuel>): Double? {
    val consumption = averageConsumption(consumptionSegments(refuels)) ?: return null
    val price = averagePricePerLiter(refuels) ?: return null
    return consumption / 100 * price
}

/** Whole days from [date] to [today] (0 = today). Calendar based, so DST changes do not matter. */
fun daysSince(date: LocalDate, today: LocalDate): Int = date.daysUntil(today)

/** Everything the dashboard shows, computed once from the stored data. */
data class Dashboard(
    val averageConsumption: Double?,
    val lastConsumption: Double?,
    val averagePrice: Double?,
    val spending: FuelSpending,
    val costPerKm: Double?,
    val segments: List<ConsumptionSegment>,
    val lastRefuel: Refuel?,
    val lastWash: Wash?,
    val daysSinceLastWash: Int?,
)

fun Garage.dashboard(today: LocalDate): Dashboard {
    val segments = consumptionSegments(refuels)
    val lastWash = washesNewestFirst.firstOrNull()
    return Dashboard(
        averageConsumption = averageConsumption(segments),
        lastConsumption = segments.lastOrNull()?.litersPer100Km,
        averagePrice = averagePricePerLiter(refuels),
        spending = fuelSpending(refuels, today),
        costPerKm = costPerKm(refuels),
        segments = segments,
        lastRefuel = refuelsNewestFirst.firstOrNull(),
        lastWash = lastWash,
        daysSinceLastWash = lastWash?.let { daysSince(it.date, today) },
    )
}
