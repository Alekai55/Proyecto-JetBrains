package com.carcheck

import androidx.compose.ui.window.ComposeUIViewController
import com.carcheck.data.DocumentTextStore
import com.carcheck.data.GarageRepository
import com.carcheck.ui.App
import kotlinx.coroutines.MainScope
import platform.UIKit.UIViewController

private val repository by lazy { GarageRepository(DocumentTextStore(), MainScope()) }

/** Entry point used by `iosApp/iosApp/ContentView.swift`: the whole UI comes from shared code. */
@Suppress("FunctionName", "unused")
fun MainViewController(): UIViewController = ComposeUIViewController { App(repository) }
