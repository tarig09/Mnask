package com.example

import android.app.Application
import com.example.data.local.ManasikDatabase
import com.example.data.local.SeedData
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.NetworkMonitor
import com.example.data.remote.SupabaseRepository
import com.example.location.CompassSensorManager
import com.example.location.LocationTracker
import com.example.location.OfflineTileManager
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import com.example.notifications.RitualAudioPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ManasikApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var database: ManasikDatabase
        private set
    lateinit var preferencesRepository: UserPreferencesRepository
        private set
    lateinit var networkMonitor: NetworkMonitor
        private set
    lateinit var supabaseRepository: SupabaseRepository
        private set
    lateinit var locationTracker: LocationTracker
        private set
    lateinit var compassManager: CompassSensorManager
        private set
    lateinit var offlineTileManager: OfflineTileManager
        private set
    lateinit var reminderScheduler: ReminderScheduler
        private set
    lateinit var audioPlayer: RitualAudioPlayer
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)

        database = ManasikDatabase.getInstance(this)
        preferencesRepository = UserPreferencesRepository(this)
        networkMonitor = NetworkMonitor(this)
        supabaseRepository = SupabaseRepository(
            prefs = preferencesRepository,
            groupCacheDao = database.groupCacheDao(),
            guideDao = database.guideDao(),
            placeDao = database.placeDao(),
            syncQueueDao = database.syncQueueDao(),
            networkMonitor = networkMonitor
        )
        locationTracker = LocationTracker(
            context = this,
            locationDao = database.locationDao(),
            geofenceDao = database.geofenceDao(),
            scope = appScope,
            onLiveLocationPush = { lat, lng, accuracy ->
                val groupId = preferencesRepository.preferences.first().activeGroupId
                if (!groupId.isNullOrBlank()) {
                    supabaseRepository.pushLocationOrQueue(groupId, lat, lng, accuracy)
                }
            }
        )
        compassManager = CompassSensorManager(this)
        offlineTileManager = OfflineTileManager(this)
        reminderScheduler = ReminderScheduler(this)
        audioPlayer = RitualAudioPlayer(this)

        appScope.launch(Dispatchers.IO) {
            seedDatabaseIfNeeded()
        }
    }

    private suspend fun seedDatabaseIfNeeded() {
        val now = System.currentTimeMillis()
        if (database.guideDao().countGuides() == 0) {
            database.guideDao().insertAll(SeedData.defaultGuideItems())
        }
        if (database.placeDao().countPlaces() == 0) {
            database.placeDao().insertAll(SeedData.defaultPlaces())
        }
        if (database.geofenceDao().countZones() == 0) {
            database.geofenceDao().upsertZones(SeedData.defaultGeofences())
        }
        if (database.scheduleDao().countReminders() == 0) {
            database.scheduleDao().insertAll(SeedData.defaultSchedules(now))
        }
    }
}
