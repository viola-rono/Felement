package com.telefam.company.data

import com.squareup.moshi.JsonClass
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class OtpSendDto(
    val phoneE164: String,
    val deviceFingerprint: String,
    val requestNonce: String,
    val elapsedMs: Long,
    val honeypot: String? = null
)

@JsonClass(generateAdapter = true)
data class OtpSendResultDto(
    val challengeId: String,
    val cooldownSeconds: Long,
    val remainingResends: Int,
    val maskedDestination: String
)

@JsonClass(generateAdapter = true)
data class OtpVerifyDto(
    val challengeId: String,
    val code: String,
    val deviceFingerprint: String
)

@JsonClass(generateAdapter = true)
data class OAuthVerifyDto(
    val idToken: String,
    val platform: String = "android",
    val deviceFingerprint: String
)

@JsonClass(generateAdapter = true)
data class RefreshTokenDto(
    val refreshToken: String,
    val deviceFingerprint: String
)

@JsonClass(generateAdapter = true)
data class AuthTokensDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
    val isNewUser: Boolean,
    val profileCompleted: Boolean,
    val suggestedUsername: String? = null
)

@JsonClass(generateAdapter = true)
data class UsernameCheckDto(
    val username: String,
    val valid: Boolean,
    val available: Boolean
)

@JsonClass(generateAdapter = true)
data class ProfileDto(
    val fullName: String,
    val username: String,
    val gender: String,
    val dateOfBirth: String,
    val location: String = "",
    val bio: String = "",
    val avatarPresetId: String? = null,
    val avatarAssetId: String? = null
)

@JsonClass(generateAdapter = true)
data class AvatarUploadResultDto(
    val mediaId: String,
    val sha256: String,
    val encodedSha256: String,
    val mimeType: String,
    val bytes: Int
)

interface TelefamApiService {
    @POST("v1/auth/otp/send")
    suspend fun sendOtp(@Body req: OtpSendDto): Response<OtpSendResultDto>

    @POST("v1/auth/otp/verify")
    suspend fun verifyOtp(@Body req: OtpVerifyDto): Response<AuthTokensDto>

    @POST("v1/auth/oauth/google")
    suspend fun verifyGoogle(@Body req: OAuthVerifyDto): Response<AuthTokensDto>

    @POST("v1/auth/token/refresh")
    suspend fun refreshToken(@Body req: RefreshTokenDto): Response<AuthTokensDto>

    @POST("v1/auth/token/revoke")
    suspend fun revokeToken(@Body req: RefreshTokenDto): Response<Unit>

    @GET("v1/profile/username-check")
    suspend fun checkUsername(@Query("u") username: String): Response<UsernameCheckDto>

    @PUT("v1/profile")
    suspend fun saveProfile(
        @Header("Authorization") bearer: String,
        @Body req: ProfileDto
    ): Response<Unit>

    @Multipart
    @POST("v1/media/avatar")
    suspend fun uploadAvatar(
        @Header("Authorization") bearer: String,
        @Part avatar: MultipartBody.Part
    ): Response<AvatarUploadResultDto>

    @GET("v1/contacts")
    suspend fun getContacts(
        @Header("Authorization") bearer: String,
        @Header("X-Device-Signal") deviceSignal: String,
        @Header("X-Region-Country") countryIso: String,
        @Header("X-Region-Locale") localeTag: String,
        @Header("X-Region-Tz-Offset") tzOffsetMin: Int,
        @Query("tab") tab: String = "all",
        @Query("q") query: String = "",
        @Query("sort") sort: String = "default",
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20
    ): Response<ContactsPageDto>

    @POST("v1/contacts/{targetId}/follow")
    suspend fun followUser(
        @Header("Authorization") bearer: String,
        @Header("X-Device-Signal") deviceSignal: String,
        @Path("targetId") targetId: String
    ): Response<RelationshipUpdateDto>

    @DELETE("v1/contacts/{targetId}/follow")
    suspend fun unfollowUser(
        @Header("Authorization") bearer: String,
        @Header("X-Device-Signal") deviceSignal: String,
        @Path("targetId") targetId: String
    ): Response<RelationshipUpdateDto>

    @GET("v1/profile/me")
    suspend fun getMyProfile(
        @Header("Authorization") bearer: String
    ): Response<OwnerProfileDto>

    @GET("v1/profiles/search")
    suspend fun searchProfiles(
        @Header("Authorization") bearer: String,
        @Header("X-Device-Signal") deviceSignal: String,
        @Query("q") query: String,
        @Query("exclude") excludeId: String? = null
    ): Response<List<UserSuggestionDto>>

    @GET("v1/profiles/{username}")
    suspend fun getPublicProfile(
        @Header("Authorization") bearer: String? = null,
        @Path("username") username: String
    ): Response<OwnerProfileDto>

