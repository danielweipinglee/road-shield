package com.roadshield.app.engine

import com.roadshield.app.data.MySpotEntity

/**
 * Deduplicates My Spots and Community Pool spots within 100 meters so drivers
 * never see stacked pins or receive double alerts for the same location.
 */
object MySpotDeduplicator {
    const val DEDUPE_RADIUS_METERS = 100.0

    fun findDuplicate(
        lat: Double,
        lon: Double,
        existing: List<MySpotEntity>,
        radiusMeters: Double = DEDUPE_RADIUS_METERS,
    ): MySpotEntity? =
        existing.firstOrNull { spot ->
            AlertEngine.haversineMeters(lat, lon, spot.latitude, spot.longitude) <= radiusMeters
        }
}
