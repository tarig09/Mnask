package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ManasikApplication
import com.example.data.local.CachedGroupAlertEntity
import com.example.data.local.CachedGroupEntity
import com.example.data.local.CachedGroupMemberEntity
import com.example.data.local.GeofenceZoneEntity
import com.example.data.local.GuideItemEntity
import com.example.data.local.PendingSyncActionEntity
import com.example.data.local.PlaceEntity
import com.example.data.local.ScheduleReminderEntity
import com.example.data.local.UserPreferencesState
import com.example.data.remote.AnnouncementDto
import com.example.data.remote.ReportDto
import com.example.data.remote.SupabaseConfig
import com.example.i18n.AppLanguage
import com.example.location.LiveLocationState
import com.example.location.MapRegionPack
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class MapDownloadProgress(
    val regionId: String,
    val downloaded: Int,
    val total: Int
)

class ManasikViewModel(private val app: ManasikApplication) : ViewModel() {

    private val db = app.database
    private val prefsRepo = app.preferencesRepository
    private val supabase = app.supabaseRepository

    val preferences: StateFlow<UserPreferencesState> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesState())

    val isOnline: StateFlow<Boolean> = app.networkMonitor.isOnline
    val locationState: StateFlow<LiveLocationState> = app.locationTracker.state
    val azimuthDegrees: StateFlow<Float> = app.compassManager.azimuthDegrees
    val speakingItemId: StateFlow<String?> = app.audioPlayer.speakingItemId

    val guides: StateFlow<List<GuideItemEntity>> = db.guideDao().observeAllGuides()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val places: StateFlow<List<PlaceEntity>> = db.placeDao().observeAllPlaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val geofences: StateFlow<List<GeofenceZoneEntity>> = db.geofenceDao().observeAllZones()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ScheduleReminderEntity>> = db.scheduleDao().observeAllReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingSyncActions: StateFlow<List<PendingSyncActionEntity>> = db.syncQueueDao().observePendingActions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val groups: StateFlow<List<CachedGroupEntity>> = db.groupCacheDao().observeGroups()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeGroup: StateFlow<CachedGroupEntity?> = combine(groups, preferences) { list, pref ->
        list.firstOrNull { it.id == pref.activeGroupId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @Suppress("OPT_IN_USAGE")
    val activeGroupMembers: StateFlow<List<CachedGroupMemberEntity>> = activeGroup
        .flatMapLatest { group ->
            if (group == null) flowOf(emptyList())
            else db.groupCacheDao().observeMembers(group.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @Suppress("OPT_IN_USAGE")
    val activeGroupAlerts: StateFlow<List<CachedGroupAlertEntity>> = activeGroup
        .flatMapLatest { group ->
            if (group == null) flowOf(emptyList())
            else db.groupCacheDao().observeAlerts(group.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedRouteTarget = MutableStateFlow<PlaceEntity?>(null)
    val selectedRouteTarget: StateFlow<PlaceEntity?> = _selectedRouteTarget.asStateFlow()

    private val _announcements = MutableStateFlow<List<AnnouncementDto>>(emptyList())
    val announcements: StateFlow<List<AnnouncementDto>> = _announcements.asStateFlow()

    private val _downloadProgress = MutableStateFlow<MapDownloadProgress?>(null)
    val downloadProgress: StateFlow<MapDownloadProgress?> = _downloadProgress.asStateFlow()

    private val _cachedTilesCount = MutableStateFlow(app.offlineTileManager.cachedTileCount())
    val cachedTilesCount: StateFlow<Int> = _cachedTilesCount.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _adminReports = MutableStateFlow<List<ReportDto>>(emptyList())
    val adminReports: StateFlow<List<ReportDto>> = _adminReports.asStateFlow()

    val isSupabaseConfigured: Boolean get() = SupabaseConfig.isConfigured()

    init {
        viewModelScope.launch {
            preferences.map { Triple(it.language, it.gpsIntervalSeconds, it.offlineGpsOnly) }
                .distinctUntilChanged()
                .collectLatest { (lang, interval, offlineOnly) ->
                    app.locationTracker.updateConfig(lang, interval, offlineOnly)
                }
        }
        viewModelScope.launch {
            isOnline.collectLatest { online ->
                if (online && SupabaseConfig.isConfigured()) {
                    supabase.flushPendingSyncQueue()
                    _announcements.value = supabase.fetchAnnouncements()
                    _isAdmin.value = supabase.checkIsAdmin()
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                val gid = activeGroup.value?.id
                if (!gid.isNullOrBlank() && isOnline.value && preferences.value.session != null && SupabaseConfig.isConfigured()) {
                    supabase.refreshGroupDetails(gid)
                }
            }
        }
    }

    fun startLocationAndSensors() {
        app.locationTracker.startTracking()
        app.compassManager.start()
    }

    fun stopSensors() {
        app.compassManager.stop()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setElderlyMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setElderlyMode(enabled) }
    }

    fun setGpsInterval(seconds: Int) {
        viewModelScope.launch { prefsRepo.setGpsIntervalSeconds(seconds) }
    }

    fun setOfflineGpsOnly(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setOfflineGpsOnly(enabled) }
    }

    fun selectRouteTarget(place: PlaceEntity?) {
        _selectedRouteTarget.value = place
    }

    fun incrementTawaf() {
        viewModelScope.launch {
            val next = (preferences.value.tawafLapCount + 1).coerceAtMost(7)
            prefsRepo.setTawafLapCount(next)
        }
    }

    fun resetTawaf() {
        viewModelScope.launch { prefsRepo.setTawafLapCount(0) }
    }

    fun incrementSai() {
        viewModelScope.launch {
            val next = (preferences.value.saiLapCount + 1).coerceAtMost(7)
            prefsRepo.setSaiLapCount(next)
        }
    }

    fun resetSai() {
        viewModelScope.launch { prefsRepo.setSaiLapCount(0) }
    }

    fun toggleAudio(itemId: String, text: String) {
        if (speakingItemId.value == itemId) {
            app.audioPlayer.stop()
        } else {
            app.audioPlayer.speak(itemId, text, preferences.value.language)
        }
    }

    fun downloadAllGuidesOffline() {
        viewModelScope.launch {
            db.guideDao().markAllOfflineAvailable()
            _statusMessage.value = "Guides saved for offline access"
        }
    }

    fun downloadMapRegion(region: MapRegionPack) {
        viewModelScope.launch {
            _downloadProgress.value = MapDownloadProgress(region.id, 0, 1)
            val count = app.offlineTileManager.downloadRegion(region) { done, total ->
                _downloadProgress.value = MapDownloadProgress(region.id, done, total)
            }
            prefsRepo.markRegionDownloaded(region.id)
            _cachedTilesCount.value = app.offlineTileManager.cachedTileCount()
            _downloadProgress.value = null
            _statusMessage.value = "Cached $count map tiles offline"
        }
    }

    fun getOfflineTileManager() = app.offlineTileManager

    fun toggleGeofence(zoneId: String, enabled: Boolean) {
        viewModelScope.launch { db.geofenceDao().setZoneEnabled(zoneId, enabled) }
    }

    fun addCustomGeofence(name: String, lat: Double, lon: Double, radiusMeters: Double, enter: Boolean, exit: Boolean) {
        viewModelScope.launch {
            val zone = GeofenceZoneEntity(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                nameAr = name,
                nameEn = name,
                nameFr = name,
                nameUr = name,
                zoneType = "CUSTOM_GROUP",
                latitude = lat,
                longitude = lon,
                radiusMeters = radiusMeters.coerceIn(50.0, 10_000.0),
                notifyOnEnter = enter,
                notifyOnExit = exit,
                isEnabled = true
            )
            db.geofenceDao().upsertZone(zone)
        }
    }

    fun deleteGeofence(id: String) {
        viewModelScope.launch { db.geofenceDao().deleteZone(id) }
    }

    fun toggleReminder(reminder: ScheduleReminderEntity, enabled: Boolean) {
        viewModelScope.launch {
            db.scheduleDao().setReminderEnabled(reminder.id, enabled)
            val updated = reminder.copy(isEnabled = enabled)
            app.reminderScheduler.schedule(updated, preferences.value.language)
        }
    }

    fun addCustomReminder(title: String, description: String, type: String, delayMinutes: Int) {
        viewModelScope.launch {
            val triggerAt = System.currentTimeMillis() + (delayMinutes.coerceAtLeast(1) * 60_000L)
            val entity = ScheduleReminderEntity(
                id = "rem_${UUID.randomUUID().toString().take(8)}",
                titleAr = title,
                titleEn = title,
                titleFr = title,
                titleUr = title,
                descriptionAr = description,
                descriptionEn = description,
                descriptionFr = description,
                descriptionUr = description,
                reminderType = type,
                triggerAtMillis = triggerAt,
                isEnabled = true
            )
            db.scheduleDao().upsertReminder(entity)
            app.reminderScheduler.schedule(entity, preferences.value.language)
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch {
            app.reminderScheduler.cancel(id)
            db.scheduleDao().deleteReminder(id)
        }
    }

    // --- Supabase Auth & Group Sync ---

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            supabase.signIn(email, password)
                .onSuccess {
                    supabase.refreshMyGroups()
                    _isAdmin.value = supabase.checkIsAdmin()
                    _statusMessage.value = "Signed in as ${it.displayName}"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Sign in failed" }
            _isBusy.value = false
        }
    }

    fun signUp(email: String, password: String, fullName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            supabase.signUp(email, password, fullName)
                .onSuccess {
                    supabase.refreshMyGroups()
                    _statusMessage.value = "Account created for ${it.displayName}"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Sign up failed" }
            _isBusy.value = false
        }
    }

    fun signOut() {
        viewModelScope.launch {
            supabase.signOut()
            _isAdmin.value = false
        }
    }

    fun createGroup(name: String, accName: String, gathName: String, useCurrentGps: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val loc = locationState.value
            val lat = if (useCurrentGps) loc.latitude else null
            val lng = if (useCurrentGps) loc.longitude else null
            supabase.createGroup(name, accName, lat, lng, gathName, lat, lng)
                .onSuccess { group ->
                    if (lat != null && lng != null) {
                        addCustomGeofence(accName.ifBlank { group.name }, lat, lng, 250.0, enter = true, exit = true)
                    }
                    _statusMessage.value = "Group '${group.name}' created (Code: ${group.inviteCode})"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to create group" }
            _isBusy.value = false
        }
    }

    fun joinGroup(code: String) {
        viewModelScope.launch {
            _isBusy.value = true
            supabase.joinGroupByCode(code)
                .onSuccess { _statusMessage.value = "Joined ${it.name}" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to join group" }
            _isBusy.value = false
        }
    }

    fun selectActiveGroup(groupId: String) {
        viewModelScope.launch {
            prefsRepo.setActiveGroupId(groupId)
            if (isOnline.value) supabase.refreshGroupDetails(groupId)
        }
    }

    fun shareMyLocationNow() {
        viewModelScope.launch {
            val gid = activeGroup.value?.id ?: return@launch
            val loc = locationState.value
            if (loc.latitude == null || loc.longitude == null) {
                _statusMessage.value = "GPS fix not available yet"
                return@launch
            }
            supabase.pushLocationOrQueue(gid, loc.latitude, loc.longitude, loc.accuracyMeters)
            if (isOnline.value) supabase.refreshGroupDetails(gid)
            _statusMessage.value = if (isOnline.value) "Location shared with group" else "Location queued for sync"
        }
    }

    fun sendGroupAlert(title: String, message: String) {
        viewModelScope.launch {
            val gid = activeGroup.value?.id ?: return@launch
            supabase.sendGroupAlert(gid, title, message)
                .onSuccess { _statusMessage.value = "Alert sent" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Alert failed" }
        }
    }

    fun promoteMember(memberUserId: String) {
        viewModelScope.launch {
            val gid = activeGroup.value?.id ?: return@launch
            supabase.promoteMemberToLeader(gid, memberUserId)
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun removeMember(memberUserId: String) {
        viewModelScope.launch {
            val gid = activeGroup.value?.id ?: return@launch
            supabase.removeMember(gid, memberUserId)
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun setGroupPointsToCurrentGps(accName: String, gathName: String) {
        viewModelScope.launch {
            val gid = activeGroup.value?.id ?: return@launch
            val loc = locationState.value
            val lat = loc.latitude ?: return@launch
            val lng = loc.longitude ?: return@launch
            supabase.updateGroupPoints(gid, accName, lat, lng, gathName, lat, lng)
                .onSuccess {
                    addCustomGeofence(gathName.ifBlank { "Gathering Point" }, lat, lng, 200.0, enter = true, exit = true)
                    _statusMessage.value = "Group points updated & geofence added"
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun flushSyncQueueNow() {
        viewModelScope.launch {
            val count = supabase.flushPendingSyncQueue()
            _statusMessage.value = "Synced $count queued actions"
        }
    }

    fun syncCloudContent() {
        viewModelScope.launch {
            _isBusy.value = true
            supabase.syncContentUpdates()
                .onSuccess { _statusMessage.value = "Updated $it items from Supabase" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Content sync failed" }
            _isBusy.value = false
        }
    }

    fun submitReport(category: String, title: String, details: String) {
        viewModelScope.launch {
            supabase.submitReport(category, title, details)
                .onSuccess { _statusMessage.value = "Report submitted" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Report failed" }
        }
    }

    fun refreshAdminPanel() {
        viewModelScope.launch {
            _isAdmin.value = supabase.checkIsAdmin()
            if (_isAdmin.value) {
                supabase.adminFetchReports().onSuccess { _adminReports.value = it }
            }
        }
    }

    fun adminPublishAnnouncement(titleAr: String, titleEn: String, msgAr: String, msgEn: String) {
        viewModelScope.launch {
            supabase.adminPublishAnnouncement(titleAr, titleEn, msgAr, msgEn)
                .onSuccess {
                    _announcements.value = supabase.fetchAnnouncements()
                    _statusMessage.value = "Announcement published"
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun adminResolveReport(reportId: String) {
        viewModelScope.launch {
            supabase.adminResolveReport(reportId).onSuccess {
                refreshAdminPanel()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        app.audioPlayer.shutdown()
    }
}
