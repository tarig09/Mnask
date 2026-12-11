package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LastKnownLocationEntity::class,
        GuideItemEntity::class,
        PlaceEntity::class,
        GeofenceZoneEntity::class,
        ScheduleReminderEntity::class,
        PendingSyncActionEntity::class,
        CachedGroupEntity::class,
        CachedGroupMemberEntity::class,
        CachedGroupAlertEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ManasikDatabase : RoomDatabase() {
    abstract fun locationDao(): LocationDao
    abstract fun guideDao(): GuideDao
    abstract fun placeDao(): PlaceDao
    abstract fun geofenceDao(): GeofenceDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun syncQueueDao(): SyncQueueDao
    abstract fun groupCacheDao(): GroupCacheDao

    companion object {
        @Volatile
        private var INSTANCE: ManasikDatabase? = null

        fun getInstance(context: Context): ManasikDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ManasikDatabase::class.java,
                    "manasik_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
