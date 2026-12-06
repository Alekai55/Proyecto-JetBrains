package com.carcheck.android.car

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator
import com.carcheck.android.CarCheckApplication

/** Android Auto entry point. Uses the same repository and statistics as the phone app. */
class CarCheckCarAppService : CarAppService() {
    // Sideloaded app for the contest: any host (including the Desktop Head Unit) may connect.
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen =
            DashboardCarScreen(carContext, (application as CarCheckApplication).repository)
    }
}
