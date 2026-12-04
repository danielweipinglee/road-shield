package com.roadshield.app.auto

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

/**
 * Android Auto entry point for Road Shield's native car-screen UI.
 * Displays active protection status, live camera/My Spot alerts, and a
 * distraction-free 1-tap "+ Mark Spot" button directly on the car dashboard.
 */
class RoadShieldCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = RoadShieldCarScreen(carContext)
    }
}
