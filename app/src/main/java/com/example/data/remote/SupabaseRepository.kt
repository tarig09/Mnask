package com.example.data.remote

import com.example.data.local.CachedGroupAlertEntity
import com.example.data.local.CachedGroupEntity
import com.example.data.local.CachedGroupMemberEntity
import com.example.data.local.GroupCacheDao
import com.example.data.local.GuideDao
import com.example.data.local.GuideItemEntity
import com.example.data.local.PendingSyncActionEntity
import com.example.data.local.PlaceDao
import com.example.data.local.PlaceEntity
import com.example.data.local.SyncQueueDao
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSession
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.time.Instant
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class SupabaseRepository(
    private val prefs: UserPreferencesRepository,
    private val groupCacheDao: GroupCacheDao,
    private val guideDao: GuideDao,
    private val placeDao: PlaceDao,
    private val syncQueueDao: SyncQueueDao,
    private val networkMonitor: NetworkMonitor
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private fun buildService(): SupabaseApiService {
        val baseUrl = if (SupabaseConfig.isConfigured()) {
            SupabaseConfig.url + "/"
        } else {
            "https://placeholder.supabase.co/"
        }
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseApiService::class.java)
    }

    private suspend fun activeSession(): UserSession? {
        val session = prefs.preferences.first().session ?: return null
        val nowSec = System.currentTimeMillis() / 1000L
        if (session.expiresAtEpochSec > 0L && nowSec >= session.expiresAtEpochSec - 60L && session.refreshToken.isNotBlank()) {
            return runCatching {
                val refreshed = buildService().refreshSession(
                    apiKey = SupabaseConfig.anonKey,
                    body = RefreshTokenRequestDto(session.refreshToken)
                )
                val token = refreshed.accessToken ?: return@runCatching session
                val newSession = UserSession(
                    accessToken = token,
                    refreshToken = refreshed.refreshToken ?: session.refreshToken,
                    userId = refreshed.user?.id?.ifBlank { session.userId } ?: session.userId,
                    email = refreshed.user?.email ?: session.email,
                    displayName = session.displayName,
                    expiresAtEpochSec = refreshed.expiresAt ?: (nowSec + 3600L)
                )
                prefs.saveSession(newSession)
                newSession
            }.getOrDefault(session)
        }
        return session
    }

    suspend fun signUp(email: String, password: String, fullName: String): Result<UserSession> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured in Secrets"))
        }
        runCatching {
            val service = buildService()
            val resp = service.signUp(
                apiKey = SupabaseConfig.anonKey,
                body = AuthRequestDto(
                    email = email.trim(),
                    password = password,
                    data = mapOf("full_name" to fullName.trim())
                )
            )
            val token = resp.accessToken
                ?: error("Account created. Please confirm your email in Supabase or sign in.")
            val uid = resp.user?.id?.takeIf { it.isNotBlank() } ?: error("Missing user id")
            val session = UserSession(
                accessToken = token,
                refreshToken = resp.refreshToken.orEmpty(),
                userId = uid,
                email = email.trim(),
                displayName = fullName.trim().ifBlank { email.substringBefore("@") },
                expiresAtEpochSec = resp.expiresAt ?: ((System.currentTimeMillis() / 1000L) + 3600L)
            )
            prefs.saveSession(session)
            runCatching {
                service.upsertProfile(
                    apiKey = SupabaseConfig.anonKey,
                    bearer = "Bearer ${session.accessToken}",
                    body = ProfileDto(id = uid, email = session.email, fullName = session.displayName)
                )
            }
            session
        }
    }

    suspend fun signIn(email: String, password: String): Result<UserSession> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured in Secrets"))
        }
        runCatching {
            val service = buildService()
            val resp = service.signInWithPassword(
                apiKey = SupabaseConfig.anonKey,
                body = AuthRequestDto(email = email.trim(), password = password)
            )
            val token = resp.accessToken ?: error("Invalid credentials or missing session token")
            val uid = resp.user?.id?.takeIf { it.isNotBlank() } ?: error("Missing user id")
            val metaName = (resp.user.userMetadata?.get("full_name") as? String).orEmpty()
            val session = UserSession(
                accessToken = token,
                refreshToken = resp.refreshToken.orEmpty(),
                userId = uid,
                email = resp.user.email ?: email.trim(),
                displayName = metaName.ifBlank { email.substringBefore("@") },
                expiresAtEpochSec = resp.expiresAt ?: ((System.currentTimeMillis() / 1000L) + 3600L)
            )
            prefs.saveSession(session)
            runCatching {
                service.upsertProfile(
                    apiKey = SupabaseConfig.anonKey,
                    bearer = "Bearer ${session.accessToken}",
                    body = ProfileDto(id = uid, email = session.email, fullName = session.displayName)
                )
            }
            session
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        prefs.saveSession(null)
        groupCacheDao.clearAllGroups()
        groupCacheDao.clearAllMembers()
        groupCacheDao.clearAllAlerts()
    }

    suspend fun createGroup(
        name: String,
        accommodationName: String,
        accommodationLat: Double?,
        accommodationLng: Double?,
        gatheringName: String,
        gatheringLat: Double?,
        gatheringLng: Double?
    ): Result<CachedGroupEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val session = activeSession() ?: error("Sign in required")
            val service = buildService()
            val code = generateInviteCode()
            val created = service.createGroup(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                body = GroupCreateDto(
                    name = name.trim(),
                    inviteCode = code,
                    leaderId = session.userId,
                    accommodationName = accommodationName.trim(),
                    accommodationLat = accommodationLat,
                    accommodationLng = accommodationLng,
                    gatheringName = gatheringName.trim(),
                    gatheringLat = gatheringLat,
                    gatheringLng = gatheringLng
                )
            ).firstOrNull() ?: error("Failed to create group")

            service.addGroupMember(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                body = GroupMemberInsertDto(
                    groupId = created.id,
                    userId = session.userId,
                    displayName = session.displayName,
                    role = "LEADER"
                )
            )

            val cached = created.toCachedEntity()
            groupCacheDao.upsertGroup(cached)
            prefs.setActiveGroupId(cached.id)
            refreshGroupDetails(cached.id)
            cached
        }
    }

    suspend fun joinGroupByCode(inviteCode: String): Result<CachedGroupEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val session = activeSession() ?: error("Sign in required")
            val service = buildService()
            val normalized = inviteCode.trim().uppercase()
            val found = service.getGroupsByFilter(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                inviteCodeFilter = "eq.$normalized"
            ).firstOrNull() ?: error("No group found for code $normalized")

            service.addGroupMember(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                body = GroupMemberInsertDto(
                    groupId = found.id,
                    userId = session.userId,
                    displayName = session.displayName,
                    role = "MEMBER"
                )
            )
            val cached = found.toCachedEntity()
            groupCacheDao.upsertGroup(cached)
            prefs.setActiveGroupId(cached.id)
            refreshGroupDetails(cached.id)
            cached
        }
    }

    suspend fun refreshMyGroups(): Result<List<CachedGroupEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            val session = activeSession() ?: error("Sign in required")
            val service = buildService()
            val memberships = service.getMembershipsForUser(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                userIdFilter = "eq.${session.userId}"
            )
            val groups = memberships.mapNotNull { m ->
                service.getGroupsByFilter(
                    apiKey = SupabaseConfig.anonKey,
                    bearer = "Bearer ${session.accessToken}",
                    idFilter = "eq.${m.groupId}"
                ).firstOrNull()?.toCachedEntity()
            }
            if (groups.isNotEmpty()) {
                groupCacheDao.upsertGroups(groups)
                if (prefs.preferences.first().activeGroupId == null) {
                    prefs.setActiveGroupId(groups.first().id)
                }
            }
            groups
        }
    }

    suspend fun refreshGroupDetails(groupId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = activeSession() ?: error("Sign in required")
            val service = buildService()
            val bearer = "Bearer ${session.accessToken}"

            service.getGroupsByFilter(SupabaseConfig.anonKey, bearer, idFilter = "eq.$groupId")
                .firstOrNull()?.let { groupCacheDao.upsertGroup(it.toCachedEntity()) }

            val members = service.getMembersInGroup(SupabaseConfig.anonKey, bearer, "eq.$groupId")
            val locations = service.getGroupLocations(SupabaseConfig.anonKey, bearer, "eq.$groupId")
                .associateBy { it.userId }
            val now = System.currentTimeMillis()
            val onlineNow = networkMonitor.isOnline.value

            val cachedMembers = members.map { member ->
                val loc = locations[member.userId]
                val updatedMs = parseIsoMillis(loc?.updatedAt)
                val isFreshLive = onlineNow && updatedMs != null && (now - updatedMs) <= 180_000L
                CachedGroupMemberEntity(
                    memberKey = "${groupId}_${member.userId}",
                    groupId = groupId,
                    userId = member.userId,
                    displayName = member.displayName,
                    role = member.role,
                    latitude = loc?.latitude,
                    longitude = loc?.longitude,
                    locationUpdatedAtMillis = updatedMs,
                    isLiveNow = isFreshLive
                )
            }
            groupCacheDao.clearMembersForGroup(groupId)
            groupCacheDao.upsertMembers(cachedMembers)

            val alerts = service.getGroupAlerts(SupabaseConfig.anonKey, bearer, "eq.$groupId")
            groupCacheDao.upsertAlerts(
                alerts.map { a ->
                    CachedGroupAlertEntity(
                        id = a.id,
                        groupId = a.groupId,
                        senderName = a.senderName,
                        title = a.title,
                        message = a.message,
                        alertType = a.alertType,
                        createdAtMillis = parseIsoMillis(a.createdAt) ?: now
                    )
                }
            )
        }
    }

    suspend fun pushLocationOrQueue(
        groupId: String,
        lat: Double,
        lng: Double,
        accuracy: Float
    ) = withContext(Dispatchers.IO) {
        val session = activeSession() ?: return@withContext
        if (!SupabaseConfig.isConfigured() || !networkMonitor.isOnline.value) {
            val json = JSONObject().apply {
                put("groupId", groupId)
                put("lat", lat)
                put("lng", lng)
                put("accuracy", accuracy.toDouble())
            }.toString()
            syncQueueDao.enqueue(
                PendingSyncActionEntity(
                    actionType = "PUSH_LOCATION",
                    payloadJson = json,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            return@withContext
        }
        runCatching {
            buildService().upsertGroupLocation(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                body = GroupLocationUpsertDto(
                    userId = session.userId,
                    groupId = groupId,
                    displayName = session.displayName,
                    latitude = lat,
                    longitude = lng,
                    accuracyMeters = accuracy,
                    updatedAt = Instant.now().toString()
                )
            )
        }.onFailure {
            val json = JSONObject().apply {
                put("groupId", groupId)
                put("lat", lat)
                put("lng", lng)
                put("accuracy", accuracy.toDouble())
            }.toString()
            syncQueueDao.enqueue(
                PendingSyncActionEntity(
                    actionType = "PUSH_LOCATION",
                    payloadJson = json,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun sendGroupAlert(groupId: String, title: String, message: String): Result<Unit> = withContext(Dispatchers.IO) {
        val session = activeSession() ?: return@withContext Result.failure(IllegalStateException("Sign in required"))
        if (!SupabaseConfig.isConfigured() || !networkMonitor.isOnline.value) {
            val json = JSONObject().apply {
                put("groupId", groupId)
                put("title", title)
                put("message", message)
            }.toString()
            syncQueueDao.enqueue(
                PendingSyncActionEntity(
                    actionType = "CREATE_GROUP_ALERT",
                    payloadJson = json,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            return@withContext Result.success(Unit)
        }
        runCatching {
            buildService().createGroupAlert(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                body = GroupAlertInsertDto(
                    groupId = groupId,
                    senderId = session.userId,
                    senderName = session.displayName,
                    title = title.trim(),
                    message = message.trim()
                )
            )
            refreshGroupDetails(groupId)
            Unit
        }
    }

    suspend fun promoteMemberToLeader(groupId: String, memberUserId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = activeSession() ?: error("Sign in required")
            val service = buildService()
            val bearer = "Bearer ${session.accessToken}"
            service.updateMemberRole(
                apiKey = SupabaseConfig.anonKey,
                bearer = bearer,
                groupIdFilter = "eq.$groupId",
                userIdFilter = "eq.$memberUserId",
                fields = mapOf("role" to "LEADER")
            )
            refreshGroupDetails(groupId)
            Unit
        }
    }

    suspend fun removeMember(groupId: String, memberUserId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = activeSession() ?: error("Sign in required")
            buildService().removeGroupMember(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                groupIdFilter = "eq.$groupId",
                userIdFilter = "eq.$memberUserId"
            )
            refreshGroupDetails(groupId)
            Unit
        }
    }

    suspend fun updateGroupPoints(
        groupId: String,
        accommodationName: String,
        accommodationLat: Double,
        accommodationLng: Double,
        gatheringName: String,
        gatheringLat: Double,
        gatheringLng: Double
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = activeSession() ?: error("Sign in required")
            buildService().updateGroup(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                idFilter = "eq.$groupId",
                fields = mapOf(
                    "accommodation_name" to accommodationName,
                    "accommodation_lat" to accommodationLat,
                    "accommodation_lng" to accommodationLng,
                    "gathering_name" to gatheringName,
                    "gathering_lat" to gatheringLat,
                    "gathering_lng" to gatheringLng,
                    "updated_at" to Instant.now().toString()
                )
            )
            refreshGroupDetails(groupId)
            Unit
        }
    }

    suspend fun syncContentUpdates(): Result<Int> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        }
        runCatching {
            val session = activeSession()
            val bearer = "Bearer ${session?.accessToken ?: SupabaseConfig.anonKey}"
            val service = buildService()
            val remoteGuides = service.getRemoteGuideItems(SupabaseConfig.anonKey, bearer)
            val now = System.currentTimeMillis()
            if (remoteGuides.isNotEmpty()) {
                guideDao.insertAll(
                    remoteGuides.map { g ->
                        GuideItemEntity(
                            id = g.id,
                            category = g.category,
                            stepOrder = g.stepOrder,
                            titleAr = g.titleAr,
                            titleEn = g.titleEn,
                            titleFr = g.titleFr,
                            titleUr = g.titleUr,
                            summaryAr = g.summaryAr,
                            summaryEn = g.summaryEn,
                            summaryFr = g.summaryFr,
                            summaryUr = g.summaryUr,
                            detailsAr = g.detailsAr,
                            detailsEn = g.detailsEn,
                            detailsFr = g.detailsFr,
                            detailsUr = g.detailsUr,
                            duaArabic = g.duaArabic,
                            duaTransliteration = g.duaTransliteration,
                            isDownloadedOffline = true,
                            updatedAtMillis = now
                        )
                    }
                )
            }
            val remotePlaces = service.getRemotePlaces(SupabaseConfig.anonKey, bearer)
            if (remotePlaces.isNotEmpty()) {
                placeDao.insertAll(
                    remotePlaces.map { p ->
                        PlaceEntity(
                            id = p.id,
                            category = p.category,
                            city = p.city,
                            nameAr = p.nameAr,
                            nameEn = p.nameEn,
                            nameFr = p.nameFr,
                            nameUr = p.nameUr,
                            descriptionAr = p.descriptionAr,
                            descriptionEn = p.descriptionEn,
                            descriptionFr = p.descriptionFr,
                            descriptionUr = p.descriptionUr,
                            latitude = p.latitude,
                            longitude = p.longitude,
                            drawableKey = p.drawableKey,
                            isMazar = p.isMazar,
                            isOfflineCached = true,
                            updatedAtMillis = now
                        )
                    }
                )
            }
            remoteGuides.size + remotePlaces.size
        }
    }

    suspend fun fetchAnnouncements(): List<AnnouncementDto> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured() || !networkMonitor.isOnline.value) return@withContext emptyList()
        runCatching {
            val session = activeSession()
            val bearer = "Bearer ${session?.accessToken ?: SupabaseConfig.anonKey}"
            buildService().getAnnouncements(SupabaseConfig.anonKey, bearer)
        }.getOrDefault(emptyList())
    }

    suspend fun submitReport(category: String, title: String, details: String): Result<Unit> = withContext(Dispatchers.IO) {
        val session = activeSession() ?: return@withContext Result.failure(IllegalStateException("Sign in required"))
        if (!SupabaseConfig.isConfigured() || !networkMonitor.isOnline.value) {
            val json = JSONObject().apply {
                put("category", category)
                put("title", title)
                put("details", details)
            }.toString()
            syncQueueDao.enqueue(
                PendingSyncActionEntity(
                    actionType = "SUBMIT_REPORT",
                    payloadJson = json,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            return@withContext Result.success(Unit)
        }
        runCatching {
            buildService().submitReport(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                body = ReportInsertDto(
                    userId = session.userId,
                    userEmail = session.email,
                    category = category,
                    title = title.trim(),
                    details = details.trim()
                )
            )
            Unit
        }
    }

    suspend fun checkIsAdmin(): Boolean = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured() || !networkMonitor.isOnline.value) return@withContext false
        val session = activeSession() ?: return@withContext false
        runCatching {
            buildService().getAdminRole(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                userIdFilter = "eq.${session.userId}"
            ).isNotEmpty()
        }.getOrDefault(false)
    }

    suspend fun adminPublishAnnouncement(titleAr: String, titleEn: String, msgAr: String, msgEn: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val session = activeSession() ?: error("Sign in required")
                buildService().publishAnnouncement(
                    apiKey = SupabaseConfig.anonKey,
                    bearer = "Bearer ${session.accessToken}",
                    body = AnnouncementInsertDto(
                        titleAr = titleAr.trim(),
                        titleEn = titleEn.trim(),
                        messageAr = msgAr.trim(),
                        messageEn = msgEn.trim(),
                        createdBy = session.userId
                    )
                )
                Unit
            }
        }

    suspend fun adminFetchReports(): Result<List<ReportDto>> = withContext(Dispatchers.IO) {
        runCatching {
            val session = activeSession() ?: error("Sign in required")
            buildService().getReports(SupabaseConfig.anonKey, "Bearer ${session.accessToken}")
        }
    }

    suspend fun adminResolveReport(reportId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = activeSession() ?: error("Sign in required")
            buildService().updateReportStatus(
                apiKey = SupabaseConfig.anonKey,
                bearer = "Bearer ${session.accessToken}",
                idFilter = "eq.$reportId",
                fields = mapOf("status" to "RESOLVED")
            )
        }
    }

    suspend fun flushPendingSyncQueue(): Int = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured() || !networkMonitor.isOnline.value) return@withContext 0
        val session = activeSession() ?: return@withContext 0
        val pending = syncQueueDao.getPendingActions()
        var syncedCount = 0
        val service = buildService()
        for (action in pending) {
            val ok = runCatching {
                val obj = JSONObject(action.payloadJson)
                when (action.actionType) {
                    "PUSH_LOCATION" -> {
                        service.upsertGroupLocation(
                            apiKey = SupabaseConfig.anonKey,
                            bearer = "Bearer ${session.accessToken}",
                            body = GroupLocationUpsertDto(
                                userId = session.userId,
                                groupId = obj.getString("groupId"),
                                displayName = session.displayName,
                                latitude = obj.getDouble("lat"),
                                longitude = obj.getDouble("lng"),
                                accuracyMeters = obj.optDouble("accuracy", 0.0).toFloat(),
                                updatedAt = Instant.now().toString()
                            )
                        )
                    }
                    "CREATE_GROUP_ALERT" -> {
                        service.createGroupAlert(
                            apiKey = SupabaseConfig.anonKey,
                            bearer = "Bearer ${session.accessToken}",
                            body = GroupAlertInsertDto(
                                groupId = obj.getString("groupId"),
                                senderId = session.userId,
                                senderName = session.displayName,
                                title = obj.getString("title"),
                                message = obj.getString("message")
                            )
                        )
                    }
                    "SUBMIT_REPORT" -> {
                        service.submitReport(
                            apiKey = SupabaseConfig.anonKey,
                            bearer = "Bearer ${session.accessToken}",
                            body = ReportInsertDto(
                                userId = session.userId,
                                userEmail = session.email,
                                category = obj.getString("category"),
                                title = obj.getString("title"),
                                details = obj.getString("details")
                            )
                        )
                    }
                }
                true
            }.getOrDefault(false)
            if (ok) {
                syncQueueDao.deleteAction(action.id)
                syncedCount++
            } else {
                syncQueueDao.incrementRetry(action.id)
            }
        }
        syncedCount
    }

    private fun GroupDto.toCachedEntity() = CachedGroupEntity(
        id = id,
        name = name,
        inviteCode = inviteCode,
        leaderId = leaderId,
        accommodationName = accommodationName,
        accommodationLat = accommodationLat,
        accommodationLng = accommodationLng,
        gatheringName = gatheringName,
        gatheringLat = gatheringLat,
        gatheringLng = gatheringLng,
        updatedAtMillis = parseIsoMillis(updatedAt) ?: System.currentTimeMillis()
    )

    private fun parseIsoMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        return runCatching { Instant.parse(iso).toEpochMilli() }.getOrNull()
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }
}
