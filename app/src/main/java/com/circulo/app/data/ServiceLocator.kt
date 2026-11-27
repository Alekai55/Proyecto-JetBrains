package com.circulo.app.data

import android.content.Context

/** DI mínima: una instancia por proceso. */
object ServiceLocator {
    lateinit var settings: SettingsStore
        private set
    lateinit var appContext: Context
        private set
    val repo by lazy { Repository() }

    fun init(context: Context) {
        if (!::settings.isInitialized) {
            appContext = context.applicationContext
            settings = SettingsStore(appContext)
        }
    }
}
