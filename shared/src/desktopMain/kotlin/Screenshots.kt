package com.carcheck

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.carcheck.data.GarageRepository
import com.carcheck.data.InMemoryTextStore
import com.carcheck.data.today
import com.carcheck.ui.App
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.util.Locale

/**
 * Renders every tab with the sample data to PNG files, without a window:
 * `./gradlew :shared:screenshots` writes them to `shared/build/screenshots`.
 */
fun main(args: Array<String>) {
    val output = File(args.firstOrNull() ?: "build/screenshots").apply { mkdirs() }
    val tabs = listOf("fuel", "washes", "car")
    for (language in listOf("en", "es")) {
        Locale.setDefault(Locale.forLanguageTag(language))
        for (dark in listOf(false, true)) {
            tabs.forEachIndexed { index, name ->
                val repository = GarageRepository(InMemoryTextStore(), CoroutineScope(Dispatchers.Unconfined))
                runBlocking { repository.loadSample(today()) }
                val scene = ImageComposeScene(width = 1080, height = 2160, density = Density(2.75f)) {
                    CompositionLocalProvider(LocalLifecycleOwner provides ResumedOwner) {
                        App(repository, initialTab = index, dark = dark)
                    }
                }
                var image = scene.render(0)
                for (frame in 1..30) image = scene.render(frame * 50_000_000L)
                val file = File(output, "${name}_${language}${if (dark) "_dark" else ""}.png")
                file.writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
                scene.close()
                println("Wrote $file")
            }
        }
    }
}

private object ResumedOwner : LifecycleOwner {
    override val lifecycle: Lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
}
