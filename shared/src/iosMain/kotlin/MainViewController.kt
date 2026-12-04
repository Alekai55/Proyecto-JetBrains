package com.circulo

import androidx.compose.ui.window.ComposeUIViewController
import com.circulo.ui.App
import platform.UIKit.UIViewController

/** Punto de entrada que usa `iosApp/ContentView.swift`. */
@Suppress("FunctionName", "unused")
fun MainViewController(): UIViewController = ComposeUIViewController { App() }
