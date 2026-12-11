package com.example.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GeofenceZoneEntity
import com.example.data.local.ScheduleReminderEntity
import com.example.data.local.UserPreferencesState
import com.example.data.remote.ReportDto
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.location.LiveLocationState
import com.example.ui.theme.ThemeMode

@Composable
fun MoreScreen(
    prefs: UserPreferencesState,
    locationState: LiveLocationState,
    geofences: List<GeofenceZoneEntity>,
    reminders: List<ScheduleReminderEntity>,
    isAdmin: Boolean,
    adminReports: List<ReportDto>,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onElderlyModeChanged: (Boolean) -> Unit,
    onGpsIntervalSelected: (Int) -> Unit,
    onOfflineGpsOnlyChanged: (Boolean) -> Unit,
    onToggleGeofence: (String, Boolean) -> Unit,
    onAddCustomGeofence: (String, Double, Double, Double, Boolean, Boolean) -> Unit,
    onDeleteGeofence: (String) -> Unit,
    onToggleReminder: (ScheduleReminderEntity, Boolean) -> Unit,
    onAddCustomReminder: (String, String, String, Int) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onSyncCloudContent: () -> Unit,
    onSubmitReport: (String, String, String) -> Unit,
    onRefreshAdmin: () -> Unit,
    onAdminPublishAnnouncement: (String, String, String, String) -> Unit,
    onAdminResolveReport: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = prefs.language

    var newZoneName by remember { mutableStateOf("") }
    var newZoneRadius by remember { mutableStateOf("300") }
    var newRemTitle by remember { mutableStateOf("") }
    var newRemMinutes by remember { mutableStateOf("30") }
    var newRemType by remember { mutableStateOf("MEDICINE") }

    var reportTitle by remember { mutableStateOf("") }
    var reportDetails by remember { mutableStateOf("") }

    var annTitleAr by remember { mutableStateOf("") }
    var annTitleEn by remember { mutableStateOf("") }
    var annMsgAr by remember { mutableStateOf("") }
    var annMsgEn by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Language & Accessibility / Elder-Friendly Mode
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(s.settingsTitle, style = MaterialTheme.typography.titleLarge)

                    Text(s.languageLabel, style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLanguage.entries.forEach { itemLang ->
                            FilterChip(
                                selected = prefs.language == itemLang,
                                onClick = { onLanguageSelected(itemLang) },
                                label = { Text(itemLang.nativeLabel) },
                                modifier = Modifier.testTag("lang_${itemLang.code}_chip")
                            )
                        }
                    }

                    Text(s.themeLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.SYSTEM to s.themeSystem,
                            ThemeMode.LIGHT to s.themeLight,
                            ThemeMode.DARK to s.themeDark
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onThemeSelected(mode) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.elderlyModeLabel, style = MaterialTheme.typography.titleMedium)
                            Text(s.elderlyModeDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.elderlyMode,
                            onCheckedChange = onElderlyModeChanged,
                            modifier = Modifier.testTag("elderly_mode_switch")
                        )
                    }
                }
            }
        }

        // 2. GPS & Offline Settings
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.gpsIntervalLabel, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 15, 30, 60).forEach { sec ->
                            FilterChip(
                                selected = prefs.gpsIntervalSeconds == sec,
                                onClick = { onGpsIntervalSelected(sec) },
                                label = { Text("$sec${s.secondsUnit}") }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.offlineGpsToggleLabel, style = MaterialTheme.typography.titleMedium)
                            Text(s.offlineGpsToggleDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.offlineGpsOnly,
                            onCheckedChange = onOfflineGpsOnlyChanged
                        )
                    }
                    FilledTonalButton(
                        onClick = onSyncCloudContent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_ota_content_btn")
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.cloudContentSyncButton)
                    }
                }
            }
        }

        // 3. Geofencing Zones
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(s.geofencesTitle, style = MaterialTheme.typography.titleLarge)
                    }

                    geofences.forEach { zone ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(zone.name(lang), style = MaterialTheme.typography.titleMedium)
                                Text("${zone.radiusMeters.toInt()} ${s.metersUnit} • ${zone.zoneType}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Switch(
                                checked = zone.isEnabled,
                                onCheckedChange = { onToggleGeofence(zone.id, it) }
                            )
                            if (zone.id.startsWith("custom_")) {
                                IconButton(onClick = { onDeleteGeofence(zone.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = s.deleteLabel)
                                }
                            }
                        }
                    }

                    Text(s.addCustomGeofence, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = newZoneName,
                        onValueChange = { newZoneName = it },
                        label = { Text(s.zoneNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newZoneRadius,
                        onValueChange = { newZoneRadius = it.filter(Char::isDigit) },
                        label = { Text(s.radiusMetersLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val lat = locationState.latitude ?: 21.422487
                            val lon = locationState.longitude ?: 39.826206
                            val rad = newZoneRadius.toDoubleOrNull() ?: 300.0
                            onAddCustomGeofence(newZoneName, lat, lon, rad, true, true)
                            newZoneName = ""
                        },
                        enabled = newZoneName.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_custom_geofence_btn")
                    ) {
                        Icon(Icons.Default.AddAlert, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.saveLabel)
                    }
                }
            }
        }

        // 4. Schedules & Medicine / Gathering Reminders
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text(s.schedulesTitle, style = MaterialTheme.typography.titleLarge)
                    }

                    reminders.forEach { rem ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title(lang), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${rem.reminderType} • ${DateUtils.getRelativeTimeSpanString(rem.triggerAtMillis)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = rem.isEnabled,
                                onCheckedChange = { onToggleReminder(rem, it) }
                            )
                            if (rem.id.startsWith("rem_")) {
                                IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = s.deleteLabel)
                                }
                            }
                        }
                    }

                    Text(s.addReminderTitle, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "MEDICINE" to s.reminderTypeMedicine,
                            "GATHERING" to s.reminderTypeGathering,
                            "PERSONAL" to s.reminderTypePersonal
                        ).forEach { (typeKey, typeLabel) ->
                            FilterChip(
                                selected = newRemType == typeKey,
                                onClick = { newRemType = typeKey },
                                label = { Text(typeLabel) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newRemTitle,
                        onValueChange = { newRemTitle = it },
                        label = { Text(s.reminderTitleHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newRemMinutes,
                        onValueChange = { newRemMinutes = it.filter(Char::isDigit) },
                        label = { Text(s.reminderTimeMinutesHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onAddCustomReminder(
                                newRemTitle,
                                newRemType,
                                newRemType,
                                newRemMinutes.toIntOrNull() ?: 30
                            )
                            newRemTitle = ""
                        },
                        enabled = newRemTitle.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_reminder_btn")
                    ) {
                        Text(s.saveLabel)
                    }
                }
            }
        }

        // 5. Pilgrim Feedback & Issue Report
        if (prefs.session != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.BugReport, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(s.reportIssueTitle, style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedTextField(
                            value = reportTitle,
                            onValueChange = { reportTitle = it },
                            label = { Text(s.alertTitleHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = reportDetails,
                            onValueChange = { reportDetails = it },
                            label = { Text(s.alertMessageHint) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                onSubmitReport("FEEDBACK", reportTitle, reportDetails)
                                reportTitle = ""
                                reportDetails = ""
                            },
                            enabled = reportTitle.isNotBlank() && reportDetails.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(s.reportSubmitButton)
                        }
                    }
                }
            }
        }

        // 6. Server-Verified In-App Admin Center (Alongside Standalone Web Admin Panel)
        if (prefs.session != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(s.adminCenterTitle, style = MaterialTheme.typography.titleLarge)
                        }
                        OutlinedButton(
                            onClick = onRefreshAdmin,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(s.adminVerifyStatus)
                        }
                        if (isAdmin) {
                            Text(s.adminPublishAnnouncement, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedTextField(value = annTitleAr, onValueChange = { annTitleAr = it }, label = { Text("عنوان الإعلان (AR)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = annMsgAr, onValueChange = { annMsgAr = it }, label = { Text("نص الإعلان (AR)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = annTitleEn, onValueChange = { annTitleEn = it }, label = { Text("Title (EN)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = annMsgEn, onValueChange = { annMsgEn = it }, label = { Text("Message (EN)") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    onAdminPublishAnnouncement(annTitleAr, annTitleEn.ifBlank { annTitleAr }, annMsgAr, annMsgEn.ifBlank { annMsgAr })
                                    annTitleAr = ""
                                    annMsgAr = ""
                                    annTitleEn = ""
                                    annMsgEn = ""
                                },
                                enabled = annTitleAr.isNotBlank() && annMsgAr.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(s.adminPublishAnnouncement)
                            }
                            adminReports.forEach { r ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${r.title} (${r.status})", style = MaterialTheme.typography.titleMedium)
                                        Text(r.details, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    if (r.status == "OPEN") {
                                        FilledTonalButton(onClick = { onAdminResolveReport(r.id) }) {
                                            Text("Resolve")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
