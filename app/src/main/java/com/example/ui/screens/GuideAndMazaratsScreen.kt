package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GuideItemEntity
import com.example.data.local.PlaceEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.location.GeoMath
import com.example.location.LiveLocationState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LiveGreen

@Composable
fun GuideAndMazaratsScreen(
    language: AppLanguage,
    initialShowMazarats: Boolean,
    guides: List<GuideItemEntity>,
    places: List<PlaceEntity>,
    locationState: LiveLocationState,
    tawafCount: Int,
    saiCount: Int,
    speakingItemId: String?,
    onIncrementTawaf: () -> Unit,
    onResetTawaf: () -> Unit,
    onIncrementSai: () -> Unit,
    onResetSai: () -> Unit,
    onToggleAudio: (String, String) -> Unit,
    onDownloadAllOffline: () -> Unit,
    onNavigateToPlaceOnMap: (PlaceEntity) -> Unit
) {
    val s = LocalAppStrings.current
    var showMazarats by remember(initialShowMazarats) { mutableStateOf(initialShowMazarats) }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var expandedGuideId by remember { mutableStateOf<String?>(guides.firstOrNull()?.id) }

    val guideCategories = listOf(
        "ALL" to s.mapAllCategories,
        "IHRAM" to "Ihram",
        "UMRAH" to "Umrah",
        "TAWAF" to "Tawaf",
        "SAI" to "Sa'i",
        "ARAFAH" to "Arafah",
        "MUZDALIFAH" to "Muzdalifah",
        "JAMARAT" to "Jamarat",
        "HADY" to "Hady",
        "TASHREEQ" to "Tashreeq"
    )

    val mazarats = remember(places) {
        places.filter { it.isMazar || it.category == "MAZARAT" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !showMazarats,
                onClick = { showMazarats = false },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("seg_guide_tab")
            ) {
                Text(s.guideTabLabel)
            }
            SegmentedButton(
                selected = showMazarats,
                onClick = { showMazarats = true },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("seg_mazarats_tab")
            ) {
                Text(s.mazaratsTabLabel)
            }
        }
        Spacer(Modifier.height(12.dp))

        if (!showMazarats) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // Offline Download Bar
                item {
                    FilledTonalButton(
                        onClick = onDownloadAllOffline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_guides_offline_btn")
                    ) {
                        Icon(Icons.Default.DownloadDone, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.downloadAllOffline)
                    }
                }

                // Tawaf & Sa'i 7-Round Counters
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LapCounterCard(
                            title = s.tawafCounterTitle,
                            roundLabel = s.roundLabel,
                            count = tawafCount,
                            incrementLabel = s.incrementRound,
                            onIncrement = onIncrementTawaf,
                            onReset = onResetTawaf,
                            testTagPrefix = "tawaf",
                            modifier = Modifier.weight(1f)
                        )
                        LapCounterCard(
                            title = s.saiCounterTitle,
                            roundLabel = s.roundLabel,
                            count = saiCount,
                            incrementLabel = s.incrementRound,
                            onIncrement = onIncrementSai,
                            onReset = onResetSai,
                            testTagPrefix = "sai",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Category Chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(guideCategories) { (key, label) ->
                            FilterChip(
                                selected = selectedCategory == key,
                                onClick = { selectedCategory = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                val filteredGuides = guides.filter { selectedCategory == "ALL" || it.category == selectedCategory }
                items(filteredGuides, key = { it.id }) { item ->
                    val isExpanded = expandedGuideId == item.id
                    val isSpeaking = speakingItemId == item.id
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expandedGuideId = if (isExpanded) null else item.id
                            }
                            .testTag("guide_card_${item.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = LiveGreen.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.OfflinePin,
                                                    contentDescription = null,
                                                    tint = LiveGreen,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = s.offlineAvailableBadge,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = LiveGreen
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = item.title(language),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = item.summary(language),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null
                                )
                            }

                            if (isExpanded) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = item.details(language),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                if (item.duaArabic.isNotBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = s.duaLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = item.duaArabic,
                                                fontFamily = AmiriFontFamily,
                                                style = MaterialTheme.typography.titleLarge
                                            )
                                            if (item.duaTransliteration.isNotBlank()) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = item.duaTransliteration,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                FilledTonalButton(
                                    onClick = {
                                        val script = "${item.title(language)}. ${item.details(language)}. ${item.duaArabic}"
                                        onToggleAudio(item.id, script)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("audio_btn_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isSpeaking) s.stopAudio else s.listenAudio)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(mazarats, key = { it.id }) { place ->
                    val drawableRes = when (place.drawableKey) {
                        "img_madinah_banner" -> R.drawable.img_madinah_banner
                        "img_arafat_site" -> R.drawable.img_arafat_site
                        "img_miqat_banner" -> R.drawable.img_miqat_banner
                        else -> R.drawable.img_makkah_banner
                    }
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mazar_card_${place.id}")
                    ) {
                        Column {
                            Image(
                                painter = painterResource(id = drawableRes),
                                contentDescription = place.name(language),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                            )
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = place.name(language),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = place.description(language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                val uLat = locationState.latitude
                                val uLon = locationState.longitude
                                val distLabel = if (uLat != null && uLon != null) {
                                    val d = GeoMath.distanceMeters(uLat, uLon, place.latitude, place.longitude)
                                    "${s.distanceLabel}: ${GeoMath.formatDistance(d, s.metersUnit, s.kmUnit)} • "
                                } else ""
                                Text(
                                    text = "$distLabel${GeoMath.formatCoordinates(place.latitude, place.longitude)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onNavigateToPlaceOnMap(place) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mazar_nav_${place.id}")
                                ) {
                                    Icon(Icons.Default.Navigation, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(s.mapNavigateHere)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LapCounterCard(
    title: String,
    roundLabel: String,
    count: Int,
    incrementLabel: String,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onReset,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("${testTagPrefix}_reset_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset", modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = "$roundLabel $count / 7",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onIncrement,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_inc_btn")
            ) {
                Text(incrementLabel)
            }
        }
    }
}
