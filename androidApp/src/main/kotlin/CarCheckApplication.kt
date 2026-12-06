package com.carcheck.android

import android.app.Application
import com.carcheck.data.FileTextStore
import com.carcheck.data.GarageRepository
import kotlinx.coroutines.MainScope
import java.io.File

/** Owns the single [GarageRepository], so the phone UI and Android Auto always see the same data. */
class CarCheckApplication : Application() {
    val repository: GarageRepository by lazy { GarageRepository(FileTextStore(File(filesDir, "garage.json")), MainScope()) }
}
