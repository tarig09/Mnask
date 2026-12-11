package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.data.local.CachedGroupMemberEntity
import com.example.data.local.GeofenceZoneEntity
import com.example.data.local.PlaceEntity
import com.example.i18n.AppLanguage
import com.example.location.GeoMath
import com.example.location.OfflineTileManager
import com.example.ui.theme.AlertRed
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.StaleAmber
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
fun HaramainMapCanvas(
    centerLat: Double,
    centerLon: Double,
    zoomLevel: Float,
    userLat: Double?,
    userLon: Double?,
    userAzimuth: Float,
    places: List<PlaceEntity>,
    geofences: List<GeofenceZoneEntity>,
    members: List<CachedGroupMemberEntity>,
    routeTarget: PlaceEntity?,
    selectedPlace: PlaceEntity?,
    language: AppLanguage,
    tileManager: OfflineTileManager,
    onCenterChanged: (Double, Double) -> Unit,
    onZoomChanged: (Float) -> Unit,
    onPlaceSelected: (PlaceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val bgColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    var latestCenterLat by remember(centerLat) { mutableStateOf(centerLat) }
    var latestCenterLon by remember(centerLon) { mutableStateOf(centerLon) }
    var latestZoom by remember(zoomLevel) { mutableFloatStateOf(zoomLevel) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(places, latestCenterLat, latestCenterLon, latestZoom) {
                    detectTapGestures { tapOffset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        var closest: PlaceEntity? = null
                        var minDist = 56f
                        for (place in places) {
                            val pt = projectLatLon(
                                place.latitude,
                                place.longitude,
                                latestCenterLat,
                                latestCenterLon,
                                latestZoom,
                                w,
                                h
                            )
                            val d = hypot(pt.x - tapOffset.x, pt.y - tapOffset.y)
                            if (d < minDist) {
                                minDist = d
                                closest = place
                            }
                        }
                        if (closest != null) {
                            onPlaceSelected(closest)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newZoom = (latestZoom + (ln(zoom) / ln(2f))).coerceIn(10f, 16.5f)
                        latestZoom = newZoom
                        onZoomChanged(newZoom)

                        val worldPixels = 256.0 * 2.0.pow(newZoom.toDouble())
                        val (cx, cy) = OfflineTileManager.latLonToWorldFraction(latestCenterLat, latestCenterLon)
                        val newCx = (cx - pan.x / worldPixels).coerceIn(0.0, 1.0)
                        val newCy = (cy - pan.y / worldPixels).coerceIn(0.0, 1.0)
                        val (nLat, nLon) = worldFractionToLatLon(newCx, newCy)
                        latestCenterLat = nLat
                        latestCenterLon = nLon
                        onCenterChanged(nLat, nLon)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val intZoom = latestZoom.roundToInt().coerceIn(10, 16)

            // 1. Draw cached offline OSM tiles if downloaded
            drawCachedTiles(
                tileManager = tileManager,
                centerLat = latestCenterLat,
                centerLon = latestCenterLon,
                zoom = latestZoom,
                tileZoom = intZoom,
                canvasW = w,
                canvasH = h
            )

            // 2. Subtle offline coordinate grid
            val step = 120f
            var gx = 0f
            while (gx < w) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                gx += step
            }
            var gy = 0f
            while (gy < h) {
                drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                gy += step
            }

            // 3. Offline vector architectural landmarks (Kaaba & Masjid al-Haram / Nabawi)
            drawVectorSanctuaries(latestCenterLat, latestCenterLon, latestZoom, w, h, primaryColor)

            // 4. Geofence circles
            for (zone in geofences) {
                if (!zone.isEnabled) continue
                val centerPt = projectLatLon(zone.latitude, zone.longitude, latestCenterLat, latestCenterLon, latestZoom, w, h)
                val radiusPx = metersToPixels(zone.radiusMeters, zone.latitude, latestZoom)
                if (radiusPx > 4f && centerPt.x in -radiusPx..w + radiusPx && centerPt.y in -radiusPx..h + radiusPx) {
                    val zoneColor = when (zone.zoneType) {
                        "MIQAT" -> GoldSecondary
                        "CUSTOM_GROUP" -> LiveGreen
                        else -> primaryColor
                    }
                    drawCircle(
                        color = zoneColor.copy(alpha = 0.12f),
                        radius = radiusPx,
                        center = centerPt
                    )
                    drawCircle(
                        color = zoneColor.copy(alpha = 0.7f),
                        radius = radiusPx,
                        center = centerPt,
                        style = Stroke(
                            width = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                }
            }

            // 5. Route polyline from User GPS to Route Target
            if (userLat != null && userLon != null && routeTarget != null) {
                val startPt = projectLatLon(userLat, userLon, latestCenterLat, latestCenterLon, latestZoom, w, h)
                val endPt = projectLatLon(routeTarget.latitude, routeTarget.longitude, latestCenterLat, latestCenterLon, latestZoom, w, h)
                drawLine(
                    color = GoldSecondary,
                    start = startPt,
                    end = endPt,
                    strokeWidth = 7f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 12f), 0f)
                )
            }

            // 6. Place markers
            for (place in places) {
                val pt = projectLatLon(place.latitude, place.longitude, latestCenterLat, latestCenterLon, latestZoom, w, h)
                if (pt.x !in -40f..w + 40f || pt.y !in -40f..h + 40f) continue
                val isSelected = selectedPlace?.id == place.id || routeTarget?.id == place.id
                val pinColor = when (place.category) {
                    "HARAM", "NABAWI" -> primaryColor
                    "MIQAT" -> GoldSecondary
                    "MEDICAL" -> AlertRed
                    "MAZARAT" -> Color(0xFF6A4C93)
                    "MASHAER" -> Color(0xFF2D6A4F)
                    else -> Color(0xFF3E6B5C)
                }
                val r = if (isSelected) 16f else 11f
                drawCircle(Color.White, radius = r + 3f, center = pt)
                drawCircle(pinColor, radius = r, center = pt)
                if (latestZoom >= 12.2f || isSelected) {
                    drawMarkerLabel(
                        textMeasurer = textMeasurer,
                        label = place.name(language).take(22),
                        center = pt,
                        textColor = onSurfaceColor,
                        bgColor = bgColor.copy(alpha = 0.85f)
                    )
                }
            }

            // 7. Group Member pins (strict LIVE vs OFFLINE timestamp styling)
            for (member in members) {
                val mLat = member.latitude ?: continue
                val mLon = member.longitude ?: continue
                val pt = projectLatLon(mLat, mLon, latestCenterLat, latestCenterLon, latestZoom, w, h)
                if (pt.x !in -40f..w + 40f || pt.y !in -40f..h + 40f) continue
                val memberColor = if (member.isLiveNow) LiveGreen else StaleAmber
                drawCircle(memberColor.copy(alpha = 0.25f), radius = 22f, center = pt)
                drawCircle(Color.White, radius = 12f, center = pt)
                drawCircle(memberColor, radius = 9f, center = pt)
                drawMarkerLabel(
                    textMeasurer = textMeasurer,
                    label = member.displayName.take(16),
                    center = pt,
                    textColor = onSurfaceColor,
                    bgColor = bgColor.copy(alpha = 0.9f)
                )
            }

            // 8. User GPS dot + compass heading cone
            if (userLat != null && userLon != null) {
                val uPt = projectLatLon(userLat, userLon, latestCenterLat, latestCenterLon, latestZoom, w, h)
                rotate(degrees = userAzimuth, pivot = uPt) {
                    val cone = Path().apply {
                        moveTo(uPt.x, uPt.y - 44f)
                        lineTo(uPt.x - 16f, uPt.y - 10f)
                        lineTo(uPt.x + 16f, uPt.y - 10f)
                        close()
                    }
                    drawPath(cone, color = Color(0xFF1A73E8).copy(alpha = 0.35f))
                }
                drawCircle(Color(0xFF1A73E8).copy(alpha = 0.22f), radius = 26f, center = uPt)
                drawCircle(Color.White, radius = 13f, center = uPt)
                drawCircle(Color(0xFF1A73E8), radius = 9f, center = uPt)
            }
        }
    }
}

private fun DrawScope.drawCachedTiles(
    tileManager: OfflineTileManager,
    centerLat: Double,
    centerLon: Double,
    zoom: Float,
    tileZoom: Int,
    canvasW: Float,
    canvasH: Float
) {
    val worldPixels = 256.0 * 2.0.pow(zoom.toDouble())
    val (cx, cy) = OfflineTileManager.latLonToWorldFraction(centerLat, centerLon)
    val centerPxX = cx * worldPixels
    val centerPxY = cy * worldPixels

    val n = 2.0.pow(tileZoom).toInt()
    val tileSizePx = (worldPixels / n).toFloat()
    val leftWorld = centerPxX - canvasW / 2.0
    val topWorld = centerPxY - canvasH / 2.0

    val xStart = (leftWorld / tileSizePx).toInt().coerceIn(0, n - 1)
    val xEnd = ((leftWorld + canvasW) / tileSizePx).toInt().coerceIn(0, n - 1)
    val yStart = (topWorld / tileSizePx).toInt().coerceIn(0, n - 1)
    val yEnd = ((topWorld + canvasH) / tileSizePx).toInt().coerceIn(0, n - 1)

    for (tx in xStart..xEnd) {
        for (ty in yStart..yEnd) {
            val bmp = tileManager.getCachedTile(tileZoom, tx, ty) ?: continue
            val screenX = (tx * tileSizePx - leftWorld).roundToInt()
            val screenY = (ty * tileSizePx - topWorld).roundToInt()
            val sizeInt = tileSizePx.roundToInt() + 1
            drawImage(
                image = bmp.asImageBitmap(),
                dstOffset = IntOffset(screenX, screenY),
                dstSize = IntSize(sizeInt, sizeInt)
            )
        }
    }
}

private fun DrawScope.drawVectorSanctuaries(
    centerLat: Double,
    centerLon: Double,
    zoom: Float,
    w: Float,
    h: Float,
    primaryColor: Color
) {
    // Kaaba footprint & Mataf ring
    val kaabaPt = projectLatLon(GeoMath.KAABA_LAT, GeoMath.KAABA_LNG, centerLat, centerLon, zoom, w, h)
    val matafR = metersToPixels(110.0, GeoMath.KAABA_LAT, zoom)
    if (matafR > 3f && kaabaPt.x in -matafR..w + matafR && kaabaPt.y in -matafR..h + matafR) {
        drawCircle(primaryColor.copy(alpha = 0.08f), radius = matafR, center = kaabaPt)
        drawCircle(primaryColor.copy(alpha = 0.35f), radius = matafR, center = kaabaPt, style = Stroke(2f))
        val kSize = (matafR * 0.22f).coerceAtLeast(6f)
        drawRect(
            color = Color(0xFF1B1B1B),
            topLeft = Offset(kaabaPt.x - kSize / 2f, kaabaPt.y - kSize / 2f),
            size = Size(kSize, kSize)
        )
        drawRect(
            color = GoldSecondary,
            topLeft = Offset(kaabaPt.x - kSize / 2f, kaabaPt.y - kSize / 2f),
            size = Size(kSize, kSize),
            style = Stroke(2f)
        )
    }

    // Mas'a corridor (Safa to Marwah)
    val safaPt = projectLatLon(21.421680, 39.827350, centerLat, centerLon, zoom, w, h)
    val marwahPt = projectLatLon(21.424620, 39.827550, centerLat, centerLon, zoom, w, h)
    if (zoom >= 13f) {
        drawLine(GoldSecondary.copy(alpha = 0.45f), safaPt, marwahPt, strokeWidth = 10f)
    }

    // Masjid an-Nabawi footprint
    val nabawiPt = projectLatLon(24.467210, 39.611131, centerLat, centerLon, zoom, w, h)
    val nabawiR = metersToPixels(180.0, 24.467210, zoom)
    if (nabawiR > 4f && nabawiPt.x in -nabawiR..w + nabawiR && nabawiPt.y in -nabawiR..h + nabawiR) {
        drawRect(
            color = primaryColor.copy(alpha = 0.14f),
            topLeft = Offset(nabawiPt.x - nabawiR, nabawiPt.y - nabawiR * 0.65f),
            size = Size(nabawiR * 2f, nabawiR * 1.3f)
        )
    }
}

private fun DrawScope.drawMarkerLabel(
    textMeasurer: TextMeasurer,
    label: String,
    center: Offset,
    textColor: Color,
    bgColor: Color
) {
    val result = textMeasurer.measure(
        text = label,
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = textColor)
    )
    val topLeft = Offset(center.x - result.size.width / 2f, center.y + 16f)
    drawRect(
        color = bgColor,
        topLeft = Offset(topLeft.x - 6f, topLeft.y - 2f),
        size = Size(result.size.width + 12f, result.size.height + 4f)
    )
    drawText(result, topLeft = topLeft)
}

private fun projectLatLon(
    lat: Double,
    lon: Double,
    centerLat: Double,
    centerLon: Double,
    zoom: Float,
    canvasW: Float,
    canvasH: Float
): Offset {
    val worldPixels = 256.0 * 2.0.pow(zoom.toDouble())
    val (cx, cy) = OfflineTileManager.latLonToWorldFraction(centerLat, centerLon)
    val (px, py) = OfflineTileManager.latLonToWorldFraction(lat, lon)
    val dx = (px - cx) * worldPixels
    val dy = (py - cy) * worldPixels
    return Offset((canvasW / 2.0 + dx).toFloat(), (canvasH / 2.0 + dy).toFloat())
}

private fun worldFractionToLatLon(x: Double, y: Double): Pair<Double, Double> {
    val lon = x * 360.0 - 180.0
    val latRad = kotlin.math.atan(kotlin.math.sinh(Math.PI * (1.0 - 2.0 * y)))
    return Math.toDegrees(latRad) to lon
}

private fun metersToPixels(meters: Double, lat: Double, zoom: Float): Float {
    val metersPerPixel = 156543.03392 * cos(Math.toRadians(lat)) / 2.0.pow(zoom.toDouble())
    return (meters / metersPerPixel).toFloat()
}
