package com.roadshield.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSettings(
    val includeCommunitySpots: Boolean = true,
    val warningLeadSeconds: Int = 18,
    val voiceAlertsEnabled: Boolean = true,
    val speedThresholdOffsetMph: Int = 8,
    val onlyAlertWhenOverSpeedThreshold: Boolean = false,
    val useMetricUnits: Boolean = false,
)

object UserSettingsStore {
    private const val PREFS_NAME = "road_shield_prefs"
    private const val KEY_COMMUNITY = "include_community_spots"
    private const val KEY_LEAD_SEC = "warning_lead_seconds"
    private const val KEY_VOICE = "voice_alerts_enabled"
    private const val KEY_SPEED_OFFSET = "speed_threshold_offset_mph"
    private const val KEY_QUIET_UNDER = "only_alert_when_over_speed_threshold"
    private const val KEY_METRIC_UNITS = "use_metric_units"

    private val _settings = MutableStateFlow(UserSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _settings.value = UserSettings(
            includeCommunitySpots = prefs.getBoolean(KEY_COMMUNITY, true),
            warningLeadSeconds = prefs.getInt(KEY_LEAD_SEC, 18),
            voiceAlertsEnabled = prefs.getBoolean(KEY_VOICE, true),
            speedThresholdOffsetMph = prefs.getInt(KEY_SPEED_OFFSET, 8),
            onlyAlertWhenOverSpeedThreshold = prefs.getBoolean(KEY_QUIET_UNDER, false),
            useMetricUnits = prefs.getBoolean(KEY_METRIC_UNITS, false),
        )
    }

    fun update(context: Context, transform: (UserSettings) -> UserSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_COMMUNITY, updated.includeCommunitySpots)
            .putInt(KEY_LEAD_SEC, updated.warningLeadSeconds)
            .putBoolean(KEY_VOICE, updated.voiceAlertsEnabled)
            .putInt(KEY_SPEED_OFFSET, updated.speedThresholdOffsetMph)
            .putBoolean(KEY_QUIET_UNDER, updated.onlyAlertWhenOverSpeedThreshold)
            .putBoolean(KEY_METRIC_UNITS, updated.useMetricUnits)
            .apply()
    }
}
