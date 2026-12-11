package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {
    @Query("SELECT * FROM last_known_location WHERE id = 1")
    fun observeLastKnownLocation(): Flow<LastKnownLocationEntity?>

    @Query("SELECT * FROM last_known_location WHERE id = 1")
    suspend fun getLastKnownLocation(): LastKnownLocationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLocation(location: LastKnownLocationEntity)
}

@Dao
interface GuideDao {
    @Query("SELECT * FROM guide_items ORDER BY stepOrder ASC")
    fun observeAllGuides(): Flow<List<GuideItemEntity>>

    @Query("SELECT COUNT(*) FROM guide_items")
    suspend fun countGuides(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<GuideItemEntity>)

    @Query("UPDATE guide_items SET isDownloadedOffline = 1")
    suspend fun markAllOfflineAvailable()
}

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places ORDER BY nameAr ASC")
    fun observeAllPlaces(): Flow<List<PlaceEntity>>

    @Query("SELECT COUNT(*) FROM places")
    suspend fun countPlaces(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(places: List<PlaceEntity>)
}

@Dao
interface GeofenceDao {
    @Query("SELECT * FROM geofence_zones ORDER BY nameAr ASC")
    fun observeAllZones(): Flow<List<GeofenceZoneEntity>>

    @Query("SELECT * FROM geofence_zones WHERE isEnabled = 1")
    suspend fun getEnabledZones(): List<GeofenceZoneEntity>

    @Query("SELECT COUNT(*) FROM geofence_zones")
    suspend fun countZones(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertZones(zones: List<GeofenceZoneEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertZone(zone: GeofenceZoneEntity)

    @Query("UPDATE geofence_zones SET isEnabled = :enabled WHERE id = :id")
    suspend fun setZoneEnabled(id: String, enabled: Boolean)

    @Query("UPDATE geofence_zones SET lastInsideState = :inside, lastTriggeredAtMillis = :triggeredAt WHERE id = :id")
    suspend fun updateZoneTriggerState(id: String, inside: Boolean, triggeredAt: Long)

    @Query("DELETE FROM geofence_zones WHERE id = :id")
    suspend fun deleteZone(id: String)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedule_reminders ORDER BY triggerAtMillis ASC")
    fun observeAllReminders(): Flow<List<ScheduleReminderEntity>>

    @Query("SELECT COUNT(*) FROM schedule_reminders")
    suspend fun countReminders(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reminders: List<ScheduleReminderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ScheduleReminderEntity)

    @Query("UPDATE schedule_reminders SET isEnabled = :enabled WHERE id = :id")
    suspend fun setReminderEnabled(id: String, enabled: Boolean)

    @Query("UPDATE schedule_reminders SET isDone = :done WHERE id = :id")
    suspend fun setReminderDone(id: String, done: Boolean)

    @Query("DELETE FROM schedule_reminders WHERE id = :id")
    suspend fun deleteReminder(id: String)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM pending_sync_actions ORDER BY createdAtMillis ASC")
    fun observePendingActions(): Flow<List<PendingSyncActionEntity>>

    @Query("SELECT * FROM pending_sync_actions ORDER BY createdAtMillis ASC")
    suspend fun getPendingActions(): List<PendingSyncActionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(action: PendingSyncActionEntity)

    @Query("DELETE FROM pending_sync_actions WHERE id = :id")
    suspend fun deleteAction(id: Long)

    @Query("UPDATE pending_sync_actions SET retryCount = retryCount + 1 WHERE id = :id")
    suspend fun incrementRetry(id: Long)
}

@Dao
interface GroupCacheDao {
    @Query("SELECT * FROM cached_groups ORDER BY updatedAtMillis DESC")
    fun observeGroups(): Flow<List<CachedGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: CachedGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroups(groups: List<CachedGroupEntity>)

    @Query("SELECT * FROM cached_group_members WHERE groupId = :groupId ORDER BY role ASC, displayName ASC")
    fun observeMembers(groupId: String): Flow<List<CachedGroupMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembers(members: List<CachedGroupMemberEntity>)

    @Query("DELETE FROM cached_group_members WHERE groupId = :groupId")
    suspend fun clearMembersForGroup(groupId: String)

    @Query("SELECT * FROM cached_group_alerts WHERE groupId = :groupId ORDER BY createdAtMillis DESC")
    fun observeAlerts(groupId: String): Flow<List<CachedGroupAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlerts(alerts: List<CachedGroupAlertEntity>)

    @Query("DELETE FROM cached_groups")
    suspend fun clearAllGroups()

    @Query("DELETE FROM cached_group_members")
    suspend fun clearAllMembers()

    @Query("DELETE FROM cached_group_alerts")
    suspend fun clearAllAlerts()
}
