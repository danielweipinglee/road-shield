package com.roadshield.app.engine

/**
 * Deterministic stationary detector that triggers auto-stop when a vehicle
 * remains parked (moved <= 50m and speed < 5 mph) for the user's configured timeout.
 */
class StationaryAutoStopTracker {
    private var anchorLat: Double? = null
    private var anchorLon: Double? = null
    private var lastMovedAtMs: Long = 0L

    fun reset(nowMs: Long) {
        anchorLat = null
        anchorLon = null
        lastMovedAtMs = nowMs
    }

    fun recordFix(lat: Double, lon: Double, speedMps: Double, nowMs: Long) {
        val aLat = anchorLat
        val aLon = anchorLon
        if (aLat == null || aLon == null) {
            anchorLat = lat
            anchorLon = lon
            lastMovedAtMs = nowMs
            return
        }
        val movedDist = AlertEngine.haversineMeters(aLat, aLon, lat, lon)
        if (speedMps >= AlertEngine.MIN_MOVING_SPEED_MPS || movedDist > MOVEMENT_THRESHOLD_METERS) {
            anchorLat = lat
            anchorLon = lon
            lastMovedAtMs = nowMs
        }
    }

    fun shouldAutoStop(nowMs: Long, timeoutMinutes: Int): Boolean {
        if (timeoutMinutes <= 0 || lastMovedAtMs == 0L) return false
        return (nowMs - lastMovedAtMs) >= timeoutMinutes * 60_000L
    }

    companion object {
        const val MOVEMENT_THRESHOLD_METERS = 50.0
    }
}
