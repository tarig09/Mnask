package com.example.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CachedGroupEntity
import com.example.data.local.PlaceEntity
import com.example.data.local.ScheduleReminderEntity
import com.example.data.remote.AnnouncementDto
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.location.GeoMath
import com.example.location.LiveLocationState
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.StaleAmber

@Composable
fun HomeScreen(
    language: AppLanguage,
    isOnline: Boolean,
    locationState: LiveLocationState,
    azimuthDegrees: Float,
    elderlyMode: Boolean,
    activeGroup: CachedGroupEntity?,
    nextReminder: ScheduleReminderEntity?,
    announcements: List<AnnouncementDto>,
    places: List<PlaceEntity>,
    onRequestLocationPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onNavigateToMapWithTarget: (PlaceEntity?) -> Unit,
    onNavigateToGuide: (initialMazarats: Boolean) -> Unit,
    onNavigateToGroups: () -> Unit,
    onNavigateToMore: () -> Unit
) {
    val s = LocalAppStrings.current
    val buttonHeight = if (elderlyMode) 76.dp else 64.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Connectivity & GPS Status Pill
        item {
            Surface(
                color = if (isOnline) LiveGreen.copy(alpha = 0.14f) else StaleAmber.copy(alpha = 0.18f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isOnline) Icons.Default.OfflinePin else Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = if (isOnline) LiveGreen else StaleAmber
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (isOnline) s.onlineConnected else s.offlineModeActive,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // 2. Hero Haramain Banner + Live/Offline GPS & Qibla Dial
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_makkah_banner),
                        contentDescription = s.appTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = s.appTitle,
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White
                        )
                        Text(
                            text = s.appSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }

                Column(modifier = Modifier.padding(16.dp)) {
                    if (!locationState.hasPermission) {
                        Text(
                            text = s.gpsPermissionNeeded,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onRequestLocationPermission,
                                modifier = Modifier.testTag("grant_location_btn")
                            ) {
                                Text(s.grantLocationPermission)
                            }
                            FilledTonalButton(
                                onClick = onRequestNotificationPermission,
                                modifier = Modifier.testTag("grant_notif_btn")
                            ) {
                                Text(s.grantNotificationPermission)
                            }
                        }
                    } else {
                        val lat = locationState.latitude
                        val lon = locationState.longitude
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(if (locationState.isLiveFix) LiveGreen else StaleAmber)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (locationState.isLiveFix) s.gpsActive else s.gpsLastKnown,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                if (lat != null && lon != null) {
                                    Text(
                                        text = "${s.coordinatesLabel}: ${GeoMath.formatCoordinates(lat, lon)}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    val kaabaDist = GeoMath.distanceMeters(lat, lon, GeoMath.KAABA_LAT, GeoMath.KAABA_LNG)
                                    Text(
                                        text = "${s.catHaram}: ${GeoMath.formatDistance(kaabaDist, s.metersUnit, s.kmUnit)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (locationState.updatedAtMillis > 0L) {
                                        val rel = DateUtils.getRelativeTimeSpanString(locationState.updatedAtMillis)
                                        Text(
                                            text = "${s.lastUpdatedLabel}: $rel",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Live Qibla Compass Dial
                            if (lat != null && lon != null) {
                                val qiblaBearing = GeoMath.qiblaBearingDegrees(lat, lon)
                                val relativeAngle = qiblaBearing - azimuthDegrees
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    QiblaDial(
                                        relativeAngle = relativeAngle,
                                        primaryColor = MaterialTheme.colorScheme.primary,
                                        accentColor = GoldSecondary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${s.qiblaDirection} ${qiblaBearing.toInt()}°",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Quick Actions (Large Elder-Friendly Grid)
        item {
            Text(
                text = s.quickActionsTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))
            val haramPlace = places.firstOrNull { it.id == "place_kaaba" }
            val gatheringPlace = activeGroup?.let { grp ->
                if (grp.gatheringLat != null && grp.gatheringLng != null) {
                    PlaceEntity(
                        id = "group_gathering",
                        category = "GATHERING",
                        city = "MAKKAH",
                        nameAr = grp.gatheringName.ifBlank { grp.name },
                        nameEn = grp.gatheringName.ifBlank { grp.name },
                        nameFr = grp.gatheringName.ifBlank { grp.name },
                        nameUr = grp.gatheringName.ifBlank { grp.name },
                        descriptionAr = grp.accommodationName,
                        descriptionEn = grp.accommodationName,
                        descriptionFr = grp.accommodationName,
                        descriptionUr = grp.accommodationName,
                        latitude = grp.gatheringLat,
                        longitude = grp.gatheringLng,
                        drawableKey = "img_makkah_banner"
                    )
                } else null
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = s.actionRouteToHaram,
                        icon = Icons.Default.Mosque,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        heightDp = buttonHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_haram_btn"),
                        onClick = { onNavigateToMapWithTarget(haramPlace) }
                    )
                    QuickActionTile(
                        title = s.actionRouteToGathering,
                        icon = Icons.Default.Groups,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        heightDp = buttonHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_gathering_btn"),
                        onClick = {
                            if (gatheringPlace != null) onNavigateToMapWithTarget(gatheringPlace)
                            else onNavigateToGroups()
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = s.actionStartUmrah,
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        heightDp = buttonHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_umrah_btn"),
                        onClick = { onNavigateToGuide(false) }
                    )
                    QuickActionTile(
                        title = s.actionMazarats,
                        icon = Icons.Default.Place,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        heightDp = buttonHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_mazarats_btn"),
                        onClick = { onNavigateToGuide(true) }
                    )
                }
            }
        }

        // 4. Announcements from Admin (when synced)
        if (announcements.isNotEmpty()) {
            item {
                val latest = announcements.first()
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (language == AppLanguage.AR || language == AppLanguage.UR) latest.titleAr else latest.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (language == AppLanguage.AR || language == AppLanguage.UR) latest.messageAr else latest.messageEn,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        // 5. Next Upcoming Reminder Card
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToMore() }
                    .testTag("next_reminder_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Explore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.nextReminderTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (nextReminder != null) {
                            Text(
                                text = nextReminder.title(language),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = DateUtils.getRelativeTimeSpanString(nextReminder.triggerAtMillis).toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = s.noUpcomingReminders,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    heightDp: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .height(heightDp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = title, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QiblaDial(
    relativeAngle: Float,
    primaryColor: Color,
    accentColor: Color
) {
    Canvas(modifier = Modifier.size(64.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f - 4f
        drawCircle(primaryColor.copy(alpha = 0.12f), radius = r, center = center)
        drawCircle(primaryColor, radius = r, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
        rotate(degrees = relativeAngle, pivot = center) {
            val needle = Path().apply {
                moveTo(center.x, center.y - r + 6f)
                lineTo(center.x - 8f, center.y + 6f)
                lineTo(center.x + 8f, center.y + 6f)
                close()
            }
            drawPath(needle, color = accentColor)
        }
        drawCircle(primaryColor, radius = 5f, center = center)
    }
}
