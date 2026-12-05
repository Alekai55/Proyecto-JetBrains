package com.circulo.data

import com.circulo.domain.UserProfile
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProfileCacheTest {
    private val profile = UserProfile(uid = "ana", firstName = "Ana")

    @Test
    fun theSameAccountGetsItsProfileBack() {
        val storage = MapSettings()
        ProfileCache(storage).write(profile)

        assertEquals(profile, ProfileCache(storage).read("ana"))
    }

    @Test
    fun anotherAccountGetsNothing() {
        val cache = ProfileCache(MapSettings())
        cache.write(profile)

        assertNull(cache.read("luis"))
    }

    @Test
    fun signingOutForgetsTheProfile() {
        val cache = ProfileCache(MapSettings())
        cache.write(profile)
        cache.clear()

        assertNull(cache.read("ana"))
    }
}
