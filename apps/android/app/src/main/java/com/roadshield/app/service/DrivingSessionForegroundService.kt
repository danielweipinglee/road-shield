package com.roadshield.app.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.roadshield.app.MainActivity
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.roadshield.app.audio.AudioAlertManager
import com.roadshield.app.data.CameraBundleRepository
import com.roadshield.app.data.MySpotEntity
import com.roadshield.app.data.RoadShieldDatabase
import com.roadshield.app.data.SyntheticVerticalSliceFixtures
import com.roadshield.app.data.UserSettingsStore
import com.roadshield.app.data.VoiceProfile
import com.roadshield.app.data.toDomain
import com.roadshield.app.engine.AlertEngine
import com.roadshield.app.engine.AlertEvent
import com.roadshield.app.engine.CameraRecord
import com.roadshield.app.engine.GpsFix
import com.roadshield.app.engine.MySpotDeduplicator
import com.roadshield.app.engine.StationaryAutoStopTracker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DrivingSessionState(
    val isActive: Boolean = false,
    val isSyntheticReplay: Boolean = false,
    val gpsStatus: String = "Standby",
    val gpsPowerMode: String = "Eco 4s",
    val speedMps: Double = 0.0,
    val speedMph: Int = 0,
    val lastLat: Double? = null,
    val lastLon: Double? = null,
    val activeAlert: AlertEvent? = null,
    val dbStatus: String = "Loading verified Bay Area database...",
)

object DrivingSessionBus {
    private val _state = MutableStateFlow(DrivingSessionState())
    val state: StateFlow<DrivingSessionState> = _state.asStateFlow()

    fun update(transform: (DrivingSessionState) -> DrivingSessionState) {
        _state.value = transform(_state.value)
    }
}

class DrivingSessionForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val alertEngine = AlertEngine()
    private val stationaryTracker = StationaryAutoStopTracker()
    private lateinit var audioManager: AudioAlertManager
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var verifiedCameras: List<CameraRecord>
    private lateinit var floatingGauge: FloatingGaugeOverlay
    private var locationCallback: LocationCallback? = null
    private var isHighPrecisionMode: Boolean = false
    private var replayJob: Job? = null
    private var idleWatchdogJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        UserSettingsStore.init(this)
        audioManager = AudioAlertManager(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        floatingGauge = FloatingGaugeOverlay(
            context = this,
            onReopenApp = {
                val launch = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(launch)
            },
            onQuickMarkSpot = {
                scope.launch { quickMarkCurrentLocation() }
            },
            onStopProtection = {
                stopSession()
                stopSelf()
            },
        )
        val bundle = CameraBundleRepository.loadVerifiedBundle(this)
        verifiedCameras = bundle.cameras
        DrivingSessionBus.update {
            it.copy(dbStatus = "${bundle.cameras.size} verified SF cameras · ${bundle.releaseVersion}")
        }
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSession()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SHOW_FLOATING -> {
                val st = DrivingSessionBus.state.value
                floatingGauge.show(
                    speedMps = st.speedMps,
                    useMetric = UserSettingsStore.settings.value.useMetricUnits,
                    activeAlert = st.activeAlert,
                )
            }
            ACTION_HIDE_FLOATING -> {
                floatingGauge.hide()
            }
            ACTION_QUICK_MARK_SPOT -> {
                scope.launch { quickMarkCurrentLocation() }
            }
            ACTION_START_SYNTHETIC -> {
                promoteToForeground("Synthetic Bay Area drive active")
                startSyntheticReplay()
            }
            else -> {
                promoteToForeground("Driving protection active (${verifiedCameras.size} verified cameras)")
                startLiveLocationUpdates()
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground(contentText: String) {
        val notification = buildNotification(contentText)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLiveLocationUpdates() {
        replayJob?.cancel()
        alertEngine.reset()
        stationaryTracker.reset(System.currentTimeMillis())
        isHighPrecisionMode = false
        DrivingSessionBus.update {
            it.copy(isActive = true, isSyntheticReplay = false, gpsStatus = "Acquiring GPS", gpsPowerMode = "Eco 4s")
        }
        applyAdaptiveGpsRequest(highPrecision = false)
        startIdleWatchdog()
    }

    private fun startIdleWatchdog() {
        idleWatchdogJob?.cancel()
        idleWatchdogJob = scope.launch {
            while (true) {
                delay(30_000L)
                val timeoutMin = UserSettingsStore.settings.value.autoStopParkedMinutes
                if (stationaryTracker.shouldAutoStop(System.currentTimeMillis(), timeoutMin)) {
                    postAutoStopNotification(timeoutMin)
                    stopSession()
                    stopSelf()
                    break
                }
            }
        }
    }

    private fun postAutoStopNotification(timeoutMin: Int) {
        val manager = getSystemService(NotificationManager::class.java)
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("Road Shield stopped")
            .setContentText("No movement detected for $timeoutMin min — stopped to save battery.")
            .setAutoCancel(true)
            .build()
        manager.notify(AUTO_STOP_NOTIFICATION_ID, notif)
    }

    @SuppressLint("MissingPermission")
    private fun applyAdaptiveGpsRequest(highPrecision: Boolean) {
        locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        isHighPrecisionMode = highPrecision
        val request = if (highPrecision) {
            LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
                .setMinUpdateIntervalMillis(500L)
                .build()
        } else {
            LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 4000L)
                .setMinUpdateIntervalMillis(2000L)
                .build()
        }

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                val fix = GpsFix(
                    lat = loc.latitude,
                    lon = loc.longitude,
                    speedMps = loc.speed.toDouble(),
                    bearingDeg = loc.bearing.toDouble(),
                    accuracyM = loc.accuracy.toDouble(),
                    timestampMs = loc.time,
                )
                scope.launch {
                    stationaryTracker.recordFix(fix.lat, fix.lon, fix.speedMps, System.currentTimeMillis())
                    processFix(
                        fix = fix,
                        cameras = verifiedCameras,
                        statusLabel = "GPS Locked (±${loc.accuracy.toInt()}m)",
                        adaptPower = true,
                    )
                }
            }
        }
        fusedLocationClient.requestLocationUpdates(request, locationCallback!!, Looper.getMainLooper())
        DrivingSessionBus.update {
            it.copy(gpsPowerMode = if (highPrecision) "Precision 1s" else "Eco 4s")
        }
    }

    private fun startSyntheticReplay() {
        locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        replayJob?.cancel()
        alertEngine.reset()
        DrivingSessionBus.update {
            it.copy(isActive = true, isSyntheticReplay = true, gpsStatus = "Synthetic Replay")
        }

        replayJob = scope.launch {
            val startLon = -122.4660
            val steps = 30
            for (i in 0..steps) {
                val lon = startLon + (i * 0.0010)
                val fix = GpsFix(
                    lat = 37.78100,
                    lon = lon,
                    speedMps = 15.0,
                    bearingDeg = 90.0,
                    accuracyM = 5.0,
                    timestampMs = System.currentTimeMillis(),
                )
                processFix(
                    fix = fix,
                    cameras = SyntheticVerticalSliceFixtures.cameras,
                    statusLabel = "Synthetic Replay (Step $i/$steps)",
                )
                delay(1500L)
            }
            DrivingSessionBus.update { it.copy(gpsStatus = "Synthetic Replay Complete") }
        }
    }

    private suspend fun processFix(
        fix: GpsFix,
        cameras: List<CameraRecord>,
        statusLabel: String,
        adaptPower: Boolean = false,
    ) {
        val db = RoadShieldDatabase.getInstance(this)
        val spots = db.mySpotDao().getAll().map { it.toDomain() }
        val prefs = UserSettingsStore.settings.value
        val profile = VoiceProfile.fromId(prefs.voiceProfileId)
        val events = alertEngine.evaluate(
            fix = fix,
            cameras = cameras,
            mySpots = spots,
            includeCommunitySpots = prefs.includeCommunitySpots,
            warningLeadSeconds = prefs.warningLeadSeconds,
            speedThresholdOffsetMph = prefs.speedThresholdOffsetMph,
            onlyAlertWhenOverSpeedThreshold = prefs.onlyAlertWhenOverSpeedThreshold,
            useMetricUnits = prefs.useMetricUnits,
            voiceProfile = profile,
        )
        if (adaptPower) {
            val needHigh = alertEngine.needsHighPrecisionGps(fix.lat, fix.lon, cameras, spots)
            if (needHigh != isHighPrecisionMode) {
                applyAdaptiveGpsRequest(highPrecision = needHigh)
            }
        }
        val topAlert = events.firstOrNull()
        if (topAlert != null && prefs.voiceAlertsEnabled) {
            audioManager.speakAlert(topAlert.voicePrompt, VoiceProfile.fromId(prefs.voiceProfileId))
        }
        DrivingSessionBus.update {
            it.copy(
                gpsStatus = statusLabel,
                speedMps = fix.speedMps,
                speedMph = fix.speedMph,
                lastLat = fix.lat,
                lastLon = fix.lon,
                activeAlert = topAlert ?: it.activeAlert,
            )
        }
        val latest = DrivingSessionBus.state.value
        floatingGauge.update(latest.speedMps, prefs.useMetricUnits, latest.activeAlert)
    }

    private suspend fun quickMarkCurrentLocation() {
        val st = DrivingSessionBus.state.value
        val lat = st.lastLat ?: 37.77490
        val lon = st.lastLon ?: -122.41940
        val db = RoadShieldDatabase.getInstance(this)
        val existing = db.mySpotDao().getAll()
        val prefs = UserSettingsStore.settings.value
        val profile = VoiceProfile.fromId(prefs.voiceProfileId)

        val duplicate = MySpotDeduplicator.findDuplicate(lat, lon, existing)
        if (duplicate != null) {
            if (prefs.voiceAlertsEnabled) {
                val msg = if (profile == VoiceProfile.ZH_TW || profile == VoiceProfile.ZH_CN) {
                    "附近已有相同提醒點。"
                } else {
                    "Spot already marked nearby."
                }
                audioManager.speakAlert(msg, profile)
            }
            return
        }

        val timeLabel = SimpleDateFormat("h:mm a", Locale.US).format(Date())
        db.mySpotDao().upsert(
            MySpotEntity(
                id = "spot-${UUID.randomUUID().toString().take(8)}",
                name = "Awareness Spot ($timeLabel)",
                latitude = lat,
                longitude = lon,
                category = "historical_enforcement",
                comment = "Marked with 1-tap while driving",
                sharingVisibility = "SHARED_COMMUNITY",
                isCommunityContributed = false,
                alertRadiusMeters = 400,
                enforcedBearingDeg = null,
                enabled = true,
                customVoicePrompt = null,
                createdAtMs = System.currentTimeMillis(),
            ),
        )
        if (prefs.voiceAlertsEnabled) {
            val msg = if (profile == VoiceProfile.ZH_TW || profile == VoiceProfile.ZH_CN) {
                "已儲存提醒點。"
            } else {
                "Spot saved."
            }
            audioManager.speakAlert(msg, profile)
        }
    }

    private fun stopSession() {
        idleWatchdogJob?.cancel()
        floatingGauge.hide()
        replayJob?.cancel()
        locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        DrivingSessionBus.update {
            it.copy(isActive = false, isSyntheticReplay = false, gpsStatus = "Standby", activeAlert = null)
        }
    }

    override fun onDestroy() {
        stopSession()
        audioManager.shutdown()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Driving Protection",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shows when Road Shield background camera and My Spots alerts are active."
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val stopIntent = Intent(this, DrivingSessionForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("Road Shield")
            .setContentText(text)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Protection", stopPending)
            .build()
    }

    companion object {
        const val ACTION_START_LIVE = "com.roadshield.app.START_LIVE"
        const val ACTION_START_SYNTHETIC = "com.roadshield.app.START_SYNTHETIC"
        const val ACTION_SHOW_FLOATING = "com.roadshield.app.SHOW_FLOATING"
        const val ACTION_HIDE_FLOATING = "com.roadshield.app.HIDE_FLOATING"
        const val ACTION_QUICK_MARK_SPOT = "com.roadshield.app.QUICK_MARK_SPOT"
        const val ACTION_STOP = "com.roadshield.app.STOP"
        private const val CHANNEL_ID = "road_shield_driving_session"
        private const val NOTIFICATION_ID = 1001
        private const val AUTO_STOP_NOTIFICATION_ID = 1002
    }
}
