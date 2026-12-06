package com.carcheck.domain

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull

/**
 * Backup file format, the same one used by the original Car Check web and Expo apps:
 * `{ "app": "car-check", "version": 1, "exportedAt": ..., "vehicle": {...}, "refuels": [...], "washes": [...] }`.
 *
 * A file exported by any of them can be imported by the others.
 */
object Backup {
    const val APP = "car-check"
    const val VERSION = 1

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        explicitNulls = true
        encodeDefaults = true
    }

    /** Serializes the user's data. Record ids stay out of the file: they only make sense on one device. */
    fun export(garage: Garage, exportedAt: String): String = json.encodeToString(
        BackupFile.serializer(),
        BackupFile(
            exportedAt = exportedAt,
            vehicle = garage.vehicle,
            refuels = garage.refuelsNewestFirst.map { BackupRefuel(it.date, it.liters, it.pricePerLiter, it.odometerKm, it.isFullTank) },
            washes = garage.washesNewestFirst.map { BackupWash(it.date, it.type, it.place, it.price, it.notes) },
        ),
    )

    /** `car-check-2026-12-07.json` */
    fun fileName(today: LocalDate): String = "car-check-$today.json"

    /** Validates a whole backup file. One bad record rejects the file, so an import never half-works. */
    fun parse(text: String): BackupResult {
        val root = try {
            json.parseToJsonElement(text)
        } catch (_: SerializationException) {
            return BackupResult.Failure(BackupError.NotJson)
        }
        if (root !is JsonObject || (root["app"] as? JsonPrimitive)?.content != APP) {
            return BackupResult.Failure(BackupError.NotCarCheck)
        }
        val version = (root["version"] as? JsonPrimitive)?.intOrNull
        if (version != VERSION) return BackupResult.Failure(BackupError.UnsupportedVersion)

        val vehicle = root["vehicle"]?.decodeOrNull<Vehicle>()?.takeIf { (it.currentKm ?: 0) >= 0 }
            ?: return BackupResult.Failure(BackupError.InvalidVehicle)
        val refuelsJson = root["refuels"] as? JsonArray
        val washesJson = root["washes"] as? JsonArray
        if (refuelsJson == null || washesJson == null) return BackupResult.Failure(BackupError.MissingLists)

        val refuels = refuelsJson.mapIndexed { index, element ->
            val refuel = element.decodeOrNull<BackupRefuel>()?.takeIf { it.isValid }
                ?: return BackupResult.Failure(BackupError.InvalidRefuel(index + 1))
            Refuel(index + 1L, refuel.date, refuel.liters, refuel.pricePerLiter, refuel.odometerKm, refuel.isFullTank)
        }
        val washes = washesJson.mapIndexed { index, element ->
            val wash = element.decodeOrNull<BackupWash>()?.takeIf { it.isValid }
                ?: return BackupResult.Failure(BackupError.InvalidWash(index + 1))
            Wash(index + 1L, wash.date, wash.type, wash.place, wash.price, wash.notes)
        }
        return BackupResult.Success(Garage(vehicle, refuels, washes))
    }

    private inline fun <reified T> JsonElement.decodeOrNull(): T? = try {
        json.decodeFromJsonElement<T>(this)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}

sealed interface BackupResult {
    data class Success(val garage: Garage) : BackupResult

    data class Failure(val error: BackupError) : BackupResult
}

sealed interface BackupError {
    data object NotJson : BackupError

    data object NotCarCheck : BackupError

    data object UnsupportedVersion : BackupError

    data object InvalidVehicle : BackupError

    data object MissingLists : BackupError

    /** [number] counts from 1, as a person would. */
    data class InvalidRefuel(val number: Int) : BackupError

    data class InvalidWash(val number: Int) : BackupError
}

@Serializable
private data class BackupFile(
    val app: String = Backup.APP,
    val version: Int = Backup.VERSION,
    val exportedAt: String,
    val vehicle: Vehicle,
    val refuels: List<BackupRefuel>,
    val washes: List<BackupWash>,
)

@Serializable
private data class BackupRefuel(
    val date: LocalDate,
    val liters: Double,
    val pricePerLiter: Double,
    val odometerKm: Int,
    val isFullTank: Boolean,
) {
    val isValid: Boolean get() = liters > 0 && pricePerLiter > 0 && odometerKm > 0 && liters.isFinite() && pricePerLiter.isFinite()
}

@Serializable
private data class BackupWash(
    val date: LocalDate,
    val type: WashType,
    val place: WashPlace,
    val price: Double? = null,
    val notes: String? = null,
) {
    val isValid: Boolean get() = price == null || (price >= 0 && price.isFinite())
}
