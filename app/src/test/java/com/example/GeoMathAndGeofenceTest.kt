package com.example

import com.example.data.local.GeofenceZoneEntity
import com.example.location.GeoMath
import com.example.location.GeofenceEvaluator
import com.example.location.GeofenceTransitionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathAndGeofenceTest {

    @Test
    fun `distance between Kaaba and Mount Arafat is approximately 18 to 20 km`() {
        val dist = GeoMath.distanceMeters(
            GeoMath.KAABA_LAT,
            GeoMath.KAABA_LNG,
            21.354889,
            39.984056
        )
        assertTrue("Expected ~18km, got $dist", dist in 17_000.0..20_500.0)
    }

    @Test
    fun `qibla bearing from Madinah points roughly south-southeast toward Makkah`() {
        val bearing = GeoMath.qiblaBearingDegrees(24.467210, 39.611131)
        assertTrue("Expected bearing around 174 deg, got $bearing", bearing in 165f..185f)
    }

    @Test
    fun `geofence evaluator triggers ENTER and respects cooldown then EXIT`() {
        val zone = GeofenceZoneEntity(
            id = "test_miqat",
            nameAr = "ميقات",
            nameEn = "Miqat",
            nameFr = "Miqat",
            nameUr = "میقات",
            zoneType = "MIQAT",
            latitude = 24.413917,
            longitude = 39.542500,
            radiusMeters = 1000.0,
            lastInsideState = false,
            lastTriggeredAtMillis = 0L
        )

        // 1. User enters Miqat zone
        val t1 = 1_000_000L
        val resEnter = GeofenceEvaluator.evaluate(24.413917, 39.542500, t1, listOf(zone))
        val (updated1, transition1) = resEnter.first()
        assertEquals(GeofenceTransitionType.ENTER, transition1?.type)
        assertTrue(updated1.lastInsideState)

        // 2. GPS jitter exits 5 seconds later (within 120s cooldown) -> no duplicate alert
        val t2 = t1 + 5_000L
        val resCooldown = GeofenceEvaluator.evaluate(24.500000, 39.542500, t2, listOf(updated1))
        assertNull(resCooldown.first().second)

        // 3. User exits after cooldown -> EXIT triggered
        val t3 = t1 + 130_000L
        val resExit = GeofenceEvaluator.evaluate(24.500000, 39.542500, t3, listOf(updated1))
        val (updated3, transition3) = resExit.first()
        assertEquals(GeofenceTransitionType.EXIT, transition3?.type)
        assertFalse(updated3.lastInsideState)
    }
}
