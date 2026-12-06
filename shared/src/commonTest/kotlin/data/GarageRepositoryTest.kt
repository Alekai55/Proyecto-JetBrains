package com.carcheck.data

import com.carcheck.domain.Refuel
import com.carcheck.domain.Vehicle
import com.carcheck.domain.Wash
import com.carcheck.domain.WashPlace
import com.carcheck.domain.WashType
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GarageRepositoryTest {
    private val day = LocalDate(2026, 12, 6)

    @Test
    fun savesAndReloadsFromTheStore() = runTest {
        val store = InMemoryTextStore()
        val repository = GarageRepository(store, backgroundScope)
        repository.saveVehicle(Vehicle("8008CSK", "Lacetti", 1000))
        repository.saveRefuel(Refuel(date = day, liters = 40.0, pricePerLiter = 1.5, odometerKm = 1500, isFullTank = true))
        repository.saveWash(Wash(date = day, type = WashType.Exterior, place = WashPlace.Tunnel))

        val reloaded = GarageRepository(store, backgroundScope).ensureLoaded()
        assertEquals(1, reloaded.refuels.size)
        assertEquals(1, reloaded.washes.size)
        // A refuel with more km than the car moves the car's odometer forward.
        assertEquals(1500, reloaded.vehicle.currentKm)
        assertTrue(reloaded.refuels.single().id != reloaded.washes.single().id)
    }

    @Test
    fun odometerNeverGoesBack() = runTest {
        val repository = GarageRepository(InMemoryTextStore(), backgroundScope)
        repository.saveVehicle(Vehicle("8008CSK", "Lacetti", 2000))
        repository.saveRefuel(Refuel(date = day, liters = 40.0, pricePerLiter = 1.5, odometerKm = 1500, isFullTank = true))
        assertEquals(2000, repository.ensureLoaded().vehicle.currentKm)
    }

    @Test
    fun editingReplacesAndDeletingRemoves() = runTest {
        val repository = GarageRepository(InMemoryTextStore(), backgroundScope)
        repository.saveRefuel(Refuel(date = day, liters = 40.0, pricePerLiter = 1.5, odometerKm = 1500, isFullTank = true))
        val stored = repository.ensureLoaded().refuels.single()
        repository.saveRefuel(stored.copy(liters = 30.0))
        assertEquals(listOf(30.0), repository.ensureLoaded().refuels.map { it.liters })
        repository.deleteRefuel(stored.id)
        assertTrue(repository.ensureLoaded().refuels.isEmpty())
    }

    @Test
    fun corruptFileStartsEmptyInsteadOfCrashing() = runTest {
        val garage = GarageRepository(InMemoryTextStore("{broken"), backgroundScope).ensureLoaded()
        assertTrue(garage.isEmpty)
    }

    @Test
    fun sampleDataIsCurrentAndConsistent() = runTest {
        val repository = GarageRepository(InMemoryTextStore(), backgroundScope)
        repository.loadSample(day)
        val garage = repository.ensureLoaded()
        assertNotNull(garage.refuels.maxOfOrNull { it.date }?.takeIf { it <= day })
        assertEquals(garage.refuels.maxOf { it.odometerKm }, garage.vehicle.currentKm)
    }
}
