package com.roadshield.app.auto

import android.content.Intent
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.roadshield.app.data.CameraBundleRepository
import com.roadshield.app.data.UserSettingsStore
import com.roadshield.app.engine.UnitsFormatter
import com.roadshield.app.service.DrivingSessionBus
import com.roadshield.app.service.DrivingSessionForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Distraction-optimized Android Auto dashboard screen (PaneTemplate).
 * Mirrors live Road Shield driving state with 1-tap Start/Stop and + Mark Spot.
 */
class RoadShieldCarScreen(carContext: CarContext) : Screen(carContext) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null
    private val cameraCount: Int = CameraBundleRepository.loadVerifiedBundle(carContext).cameras.size

    init {
        UserSettingsStore.init(carContext)
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                collectorJob?.cancel()
                collectorJob = scope.launch {
                    DrivingSessionBus.state.collect { invalidate() }
                }
            }

            override fun onStop(owner: LifecycleOwner) {
                collectorJob?.cancel()
            }

            override fun onDestroy(owner: LifecycleOwner) {
                scope.cancel()
            }
        })
    }

    override fun onGetTemplate(): Template {
        val state = DrivingSessionBus.state.value
        val useMetric = UserSettingsStore.settings.value.useMetricUnits
        val speedVal = UnitsFormatter.speedValue(state.speedMps, useMetric)
        val unitLabel = UnitsFormatter.speedUnitLabel(useMetric)

        val statusRow = Row.Builder()
            .setTitle(if (state.isActive) "$speedVal $unitLabel · Protection Active" else "Protection Off")
            .addText(if (state.isActive) "${state.gpsStatus} · ${state.gpsPowerMode}" else "$cameraCount verified Bay Area cameras ready")
            .build()

        val alert = state.activeAlert
        val alertRow = if (alert != null) {
            val distLabel = UnitsFormatter.formatDistance(alert.distanceMeters, useMetric)
            Row.Builder()
                .setTitle(if (alert.isSpeedEscalated) "OVER LIMIT · ${alert.title}" else alert.title)
                .addText("${alert.subtitle} · $distLabel ahead")
                .build()
        } else {
            Row.Builder()
                .setTitle("All Clear Ahead")
                .addText("Audio alerts work even when Google Maps is on screen")
                .build()
        }

        val paneBuilder = Pane.Builder()
            .addRow(statusRow)
            .addRow(alertRow)

        if (state.isActive) {
            paneBuilder.addAction(
                Action.Builder()
                    .setTitle("+ Mark Spot")
                    .setBackgroundColor(CarColor.PRIMARY)
                    .setOnClickListener {
                        sendServiceAction(DrivingSessionForegroundService.ACTION_QUICK_MARK_SPOT, foreground = false)
                    }
                    .build(),
            )
            paneBuilder.addAction(
                Action.Builder()
                    .setTitle("Stop")
                    .setOnClickListener {
                        sendServiceAction(DrivingSessionForegroundService.ACTION_STOP, foreground = false)
                    }
                    .build(),
            )
        } else {
            paneBuilder.addAction(
                Action.Builder()
                    .setTitle("Start Protection")
                    .setBackgroundColor(CarColor.PRIMARY)
                    .setOnClickListener {
                        sendServiceAction(DrivingSessionForegroundService.ACTION_START_LIVE, foreground = true)
                    }
                    .build(),
            )
        }

        return PaneTemplate.Builder(paneBuilder.build())
            .setTitle("Road Shield")
            .setHeaderAction(Action.APP_ICON)
            .build()
    }

    private fun sendServiceAction(action: String, foreground: Boolean) {
        val intent = Intent(carContext, DrivingSessionForegroundService::class.java).apply {
            this.action = action
        }
        if (foreground) {
            ContextCompat.startForegroundService(carContext, intent)
        } else {
            carContext.startService(intent)
        }
    }
}
