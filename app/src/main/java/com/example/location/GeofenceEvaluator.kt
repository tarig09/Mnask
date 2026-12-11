package com.example.location

import com.example.data.local.GeofenceZoneEntity

enum class GeofenceTransitionType {
    ENTER, EXIT
}

data class GeofenceTransition(
    val zone: GeofenceZoneEntity,
    val type: GeofenceTransitionType,
    val distanceMeters: Double
)

object GeofenceEvaluator {
    private const val COOLDOWN_MILLIS = 120_000L

    fun evaluate(
        userLat: Double,
        userLon: Double,
        nowMillis: Long,
        zones: List<GeofenceZoneEntity>
    ): List<Pair<GeofenceZoneEntity, GeofenceTransition?>> {
        return zones.map { zone ->
            if (!zone.isEnabled) {
                zone to null
            } else {
                val dist = GeoMath.distanceMeters(userLat, userLon, zone.latitude, zone.longitude)
                val isInsideNow = dist <= zone.radiusMeters
                val cooldownPassed = (nowMillis - zone.lastTriggeredAtMillis) >= COOLDOWN_MILLIS

                val transition = when {
                    !zone.lastInsideState && isInsideNow && zone.notifyOnEnter && cooldownPassed ->
                        GeofenceTransition(zone, GeofenceTransitionType.ENTER, dist)
                    zone.lastInsideState && !isInsideNow && zone.notifyOnExit && cooldownPassed ->
                        GeofenceTransition(zone, GeofenceTransitionType.EXIT, dist)
                    else -> null
                }

                val updatedZone = if (transition != null) {
                    zone.copy(lastInsideState = isInsideNow, lastTriggeredAtMillis = nowMillis)
                } else if (isInsideNow != zone.lastInsideState && zone.lastTriggeredAtMillis == 0L) {
                    // Initialize state cleanly without spurious exit on first fix
                    zone.copy(lastInsideState = isInsideNow, lastTriggeredAtMillis = nowMillis)
                } else {
                    zone
                }
                updatedZone to transition
            }
        }
    }
}
