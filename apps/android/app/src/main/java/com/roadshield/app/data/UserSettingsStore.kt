package com.roadshield.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VoiceProfile(val id: String, val label: String) {
    US_STANDARD("us_standard", "English (US)"),
    UK_ENGLISH("uk_english", "English (UK)"),
    ES("es", "Español"),
    ZH_TW("zh_tw", "中文 (繁體)"),
    ZH_CN("zh_cn", "中文 (简体)"),
    HI("hi", "हिन्दी"),
    AR("ar", "العربية"),
    FR("fr", "Français"),
    PT("pt", "Português"),
    JA("ja", "日本語"),
    KO("ko", "한국어"),
    VI("vi", "Tiếng Việt");

    companion object {
        fun fromId(id: String?): VoiceProfile = entries.firstOrNull { it.id == id } ?: US_STANDARD
    }
}

data class UserSettings(
    val includeCommunitySpots: Boolean = true,
    val warningLeadSeconds: Int = 18,
    val voiceAlertsEnabled: Boolean = true,
    val voiceProfileId: String = VoiceProfile.US_STANDARD.id,
    val speedThresholdOffsetMph: Int = 8,
    val onlyAlertWhenOverSpeedThreshold: Boolean = false,
    val useMetricUnits: Boolean = false,
    val autoStopParkedMinutes: Int = 15, // 10, 15, 30, or 0 (Never)
)

object UserSettingsStore {
    private const val PREFS_NAME = "road_shield_prefs"
    private const val KEY_COMMUNITY = "include_community_spots"
    private const val KEY_LEAD_SEC = "warning_lead_seconds"
    private const val KEY_VOICE = "voice_alerts_enabled"
    private const val KEY_VOICE_PROFILE = "voice_profile_id"
    private const val KEY_SPEED_OFFSET = "speed_threshold_offset_mph"
    private const val KEY_QUIET_UNDER = "only_alert_when_over_speed_threshold"
    private const val KEY_METRIC_UNITS = "use_metric_units"
    private const val KEY_AUTO_STOP_MIN = "auto_stop_parked_minutes"

    private val _settings = MutableStateFlow(UserSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _settings.value = UserSettings(
            includeCommunitySpots = prefs.getBoolean(KEY_COMMUNITY, true),
            warningLeadSeconds = prefs.getInt(KEY_LEAD_SEC, 18),
            voiceAlertsEnabled = prefs.getBoolean(KEY_VOICE, true),
            voiceProfileId = prefs.getString(KEY_VOICE_PROFILE, VoiceProfile.US_STANDARD.id) ?: VoiceProfile.US_STANDARD.id,
            speedThresholdOffsetMph = prefs.getInt(KEY_SPEED_OFFSET, 8),
            onlyAlertWhenOverSpeedThreshold = prefs.getBoolean(KEY_QUIET_UNDER, false),
            useMetricUnits = prefs.getBoolean(KEY_METRIC_UNITS, false),
            autoStopParkedMinutes = prefs.getInt(KEY_AUTO_STOP_MIN, 15),
        )
    }

    fun update(context: Context, transform: (UserSettings) -> UserSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_COMMUNITY, updated.includeCommunitySpots)
            .putInt(KEY_LEAD_SEC, updated.warningLeadSeconds)
            .putBoolean(KEY_VOICE, updated.voiceAlertsEnabled)
            .putString(KEY_VOICE_PROFILE, updated.voiceProfileId)
            .putInt(KEY_SPEED_OFFSET, updated.speedThresholdOffsetMph)
            .putBoolean(KEY_QUIET_UNDER, updated.onlyAlertWhenOverSpeedThreshold)
            .putBoolean(KEY_METRIC_UNITS, updated.useMetricUnits)
            .putInt(KEY_AUTO_STOP_MIN, updated.autoStopParkedMinutes)
            .apply()
    }
}
