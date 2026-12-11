package com.example.location

import com.example.i18n.AppLanguage
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object GeoMath {
    const val KAABA_LAT = 21.422487
    const val KAABA_LNG = 39.826206
    private const val EARTH_RADIUS_METERS = 6371000.0

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lon2 - lon1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        val theta = atan2(y, x)
        return (((theta * 180.0 / PI) + 360.0) % 360.0).toFloat()
    }

    fun qiblaBearingDegrees(lat: Double, lon: Double): Float {
        return bearingDegrees(lat, lon, KAABA_LAT, KAABA_LNG)
    }

    fun isInsideGeofence(
        userLat: Double,
        userLon: Double,
        centerLat: Double,
        centerLon: Double,
        radiusMeters: Double
    ): Boolean {
        return distanceMeters(userLat, userLon, centerLat, centerLon) <= radiusMeters
    }

    fun cardinalDirection(bearingDeg: Float, language: AppLanguage): String {
        val normalized = ((bearingDeg % 360f) + 360f) % 360f
        val idx = (((normalized + 22.5f) % 360f) / 45f).toInt()
        return when (language) {
            AppLanguage.AR -> listOf("شمال", "شمال شرق", "شرق", "جنوب شرق", "جنوب", "جنوب غرب", "غرب", "شمال غرب")[idx]
            AppLanguage.EN -> listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[idx]
            AppLanguage.FR -> listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")[idx]
            AppLanguage.UR -> listOf("شمال", "شمال مشرق", "مشرق", "جنوب مشرق", "جنوب", "جنوب مغرب", "مغرب", "شمال مغرب")[idx]
        }
    }

    fun formatDistance(meters: Double, metersUnit: String, kmUnit: String): String {
        return if (meters < 1000.0) {
            "${meters.toInt()} $metersUnit"
        } else {
            String.format(Locale.US, "%.2f %s", meters / 1000.0, kmUnit)
        }
    }

    fun formatCoordinates(lat: Double, lon: Double): String {
        return String.format(Locale.US, "%.5f, %.5f", lat, lon)
    }
}
