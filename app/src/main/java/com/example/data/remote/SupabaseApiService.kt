package com.example.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseApiService {

    // --- GoTrue Auth ---
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body body: AuthRequestDto
    ): AuthSessionResponseDto

    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Header("apikey") apiKey: String,
        @Body body: AuthRequestDto
    ): AuthSessionResponseDto

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshSession(
        @Header("apikey") apiKey: String,
        @Body body: RefreshTokenRequestDto
    ): AuthSessionResponseDto

    // --- Profiles ---
    @POST("rest/v1/profiles")
    suspend fun upsertProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Body body: ProfileDto
    ): List<ProfileDto>

    // --- Admin Roles ---
    @GET("rest/v1/admin_roles")
    suspend fun getAdminRole(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("user_id") userIdFilter: String
    ): List<AdminRoleDto>

    // --- Groups ---
    @POST("rest/v1/groups")
    suspend fun createGroup(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: GroupCreateDto
    ): List<GroupDto>

    @GET("rest/v1/groups")
    suspend fun getGroupsByFilter(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("invite_code") inviteCodeFilter: String? = null,
        @Query("id") idFilter: String? = null
    ): List<GroupDto>

    @PATCH("rest/v1/groups")
    suspend fun updateGroup(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body fields: Map<String, @JvmSuppressWildcards Any?>
    ): List<GroupDto>

    // --- Group Members ---
    @POST("rest/v1/group_members")
    suspend fun addGroupMember(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Body body: GroupMemberInsertDto
    ): List<GroupMemberDto>

    @GET("rest/v1/group_members")
    suspend fun getMembershipsForUser(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("user_id") userIdFilter: String
    ): List<GroupMemberDto>

    @GET("rest/v1/group_members")
    suspend fun getMembersInGroup(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("group_id") groupIdFilter: String
    ): List<GroupMemberDto>

    @PATCH("rest/v1/group_members")
    suspend fun updateMemberRole(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("group_id") groupIdFilter: String,
        @Query("user_id") userIdFilter: String,
        @Body fields: Map<String, String>
    )

    @DELETE("rest/v1/group_members")
    suspend fun removeGroupMember(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("group_id") groupIdFilter: String,
        @Query("user_id") userIdFilter: String
    )

    // --- Group Locations ---
    @POST("rest/v1/group_locations")
    suspend fun upsertGroupLocation(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Body body: GroupLocationUpsertDto
    ): List<GroupLocationDto>

    @GET("rest/v1/group_locations")
    suspend fun getGroupLocations(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("group_id") groupIdFilter: String
    ): List<GroupLocationDto>

    // --- Group Alerts ---
    @POST("rest/v1/group_alerts")
    suspend fun createGroupAlert(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: GroupAlertInsertDto
    ): List<GroupAlertDto>

    @GET("rest/v1/group_alerts")
    suspend fun getGroupAlerts(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("group_id") groupIdFilter: String,
        @Query("order") order: String = "created_at.desc"
    ): List<GroupAlertDto>

    // --- OTA Guide & Places ---
    @GET("rest/v1/guide_items")
    suspend fun getRemoteGuideItems(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("order") order: String = "step_order.asc"
    ): List<RemoteGuideItemDto>

    @GET("rest/v1/places")
    suspend fun getRemotePlaces(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String
    ): List<RemotePlaceDto>

    // --- Announcements & Reports ---
    @GET("rest/v1/announcements")
    suspend fun getAnnouncements(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 10
    ): List<AnnouncementDto>

    @POST("rest/v1/announcements")
    suspend fun publishAnnouncement(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: AnnouncementInsertDto
    ): List<AnnouncementDto>

    @POST("rest/v1/reports")
    suspend fun submitReport(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: ReportInsertDto
    ): List<ReportDto>

    @GET("rest/v1/reports")
    suspend fun getReports(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("order") order: String = "created_at.desc"
    ): List<ReportDto>

    @PATCH("rest/v1/reports")
    suspend fun updateReportStatus(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body fields: Map<String, String>
    )
}
