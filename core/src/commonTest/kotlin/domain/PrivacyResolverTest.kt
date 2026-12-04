package com.circulo.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PrivacyResolverTest {
    private val friends = PrivateCircle(
        id = "c1",
        name = "Los 4",
        memberIds = listOf("ana", "luis", "pablo", "marta"),
        categories = (Category.entries - Category.PARTNER).map { it.id },
    )
    private val family = PrivateCircle(id = "c2", name = "Familia", memberIds = listOf("mama"))
    private val work = PrivateCircle(
        id = "c3",
        name = "Trabajo",
        memberIds = listOf("luis", "jefe"),
        categories = listOf(Category.CONTACT.id, Category.WORK.id),
    )
    private val circles = listOf(friends, family, work)

    @Test
    fun overrideAllowsWhatTheCircleHides() {
        val privacy = PrivacySettings().withOverride("pablo", Category.PARTNER, true)
        assertTrue(PrivacyResolver.access("pablo", Category.PARTNER, circles, privacy).allowed)
        assertFalse(PrivacyResolver.access("ana", Category.PARTNER, circles, privacy).allowed)
    }

    @Test
    fun mostGenerousCircleWins() {
        val access = PrivacyResolver.access("luis", Category.HOME, circles, PrivacySettings())
        assertTrue(access.allowed)
        assertEquals(listOf(friends), assertIs<AccessSource.Circles>(access.source).circles)
    }

    @Test
    fun denyOverrideBeatsCircles() {
        val privacy = PrivacySettings().withOverride("mama", Category.HOME, false)
        assertFalse(PrivacyResolver.access("mama", Category.HOME, circles, privacy).allowed)
    }

    @Test
    fun contactWithoutCircleGetsDefaults() {
        val categories = PrivacyResolver.categoriesFor("stranger", circles, PrivacySettings())
        assertEquals(setOf(Category.CONTACT), categories)
    }

    @Test
    fun removingOverrideInheritsAgain() {
        val privacy = PrivacySettings()
            .withOverride("pablo", Category.PARTNER, true)
            .withOverride("pablo", Category.PARTNER, null)
        assertTrue(privacy.overrides.isEmpty())
        assertFalse(PrivacyResolver.access("pablo", Category.PARTNER, circles, privacy).allowed)
    }

    @Test
    fun readersPerCategory() {
        val readers = PrivacyResolver.readers(listOf("ana", "jefe", "mama", "loose"), circles, PrivacySettings())
        assertEquals(listOf("mama"), readers[Category.PARTNER])
        assertEquals(listOf("ana", "jefe", "loose", "mama"), readers[Category.CONTACT])
        assertEquals(listOf("ana", "mama"), readers[Category.HOME])
    }

    @Test
    fun previewHidesForbiddenFields() {
        val me = UserProfile(
            firstName = "Ale",
            phone = "600",
            homeAddress = "Calle 1",
            partnerName = "Sara",
            status = "Hola",
        )
        val preview = me.visibleTo(setOf(Category.CONTACT))
        assertEquals("600", preview.phone)
        assertEquals("", preview.homeAddress)
        assertEquals("", preview.partnerName)
        assertEquals("Hola", preview.status)
    }
}
