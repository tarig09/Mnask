package com.example.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.CachedGroupAlertEntity
import com.example.data.local.CachedGroupEntity
import com.example.data.local.CachedGroupMemberEntity
import com.example.data.local.PendingSyncActionEntity
import com.example.data.local.PlaceEntity
import com.example.data.local.UserSession
import com.example.i18n.LocalAppStrings
import com.example.location.GeoMath
import com.example.location.LiveLocationState
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.StaleAmber

@Composable
fun GroupsScreen(
    isSupabaseConfigured: Boolean,
    isOnline: Boolean,
    isBusy: Boolean,
    session: UserSession?,
    groups: List<CachedGroupEntity>,
    activeGroup: CachedGroupEntity?,
    members: List<CachedGroupMemberEntity>,
    alerts: List<CachedGroupAlertEntity>,
    pendingActions: List<PendingSyncActionEntity>,
    locationState: LiveLocationState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onSignOut: () -> Unit,
    onCreateGroup: (String, String, String, Boolean) -> Unit,
    onJoinGroup: (String) -> Unit,
    onSelectGroup: (String) -> Unit,
    onShareMyLocationNow: () -> Unit,
    onSendAlert: (String, String) -> Unit,
    onPromoteLeader: (String) -> Unit,
    onRemoveMember: (String) -> Unit,
    onSetPointsHere: (String, String) -> Unit,
    onFlushSync: () -> Unit,
    onNavigateToPlace: (PlaceEntity) -> Unit
) {
    val s = LocalAppStrings.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!isSupabaseConfigured) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.CloudOff, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(s.supabaseNotConfiguredNotice, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (pendingActions.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StaleAmber.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${pendingActions.size} ${s.syncPendingLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = onFlushSync,
                            enabled = isOnline,
                            modifier = Modifier.testTag("flush_sync_btn")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(s.syncNowButton)
                        }
                    }
                }
            }
        }

        if (session == null) {
            item {
                AuthCard(
                    isBusy = isBusy,
                    isConfigured = isSupabaseConfigured,
                    onSignIn = onSignIn,
                    onSignUp = onSignUp
                )
            }
        } else {
            // Signed-in Header
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(session.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = s.signOutButton)
                        }
                    }
                }
            }

            // Group Switcher
            if (groups.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(groups, key = { it.id }) { grp ->
                            FilterChip(
                                selected = activeGroup?.id == grp.id,
                                onClick = { onSelectGroup(grp.id) },
                                label = { Text("${grp.name} (${grp.inviteCode})") }
                            )
                        }
                    }
                }
            }

            // Active Group Dashboard
            if (activeGroup != null) {
                val isCurrentUserLeader = activeGroup.leaderId == session.userId ||
                    members.any { it.userId == session.userId && it.role == "LEADER" }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = activeGroup.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${s.inviteCodeLabel}: ${activeGroup.inviteCode}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (activeGroup.accommodationName.isNotBlank()) {
                                Text("🏨 ${activeGroup.accommodationName}", style = MaterialTheme.typography.bodyMedium)
                            }
                            if (activeGroup.gatheringName.isNotBlank()) {
                                Text("📍 ${activeGroup.gatheringName}", style = MaterialTheme.typography.bodyMedium)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onShareMyLocationNow,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("share_location_btn")
                                ) {
                                    Icon(Icons.Default.MyLocation, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.shareMyLocationNow)
                                }
                                if (activeGroup.gatheringLat != null && activeGroup.gatheringLng != null) {
                                    FilledTonalButton(
                                        onClick = {
                                            onNavigateToPlace(
                                                PlaceEntity(
                                                    id = "grp_gath_${activeGroup.id}",
                                                    category = "GATHERING",
                                                    city = "MAKKAH",
                                                    nameAr = activeGroup.gatheringName.ifBlank { activeGroup.name },
                                                    nameEn = activeGroup.gatheringName.ifBlank { activeGroup.name },
                                                    nameFr = activeGroup.gatheringName.ifBlank { activeGroup.name },
                                                    nameUr = activeGroup.gatheringName.ifBlank { activeGroup.name },
                                                    descriptionAr = activeGroup.accommodationName,
                                                    descriptionEn = activeGroup.accommodationName,
                                                    descriptionFr = activeGroup.accommodationName,
                                                    descriptionUr = activeGroup.accommodationName,
                                                    latitude = activeGroup.gatheringLat,
                                                    longitude = activeGroup.gatheringLng,
                                                    drawableKey = "img_makkah_banner"
                                                )
                                            )
                                        },
                                        modifier = Modifier.testTag("route_gathering_btn")
                                    ) {
                                        Icon(Icons.Default.Navigation, contentDescription = s.mapNavigateHere)
                                    }
                                }
                            }
                            if (isCurrentUserLeader && locationState.latitude != null) {
                                OutlinedButton(
                                    onClick = {
                                        onSetPointsHere(
                                            activeGroup.accommodationName.ifBlank { "Group Accommodation" },
                                            activeGroup.gatheringName.ifBlank { "Group Gathering Point" }
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(s.useCurrentGpsForPoints)
                                }
                            }
                        }
                    }
                }

                // Group Members List (Honest LIVE vs LAST KNOWN OFFLINE indicator)
                item {
                    Text(
                        text = "${s.catGroup} (${members.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                items(members, key = { it.memberKey }) { member ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (member.isLiveNow) LiveGreen else StaleAmber)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(member.displayName, style = MaterialTheme.typography.titleMedium)
                                    Surface(
                                        color = if (member.role == "LEADER") MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = if (member.role == "LEADER") s.leaderBadge else s.memberBadge,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                val timeText = member.locationUpdatedAtMillis?.let {
                                    DateUtils.getRelativeTimeSpanString(it).toString()
                                } ?: "—"
                                val freshnessLabel = if (member.isLiveNow) s.liveStatusLabel else s.lastKnownStatusLabel
                                Text(
                                    text = "$freshnessLabel • $timeText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (member.isLiveNow) LiveGreen else StaleAmber
                                )
                                if (member.latitude != null && member.longitude != null) {
                                    val distStr = if (locationState.latitude != null && locationState.longitude != null) {
                                        val d = GeoMath.distanceMeters(
                                            locationState.latitude,
                                            locationState.longitude,
                                            member.latitude,
                                            member.longitude
                                        )
                                        " (${GeoMath.formatDistance(d, s.metersUnit, s.kmUnit)})"
                                    } else ""
                                    Text(
                                        text = "${GeoMath.formatCoordinates(member.latitude, member.longitude)}$distStr",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isCurrentUserLeader && member.userId != session.userId) {
                                if (member.role != "LEADER") {
                                    IconButton(onClick = { onPromoteLeader(member.userId) }) {
                                        Icon(Icons.Default.Shield, contentDescription = s.setAsLeaderAction)
                                    }
                                }
                                IconButton(onClick = { onRemoveMember(member.userId) }) {
                                    Icon(Icons.Default.PersonRemove, contentDescription = s.removeMemberAction)
                                }
                            }
                        }
                    }
                }

                // Group Alert Broadcast Form & History
                item {
                    GroupAlertComposer(
                        alerts = alerts,
                        onSendAlert = onSendAlert
                    )
                }
            }

            // Create / Join Group Cards
            item {
                CreateAndJoinGroupCards(
                    isBusy = isBusy,
                    hasGps = locationState.latitude != null,
                    onCreateGroup = onCreateGroup,
                    onJoinGroup = onJoinGroup
                )
            }
        }
    }
}

