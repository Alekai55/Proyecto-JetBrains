package com.carcheck.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StatsTest {
    private fun refuel(date: String, liters: Double, price: Double, km: Int, full: Boolean = true) =
        Refuel(date = LocalDate.parse(date), liters = liters, pricePerLiter = price, odometerKm = km, isFullTank = full)

    @Test
    fun consumptionNeedsTwoFullTanks() {
        assertNull(averageConsumption(consumptionSegments(listOf(refuel("2026-11-01", 40.0, 1.5, 1000)))))
    }

    @Test
    fun partialRefuelsAddToTheNextFullTank() {
        val segments = consumptionSegments(
            listOf(
                refuel("2026-11-01", 40.0, 1.5, 1000),
                refuel("2026-11-10", 10.0, 1.5, 1200, full = false),
                refuel("2026-11-20", 20.0, 1.5, 1500),
            ),
        )
        assertEquals(1, segments.size)
        assertEquals(500, segments[0].km)
        assertEquals(6.0, segments[0].litersPer100Km, 1e-9)
    }

    @Test
    fun partialRefuelsBeforeTheFirstFullTankAreIgnored() {
        val segments = consumptionSegments(
            listOf(
                refuel("2026-10-01", 15.0, 1.5, 800, full = false),
                refuel("2026-11-01", 40.0, 1.5, 1000),
                refuel("2026-11-20", 30.0, 1.5, 1500),
            ),
        )
        assertEquals(listOf(500), segments.map { it.km })
        assertEquals(6.0, averageConsumption(segments)!!, 1e-9)
    }

    @Test
    fun averageIsWeightedByDistance() {
        val segments = listOf(
            ConsumptionSegment(LocalDate(2026, 1, 1), km = 100, liters = 10.0),
            ConsumptionSegment(LocalDate(2026, 2, 1), km = 300, liters = 15.0),
        )
        assertEquals(6.25, averageConsumption(segments)!!, 1e-9)
    }

    @Test
    fun averagePriceIsWeightedByLiters() {
        val price = averagePricePerLiter(listOf(refuel("2026-11-01", 30.0, 1.0, 1), refuel("2026-11-02", 10.0, 2.0, 2)))
        assertEquals(1.25, price!!, 1e-9)
    }

    @Test
    fun spendingSplitsThisMonthAndMonthlyAverage() {
        val today = LocalDate(2026, 12, 6)
        val spending = fuelSpending(
            listOf(refuel("2026-10-15", 40.0, 1.5, 1000), refuel("2026-12-02", 20.0, 1.5, 1500)),
            today,
        )
        assertEquals(30.0, spending.thisMonth, 1e-9)
        assertEquals(90.0, spending.total, 1e-9)
        // October, November and December.
        assertEquals(30.0, spending.monthlyAverage!!, 1e-9)
    }

    @Test
    fun monthsSpannedCountsBothEnds() {
        assertEquals(1, monthsSpanned(LocalDate(2026, 12, 1), LocalDate(2026, 12, 31)))
        assertEquals(14, monthsSpanned(LocalDate(2025, 11, 30), LocalDate(2026, 12, 1)))
    }

    @Test
    fun costPerKmCombinesConsumptionAndPrice() {
        val refuels = listOf(refuel("2026-11-01", 40.0, 1.5, 1000), refuel("2026-11-20", 30.0, 1.5, 1500))
        // 6 L/100 km at 1,50 €/L = 0,09 €/km.
        assertEquals(0.09, costPerKm(refuels)!!, 1e-9)
    }

    @Test
    fun backupReminderOnlyWhenThereIsSomethingToLose() {
        val today = LocalDate(2026, 12, 6)
        assertEquals(false, Garage().isBackupDue(today))
        val withData = Garage(refuels = listOf(refuel("2026-12-01", 40.0, 1.5, 1000)))
        assertEquals(true, withData.isBackupDue(today))
        assertEquals(false, withData.copy(lastBackup = LocalDate(2026, 11, 20)).isBackupDue(today))
        assertEquals(true, withData.copy(lastBackup = LocalDate(2026, 11, 6)).isBackupDue(today))
    }
}
