package com.circulo.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class RecentMediaTest {
    @Test
    fun keepsOnlyTheLastSevenDays() {
        val profile = UserProfile(
            dailyMedia = listOf(
                MediaItem(title = "Hoy", day = "2026-12-04"),
                MediaItem(title = "Hace 6 días", day = "2026-11-28"),
                MediaItem(title = "Hace 7 días", day = "2026-11-27"),
                MediaItem(title = "Sin fecha"),
                MediaItem(title = "", day = "2026-12-04"),
            ),
        )
        val titles = profile.recentMedia(LocalDate(2026, 12, 4)).map { it.title }
        assertEquals(listOf("Hoy", "Hace 6 días"), titles)
    }
}
