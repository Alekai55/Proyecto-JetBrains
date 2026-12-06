package com.carcheck.data

import com.carcheck.domain.Garage
import com.carcheck.domain.Refuel
import com.carcheck.domain.Vehicle
import com.carcheck.domain.Wash
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Where the app keeps its single JSON document. Each platform provides a file in its own app folder. */
interface TextStore {
    fun read(): String?

    fun write(text: String)
}

/** Keeps everything in memory, for tests and previews. */
class InMemoryTextStore(var text: String? = null) : TextStore {
    override fun read(): String? = text

    override fun write(text: String) {
        this.text = text
    }
}

/**
 * Single source of truth for the user's data, shared by the phone UI and the Android Auto screens.
 *
 * Data lives on the device only: the whole [Garage] is small, so it is kept in memory and saved
 * as one JSON document after every change. Writes are serialized with a [Mutex].
 */
class GarageRepository(private val store: TextStore, scope: CoroutineScope) {
    private val mutex = Mutex()
    private val state = MutableStateFlow<Garage?>(null)

    /** `null` while the file is being read for the first time. */
    val garage: StateFlow<Garage?> = state.asStateFlow()

    init {
        scope.launch { ensureLoaded() }
    }

    /** Reads the stored data once. Safe to call many times. */
    suspend fun ensureLoaded(): Garage = mutex.withLock { loadLocked() }

    private suspend fun loadLocked(): Garage {
        state.value?.let { return it }
        val text = withContext(Dispatchers.IO) { store.read() }
        val loaded = text?.let { decode(it) } ?: Garage()
        state.value = loaded
        return loaded
    }

    /** Adds a refuel (id 0) or replaces the one with the same id. The car's km only ever move forward. */
    suspend fun saveRefuel(refuel: Refuel) = update { garage ->
        val stored = if (refuel.id == 0L) refuel.copy(id = garage.nextId()) else refuel
        val vehicle = garage.vehicle.let { vehicle ->
            if ((vehicle.currentKm ?: 0) < stored.odometerKm) vehicle.copy(currentKm = stored.odometerKm) else vehicle
        }
        garage.copy(vehicle = vehicle, refuels = garage.refuels.filterNot { it.id == stored.id } + stored)
    }

    suspend fun deleteRefuel(id: Long) = update { garage -> garage.copy(refuels = garage.refuels.filterNot { it.id == id }) }

    /** Adds a wash (id 0) or replaces the one with the same id. */
    suspend fun saveWash(wash: Wash) = update { garage ->
        val stored = if (wash.id == 0L) wash.copy(id = garage.nextId()) else wash
        garage.copy(washes = garage.washes.filterNot { it.id == stored.id } + stored)
    }

    suspend fun deleteWash(id: Long) = update { garage -> garage.copy(washes = garage.washes.filterNot { it.id == id }) }

    suspend fun saveVehicle(vehicle: Vehicle) = update { it.copy(vehicle = vehicle) }

    /** Remembers the day of the last export, for the backup reminder. */
    suspend fun markBackedUp(today: LocalDate) = update { it.copy(lastBackup = today) }

    /** Replaces ALL data, as an import does. The last backup date is kept: importing is not exporting. */
    suspend fun replaceAll(garage: Garage) = update { current -> garage.copy(lastBackup = current.lastBackup) }

    /** Fills the app with [SampleData], so it can be tried without typing half a year of refuels. */
    suspend fun loadSample(today: LocalDate) = replaceAll(SampleData.garage(today))

    private suspend fun update(change: (Garage) -> Garage) {
        mutex.withLock {
            val updated = change(loadLocked())
            state.value = updated
            withContext(Dispatchers.IO) { store.write(json.encodeToString(Garage.serializer(), updated)) }
        }
    }

    private fun Garage.nextId(): Long = maxOf(refuels.maxOfOrNull { it.id } ?: 0, washes.maxOfOrNull { it.id } ?: 0) + 1

    private fun decode(text: String): Garage? = try {
        json.decodeFromString(Garage.serializer(), text)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
