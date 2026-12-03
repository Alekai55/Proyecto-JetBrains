package com.circulo.app.data

import com.circulo.app.util.Days
import com.circulo.app.util.Weeks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailyMediaTest {
    private fun ago(n: Long) = LocalDate.now().minusDays(n).toString()

    @Test fun `ultimos 7 dias`() {
        assertTrue(Days.isRecent(ago(0)))
        assertTrue(Days.isRecent(ago(6)))
        assertFalse(Days.isRecent(ago(7)))
        assertFalse(Days.isRecent(LocalDate.now().plusDays(1).toString()))
    }

    @Test fun `etiquetas hoy y ayer`() {
        assertEquals("Hoy", Days.label(ago(0)))
        assertEquals("Ayer", Days.label(ago(1)))
    }

    @Test fun `recentMedia descarta lo antiguo y respeta el formato semanal anterior`() {
        val p = UserProfile(
            mediaWeek = Weeks.current(),
            weeklyMedia = listOf(
                MediaItem(title = "Hoy", day = ago(0)),
                MediaItem(title = "Viejo", day = ago(10)),
                MediaItem(title = "Semanal antiguo"),
                MediaItem(title = "", day = ago(0)),
            ),
        )
        assertEquals(listOf("Hoy", "Semanal antiguo"), p.recentMedia.map { it.title })
    }
}
