package com.circulo.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileChangesTest {
    private val before = UserProfile(uid = "ana", firstName = "Ana", phone = "600", job = "Diseñadora")

    @Test
    fun eachChangeGoesToItsCategory() {
        val after = before.copy(phone = "611", homeAddress = "Calle Mayor 1", pets = listOf(Pet("Kiwi", "Gato")))
        val events = ProfileChanges.between(before, after, at = 1)
        assertEquals(
            setOf(Category.CONTACT.id, Category.HOME.id, Category.PETS.id),
            events.map { it.category }.toSet(),
        )
    }

    @Test
    fun statusIsBasicSoEveryContactSeesIt() {
        val events = ProfileChanges.between(before, before.copy(status = "De viaje"), at = 1)
        assertEquals("", events.single().category)
    }

    @Test
    fun firstSaveOnlyPublishesNewMedia() {
        val media = MediaItem(title = "Dune", type = MediaType.BOOK, day = "2026-12-04")
        val events = ProfileChanges.between(null, before.copy(dailyMedia = listOf(media)), at = 1)
        assertEquals(FeedEvent.Kind.MEDIA, events.single().kind)
        assertTrue(events.single().text.startsWith("ha leído"))
    }
}
