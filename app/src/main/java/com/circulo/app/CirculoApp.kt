package com.circulo.app

import android.app.Application
import com.circulo.app.data.ServiceLocator
import com.circulo.app.notify.Notifier
import com.circulo.app.notify.Scheduler

class CirculoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
        Notifier.createChannels(this)
        Scheduler.scheduleAll(this)
    }
}
