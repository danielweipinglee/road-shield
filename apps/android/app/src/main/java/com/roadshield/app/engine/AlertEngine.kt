package com.roadshield.app.engine

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic local-first geospatial Alert Engine.
 * Mirrors `shared/specifications/alert_engine_spec.md` and `alert_engine.py`.
 */
class AlertEngine(
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
) {
    private val lastAlertedAt = mutableMapOf<String, Long>()

    fun reset() {
        lastAlertedAt.clear()
    }

    fun evaluate(
        fix: GpsFix,
        cameras: List<CameraRecord>,
        mySpots: List<MySpot>,
        includeCommunitySpots: Boolean = true,
        warningLeadSeconds: Int = 18,
    ): List<AlertEvent> {
        if (fix.accuracyM > MAX_GPS_ACCURACY_M || fix.speedMps < MIN_MOVING_SPEED_MPS) {
            return emptyList()
        }

        val alerts = mutableListOf<AlertEvent>()
        val cameraAlertDist = min(900.0, max(350.0, fix.speedMps * warningLeadSeconds.toDouble()))

        for (cam in cameras) {
            if (cam.operationalStatus != "verified_active") continue
            if (inCooldown(cam.id, fix.timestampMs)) continue

            val dist = haversineMeters(fix.lat, fix.lon, cam.latitude, cam.longitude)
            if (dist > cameraAlertDist) continue

            val bearingToCam = initialBearingDeg(fix.lat, fix.lon, cam.latitude, cam.longitude)
            val approachAngle = angleDiffDeg(fix.bearingDeg, bearingToCam)
            if (approachAngle > MAX_APPROACH_ANGLE_DEG) continue

            val crossTrack = dist * sin(Math.toRadians(approachAngle))
            if (crossTrack > MAX_CAMERA_CROSS_TRACK_M) continue

            if (cam.enforcedBearingDeg != null && !cam.bidirectional) {
                if (angleDiffDeg(fix.bearingDeg, cam.enforcedBearingDeg) > MAX_DIRECTION_DIFF_DEG) {
                    continue
                }
            }

            lastAlertedAt[cam.id] = fix.timestampMs
            alerts += AlertEvent(
                targetId = cam.id,
                sourceType = AlertSourceType.VERIFIED_CAMERA,
                title = cameraTitle(cam),
                subtitle = cam.roadName ?: cam.municipality,
                voicePrompt = cameraVoicePrompt(cam),
                distanceMeters = dist,
            )
        }

        for (spot in mySpots) {
            if (!spot.enabled) continue
            if (spot.isCommunityContributed && !includeCommunitySpots) continue
            if (inCooldown(spot.id, fix.timestampMs)) continue

            val dist = haversineMeters(fix.lat, fix.lon, spot.latitude, spot.longitude)
            if (dist > spot.alertRadiusMeters.toDouble()) continue

            val bearingToSpot = initialBearingDeg(fix.lat, fix.lon, spot.latitude, spot.longitude)
            val approachAngle = angleDiffDeg(fix.bearingDeg, bearingToSpot)
            if (approachAngle > MAX_APPROACH_ANGLE_DEG) continue

            val crossTrack = dist * sin(Math.toRadians(approachAngle))
            if (crossTrack > MAX_MY_SPOT_CROSS_TRACK_M) continue

            if (spot.enforcedBearingDeg != null) {
                if (angleDiffDeg(fix.bearingDeg, spot.enforcedBearingDeg) > MAX_DIRECTION_DIFF_DEG) {
                    continue
                }
            }

            lastAlertedAt[spot.id] = fix.timestampMs
            if (spot.isCommunityContributed) {
                alerts += AlertEvent(
                    targetId = spot.id,
                    sourceType = AlertSourceType.COMMUNITY_SPOT,
                    title = "Community Spot: ${spot.name}",
                    subtitle = spot.comment?.takeIf { it.isNotBlank() } ?: "Community awareness reminder",
                    voicePrompt = "Community awareness spot ahead: ${spot.name}. Drive safely.",
                    distanceMeters = dist,
                )
            } else {
                val prompt = spot.customVoicePrompt
                    ?: "Approaching your saved awareness location: ${spot.name}. Drive safely."
                alerts += AlertEvent(
                    targetId = spot.id,
                    sourceType = AlertSourceType.MY_SPOT,
                    title = "My Spot: ${spot.name}",
                    subtitle = spot.comment?.takeIf { it.isNotBlank() } ?: "Personal awareness reminder",
                    voicePrompt = prompt,
                    distanceMeters = dist,
                )
            }
        }

        return alerts.sortedBy { it.distanceMeters }
    }

    private fun inCooldown(targetId: String, nowMs: Long): Boolean {
        val prev = lastAlertedAt[targetId] ?: return false
        return (nowMs - prev) < cooldownMs
    }

    companion object {
        private const val EARTH_RADIUS_M = 6_371_000.0
        const val MAX_GPS_ACCURACY_M = 35.0
        const val MIN_MOVING_SPEED_MPS = 2.2
        const val MAX_APPROACH_ANGLE_DEG = 35.0
        const val MAX_CAMERA_CROSS_TRACK_M = 35.0
        const val MAX_MY_SPOT_CROSS_TRACK_M = 75.0
        const val MAX_DIRECTION_DIFF_DEG = 40.0
        const val DEFAULT_COOLDOWN_MS = 90_000L

        fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val phi1 = Math.toRadians(lat1)
            val phi2 = Math.toRadians(lat2)
            val dPhi = Math.toRadians(lat2 - lat1)
            val dLambda = Math.toRadians(lon2 - lon1)
            val a = sin(dPhi / 2.0) * sin(dPhi / 2.0) +
                cos(phi1) * cos(phi2) * sin(dLambda / 2.0) * sin(dLambda / 2.0)
            return 2.0 * EARTH_RADIUS_M * atan2(sqrt(a), sqrt(1.0 - a))
        }

        fun initialBearingDeg(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val phi1 = Math.toRadians(lat1)
            val phi2 = Math.toRadians(lat2)
            val dLambda = Math.toRadians(lon2 - lon1)
            val x = sin(dLambda) * cos(phi2)
            val y = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
            return (Math.toDegrees(atan2(x, y)) + 360.0) % 360.0
        }

        fun angleDiffDeg(a: Double, b: Double): Double {
            val diff = abs(((a - b) % 360.0 + 360.0) % 360.0)
            return if (diff > 180.0) 360.0 - diff else diff
        }

        private fun cameraTitle(cam: CameraRecord): String =
            when (cam.category) {
                "fixed_speed" -> "Verified Fixed Speed Camera"
                "red_light" -> "Verified Red-Light Camera"
                "combined_red_light_speed" -> "Verified Red-Light & Speed Camera"
                "school_zone_speed" -> "Verified School-Zone Camera"
                else -> "Verified Enforcement Camera"
            }

        private fun cameraVoicePrompt(cam: CameraRecord): String =
            when (cam.category) {
                "fixed_speed", "school_zone_speed", "work_zone_speed" -> {
                    if (cam.postedSpeedLimitMph != null) {
                        "Verified speed camera ahead, ${cam.postedSpeedLimitMph} miles per hour."
                    } else {
                        "Verified speed camera ahead."
                    }
                }
                "red_light" -> "Verified red light camera ahead."
                "combined_red_light_speed" -> "Verified red light and speed camera ahead."
                else -> "Verified traffic enforcement camera ahead."
            }
    }
}
