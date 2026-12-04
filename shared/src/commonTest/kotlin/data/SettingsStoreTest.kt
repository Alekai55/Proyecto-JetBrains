package com.circulo.data

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsStoreTest {
    @Test
    fun settingsSurviveANewStore() {
        val storage = MapSettings()
        SettingsStore(storage).update { it.copy(circlesView = CirclesView.LIST, onboardingDone = true) }

        val reopened = SettingsStore(storage).appSettings.value
        assertEquals(CirclesView.LIST, reopened.circlesView)
        assertEquals(true, reopened.onboardingDone)
    }

    @Test
    fun corruptDataFallsBackToDefaults() {
        val storage = MapSettings("app_settings" to "{no es json")
        assertEquals(AppSettings(), SettingsStore(storage).appSettings.value)
    }
}
