package com.roadshield.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.LocationServices
import com.roadshield.app.audio.AudioAlertManager
import com.roadshield.app.data.CameraBundleRepository
import com.roadshield.app.data.RoadShieldDatabase
import com.roadshield.app.data.SyntheticVerticalSliceFixtures
import com.roadshield.app.data.UserSettingsStore
import com.roadshield.app.data.VoiceProfile
import com.roadshield.app.engine.MySpotDeduplicator
import com.roadshield.app.engine.VoiceLocalizer
import com.roadshield.app.service.DrivingSessionBus
import com.roadshield.app.service.DrivingSessionForegroundService
import com.roadshield.app.ui.RoadShieldApp
import com.roadshield.app.ui.RoadShieldTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var lastKnownLocation by mutableStateOf<Pair<Double, Double>?>(null)
    private var isExitingApp = false
    private lateinit var testAudioManager: AudioAlertManager

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { refreshLastKnownLocation() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UserSettingsStore.init(this)
        testAudioManager = AudioAlertManager(this)
        val cameraBundle = CameraBundleRepository.loadVerifiedBundle(this)
        requestRequiredPermissions()
        refreshLastKnownLocation()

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
                val userSettings by UserSettingsStore.settings.collectAsState()
                val liveCoord = if (sessionState.lastLat != null && sessionState.lastLon != null) {
                    sessionState.lastLat!! to sessionState.lastLon!!
                } else {
                    lastKnownLocation
                }

                RoadShieldApp(
                    sessionState = sessionState,
                    cameraBundle = cameraBundle,
                    spots = spots,
                    userSettings = userSettings,
                    currentLocation = liveCoord,
                    onStartLiveSession = { sendServiceAction(DrivingSessionForegroundService.ACTION_START_LIVE) },
                    onStartSyntheticReplay = { sendServiceAction(DrivingSessionForegroundService.ACTION_START_SYNTHETIC) },
                    onMinimizeToFloatingGauge = { minimizeToFloatingGauge() },
                    onQuickMarkSpot = { sendServiceAction(DrivingSessionForegroundService.ACTION_QUICK_MARK_SPOT) },
                    onStopSession = { sendServiceAction(DrivingSessionForegroundService.ACTION_STOP) },
                    onStopAndExit = {
                        isExitingApp = true
                        stopService(Intent(this, DrivingSessionForegroundService::class.java))
                        DrivingSessionBus.update {
                            it.copy(isActive = false, isSyntheticReplay = false, gpsStatus = "Standby", activeAlert = null)
                        }
                        finishAndRemoveTask()
                    },
                    onAddSpot = { spot ->
                        lifecycleScope.launch {
                            val existing = db.mySpotDao().getAll()
                            val dup = MySpotDeduplicator.findDuplicate(spot.latitude, spot.longitude, existing)
                            if (dup == null) {
                                db.mySpotDao().upsert(spot)
                            }
                        }
                    },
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
                    onToggleCommunitySpots = { enabled ->
                        UserSettingsStore.update(this) { it.copy(includeCommunitySpots = enabled) }
                    },
                    onToggleVoiceAlerts = { enabled ->
                        UserSettingsStore.update(this) { it.copy(voiceAlertsEnabled = enabled) }
                    },
                    onSelectVoiceProfile = { profileId ->
                        UserSettingsStore.update(this) { it.copy(voiceProfileId = profileId) }
                    },
                    onSelectWarningLeadSeconds = { sec ->
                        UserSettingsStore.update(this) { it.copy(warningLeadSeconds = sec) }
                    },
                    onSelectSpeedThresholdOffsetMph = { offset ->
                        UserSettingsStore.update(this) { it.copy(speedThresholdOffsetMph = offset) }
                    },
                    onToggleOnlyAlertWhenOverThreshold = { quiet ->
                        UserSettingsStore.update(this) { it.copy(onlyAlertWhenOverSpeedThreshold = quiet) }
                    },
                    onToggleMetricUnits = { metric ->
                        UserSettingsStore.update(this) { it.copy(useMetricUnits = metric) }
                    },
                    onSelectAutoStopMinutes = { mins ->
                        UserSettingsStore.update(this) { it.copy(autoStopParkedMinutes = mins) }
                    },
                    onTestVoiceAlert = {
                        val prefs = UserSettingsStore.settings.value
                        val profile = VoiceProfile.fromId(prefs.voiceProfileId)
                        val msg = VoiceLocalizer.testPrompt(profile, prefs.useMetricUnits)
                        testAudioManager.speakAlert(msg, profile)
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isExitingApp = false
        if (DrivingSessionBus.state.value.isActive) {
            sendServiceAction(DrivingSessionForegroundService.ACTION_HIDE_FLOATING)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Auto-float like 神盾 when swiping home or switching to Google Maps during an active session
        if (!isExitingApp && DrivingSessionBus.state.value.isActive && Settings.canDrawOverlays(this)) {
            sendServiceAction(DrivingSessionForegroundService.ACTION_SHOW_FLOATING)
        }
    }

    private fun minimizeToFloatingGauge() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName"),
            )
            startActivity(intent)
            return
        }
        if (!DrivingSessionBus.state.value.isActive) {
            sendServiceAction(DrivingSessionForegroundService.ACTION_START_LIVE)
        }
        sendServiceAction(DrivingSessionForegroundService.ACTION_SHOW_FLOATING)
        moveTaskToBack(true)
    }

    override fun onDestroy() {
        testAudioManager.shutdown()
        super.onDestroy()
    }

    @SuppressLint("MissingPermission")
    private fun refreshLastKnownLocation() {
        try {
            LocationServices.getFusedLocationProviderClient(this).lastLocation
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        lastKnownLocation = loc.latitude to loc.longitude
                    }
                }
        } catch (_: SecurityException) {
            // Permission not yet granted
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
        if (action == DrivingSessionForegroundService.ACTION_STOP ||
            action == DrivingSessionForegroundService.ACTION_SHOW_FLOATING ||
            action == DrivingSessionForegroundService.ACTION_HIDE_FLOATING ||
            action == DrivingSessionForegroundService.ACTION_QUICK_MARK_SPOT
        ) {
            startService(intent)
        } else {
            ContextCompat.startForegroundService(this, intent)
        }
    }
}
