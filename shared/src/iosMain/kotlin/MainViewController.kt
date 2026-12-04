package com.circulo

import androidx.compose.ui.window.ComposeUIViewController
import com.circulo.data.Repositories
import com.circulo.ui.App
import platform.UIKit.UIViewController

/**
 * Punto de entrada que usa `iosApp/ContentView.swift`.
 *
 * @param useFirebase `true` si la app tiene `GoogleService-Info.plist` y ha llamado a `FirebaseApp.configure()`.
 */
@Suppress("FunctionName", "unused")
fun MainViewController(useFirebase: Boolean): UIViewController =
    ComposeUIViewController { App(Repositories.get(useFirebase)) }
