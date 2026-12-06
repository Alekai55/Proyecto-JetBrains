package com.circulo.data

/**
 * Instancia única del repositorio, compartida por la app, Android Auto y iOS.
 *
 * Se usa Firebase si la plataforma lo ha configurado (`google-services.json` o
 * `GoogleService-Info.plist`); si no, el modo demostración.
 */
object Repositories {
    private var instance: CirculoRepository? = null

    fun get(useFirebase: Boolean): CirculoRepository =
        instance ?: (if (useFirebase) FirebaseRepository() else DemoRepository()).also { instance = it }
}
