package com.carcheck.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BackupTest {
    /** A file as exported by the original Car Check web app. */
    private val webExport = """
        {
          "app": "car-check",
          "version": 1,
          "exportedAt": "2026-12-03T18:00:00.000Z",
          "vehicle": { "plate": "8008CSK", "model": "Daewoo Lacetti", "currentKm": null },
          "refuels": [
            { "date": "2026-12-01", "liters": 40.5, "pricePerLiter": 1.459, "odometerKm": 185000, "isFullTank": true }
          ],
          "washes": [
            { "date": "2026-11-28", "type": "full", "place": "self_service", "price": null, "notes": null }
          ]
        }
    """.trimIndent()

    @Test
    fun importsAWebAppBackup() {
        val garage = assertIs<BackupResult.Success>(Backup.parse(webExport)).garage
        assertEquals("Daewoo Lacetti", garage.vehicle.model)
        assertEquals(LocalDate(2026, 12, 1), garage.refuels.single().date)
        assertEquals(WashType.Full, garage.washes.single().type)
        assertEquals(WashPlace.SelfService, garage.washes.single().place)
    }

    @Test
    fun exportRoundTrips() {
        val garage = assertIs<BackupResult.Success>(Backup.parse(webExport)).garage
        val again = assertIs<BackupResult.Success>(Backup.parse(Backup.export(garage, "2026-12-06T10:00:00Z"))).garage
        assertEquals(garage, again)
    }

    @Test
    fun exportKeepsTheSharedFieldNames() {
        val text = Backup.export(Garage(Vehicle("8008CSK", "Lacetti", null)), "2026-12-06T10:00:00Z")
        listOf("\"app\": \"car-check\"", "\"version\": 1", "\"exportedAt\"", "\"currentKm\": null").forEach { field ->
            assertTrue(field in text, "missing $field in $text")
        }
    }

    @Test
    fun rejectsTheWholeFileIfOneRecordIsWrong() {
        val broken = webExport.replace("\"liters\": 40.5", "\"liters\": -1")
        assertEquals(BackupResult.Failure(BackupError.InvalidRefuel(1)), Backup.parse(broken))
    }

    @Test
    fun rejectsOtherFiles() {
        assertEquals(BackupResult.Failure(BackupError.NotJson), Backup.parse("not json"))
        assertEquals(BackupResult.Failure(BackupError.NotCarCheck), Backup.parse("""{"app":"other"}"""))
        assertEquals(BackupResult.Failure(BackupError.UnsupportedVersion), Backup.parse("""{"app":"car-check","version":2}"""))
    }
}
