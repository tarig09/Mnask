package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CachedGroupMemberEntity
import com.example.data.local.GeofenceZoneEntity
import com.example.data.local.PlaceEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.location.GeoMath
import com.example.location.LiveLocationState
import com.example.location.MapRegionPack
import com.example.location.OfflineTileManager
import com.example.ui.MapDownloadProgress
import com.example.ui.components.HaramainMapCanvas

@Composable
fun MapScreen(
    language: AppLanguage,
    locationState: LiveLocationState,
    azimuthDegrees: Float,
    places: List<PlaceEntity>,
    geofences: List<GeofenceZoneEntity>,
    members: List<CachedGroupMemberEntity>,
    routeTarget: PlaceEntity?,
    downloadProgress: MapDownloadProgress?,
    cachedTilesCount: Int,
    tileManager: OfflineTileManager,
    onSelectRouteTarget: (PlaceEntity?) -> Unit,
    onDownloadRegion: (MapRegionPack) -> Unit,
    onAddGeofenceAtPlace: (PlaceEntity) -> Unit
) {
    val s = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedPlace by remember { mutableStateOf<PlaceEntity?>(routeTarget) }
    var showOfflineDialog by remember { mutableStateOf(false) }

    var centerLat by remember {
        mutableStateOf(routeTarget?.latitude ?: locationState.latitude ?: GeoMath.KAABA_LAT)
    }
    var centerLon by remember {
        mutableStateOf(routeTarget?.longitude ?: locationState.longitude ?: GeoMath.KAABA_LNG)
    }
    var zoomLevel by remember { mutableFloatStateOf(13.8f) }

    val filteredPlaces = remember(places, searchQuery, selectedCategory, language) {
        places.filter { place ->
            val catMatch = selectedCategory == "ALL" || place.category == selectedCategory
            val q = searchQuery.trim()
            val queryMatch = q.isEmpty() ||
                place.name(language).contains(q, ignoreCase = true) ||
                place.description(language).contains(q, ignoreCase = true)
            catMatch && queryMatch
        }
    }

    val categories = listOf(
        "ALL" to s.mapAllCategories,
        "HARAM" to s.catHaram,
        "NABAWI" to s.catNabawi,
        "MIQAT" to s.catMiqat,
        "MASHAER" to s.catMashaer,
        "GATE" to s.catGate,
        "MEDICAL" to s.catMedical,
        "MAZARAT" to s.catMazar
    )

    Box(modifier = Modifier.fillMaxSize()) {
        HaramainMapCanvas(
            centerLat = centerLat,
            centerLon = centerLon,
            zoomLevel = zoomLevel,
            userLat = locationState.latitude,
            userLon = locationState.longitude,
            userAzimuth = azimuthDegrees,
            places = filteredPlaces,
            geofences = geofences,
            members = members,
            routeTarget = routeTarget,
            selectedPlace = selectedPlace,
            language = language,
            tileManager = tileManager,
            onCenterChanged = { lat, lon ->
                centerLat = lat
                centerLon = lon
            },
            onZoomChanged = { zoomLevel = it },
            onPlaceSelected = { place ->
                selectedPlace = place
                centerLat = place.latitude
                centerLon = place.longitude
            }
        )

        // Top Search & Category Chips Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(s.mapSearchHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = s.closeLabel)
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_search_input")
                )
            }

            Spacer(Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(categories) { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = {
                            selectedCategory = key
                            filteredPlaces.firstOrNull()?.let {
                                centerLat = it.latitude
                                centerLon = it.longitude
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }

            // Active Route HUD if navigating to target
            if (routeTarget != null) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = routeTarget.name(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val uLat = locationState.latitude
                            val uLon = locationState.longitude
                            if (uLat != null && uLon != null) {
                                val dist = GeoMath.distanceMeters(uLat, uLon, routeTarget.latitude, routeTarget.longitude)
                                val bearing = GeoMath.bearingDegrees(uLat, uLon, routeTarget.latitude, routeTarget.longitude)
                                val dir = GeoMath.cardinalDirection(bearing, language)
                                Text(
                                    text = "${GeoMath.formatDistance(dist, s.metersUnit, s.kmUnit)} • $dir (${bearing.toInt()}°)",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        TextButton(onClick = { onSelectRouteTarget(null) }) {
                            Text(s.mapClearRoute)
                        }
                    }
                }
            }
        }

        // Right-side Map Controls (Zoom, Recenter GPS, Offline Packs)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SmallFloatingActionButton(
                onClick = { zoomLevel = (zoomLevel + 0.8f).coerceAtMost(16.5f) },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Icon(Icons.Default.Add, contentDescription = "Zoom In")
            }
            SmallFloatingActionButton(
                onClick = { zoomLevel = (zoomLevel - 0.8f).coerceAtLeast(10f) },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom Out")
            }
            SmallFloatingActionButton(
                onClick = { showOfflineDialog = true },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.testTag("offline_map_packs_btn")
            ) {
                Icon(Icons.Default.Download, contentDescription = s.mapDownloadOffline)
            }
            FloatingActionButton(
                onClick = {
                    val lat = locationState.latitude ?: GeoMath.KAABA_LAT
                    val lon = locationState.longitude ?: GeoMath.KAABA_LNG
                    centerLat = lat
                    centerLon = lon
                    zoomLevel = 14.8f
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("recenter_gps_btn")
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = s.mapRecenterGps)
            }
        }

        // Selected Place Detail Bottom Card
        selectedPlace?.let { place ->
            Card(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = place.name(language),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { selectedPlace = null }) {
                            Icon(Icons.Default.Close, contentDescription = s.closeLabel)
                        }
                    }
                    Text(
                        text = place.description(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    val uLat = locationState.latitude
                    val uLon = locationState.longitude
                    val coordText = GeoMath.formatCoordinates(place.latitude, place.longitude)
                    val distText = if (uLat != null && uLon != null) {
                        val d = GeoMath.distanceMeters(uLat, uLon, place.latitude, place.longitude)
                        " • ${s.distanceLabel}: ${GeoMath.formatDistance(d, s.metersUnit, s.kmUnit)}"
                    } else ""
                    Text(
                        text = "$coordText$distText",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onSelectRouteTarget(place) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("navigate_place_btn")
                        ) {
                            Icon(Icons.Default.Navigation, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(s.mapNavigateHere)
                        }
                        FilledTonalButton(
                            onClick = { onAddGeofenceAtPlace(place) },
                            modifier = Modifier.testTag("add_geofence_place_btn")
                        ) {
                            Icon(Icons.Default.AddAlert, contentDescription = s.mapAddGeofenceHere)
                        }
                    }
                }
            }
        }
    }

    // Offline Map Region Download Dialog
    if (showOfflineDialog) {
        AlertDialog(
            onDismissRequest = { showOfflineDialog = false },
            title = { Text(s.mapDownloadOffline) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${s.mapOfflineReady}: $cachedTilesCount tiles")
                    downloadProgress?.let { prog ->
                        LinearProgressIndicator(
                            progress = { prog.downloaded.toFloat() / prog.total.coerceAtLeast(1) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("${prog.downloaded} / ${prog.total}")
                    }
                    tileManager.regions.forEach { region ->
                        val title = when (language) {
                            AppLanguage.AR -> region.titleAr
                            AppLanguage.EN -> region.titleEn
                            AppLanguage.FR -> region.titleFr
                            AppLanguage.UR -> region.titleUr
                        }
                        OutlinedButton(
                            onClick = { onDownloadRegion(region) },
                            enabled = downloadProgress == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(title)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOfflineDialog = false }) {
                    Text(s.closeLabel)
                }
            }
        )
    }
}
