package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthRequestDto(
    val email: String,
    val password: String,
    val data: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequestDto(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: String = "",
    val email: String? = null,
    @Json(name = "user_metadata") val userMetadata: Map<String, Any?>? = null
)

@JsonClass(generateAdapter = true)
data class AuthSessionResponseDto(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "expires_at") val expiresAt: Long? = null,
    val user: AuthUserDto? = null
)

@JsonClass(generateAdapter = true)
data class ProfileDto(
    val id: String = "",
    val email: String = "",
    @Json(name = "full_name") val fullName: String = "",
    @Json(name = "preferred_language") val preferredLanguage: String = "ar"
)

@JsonClass(generateAdapter = true)
data class AdminRoleDto(
    @Json(name = "user_id") val userId: String = "",
    val role: String = ""
)

@JsonClass(generateAdapter = true)
data class GroupCreateDto(
    val name: String,
    @Json(name = "invite_code") val inviteCode: String,
    @Json(name = "leader_id") val leaderId: String,
    @Json(name = "accommodation_name") val accommodationName: String,
    @Json(name = "accommodation_lat") val accommodationLat: Double?,
    @Json(name = "accommodation_lng") val accommodationLng: Double?,
    @Json(name = "gathering_name") val gatheringName: String,
    @Json(name = "gathering_lat") val gatheringLat: Double?,
    @Json(name = "gathering_lng") val gatheringLng: Double?
)

@JsonClass(generateAdapter = true)
data class GroupDto(
    val id: String = "",
    val name: String = "",
    @Json(name = "invite_code") val inviteCode: String = "",
    @Json(name = "leader_id") val leaderId: String = "",
    @Json(name = "accommodation_name") val accommodationName: String = "",
    @Json(name = "accommodation_lat") val accommodationLat: Double? = null,
    @Json(name = "accommodation_lng") val accommodationLng: Double? = null,
    @Json(name = "gathering_name") val gatheringName: String = "",
    @Json(name = "gathering_lat") val gatheringLat: Double? = null,
    @Json(name = "gathering_lng") val gatheringLng: Double? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class GroupMemberInsertDto(
    @Json(name = "group_id") val groupId: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "display_name") val displayName: String,
    val role: String
)

@JsonClass(generateAdapter = true)
data class GroupMemberDto(
    val id: String = "",
    @Json(name = "group_id") val groupId: String = "",
    @Json(name = "user_id") val userId: String = "",
    @Json(name = "display_name") val displayName: String = "",
    val role: String = "MEMBER",
    @Json(name = "joined_at") val joinedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class GroupLocationUpsertDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "group_id") val groupId: String,
    @Json(name = "display_name") val displayName: String,
    val latitude: Double,
    val longitude: Double,
    @Json(name = "accuracy_meters") val accuracyMeters: Float,
    @Json(name = "updated_at") val updatedAt: String
)

@JsonClass(generateAdapter = true)
data class GroupLocationDto(
    @Json(name = "user_id") val userId: String = "",
    @Json(name = "group_id") val groupId: String = "",
    @Json(name = "display_name") val displayName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @Json(name = "accuracy_meters") val accuracyMeters: Float = 0f,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class GroupAlertInsertDto(
    @Json(name = "group_id") val groupId: String,
    @Json(name = "sender_id") val senderId: String,
    @Json(name = "sender_name") val senderName: String,
    val title: String,
    val message: String,
    @Json(name = "alert_type") val alertType: String = "GENERAL"
)

@JsonClass(generateAdapter = true)
data class GroupAlertDto(
    val id: String = "",
    @Json(name = "group_id") val groupId: String = "",
    @Json(name = "sender_id") val senderId: String = "",
    @Json(name = "sender_name") val senderName: String = "",
    val title: String = "",
    val message: String = "",
    @Json(name = "alert_type") val alertType: String = "GENERAL",
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class RemoteGuideItemDto(
    val id: String = "",
    val category: String = "",
    @Json(name = "step_order") val stepOrder: Int = 1,
    @Json(name = "title_ar") val titleAr: String = "",
    @Json(name = "title_en") val titleEn: String = "",
    @Json(name = "title_fr") val titleFr: String = "",
    @Json(name = "title_ur") val titleUr: String = "",
    @Json(name = "summary_ar") val summaryAr: String = "",
    @Json(name = "summary_en") val summaryEn: String = "",
    @Json(name = "summary_fr") val summaryFr: String = "",
    @Json(name = "summary_ur") val summaryUr: String = "",
    @Json(name = "details_ar") val detailsAr: String = "",
    @Json(name = "details_en") val detailsEn: String = "",
    @Json(name = "details_fr") val detailsFr: String = "",
    @Json(name = "details_ur") val detailsUr: String = "",
    @Json(name = "dua_arabic") val duaArabic: String = "",
    @Json(name = "dua_transliteration") val duaTransliteration: String = ""
)

@JsonClass(generateAdapter = true)
data class RemotePlaceDto(
    val id: String = "",
    val category: String = "",
    val city: String = "",
    @Json(name = "name_ar") val nameAr: String = "",
    @Json(name = "name_en") val nameEn: String = "",
    @Json(name = "name_fr") val nameFr: String = "",
    @Json(name = "name_ur") val nameUr: String = "",
    @Json(name = "description_ar") val descriptionAr: String = "",
    @Json(name = "description_en") val descriptionEn: String = "",
    @Json(name = "description_fr") val descriptionFr: String = "",
    @Json(name = "description_ur") val descriptionUr: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @Json(name = "drawable_key") val drawableKey: String = "img_makkah_banner",
    @Json(name = "is_mazar") val isMazar: Boolean = false
)

@JsonClass(generateAdapter = true)
data class AnnouncementInsertDto(
    @Json(name = "title_ar") val titleAr: String,
    @Json(name = "title_en") val titleEn: String,
    @Json(name = "message_ar") val messageAr: String,
    @Json(name = "message_en") val messageEn: String,
    val severity: String = "INFO",
    @Json(name = "created_by") val createdBy: String
)

@JsonClass(generateAdapter = true)
data class AnnouncementDto(
    val id: String = "",
    @Json(name = "title_ar") val titleAr: String = "",
    @Json(name = "title_en") val titleEn: String = "",
    @Json(name = "message_ar") val messageAr: String = "",
    @Json(name = "message_en") val messageEn: String = "",
    val severity: String = "INFO",
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class ReportInsertDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "user_email") val userEmail: String,
    val category: String,
    val title: String,
    val details: String
)

@JsonClass(generateAdapter = true)
data class ReportDto(
    val id: String = "",
    @Json(name = "user_id") val userId: String = "",
    @Json(name = "user_email") val userEmail: String = "",
    val category: String = "",
    val title: String = "",
    val details: String = "",
    val status: String = "OPEN",
    @Json(name = "created_at") val createdAt: String? = null
)
