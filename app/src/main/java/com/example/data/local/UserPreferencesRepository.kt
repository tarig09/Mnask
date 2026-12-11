package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "manasik_prefs")

data class UserSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val displayName: String,
    val expiresAtEpochSec: Long
)

data class UserPreferencesState(
    val language: AppLanguage = AppLanguage.AR,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val elderlyMode: Boolean = false,
    val gpsIntervalSeconds: Int = 15,
    val offlineGpsOnly: Boolean = false,
    val activeGroupId: String? = null,
    val downloadedRegions: Set<String> = emptySet(),
    val tawafLapCount: Int = 0,
    val saiLapCount: Int = 0,
    val session: UserSession? = null
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ELDERLY_MODE = booleanPreferencesKey("elderly_mode")
        val GPS_INTERVAL_SEC = intPreferencesKey("gps_interval_sec")
        val OFFLINE_GPS_ONLY = booleanPreferencesKey("offline_gps_only")
        val ACTIVE_GROUP_ID = stringPreferencesKey("active_group_id")
        val DOWNLOADED_REGIONS = stringSetPreferencesKey("downloaded_regions")
        val TAWAF_LAP = intPreferencesKey("tawaf_lap")
        val SAI_LAP = intPreferencesKey("sai_lap")
        val ACCESS_TOKEN = stringPreferencesKey("sb_access_token")
        val REFRESH_TOKEN = stringPreferencesKey("sb_refresh_token")
        val USER_ID = stringPreferencesKey("sb_user_id")
        val USER_EMAIL = stringPreferencesKey("sb_user_email")
        val USER_NAME = stringPreferencesKey("sb_user_name")
        val EXPIRES_AT = longPreferencesKey("sb_expires_at")
    }

    val preferences: Flow<UserPreferencesState> = context.dataStore.data.map { prefs ->
        val token = prefs[Keys.ACCESS_TOKEN]
        val uid = prefs[Keys.USER_ID]
        val session = if (!token.isNullOrBlank() && !uid.isNullOrBlank()) {
            UserSession(
                accessToken = token,
                refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty(),
                userId = uid,
                email = prefs[Keys.USER_EMAIL].orEmpty(),
                displayName = prefs[Keys.USER_NAME].orEmpty(),
                expiresAtEpochSec = prefs[Keys.EXPIRES_AT] ?: 0L
            )
        } else null

        val theme = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM
        UserPreferencesState(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = theme,
            elderlyMode = prefs[Keys.ELDERLY_MODE] ?: false,
            gpsIntervalSeconds = prefs[Keys.GPS_INTERVAL_SEC] ?: 15,
            offlineGpsOnly = prefs[Keys.OFFLINE_GPS_ONLY] ?: false,
            activeGroupId = prefs[Keys.ACTIVE_GROUP_ID],
            downloadedRegions = prefs[Keys.DOWNLOADED_REGIONS] ?: emptySet(),
            tawafLapCount = prefs[Keys.TAWAF_LAP] ?: 0,
            saiLapCount = prefs[Keys.SAI_LAP] ?: 0,
            session = session
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setElderlyMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ELDERLY_MODE] = enabled }
    }

    suspend fun setGpsIntervalSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.GPS_INTERVAL_SEC] = seconds.coerceIn(5, 120) }
    }

    suspend fun setOfflineGpsOnly(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_GPS_ONLY] = enabled }
    }

    suspend fun setActiveGroupId(groupId: String?) {
        context.dataStore.edit {
            if (groupId == null) it.remove(Keys.ACTIVE_GROUP_ID)
            else it[Keys.ACTIVE_GROUP_ID] = groupId
        }
    }

    suspend fun markRegionDownloaded(regionKey: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DOWNLOADED_REGIONS] ?: emptySet()
            prefs[Keys.DOWNLOADED_REGIONS] = current + regionKey
        }
    }

    suspend fun setTawafLapCount(count: Int) {
        context.dataStore.edit { it[Keys.TAWAF_LAP] = count.coerceIn(0, 7) }
    }

    suspend fun setSaiLapCount(count: Int) {
        context.dataStore.edit { it[Keys.SAI_LAP] = count.coerceIn(0, 7) }
    }

    suspend fun saveSession(session: UserSession?) {
        context.dataStore.edit { prefs ->
            if (session == null) {
                prefs.remove(Keys.ACCESS_TOKEN)
                prefs.remove(Keys.REFRESH_TOKEN)
                prefs.remove(Keys.USER_ID)
                prefs.remove(Keys.USER_EMAIL)
                prefs.remove(Keys.USER_NAME)
                prefs.remove(Keys.EXPIRES_AT)
                prefs.remove(Keys.ACTIVE_GROUP_ID)
            } else {
                prefs[Keys.ACCESS_TOKEN] = session.accessToken
                prefs[Keys.REFRESH_TOKEN] = session.refreshToken
                prefs[Keys.USER_ID] = session.userId
                prefs[Keys.USER_EMAIL] = session.email
                prefs[Keys.USER_NAME] = session.displayName
                prefs[Keys.EXPIRES_AT] = session.expiresAtEpochSec
            }
        }
    }
}
