package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.i18n.AppLanguage

@Entity(tableName = "last_known_location")
data class LastKnownLocationEntity(
    @PrimaryKey val id: Int = 1,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val bearing: Float,
    val speedMps: Float,
    val altitude: Double,
    val provider: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "guide_items")
data class GuideItemEntity(
    @PrimaryKey val id: String,
    val category: String, // IHRAM, UMRAH, TAWAF, SAI, ARAFAH, MUZDALIFAH, JAMARAT, HADY, TASHREEQ
    val stepOrder: Int,
    val titleAr: String,
    val titleEn: String,
    val titleFr: String,
    val titleUr: String,
    val summaryAr: String,
    val summaryEn: String,
    val summaryFr: String,
    val summaryUr: String,
    val detailsAr: String,
    val detailsEn: String,
    val detailsFr: String,
    val detailsUr: String,
    val duaArabic: String,
    val duaTransliteration: String,
    val isDownloadedOffline: Boolean = true,
    val updatedAtMillis: Long = 0L
) {
    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> titleAr
        AppLanguage.EN -> titleEn
        AppLanguage.FR -> titleFr
        AppLanguage.UR -> titleUr
    }

    fun summary(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> summaryAr
        AppLanguage.EN -> summaryEn
        AppLanguage.FR -> summaryFr
        AppLanguage.UR -> summaryUr
    }

    fun details(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> detailsAr
        AppLanguage.EN -> detailsEn
        AppLanguage.FR -> detailsFr
        AppLanguage.UR -> detailsUr
    }
}

@Entity(tableName = "places")
data class PlaceEntity(
    @PrimaryKey val id: String,
    val category: String, // HARAM, NABAWI, MIQAT, MASHAER, GATE, MEDICAL, FACILITY, MAZARAT, GATHERING, ACCOMMODATION
    val city: String, // MAKKAH, MADINAH, MIQAT
    val nameAr: String,
    val nameEn: String,
    val nameFr: String,
    val nameUr: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val descriptionFr: String,
    val descriptionUr: String,
    val latitude: Double,
    val longitude: Double,
    val drawableKey: String,
    val isMazar: Boolean = false,
    val isOfflineCached: Boolean = true,
    val updatedAtMillis: Long = 0L
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> nameAr
        AppLanguage.EN -> nameEn
        AppLanguage.FR -> nameFr
        AppLanguage.UR -> nameUr
    }

    fun description(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> descriptionAr
        AppLanguage.EN -> descriptionEn
        AppLanguage.FR -> descriptionFr
        AppLanguage.UR -> descriptionUr
    }
}

@Entity(tableName = "geofence_zones")
data class GeofenceZoneEntity(
    @PrimaryKey val id: String,
    val nameAr: String,
    val nameEn: String,
    val nameFr: String,
    val nameUr: String,
    val zoneType: String, // MIQAT, ACCOMMODATION, GATHERING, HOLY_SITE, CUSTOM_GROUP
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Double,
    val notifyOnEnter: Boolean = true,
    val notifyOnExit: Boolean = true,
    val isEnabled: Boolean = true,
    val groupId: String? = null,
    val lastInsideState: Boolean = false,
    val lastTriggeredAtMillis: Long = 0L
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> nameAr
        AppLanguage.EN -> nameEn
        AppLanguage.FR -> nameFr
        AppLanguage.UR -> nameUr
    }
}

@Entity(tableName = "schedule_reminders")
data class ScheduleReminderEntity(
    @PrimaryKey val id: String,
    val titleAr: String,
    val titleEn: String,
    val titleFr: String,
    val titleUr: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val descriptionFr: String,
    val descriptionUr: String,
    val reminderType: String, // TARWIYAH, ARAFAH, NAHR, TASHREEQ, GATHERING, MEDICINE, PERSONAL, GROUP_ALERT
    val triggerAtMillis: Long,
    val isEnabled: Boolean = true,
    val isDone: Boolean = false,
    val groupId: String? = null
) {
    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> titleAr
        AppLanguage.EN -> titleEn
        AppLanguage.FR -> titleFr
        AppLanguage.UR -> titleUr
    }

    fun description(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> descriptionAr
        AppLanguage.EN -> descriptionEn
        AppLanguage.FR -> descriptionFr
        AppLanguage.UR -> descriptionUr
    }
}

@Entity(tableName = "pending_sync_actions")
data class PendingSyncActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val actionType: String, // PUSH_LOCATION, CREATE_GROUP_ALERT, SUBMIT_REPORT
    val payloadJson: String,
    val createdAtMillis: Long,
    val retryCount: Int = 0
)

@Entity(tableName = "cached_groups")
data class CachedGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val inviteCode: String,
    val leaderId: String,
    val accommodationName: String,
    val accommodationLat: Double?,
    val accommodationLng: Double?,
    val gatheringName: String,
    val gatheringLat: Double?,
    val gatheringLng: Double?,
    val updatedAtMillis: Long
)

@Entity(tableName = "cached_group_members")
data class CachedGroupMemberEntity(
    @PrimaryKey val memberKey: String, // "${groupId}_${userId}"
    val groupId: String,
    val userId: String,
    val displayName: String,
    val role: String, // LEADER, MEMBER
    val latitude: Double?,
    val longitude: Double?,
    val locationUpdatedAtMillis: Long?,
    val isLiveNow: Boolean = false
)

@Entity(tableName = "cached_group_alerts")
data class CachedGroupAlertEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val senderName: String,
    val title: String,
    val message: String,
    val alertType: String,
    val createdAtMillis: Long
)
