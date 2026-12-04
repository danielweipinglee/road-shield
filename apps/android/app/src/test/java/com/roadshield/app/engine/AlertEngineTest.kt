package com.roadshield.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertEngineTest {
    private val activeCamera = CameraRecord(
        id = "syn-sf-speed-001",
        latitude = 37.78100,
        longitude = -122.46000,
        category = "fixed_speed",
        operationalStatus = "verified_active",
        municipality = "San Francisco",
        roadName = "Synthetic Geary Corridor",
        enforcedBearingDeg = 90.0,
        bidirectional = false,
        postedSpeedLimitMph = 30,
        sourceId = "synthetic-fixture",
        lastSourceCheckAt = "2026-12-03T00:00:00Z",
        isSynthetic = true,
    )

    private val plannedCamera = activeCamera.copy(
        id = "syn-sf-planned-002",
        longitude = -122.45000,
        operationalStatus = "announced_planned",
    )

    private val mySpot = MySpot(
        id = "syn-spot-001",
        name = "Morning School Crossing",
        latitude = 37.78100,
        longitude = -122.44000,
        category = "school_crossing",
        alertRadiusMeters = 400,
        enabled = true,
    )

    @Test
    fun alertsOnceOnApproachAndSuppressesDuplicateWithinCooldown() {
        val engine = AlertEngine()
        val fix1 = GpsFix(37.78100, -122.46350, 15.0, 90.0, 6.0, 100_000L)
        val fix2 = GpsFix(37.78100, -122.46250, 15.0, 90.0, 6.0, 105_000L)

        val first = engine.evaluate(fix1, listOf(activeCamera, plannedCamera), listOf(mySpot))
        val second = engine.evaluate(fix2, listOf(activeCamera, plannedCamera), listOf(mySpot))

        assertEquals(listOf("syn-sf-speed-001"), first.map { it.targetId })
        assertTrue(second.isEmpty())
    }

    @Test
    fun rejectsOppositeDirectionAndParallelFrontageRoad() {
        val engine = AlertEngine()
        val opposite = GpsFix(37.78100, -122.45650, 15.0, 270.0, 6.0, 200_000L)
        val parallel = GpsFix(37.78168, -122.46300, 15.0, 90.0, 5.0, 300_000L)

        assertTrue(engine.evaluate(opposite, listOf(activeCamera), emptyList()).isEmpty())
        assertTrue(engine.evaluate(parallel, listOf(activeCamera), emptyList()).isEmpty())
    }

    @Test
    fun alertsForEnabledMySpotWithDistinctPersonalPrompt() {
        val engine = AlertEngine()
        val fix = GpsFix(37.78100, -122.44350, 13.0, 90.0, 8.0, 500_000L)

        val events = engine.evaluate(fix, listOf(activeCamera), listOf(mySpot))
        assertEquals(1, events.size)
        assertEquals(AlertSourceType.MY_SPOT, events[0].sourceType)
        assertTrue(events[0].voicePrompt.contains("Approaching your saved awareness location"))
    }

    @Test
    fun respectsOptInCommunitySpotSettingAndDistinctVoicePrompt() {
        val communitySpot = MySpot(
            id = "syn-community-002",
            name = "Blind Merge Underpass",
            latitude = 37.78100,
            longitude = -122.43000,
            category = "road_hazard",
            comment = "Short merge lane",
            sharingVisibility = SharingVisibility.SHARED_COMMUNITY,
            isCommunityContributed = true,
            alertRadiusMeters = 400,
            enabled = true,
        )
        val fix = GpsFix(37.78100, -122.43300, 13.0, 90.0, 8.0, 700_000L)

        val engineOff = AlertEngine()
        assertTrue(engineOff.evaluate(fix, emptyList(), listOf(communitySpot), includeCommunitySpots = false).isEmpty())

        val engineOn = AlertEngine()
        val events = engineOn.evaluate(fix, emptyList(), listOf(communitySpot), includeCommunitySpots = true)
        assertEquals(1, events.size)
        assertEquals(AlertSourceType.COMMUNITY_SPOT, events[0].sourceType)
        assertTrue(events[0].voicePrompt.contains("Community awareness spot ahead"))
    }
}
