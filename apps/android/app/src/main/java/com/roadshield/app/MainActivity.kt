package com.roadshield.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.roadshield.app.data.RoadShieldDatabase
import com.roadshield.app.data.SyntheticVerticalSliceFixtures
import com.roadshield.app.service.DrivingSessionBus
import com.roadshield.app.service.DrivingSessionForegroundService
import com.roadshield.app.ui.RoadShieldApp
import com.roadshield.app.ui.RoadShieldTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { /* Permissions requested; user sees live status on Drive screen */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestRequiredPermissions()

        val db = RoadShieldDatabase.getInstance(this)
        lifecycleScope.launch {
            if (db.mySpotDao().getAll().isEmpty()) {
                SyntheticVerticalSliceFixtures.defaultSpots.forEach { db.mySpotDao().upsert(it) }
            }
        }

        setContent {
            RoadShieldTheme {
                val sessionState by DrivingSessionBus.state.collectAsState()
                val spots by db.mySpotDao().observeAll().collectAsState(initial = emptyList())

                RoadShieldApp(
                    sessionState = sessionState,
                    spots = spots,
                    onStartLiveSession = { sendServiceAction(DrivingSessionForegroundService.ACTION_START_LIVE) },
                    onStartSyntheticReplay = { sendServiceAction(DrivingSessionForegroundService.ACTION_START_SYNTHETIC) },
                    onStopSession = { sendServiceAction(DrivingSessionForegroundService.ACTION_STOP) },
                    onAddSpot = { spot -> lifecycleScope.launch { db.mySpotDao().upsert(spot) } },
                    onToggleSpot = { id, enabled -> lifecycleScope.launch { db.mySpotDao().setEnabled(id, enabled) } },
                    onToggleSpotSharing = { id, shared ->
                        lifecycleScope.launch {
                            db.mySpotDao().setSharingVisibility(
                                id = id,
                                visibility = if (shared) "SHARED_COMMUNITY" else "PRIVATE",
                            )
                        }
                    },
                    onDeleteSpot = { id -> lifecycleScope.launch { db.mySpotDao().deleteById(id) } },
                )
            }
        }
    }

    private fun requestRequiredPermissions() {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    private fun sendServiceAction(action: String) {
        val intent = Intent(this, DrivingSessionForegroundService::class.java).apply {
            this.action = action
        }
        if (action == DrivingSessionForegroundService.ACTION_STOP) {
            startService(intent)
        } else {
            ContextCompat.startForegroundService(this, intent)
        }
    }
}
