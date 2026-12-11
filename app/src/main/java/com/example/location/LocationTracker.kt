package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.local.GeofenceDao
import com.example.data.local.LastKnownLocationEntity
import com.example.data.local.LocationDao
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.notifications.NotificationHelper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LiveLocationState(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float = 0f,
    val bearing: Float = 0f,
    val speedMps: Float = 0f,
    val altitude: Double = 0.0,
    val provider: String = "",
    val updatedAtMillis: Long = 0L,
    val isLiveFix: Boolean = false,
    val hasPermission: Boolean = false
)

class LocationTracker(
    private val context: Context,
    private val locationDao: LocationDao,
    private val geofenceDao: GeofenceDao,
    private val scope: CoroutineScope,
    private val onLiveLocationPush: suspend (Double, Double, Float) -> Unit
) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _state = MutableStateFlow(LiveLocationState())
    val state: StateFlow<LiveLocationState> = _state.asStateFlow()

    private var currentLanguage: AppLanguage = AppLanguage.AR
    private var currentIntervalSec: Int = 15
    private var currentOfflineGpsOnly: Boolean = false
    private var isTracking = false

    private val fusedCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { handleNewLocation(it, isLive = true) }
        }
    }

    private val rawGpsListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleNewLocation(location, isLive = true)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    init {
        scope.launch(Dispatchers.IO) {
            val saved = locationDao.getLastKnownLocation()
            if (saved != null && _state.value.latitude == null) {
                _state.value = _state.value.copy(
                    latitude = saved.latitude,
                    longitude = saved.longitude,
                    accuracyMeters = saved.accuracyMeters,
                    bearing = saved.bearing,
                    speedMps = saved.speedMps,
                    altitude = saved.altitude,
                    provider = saved.provider,
                    updatedAtMillis = saved.updatedAtMillis,
                    isLiveFix = false,
                    hasPermission = hasLocationPermission()
                )
            } else {
                _state.value = _state.value.copy(hasPermission = hasLocationPermission())
            }
        }
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun updateConfig(language: AppLanguage, intervalSeconds: Int, offlineGpsOnly: Boolean) {
        currentLanguage = language
        val needsRestart = isTracking && (intervalSeconds != currentIntervalSec || offlineGpsOnly != currentOfflineGpsOnly)
        currentIntervalSec = intervalSeconds
        currentOfflineGpsOnly = offlineGpsOnly
        if (needsRestart) {
            stopTracking()
            startTracking()
        }
    }

    @SuppressLint("MissingPermission")
    fun startTracking() {
        val permitted = hasLocationPermission()
        _state.value = _state.value.copy(hasPermission = permitted)
        if (!permitted) return

        stopTracking()
        isTracking = true

        // Immediately seed from OS lastLocation if available
        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                handleNewLocation(loc, isLive = false)
            }
        }

        if (currentOfflineGpsOnly) {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    currentIntervalSec * 1000L,
                    5f,
                    rawGpsListener,
                    Looper.getMainLooper()
                )
            }
        } else {
            val request = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                currentIntervalSec * 1000L
            )
                .setMinUpdateIntervalMillis((currentIntervalSec * 500L).coerceAtLeast(3000L))
                .setMinUpdateDistanceMeters(5f)
                .build()
            fusedClient.requestLocationUpdates(request, fusedCallback, Looper.getMainLooper())
        }
    }

    fun stopTracking() {
        if (!isTracking) return
        isTracking = false
        runCatching { fusedClient.removeLocationUpdates(fusedCallback) }
        runCatching { locationManager.removeUpdates(rawGpsListener) }
    }

    private fun handleNewLocation(location: Location, isLive: Boolean) {
        val now = System.currentTimeMillis()
        val snapshot = LiveLocationState(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyMeters = location.accuracy,
            bearing = location.bearing,
            speedMps = location.speed,
            altitude = location.altitude,
            provider = location.provider ?: "gps",
            updatedAtMillis = now,
            isLiveFix = isLive,
            hasPermission = true
        )
        _state.value = snapshot

        scope.launch(Dispatchers.IO) {
            locationDao.saveLocation(
                LastKnownLocationEntity(
                    id = 1,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracyMeters = location.accuracy,
                    bearing = location.bearing,
                    speedMps = location.speed,
                    altitude = location.altitude,
                    provider = snapshot.provider,
                    updatedAtMillis = now
                )
            )
            evaluateGeofences(location.latitude, location.longitude, now)
            if (isLive) {
                onLiveLocationPush(location.latitude, location.longitude, location.accuracy)
            }
        }
    }

    private suspend fun evaluateGeofences(lat: Double, lon: Double, now: Long) {
        val zones = geofenceDao.getEnabledZones()
        if (zones.isEmpty()) return
        val results = GeofenceEvaluator.evaluate(lat, lon, now, zones)
        val strings = stringsFor(currentLanguage)

        results.forEach { (updatedZone, transition) ->
            val original = zones.firstOrNull { it.id == updatedZone.id }
            if (original != null && (updatedZone.lastInsideState != original.lastInsideState || updatedZone.lastTriggeredAtMillis != original.lastTriggeredAtMillis)) {
                geofenceDao.updateZoneTriggerState(
                    id = updatedZone.id,
                    inside = updatedZone.lastInsideState,
                    triggeredAt = updatedZone.lastTriggeredAtMillis
                )
            }
            if (transition != null) {
                val zoneName = transition.zone.name(currentLanguage)
                val prefix = if (transition.type == GeofenceTransitionType.ENTER) {
                    strings.enterZoneAlert
                } else {
                    strings.exitZoneAlert
                }
                val distLabel = GeoMath.formatDistance(transition.distanceMeters, strings.metersUnit, strings.kmUnit)
                NotificationHelper.showNotification(
                    context = context,
                    channelId = NotificationHelper.CHANNEL_GEOFENCE,
                    notificationId = transition.zone.id.hashCode(),
                    title = "$prefix: $zoneName",
                    body = "${strings.distanceLabel}: $distLabel"
                )
            }
        }
    }
}
