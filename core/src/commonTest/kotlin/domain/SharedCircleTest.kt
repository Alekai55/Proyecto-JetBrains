package com.circulo.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedCircleTest {
    private val active = SharedCircle(
        id = "c1",
        name = "Los 4",
        memberIds = listOf("me", "ana", "luis", "pablo"),
        activated = true,
    )
    private val pending = SharedCircle(id = "c2", name = "Viaje", memberIds = listOf("me", "ana"))
    private val settings = mapOf(
        "c1" to CircleSettings("c1", alias = "Mis 4", categories = listOf(Category.CONTACT.id, Category.HOME.id)),
        "c2" to CircleSettings("c2", categories = Category.allIds),
    )

    @Test
    fun onlyActiveCirclesCountAndExcludeMe() {
        val circles = privacyCircles("me", emptyList(), listOf(active, pending), settings)
        assertEquals(1, circles.size)
        assertEquals(listOf("ana", "luis", "pablo"), circles[0].memberIds)
        assertEquals("Mis 4", circles[0].name)
    }

    @Test
    fun pendingCircleSharesNothing() {
        val circles = privacyCircles("me", emptyList(), listOf(pending), settings)
        assertEquals(setOf(Category.CONTACT), PrivacyResolver.categoriesFor("ana", circles, PrivacySettings()))
    }

    @Test
    fun overrideBeatsSharedCircle() {
        val circles = privacyCircles("me", emptyList(), listOf(active), settings)
        assertTrue(PrivacyResolver.access("pablo", Category.HOME, circles, PrivacySettings()).allowed)
        val privacy = PrivacySettings().withOverride("pablo", Category.HOME, false)
        assertFalse(PrivacyResolver.access("pablo", Category.HOME, circles, privacy).allowed)
    }

    @Test
    fun withoutSettingsNothingExtraIsShown() {
        val circles = privacyCircles("me", emptyList(), listOf(active), emptyMap())
        assertFalse(PrivacyResolver.access("ana", Category.CONTACT, circles, PrivacySettings()).allowed)
    }

    @Test
    fun membersMissingToActivate() {
        assertEquals(1, pending.missingToActivate)
        assertEquals(0, active.missingToActivate)
    }
}