    @POST("v1/contacts/{targetId}/block")
    suspend fun blockUser(
        @Header("Authorization") bearer: String,
        @Path("targetId") targetId: String
    ): Response<BlockUpdateDto>

    @DELETE("v1/contacts/{targetId}/block")
    suspend fun unblockUser(
        @Header("Authorization") bearer: String,
        @Path("targetId") targetId: String
    ): Response<BlockUpdateDto>

    @POST("v1/reports")
    suspend fun submitReport(
        @Header("Authorization") bearer: String,
        @Body req: ReportCreateDto
    ): Response<ReportResponseDto>

    @Multipart
    @POST("v1/media/background")
    suspend fun uploadBackground(
        @Header("Authorization") bearer: String,
        @Part background: MultipartBody.Part
    ): Response<ProfileBackgroundDto>

    @DELETE("v1/media/background/{mediaId}")
    suspend fun deleteBackground(
        @Header("Authorization") bearer: String,
        @Path("mediaId") mediaId: String
    ): Response<Unit>

    @GET("v1/chats/preferences")
    suspend fun getChatPreferences(
        @Header("Authorization") bearer: String
    ): Response<ChatPreferencesDto>

    @PUT("v1/chats/preferences")
    suspend fun updateChatPreferences(
        @Header("Authorization") bearer: String,
        @Body req: ChatPreferencesDto
    ): Response<ChatPreferencesDto>

    @GET("v1/chats/requests")
    suspend fun getMessageRequests(
        @Header("Authorization") bearer: String,
        @Query("cursor") cursor: String? = null
    ): Response<MessageRequestsPageDto>
}

@JsonClass(generateAdapter = true)
data class ProfileBackgroundDto(
    val mediaId: String,
    val sha256: String,
    val slotIndex: Int = 0,
    val createdAtEpochSec: Long = 0L
)

@JsonClass(generateAdapter = true)
data class OwnerProfileDto(
    val id: String = "",
    val fullName: String = "",
    val username: String = "",
    val gender: String = "",
    val dateOfBirth: String = "",
    val location: String = "",
    val bio: String = "",
    val avatarPresetId: String? = null,
    val avatarAssetId: String? = null,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val subscribersCount: Int = 0,
    val relationship: String = "NONE",
    val isBlockedByMe: Boolean = false,
    val isBlockingMe: Boolean = false,
    val backgrounds: List<ProfileBackgroundDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BlockUpdateDto(
    val targetUserId: String,
    val blocked: Boolean,
    val relationship: String = "NONE"
)

@JsonClass(generateAdapter = true)
data class UserSuggestionDto(
    val id: String,
    val fullName: String,
    val username: String,
    val avatarPresetId: String? = null
)

@JsonClass(generateAdapter = true)
data class ReportCreateDto(
    val targetUserId: String,
    val reason: String,
    val impersonatedUsername: String? = null,
    val note: String? = null
)

@JsonClass(generateAdapter = true)
data class ReportResponseDto(
    val reference: String,
    val status: String = "OPEN"
)

@JsonClass(generateAdapter = true)
data class ContactUserDto(
    val id: String,
    val fullName: String,
    val username: String,
    val avatarPresetId: String? = null,
    val avatarAssetId: String? = null,
    val location: String = "",
    val relationship: String = "NONE",
    val nearbyScore: Int = 0,
    val createdAtEpochSec: Long = 0L
)

@JsonClass(generateAdapter = true)
data class ContactsPageDto(
    val items: List<ContactUserDto> = emptyList(),
    val nextCursor: String? = null,
    val serverEpochSec: Long = 0L,
    val suggestionRefreshSeconds: Long = 3600L,
    val directoryRefreshSeconds: Long = 86400L
)

@JsonClass(generateAdapter = true)
data class RelationshipUpdateDto(
    val targetUserId: String,
    val relationship: String
)

@JsonClass(generateAdapter = true)
data class ChatPreferencesDto(
    val onlineIndicator: String = "ANYONE",
    val typingIndicator: String = "ANYONE",
    val readReceipts: String = "ANYONE",
    val lastSeen: String = "ANYONE",
    val whoCanMessage: String = "ANYONE",
    val chatThemeId: String = "crimson",
    val updatedAtEpochSec: Long = 0L
)

@JsonClass(generateAdapter = true)
data class MessageRequestItemDto(
    val id: String,
    val senderId: String,
    val senderName: String,
    val senderUsername: String,
    val preview: String,
    val createdAtEpochSec: Long
)

@JsonClass(generateAdapter = true)
data class MessageRequestsPageDto(
    val items: List<MessageRequestItemDto> = emptyList(),
    val nextCursor: String? = null
)
