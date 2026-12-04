package com.roadshield.app.engine

data class GpsFix(
    val lat: Double,
    val lon: Double,
    val speedMps: Double,
    val bearingDeg: Double,
    val accuracyM: Double,
    val timestampMs: Long,
) {
    val speedMph: Int get() = (speedMps * 2.23694).toInt()
    val speedMphExact: Double get() = speedMps * 2.23694
}

enum class AlertSourceType {
    VERIFIED_CAMERA,
    MY_SPOT,
    COMMUNITY_SPOT,
}

enum class SharingVisibility {
    PRIVATE,
    SHARED_COMMUNITY,
}

data class CameraRecord(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val category: String,
    val operationalStatus: String,
    val municipality: String,
    val roadName: String?,
    val enforcedBearingDeg: Double?,
    val bidirectional: Boolean = false,
    val postedSpeedLimitMph: Int? = null,
    val sourceId: String,
    val lastSourceCheckAt: String,
    val isSynthetic: Boolean = false,
    val enforcesRightTurnOnRed: Boolean = false,
)

data class MySpot(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val category: String,
    val comment: String? = null,
    val sharingVisibility: SharingVisibility = SharingVisibility.PRIVATE,
    val isCommunityContributed: Boolean = false,
    val alertRadiusMeters: Int = 400,
    val useDynamicDistance: Boolean = true,
    val enforcedBearingDeg: Double? = null,
    val enabled: Boolean = true,
    val customVoicePrompt: String? = null,
)

data class AlertEvent(
    val targetId: String,
    val sourceType: AlertSourceType,
    val title: String,
    val subtitle: String,
    val voicePrompt: String,
    val distanceMeters: Double,
    val isSpeedEscalated: Boolean = false,
)

object FreeTierPolicy {
    // DEC-002: Unlimited during free low-key launch (monetization deferred until traction).
    const val IS_FREE_LAUNCH_MODE = true
    const val MAX_FREE_MY_SPOTS = 5

    fun canAddSpot(currentCount: Int, isPremium: Boolean): Boolean =
        IS_FREE_LAUNCH_MODE || isPremium || currentCount < MAX_FREE_MY_SPOTS
}
