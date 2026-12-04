package com.roadshield.app.engine

import com.roadshield.app.data.MySpotEntity
import com.roadshield.app.data.VoiceProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun escalatesOrSuppressesSpeedAlertBasedOnThresholdAndWarnsRightTurnOnRed() {
        // 30 mph limit + 8 mph offset = 38 mph trigger. 18.0 m/s = 40.3 mph (escalated)
        val fastFix = GpsFix(37.78100, -122.46350, 18.0, 90.0, 5.0, 800_000L)
        val escalated = AlertEngine().evaluate(fastFix, listOf(activeCamera), emptyList(), speedThresholdOffsetMph = 8)
        assertEquals(1, escalated.size)
        assertTrue(escalated[0].isSpeedEscalated)
        assertTrue(escalated[0].voicePrompt.contains("over the speed limit", ignoreCase = true))
        assertTrue(escalated[0].voicePrompt.contains("slow down", ignoreCase = true))

        // 13.0 m/s = 29.1 mph -> suppressed when quiet mode is enabled
        val slowFix = GpsFix(37.78100, -122.46350, 13.0, 90.0, 5.0, 900_000L)
        val quiet = AlertEngine().evaluate(
            slowFix,
            listOf(activeCamera),
            emptyList(),
            speedThresholdOffsetMph = 8,
            onlyAlertWhenOverSpeedThreshold = true,
        )
        assertTrue(quiet.isEmpty())

        // CA red-light camera right-turn-on-red voice reminder (within 234m urban dynamic window at 13 m/s)
        val redLightCam = activeCamera.copy(
            id = "syn-rl-ca",
            category = "red_light",
            postedSpeedLimitMph = null,
            enforcesRightTurnOnRed = true,
        )
        val rlFix = GpsFix(37.78100, -122.46200, 13.0, 90.0, 5.0, 950_000L)
        val rlEvents = AlertEngine().evaluate(rlFix, listOf(redLightCam), emptyList())
        assertEquals(1, rlEvents.size)
        assertTrue(rlEvents[0].voicePrompt.contains("Full stop required on right turn"))
    }

    @Test
    fun defaultsToImperialMphAndMilesAndSupportsMetricSwitch() {
        assertEquals("MPH", UnitsFormatter.speedUnitLabel(useMetric = false))
        assertEquals("KM/H", UnitsFormatter.speedUnitLabel(useMetric = true))
        assertEquals("650 ft", UnitsFormatter.formatDistance(200.0, useMetric = false))
        assertEquals("0.31 mi", UnitsFormatter.formatDistance(500.0, useMetric = false))
        assertEquals("500 m", UnitsFormatter.formatDistance(500.0, useMetric = true))
        assertEquals("1.2 km", UnitsFormatter.formatDistance(1200.0, useMetric = true))

        val fix = GpsFix(37.78100, -122.46350, 15.0, 90.0, 5.0, 990_000L)
        val imperial = AlertEngine().evaluate(fix, listOf(activeCamera), emptyList(), useMetricUnits = false)
        val metric = AlertEngine().evaluate(fix, listOf(activeCamera), emptyList(), useMetricUnits = true)
        assertTrue(imperial[0].voicePrompt.contains("30 miles per hour"))
        assertTrue(metric[0].voicePrompt.contains("48 kilometers per hour"))
    }

    @Test
    fun generatesNativeVoicePromptsForAllInternationalLanguages() {
        val profiles = VoiceProfile.entries
        assertTrue(profiles.size >= 10)
        profiles.forEach { profile ->
            val prompt = VoiceLocalizer.testPrompt(profile, useMetric = false)
            assertTrue("Empty prompt for ${profile.id}", prompt.isNotBlank())
            val spotPrompt = VoiceLocalizer.mySpotPrompt(profile, "School", isCommunity = false)
            assertTrue("Empty spot prompt for ${profile.id}", spotPrompt.isNotBlank())
        }
    }

    @Test
    fun deduplicatesNearbySpotsWithin100Meters() {
        val existing = listOf(
            MySpotEntity(
                id = "s1",
                name = "Existing Spot",
                latitude = 37.77490,
                longitude = -122.41940,
                category = "historical_enforcement",
                alertRadiusMeters = 400,
                enforcedBearingDeg = null,
                enabled = true,
                customVoicePrompt = null,
                createdAtMs = 1L,
            ),
        )
        // ~22m away -> duplicate detected
        assertNotNull(MySpotDeduplicator.findDuplicate(37.77510, -122.41940, existing))
        // ~350m away -> distinct spot allowed
        assertNull(MySpotDeduplicator.findDuplicate(37.77800, -122.41940, existing))
    }

    @Test
    fun triggersAutoStopWhenParkedPastTimeoutAndRespectsNeverSetting() {
        val tracker = StationaryAutoStopTracker()
        val t0 = 1_000_000L
        tracker.reset(t0)
        tracker.recordFix(37.77490, -122.41940, 0.0, t0)

        // 10 min parked -> not yet at 15 min default
        assertTrue(!tracker.shouldAutoStop(t0 + 10 * 60_000L, timeoutMinutes = 15))
        // 15 min parked -> triggers auto-stop
        assertTrue(tracker.shouldAutoStop(t0 + 15 * 60_000L, timeoutMinutes = 15))
        // "Never" (0) -> never auto-stops
        assertTrue(!tracker.shouldAutoStop(t0 + 120 * 60_000L, timeoutMinutes = 0))

        // Driving > 50m resets the stationary timer
        tracker.recordFix(37.77600, -122.41940, 12.0, t0 + 15 * 60_000L)
        assertTrue(!tracker.shouldAutoStop(t0 + 20 * 60_000L, timeoutMinutes = 15))
    }
}