@Composable
private fun AuthCard(
    isBusy: Boolean,
    isConfigured: Boolean,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit
) {
    val s = LocalAppStrings.current
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(s.signInTitle, style = MaterialTheme.typography.titleLarge)
            Text(s.signInSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (isSignUp) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(s.fullNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(s.emailLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_email_input")
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(s.passwordLabel) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_password_input")
            )
            Button(
                onClick = {
                    if (isSignUp) onSignUp(email, password, fullName)
                    else onSignIn(email, password)
                },
                enabled = isConfigured && !isBusy && email.isNotBlank() && password.length >= 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_submit_btn")
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(if (isSignUp) s.signUpButton else s.signInButton)
            }
            TextButton(
                onClick = { isSignUp = !isSignUp },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(if (isSignUp) s.switchToSignIn else s.switchToSignUp)
            }
        }
    }
}

@Composable
private fun GroupAlertComposer(
    alerts: List<CachedGroupAlertEntity>,
    onSendAlert: (String, String) -> Unit
) {
    val s = LocalAppStrings.current
    var alertTitle by remember { mutableStateOf("") }
    var alertMsg by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text(s.sendGroupAlertTitle, style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(
                value = alertTitle,
                onValueChange = { alertTitle = it },
                label = { Text(s.alertTitleHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = alertMsg,
                onValueChange = { alertMsg = it },
                label = { Text(s.alertMessageHint) },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSendAlert(alertTitle, alertMsg)
                    alertTitle = ""
                    alertMsg = ""
                },
                enabled = alertTitle.isNotBlank() && alertMsg.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("send_group_alert_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.sendAlertButton)
            }

            alerts.take(5).forEach { alert ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(alert.title, style = MaterialTheme.typography.titleMedium)
                        Text(alert.message, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${alert.senderName} • ${DateUtils.getRelativeTimeSpanString(alert.createdAtMillis)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateAndJoinGroupCards(
    isBusy: Boolean,
    hasGps: Boolean,
    onCreateGroup: (String, String, String, Boolean) -> Unit,
    onJoinGroup: (String) -> Unit
) {
    val s = LocalAppStrings.current
    var groupName by remember { mutableStateOf("") }
    var accName by remember { mutableStateOf("") }
    var gathName by remember { mutableStateOf("") }
    var useCurrentGps by remember { mutableStateOf(true) }
    var inviteCode by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.joinGroupTitle, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = { inviteCode = it.uppercase().take(6) },
                        label = { Text(s.inviteCodeLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("join_code_input")
                    )
                    Button(
                        onClick = {
                            onJoinGroup(inviteCode)
                            inviteCode = ""
                        },
                        enabled = !isBusy && inviteCode.length >= 4,
                        modifier = Modifier.testTag("join_group_btn")
                    ) {
                        Text(s.joinButton)
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.GroupAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(s.createGroupTitle, style = MaterialTheme.typography.titleMedium)
                }
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text(s.groupNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = accName,
                    onValueChange = { accName = it },
                    label = { Text(s.accommodationNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = gathName,
                    onValueChange = { gathName = it },
                    label = { Text(s.gatheringNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = useCurrentGps && hasGps,
                        onCheckedChange = { useCurrentGps = it },
                        enabled = hasGps
                    )
                    Text(s.useCurrentGpsForPoints, style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = {
                        onCreateGroup(groupName, accName, gathName, useCurrentGps && hasGps)
                        groupName = ""
                    },
                    enabled = !isBusy && groupName.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_group_btn")
                ) {
                    Text(s.createButton)
                }
            }
        }
    }
}
