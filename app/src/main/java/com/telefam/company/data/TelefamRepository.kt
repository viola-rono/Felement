package com.telefam.company.data

import android.content.Context
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.telefam.company.core.ChatPreferences
import com.telefam.company.core.EncryptedSessionStore
import com.telefam.company.core.TelefamCore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.TimeUnit

data class ProfileBannerItem(
    val id: String,
    val localPath: String? = null,
    val mediaAssetId: String? = null,
    val sha256: String = "",
    val slotIndex: Int = 0
)

data class UserProfile(
    val fullName: String = "",
    val username: String = "",
    val gender: String = "",
    val dateOfBirth: String = "",
    val location: String = "",
    val bio: String = "",
    val avatarPresetId: String? = "crimson",
    val avatarLocalPath: String? = null,
    val avatarAssetId: String? = null,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val backgroundPhotos: List<ProfileBannerItem> = emptyList()
)

data class OtpChallengeState(
    val challengeId: String,
    val phoneE164: String,
    val displayPhone: String,
    val cooldownSeconds: Long,
    val remainingResends: Int,
    val windowStartSec: Long
)

data class AuthOutcome(
    val isNewUser: Boolean,
    val profileCompleted: Boolean,
    val suggestedUsername: String? = null
)

enum class RefreshResult {
    VALID,
    ROTATED,
    DEFERRED_OFFLINE,
    REVOKED
}

enum class RelationshipState {
    NONE,
    FOLLOWING,
    FOLLOW_BACK,
    FRIENDS;

    fun nextAfterFollow(): RelationshipState = when (this) {
        FOLLOW_BACK, FRIENDS -> FRIENDS
        NONE, FOLLOWING -> FOLLOWING
    }

    fun nextAfterUnfollow(): RelationshipState = when (this) {
        FRIENDS, FOLLOW_BACK -> FOLLOW_BACK
        FOLLOWING, NONE -> NONE
    }

    companion object {
        fun fromWire(value: String?): RelationshipState = when (value?.uppercase()) {
            "FOLLOWING" -> FOLLOWING
            "FOLLOW_BACK" -> FOLLOW_BACK
            "FRIENDS" -> FRIENDS
            else -> NONE
        }
    }
}

data class ContactUser(
    val id: String,
    val fullName: String,
    val username: String,
    val avatarPresetId: String? = null,
    val avatarAssetId: String? = null,
    val location: String = "",
    val relationship: RelationshipState = RelationshipState.NONE,
    val nearbyScore: Int = 0,
    val createdAtEpochSec: Long = 0L
)

data class ContactsPage(
    val items: List<ContactUser>,
    val nextCursor: String? = null,
    val fromCache: Boolean = false,
    val suggestionRefreshDue: Boolean = false,
    val directoryRefreshDue: Boolean = false,
    val lastDirSyncSec: Long = 0L,
    val lastSuggestSyncSec: Long = 0L
)

enum class ReportReason(val wire: String) {
    IMPERSONATION("IMPERSONATION"),
    SPAM("SPAM"),
    HARASSMENT("HARASSMENT"),
    INAPPROPRIATE("INAPPROPRIATE"),
    SCAM("SCAM"),
    OTHER("OTHER")
}

data class PublicUserProfile(
    val id: String = "",
    val fullName: String = "",
    val username: String = "",
    val bio: String = "",
    val location: String = "",
    val avatarPresetId: String? = null,
    val avatarAssetId: String? = null,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val subscribersCount: Int = 0, // Server-authoritative, defaults to 0
    val relationship: RelationshipState = RelationshipState.NONE,
    val isBlockedByMe: Boolean = false,
    val isBlockingMe: Boolean = false,
    val backgroundPhotos: List<ProfileBannerItem> = emptyList(),
    val cachedAtEpochSec: Long = 0L
)

data class UserSuggestion(
    val id: String,
    val fullName: String,
    val username: String,
    val avatarPresetId: String? = null
)

sealed interface RepoResult<out T> {
    data class Success<T>(val data: T) : RepoResult<T>
    data class Failure(val maskedMessage: String, val referenceCode: String, val retryAfterSeconds: Long? = null) : RepoResult<Nothing>
}

class TelefamRepository(private val context: Context) {
    val sessionStore = EncryptedSessionStore(context)
    private val deviceHash = TelefamCore.buildDeviceSignalHash(context)
    private val rng = SecureRandom()
    private val refreshMutex = Mutex()
    private val contactsQuotaMutex = Mutex()
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val profileAdapter = moshi.adapter(UserProfile::class.java)
    private val contactsListType = Types.newParameterizedType(List::class.java, ContactUser::class.java)
    private val contactsListAdapter = moshi.adapter<List<ContactUser>>(contactsListType)
    private val publicProfilesListType = Types.newParameterizedType(List::class.java, PublicUserProfile::class.java)
    private val publicProfilesListAdapter = moshi.adapter<List<PublicUserProfile>>(publicProfilesListType)
    private val chatPrefsAdapter = moshi.adapter(ChatPreferences::class.java)

    private val apiBaseUrl: String = BuildConfig.TELEFAM_API_BASE_URL.trim().takeIf {
        it.startsWith("https://")
    }?.let { if (it.endsWith('/')) it else "$it/" }.orEmpty()

    // Dedicated unauthenticated client for token refresh to avoid Authenticator recursion
    private val refreshClient: OkHttpClient? = if (apiBaseUrl.isNotEmpty()) {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    } else null

    private val refreshApi: TelefamApiService? = refreshClient?.let {
        Retrofit.Builder()
            .baseUrl(apiBaseUrl)
            .client(it)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TelefamApiService::class.java)
    }

    private val tokenAuthenticator = Authenticator { _: Route?, response: Response ->
        if (response.request.header("X-Telefam-Retry") != null) return@Authenticator null
        val path = response.request.url.encodedPath
        if (path.contains("/auth/token/refresh") || path.contains("/auth/otp/")) return@Authenticator null

        val outcome = runBlocking { refreshAccessTokenIfNeeded(force = true, isOnline = true) }
        if (outcome == RefreshResult.ROTATED || outcome == RefreshResult.VALID) {
            val fresh = runBlocking { sessionStore.readSession() } ?: return@Authenticator null
            response.request.newBuilder()
                .header("Authorization", "Bearer ${fresh.accessToken}")
                .header("X-Telefam-Retry", "1")
                .build()
        } else {
            null
        }
    }

    private val api: TelefamApiService? = if (apiBaseUrl.isNotEmpty()) {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .authenticator(tokenAuthenticator)
            .build()
        Retrofit.Builder()
            .baseUrl(apiBaseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TelefamApiService::class.java)
    } else null

    val isLiveApiConnected: Boolean get() = api != null

    // Local engine state mirrors Ktor server rules when TELEFAM_API_BASE_URL is not configured.
    private val localWindowByPhone = mutableMapOf<String, Pair<Long, Int>>()
    private var localLastSentSec: Long = 0L
    private val reservedUsernames = setOf("admin", "telefam", "support", "root", "system")

    private fun generateNonce(): String {
        val buf = ByteArray(16)
        rng.nextBytes(buf)
        return buf.joinToString("") { "%02x".format(it) }
    }

    private fun newRef(): String = "TF-${TelefamCore.sha256Hex(UUID.randomUUID().toString()).take(8).uppercase()}"

    suspend fun sendOtp(e164: String, displayPhone: String, screenElapsedMs: Long): RepoResult<OtpChallengeState> {
        val now = System.currentTimeMillis() / 1000L
        api?.let { service ->
            return runCatching {
                val res = service.sendOtp(OtpSendDto(e164, deviceHash, generateNonce(), screenElapsedMs))
                if (res.isSuccessful && res.body() != null) {
                    val b = res.body()!!
                    RepoResult.Success(
                        OtpChallengeState(b.challengeId, e164, displayPhone, b.cooldownSeconds, b.remainingResends, now)
                    )
                } else {
                    RepoResult.Failure("Unable to send verification code right now.", newRef(), if (res.code() == 429) 30 else null)
                }
            }.getOrElse {
                RepoResult.Failure("Unable to reach server. Please retry.", newRef())
            }
        }

        val existing = localWindowByPhone[e164]
        val (windowStart, used) = if (existing == null || now - existing.first >= TelefamCore.WINDOW_SECONDS) {
            now to 0
        } else existing
        val check = TelefamCore.evaluateOtpResend(used, windowStart, localLastSentSec, now)
        if (!check.allowed) {
            val msg = if (used >= TelefamCore.MAX_RESENDS_PER_HOUR) {
                "Resend limit reached. Try again later."
            } else {
                "Please wait before requesting another code."
            }
            return RepoResult.Failure(msg, newRef(), check.retryAfterSeconds)
        }
        val nextUsed = used + 1
        localWindowByPhone[e164] = windowStart to nextUsed
        localLastSentSec = now
        val remaining = (TelefamCore.MAX_RESENDS_PER_HOUR - nextUsed).coerceAtLeast(0)
        return RepoResult.Success(
            OtpChallengeState(
                challengeId = UUID.randomUUID().toString(),
                phoneE164 = e164,
                displayPhone = displayPhone,
                cooldownSeconds = TelefamCore.RESEND_COOLDOWN_SECONDS,
                remainingResends = remaining,
                windowStartSec = windowStart
            )
        )
    }

    suspend fun verifyOtp(challenge: OtpChallengeState, code: String): RepoResult<AuthOutcome> {
        val clean = code.filter(Char::isDigit)
        if (clean.length != 6) {
            return RepoResult.Failure("Enter all 6 verification digits.", newRef())
        }
        api?.let { service ->
            return runCatching {
                val res = service.verifyOtp(OtpVerifyDto(challenge.challengeId, clean, deviceHash))
                if (res.isSuccessful && res.body() != null) {
                    val t = res.body()!!
                    val exp = (System.currentTimeMillis() / 1000L) + t.expiresInSeconds
                    sessionStore.saveTokens(t.accessToken, t.refreshToken, exp, challenge.phoneE164, t.profileCompleted)
                    RepoResult.Success(AuthOutcome(t.isNewUser, t.profileCompleted, t.suggestedUsername))
                } else {
                    RepoResult.Failure("Invalid or expired verification code.", newRef())
                }
            }.getOrElse {
                RepoResult.Failure("Unable to verify right now. Please retry.", newRef())
            }
        }

        val existing = sessionStore.readSession()
        val alreadyCompleted = existing?.profileCompleted == true && existing.userId == challenge.phoneE164
        val now = System.currentTimeMillis() / 1000L
        sessionStore.saveTokens(
            accessToken = generateNonce() + generateNonce(),
            refreshToken = generateNonce() + generateNonce(),
            expiresAtEpochSec = now + 900,
            userId = challenge.phoneE164,
            profileCompleted = alreadyCompleted
        )
        return RepoResult.Success(AuthOutcome(isNewUser = !alreadyCompleted, profileCompleted = alreadyCompleted))
    }

    suspend fun verifyGoogleToken(idToken: String, email: String?): RepoResult<AuthOutcome> {
        val suggested = email?.let { TelefamCore.extractUsernameFromEmail(it) }?.takeIf { it.isNotBlank() }
        api?.let { service ->
            return runCatching {
                val res = service.verifyGoogle(OAuthVerifyDto(idToken, "android", deviceHash))
                if (res.isSuccessful && res.body() != null) {
                    val t = res.body()!!
                    val exp = (System.currentTimeMillis() / 1000L) + t.expiresInSeconds
                    sessionStore.saveTokens(t.accessToken, t.refreshToken, exp, email ?: "google_user", t.profileCompleted)
                    RepoResult.Success(AuthOutcome(t.isNewUser, t.profileCompleted, t.suggestedUsername ?: suggested))
                } else {
                    RepoResult.Failure("Google sign-in could not be completed.", newRef())
                }
            }.getOrElse {
                RepoResult.Failure("Unable to reach server. Please retry.", newRef())
            }
        }
        val uid = email ?: "google_${TelefamCore.sha256Hex(idToken).take(12)}"
        val now = System.currentTimeMillis() / 1000L
        sessionStore.saveTokens(
            accessToken = generateNonce() + generateNonce(),
            refreshToken = generateNonce() + generateNonce(),
            expiresAtEpochSec = now + 900,
            userId = uid,
            profileCompleted = false
        )
        return RepoResult.Success(AuthOutcome(isNewUser = true, profileCompleted = false, suggestedUsername = suggested))
    }

    /**
     * Thread-safe single-use refresh token rotation.
     * - Defers cleanly when offline so cached users remain signed in.
     * - Only returns REVOKED when the refresh token is truly expired or rejected by the server (401/403).
     */
    suspend fun refreshAccessTokenIfNeeded(force: Boolean = false, isOnline: Boolean = true): RefreshResult =
        refreshMutex.withLock {
            val session = sessionStore.readSession() ?: return@withLock RefreshResult.REVOKED
            val now = System.currentTimeMillis() / 1000L

            if (now > session.refreshExpiresAtEpochSec) {
                return@withLock RefreshResult.REVOKED
            }
            if (!force && session.expiresAtEpochSec - now > 180L) {
                return@withLock RefreshResult.VALID
            }
            if (!isOnline) {
                return@withLock RefreshResult.DEFERRED_OFFLINE
            }

            refreshApi?.let { service ->
                return@withLock runCatching {
                    val res = service.refreshToken(RefreshTokenDto(session.refreshToken, deviceHash))
                    when {
                        res.isSuccessful && res.body() != null -> {
                            val t = res.body()!!
                            sessionStore.saveTokens(
                                accessToken = t.accessToken,
                                refreshToken = t.refreshToken,
                                expiresAtEpochSec = now + t.expiresInSeconds,
                                userId = session.userId,
                                profileCompleted = t.profileCompleted,
                                familyId = session.familyId.ifBlank { UUID.randomUUID().toString() },
                                lastRotatedEpochSec = now
                            )
                            RefreshResult.ROTATED
                        }
                        res.code() == 401 || res.code() == 403 -> RefreshResult.REVOKED
                        else -> RefreshResult.DEFERRED_OFFLINE
                    }
                }.getOrDefault(RefreshResult.DEFERRED_OFFLINE)
            }

            // Local engine rotation keeps same token family while rotating both tokens atomically
            val nextAccess = generateNonce() + generateNonce()
            val nextRefresh = generateNonce() + generateNonce()
            sessionStore.saveTokens(
                accessToken = nextAccess,
                refreshToken = nextRefresh,
                expiresAtEpochSec = now + 900L,
                userId = session.userId,
                profileCompleted = session.profileCompleted,
                refreshExpiresAtEpochSec = now + 2_592_000L,
                familyId = session.familyId.ifBlank { UUID.randomUUID().toString() },
                lastRotatedEpochSec = now
            )
            RefreshResult.ROTATED
        }

    suspend fun checkUsernameAvailability(raw: String): Pair<Boolean, Boolean> {
        val clean = TelefamCore.sanitizeUsername(raw)
        if (!TelefamCore.isValidUsername(clean)) return false to false
        api?.let { service ->
            val remote = runCatching { service.checkUsername(clean) }.getOrNull()
            if (remote?.isSuccessful == true && remote.body() != null) {
                val b = remote.body()!!
                return b.valid to b.available
            }
        }
        return true to (clean !in reservedUsernames)
    }

    suspend fun uploadAvatarBytes(filePath: String, bytes: ByteArray): RepoResult<String> {
        api?.let { service ->
            val session = sessionStore.readSession()
                ?: return RepoResult.Failure("Please sign in again.", newRef())
            return runCatching {
                val body = bytes.toRequestBody("image/jpeg".toMediaType())
                val part = MultipartBody.Part.createFormData("avatar", File(filePath).name, body)
                val res = service.uploadAvatar("Bearer ${session.accessToken}", part)
                if (res.isSuccessful && res.body() != null) {
                    RepoResult.Success(res.body()!!.mediaId)
                } else {
                    RepoResult.Failure("Photo could not be uploaded.", newRef())
                }
            }.getOrElse {
                RepoResult.Failure("Upload failed. Check your connection.", newRef())
            }
        }
        return RepoResult.Success("local_${TelefamCore.sha256Hex(bytes).take(16)}")
    }

    suspend fun saveProfile(profile: UserProfile): RepoResult<UserProfile> {
        val clean = profile.copy(
            fullName = TelefamCore.sanitizePlainText(profile.fullName, 60),
            username = TelefamCore.sanitizeUsername(profile.username),
            location = TelefamCore.sanitizePlainText(profile.location, 80),
            bio = TelefamCore.sanitizePlainText(profile.bio, 160, allowNewlines = true)
        )
        api?.let { service ->
            val session = sessionStore.readSession()
                ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())
            return runCatching {
                val res = service.saveProfile(
                    "Bearer ${session.accessToken}",
                    ProfileDto(
                        clean.fullName, clean.username, clean.gender, clean.dateOfBirth,
                        clean.location, clean.bio, clean.avatarPresetId, clean.avatarAssetId
                    )
                )
                if (res.isSuccessful) {
                    sessionStore.saveProfileSnapshot(profileAdapter.toJson(clean), true)
                    RepoResult.Success(clean)
                } else {
                    RepoResult.Failure("Unable to save profile right now.", newRef())
                }
            }.getOrElse {
                RepoResult.Failure("Unable to save profile. Check connection.", newRef())
            }
        }
        sessionStore.saveProfileSnapshot(profileAdapter.toJson(clean), true)
        return RepoResult.Success(clean)
    }

    suspend fun loadSavedProfile(): Pair<Boolean, UserProfile?> {
        val session = sessionStore.readSession() ?: return false to null
        val profile = session.profileJson?.let { runCatching { profileAdapter.fromJson(it) }.getOrNull() }
        return session.profileCompleted to profile
    }

    /**
     * Device-side 3-tier rate limiter persisted in encrypted DataStore (survives app restarts):
     * 10 req/min, 200 req/hr, 500 req/day. Backend independently enforces the same limits.
     */
    private suspend fun checkAndRecordContactsQuota(nowSec: Long): RepoResult.Failure? =
        contactsQuotaMutex.withLock {
            val existing = sessionStore.readContactsHitTimestamps()
                .filter { nowSec - it < TelefamCore.CONTACTS_DIRECTORY_TTL_SEC }
            val perMin = existing.count { nowSec - it < 60L }
            val perHour = existing.count { nowSec - it < TelefamCore.CONTACTS_SUGGESTION_TTL_SEC }
            val perDay = existing.size
            val decision = TelefamCore.evaluateContactsQuota(perMin, perHour, perDay)
            if (!decision.allowed) {
                return@withLock RepoResult.Failure(
                    maskedMessage = "Try again later, limit reached",
                    referenceCode = newRef(),
                    retryAfterSeconds = decision.retryAfterSeconds
                )
            }
            val updated = (existing + nowSec).takeLast(TelefamCore.CONTACTS_MAX_PER_DAY)
            sessionStore.saveContactsHitTimestamps(updated)
            null
        }

    suspend fun loadCachedContacts(): ContactsPage {
        val meta = sessionStore.readContactsCache()
        val now = System.currentTimeMillis() / 1000L
        val items = meta.json?.let {
            runCatching { contactsListAdapter.fromJson(it) }.getOrNull()
        }.orEmpty()
        return ContactsPage(
            items = items,
            nextCursor = null,
            fromCache = true,
            suggestionRefreshDue = TelefamCore.needsContactsSuggestionRefresh(meta.lastSuggestSyncSec, now),
            directoryRefreshDue = TelefamCore.needsContactsDirectoryRefresh(meta.lastDirSyncSec, now),
            lastDirSyncSec = meta.lastDirSyncSec,
            lastSuggestSyncSec = meta.lastSuggestSyncSec
        )
    }

    suspend fun saveContactsCacheItems(items: List<ContactUser>, updateDirectoryTs: Boolean, updateSuggestTs: Boolean) {
        val meta = sessionStore.readContactsCache()
        val now = System.currentTimeMillis() / 1000L
        val dirTs = if (updateDirectoryTs) now else meta.lastDirSyncSec
        val suggestTs = if (updateSuggestTs) now else meta.lastSuggestSyncSec
        val json = runCatching { contactsListAdapter.toJson(items) }.getOrDefault("[]")
        sessionStore.saveContactsCache(json, dirTs, suggestTs)
    }

    suspend fun fetchContacts(
        tab: String,
        query: String,
        sort: String,
        cursor: String?,
        isOnline: Boolean,
        forceRefresh: Boolean
    ): RepoResult<ContactsPage> {
        val now = System.currentTimeMillis() / 1000L
        val cachedMeta = sessionStore.readContactsCache()
        val cachedItems = cachedMeta.json?.let {
            runCatching { contactsListAdapter.fromJson(it) }.getOrNull()
        }.orEmpty()
        val suggestDue = TelefamCore.needsContactsSuggestionRefresh(cachedMeta.lastSuggestSyncSec, now)
        val dirDue = TelefamCore.needsContactsDirectoryRefresh(cachedMeta.lastDirSyncSec, now)

        val cleanQuery = TelefamCore.sanitizePlainText(query, 64)
        val isFirstUnfiltered = cursor.isNullOrBlank() && cleanQuery.isEmpty()

        // Serve encrypted local cache immediately when offline
        if (!isOnline) {
            return RepoResult.Success(
                ContactsPage(
                    items = cachedItems,
                    nextCursor = null,
                    fromCache = true,
                    suggestionRefreshDue = suggestDue,
                    directoryRefreshDue = dirDue,
                    lastDirSyncSec = cachedMeta.lastDirSyncSec,
                    lastSuggestSyncSec = cachedMeta.lastSuggestSyncSec
                )
            )
        }

        // Skip network call if initial unfiltered view is still fresh (hourly suggestions / daily directory)
        if (!forceRefresh && isFirstUnfiltered && cachedItems.isNotEmpty() && !suggestDue && !dirDue) {
            return RepoResult.Success(
                ContactsPage(
                    items = cachedItems,
                    nextCursor = null,
                    fromCache = true,
                    suggestionRefreshDue = false,
                    directoryRefreshDue = false,
                    lastDirSyncSec = cachedMeta.lastDirSyncSec,
                    lastSuggestSyncSec = cachedMeta.lastSuggestSyncSec
                )
            )
        }

        // Respect device-side 10/min, 200/hr, 500/day rate limit before calling backend
        checkAndRecordContactsQuota(now)?.let { return it }

        val service = api ?: return RepoResult.Success(
            // Real API mode without fake users when TELEFAM_API_BASE_URL is not configured
            ContactsPage(
                items = cachedItems,
                nextCursor = null,
                fromCache = cachedItems.isNotEmpty(),
                suggestionRefreshDue = false,
                directoryRefreshDue = false,
                lastDirSyncSec = cachedMeta.lastDirSyncSec,
                lastSuggestSyncSec = cachedMeta.lastSuggestSyncSec
            )
        )

        val session = sessionStore.readSession()
            ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())
        val signals = TelefamCore.extractRegionSignals(context)

        return runCatching {
            val res = service.getContacts(
                bearer = "Bearer ${session.accessToken}",
                deviceSignal = deviceHash,
                countryIso = signals.countryIso,
                localeTag = signals.localeTag,
                tzOffsetMin = signals.tzOffsetMin,
                tab = tab,
                query = cleanQuery,
                sort = sort,
                cursor = cursor,
                limit = 20
            )
            when {
                res.isSuccessful && res.body() != null -> {
                    val body = res.body()!!
                    val mapped = body.items.map { dto ->
                        ContactUser(
                            id = dto.id,
                            fullName = TelefamCore.sanitizePlainText(dto.fullName, 60).ifBlank { "Telefam User" },
                            username = TelefamCore.sanitizeUsername(dto.username),
                            avatarPresetId = dto.avatarPresetId,
                            avatarAssetId = dto.avatarAssetId,
                            location = TelefamCore.sanitizePlainText(dto.location, 80),
                            relationship = RelationshipState.fromWire(dto.relationship),
                            nearbyScore = dto.nearbyScore,
                            createdAtEpochSec = dto.createdAtEpochSec
                        )
                    }
                    val serverNow = if (body.serverEpochSec > 0L) body.serverEpochSec else now
                    val updatedDirTs = if (isFirstUnfiltered && (dirDue || forceRefresh || tab == "all")) serverNow else cachedMeta.lastDirSyncSec
                    val updatedSuggestTs = if (isFirstUnfiltered) serverNow else cachedMeta.lastSuggestSyncSec
                    if (isFirstUnfiltered && tab == "all") {
                        val json = runCatching { contactsListAdapter.toJson(mapped) }.getOrDefault("[]")
                        sessionStore.saveContactsCache(json, updatedDirTs, updatedSuggestTs)
                    }
                    RepoResult.Success(
                        ContactsPage(
                            items = mapped,
                            nextCursor = body.nextCursor,
                            fromCache = false,
                            suggestionRefreshDue = false,
                            directoryRefreshDue = false,
                            lastDirSyncSec = updatedDirTs,
                            lastSuggestSyncSec = updatedSuggestTs
                        )
                    )
                }
                res.code() == 429 -> RepoResult.Failure("Try again later, limit reached", newRef(), 60L)
                res.code() == 401 -> RepoResult.Failure("Session expired. Please sign in again.", newRef())
                else -> RepoResult.Failure("Unable to load contacts right now.", newRef())
            }
        }.getOrElse {
            RepoResult.Failure("Connect internet", newRef())
        }
    }

    suspend fun setFollowState(targetUserId: String, follow: Boolean, isOnline: Boolean): RepoResult<RelationshipState?> {
        val cleanId = targetUserId.trim()
        if (cleanId.isEmpty() || cleanId.length > 64) {
            return RepoResult.Failure("Invalid user reference.", newRef())
        }
        if (!isOnline) {
            return RepoResult.Failure("Connect internet", newRef())
        }
        val now = System.currentTimeMillis() / 1000L
        checkAndRecordContactsQuota(now)?.let { return it }

        val service = api ?: return RepoResult.Success(null)
        val session = sessionStore.readSession()
            ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())

        return runCatching {
            val res = if (follow) {
                service.followUser("Bearer ${session.accessToken}", deviceHash, cleanId)
            } else {
                service.unfollowUser("Bearer ${session.accessToken}", deviceHash, cleanId)
            }
            when {
                res.isSuccessful && res.body() != null ->
                    RepoResult.Success(RelationshipState.fromWire(res.body()!!.relationship))
                res.code() == 429 -> RepoResult.Failure("Try again later, limit reached", newRef(), 60L)
                else -> RepoResult.Failure("Unable to update relationship.", newRef())
            }
        }.getOrElse {
            RepoResult.Failure("Connect internet", newRef())
        }
    }

    suspend fun fetchOwnerProfile(isOnline: Boolean): RepoResult<UserProfile> {
        val (completed, cached) = loadSavedProfile()
        val service = api
        if (!isOnline || service == null) {
            return RepoResult.Success(cached ?: UserProfile())
        }
        val session = sessionStore.readSession()
            ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())
        return runCatching {
            val res = service.getMyProfile("Bearer ${session.accessToken}")
            when {
                res.isSuccessful && res.body() != null -> {
                    val b = res.body()!!
                    val existingByMedia = (cached?.backgroundPhotos.orEmpty()).associateBy { it.mediaAssetId }
                    val mergedBgs = b.backgrounds.sortedBy { it.slotIndex }.take(TelefamCore.MAX_BACKGROUND_PHOTOS).map { dto ->
                        val local = existingByMedia[dto.mediaId]?.localPath
                        ProfileBannerItem(
                            id = dto.mediaId,
                            localPath = local,
                            mediaAssetId = dto.mediaId,
                            sha256 = dto.sha256,
                            slotIndex = dto.slotIndex
                        )
                    }
                    val updated = (cached ?: UserProfile()).copy(
                        fullName = TelefamCore.sanitizePlainText(b.fullName, 60).ifBlank { cached?.fullName.orEmpty() },
                        username = TelefamCore.sanitizeUsername(b.username).ifBlank { cached?.username.orEmpty() },
                        gender = b.gender.ifBlank { cached?.gender.orEmpty() },
                        dateOfBirth = b.dateOfBirth.ifBlank { cached?.dateOfBirth.orEmpty() },
                        location = TelefamCore.sanitizePlainText(b.location, 80),
                        bio = TelefamCore.sanitizePlainText(b.bio, 160, allowNewlines = true),
                        avatarPresetId = b.avatarPresetId ?: cached?.avatarPresetId,
                        avatarAssetId = b.avatarAssetId ?: cached?.avatarAssetId,
                        followersCount = b.followersCount.coerceAtLeast(0),
                        followingCount = b.followingCount.coerceAtLeast(0),
                        backgroundPhotos = mergedBgs
                    )
                    sessionStore.saveProfileSnapshot(profileAdapter.toJson(updated), completed || true)
                    RepoResult.Success(updated)
                }
                res.code() == 401 -> RepoResult.Failure("Session expired. Please sign in again.", newRef())
                else -> RepoResult.Failure("Unable to refresh profile right now.", newRef())
            }
        }.getOrElse {
            RepoResult.Failure("Connect internet", newRef())
        }
    }

    suspend fun uploadBackgroundPhoto(
        localPath: String,
        bytes: ByteArray,
        sha256: String,
        currentCount: Int,
        isOnline: Boolean
    ): RepoResult<ProfileBannerItem> {
        if (currentCount >= TelefamCore.MAX_BACKGROUND_PHOTOS) {
            return RepoResult.Failure("Maximum 5 background photos allowed.", newRef())
        }
        api?.let { service ->
            if (!isOnline) {
                return RepoResult.Failure("Connect internet", newRef())
            }
            val session = sessionStore.readSession()
                ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())
            return runCatching {
                val body = bytes.toRequestBody("image/jpeg".toMediaType())
                val part = MultipartBody.Part.createFormData("background", File(localPath).name, body)
                val res = service.uploadBackground("Bearer ${session.accessToken}", part)
                if (res.isSuccessful && res.body() != null) {
                    val b = res.body()!!
                    RepoResult.Success(
                        ProfileBannerItem(
                            id = b.mediaId,
                            localPath = localPath,
                            mediaAssetId = b.mediaId,
                            sha256 = b.sha256,
                            slotIndex = b.slotIndex
                        )
                    )
                } else {
                    RepoResult.Failure("Background image could not be processed.", newRef())
                }
            }.getOrElse {
                RepoResult.Failure("Upload failed. Check your connection.", newRef())
            }
        }
        val id = "local_bg_${sha256.take(16)}_${System.currentTimeMillis()}"
        return RepoResult.Success(
            ProfileBannerItem(
                id = id,
                localPath = localPath,
                mediaAssetId = null,
                sha256 = sha256,
                slotIndex = currentCount
            )
        )
    }

    suspend fun deleteBackgroundPhoto(item: ProfileBannerItem, isOnline: Boolean): RepoResult<Unit> {
        val assetId = item.mediaAssetId
        val service = api
        if (service != null && !assetId.isNullOrBlank()) {
            if (!isOnline) return RepoResult.Failure("Connect internet", newRef())
            val session = sessionStore.readSession()
                ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())
            val ok = runCatching {
                service.deleteBackground("Bearer ${session.accessToken}", assetId).isSuccessful
            }.getOrDefault(false)
            if (!ok) return RepoResult.Failure("Could not remove background photo.", newRef())
        }
        item.localPath?.let { path -> runCatching { File(path).delete() } }
        return RepoResult.Success(Unit)
    }

    suspend fun persistProfileSnapshot(profile: UserProfile) {
        val (completed, _) = loadSavedProfile()
        sessionStore.saveProfileSnapshot(profileAdapter.toJson(profile), completed || true)
    }

    suspend fun loadCachedPublicProfiles(): List<PublicUserProfile> {
        val raw = sessionStore.readPublicProfilesCache() ?: return emptyList()
        return runCatching { publicProfilesListAdapter.fromJson(raw).orEmpty() }.getOrDefault(emptyList())
    }

    suspend fun getCachedPublicProfile(username: String): PublicUserProfile? {
        val clean = username.trim().lowercase()
        return loadCachedPublicProfiles().firstOrNull { it.username.equals(clean, ignoreCase = true) }
    }

    suspend fun cachePublicProfile(profile: PublicUserProfile) {
        val now = System.currentTimeMillis() / 1000L
        val stamped = profile.copy(
            username = profile.username.trim().lowercase(),
            cachedAtEpochSec = now
        )
        val merged = TelefamCore.mergeLruByKey(
            existing = loadCachedPublicProfiles(),
            incoming = stamped,
            maxItems = TelefamCore.MAX_CACHED_PUBLIC_PROFILES
        ) { it.username }
        sessionStore.savePublicProfilesCache(publicProfilesListAdapter.toJson(merged))
    }

    suspend fun syncContactsRelationshipCache(targetId: String, nextRel: RelationshipState) {
        val meta = sessionStore.readContactsCache()
        val existing = meta.json?.let { runCatching { contactsListAdapter.fromJson(it) }.getOrNull() } ?: return
        val updated = existing.map { if (it.id == targetId) it.copy(relationship = nextRel) else it }
        sessionStore.saveContactsCache(contactsListAdapter.toJson(updated), meta.lastDirSyncSec, meta.lastSuggestSyncSec)
    }

    suspend fun fetchPublicProfile(
        username: String,
        fallbackContact: ContactUser? = null,
        isOnline: Boolean
    ): RepoResult<PublicUserProfile> {
        val clean = username.trim().lowercase()
        if (!TelefamCore.isValidUsername(clean)) {
            return RepoResult.Failure("Invalid profile link.", newRef())
        }
        val cached = getCachedPublicProfile(clean)
        val service = api
        if (!isOnline || service == null) {
            return when {
                cached != null -> RepoResult.Success(cached)
                fallbackContact != null -> {
                    val snapshot = PublicUserProfile(
                        id = fallbackContact.id,
                        fullName = fallbackContact.fullName,
                        username = fallbackContact.username.lowercase(),
                        location = fallbackContact.location,
                        avatarPresetId = fallbackContact.avatarPresetId,
                        avatarAssetId = fallbackContact.avatarAssetId,
                        subscribersCount = 0,
                        relationship = fallbackContact.relationship,
                        cachedAtEpochSec = System.currentTimeMillis() / 1000L
                    )
                    cachePublicProfile(snapshot)
                    RepoResult.Success(snapshot)
                }
                else -> RepoResult.Failure(
                    if (!isOnline) "Connect internet" else "Profile unavailable right now.",
                    newRef()
                )
            }
        }
        val session = sessionStore.readSession()
        val bearer = session?.let { "Bearer ${it.accessToken}" }
        return runCatching {
            val res = service.getPublicProfile(bearer = bearer, username = clean)
            if (res.isSuccessful && res.body() != null) {
                val b = res.body()!!
                val loaded = PublicUserProfile(
                    id = b.id.ifBlank { fallbackContact?.id.orEmpty() },
                    fullName = TelefamCore.sanitizePlainText(b.fullName, 60),
                    username = b.username.trim().lowercase(),
                    bio = TelefamCore.sanitizePlainText(b.bio, 160, allowNewlines = true),
                    location = TelefamCore.sanitizePlainText(b.location, 80),
                    avatarPresetId = b.avatarPresetId,
                    avatarAssetId = b.avatarAssetId,
                    followersCount = b.followersCount.coerceAtLeast(0),
                    followingCount = b.followingCount.coerceAtLeast(0),
                    subscribersCount = b.subscribersCount.coerceAtLeast(0),
                    relationship = RelationshipState.fromWire(b.relationship),
                    isBlockedByMe = b.isBlockedByMe,
                    isBlockingMe = b.isBlockingMe,
                    backgroundPhotos = b.backgrounds.sortedBy { it.slotIndex }.take(TelefamCore.MAX_BACKGROUND_PHOTOS).map {
                        ProfileBannerItem(id = it.mediaId, mediaAssetId = it.mediaId, sha256 = it.sha256, slotIndex = it.slotIndex)
                    },
                    cachedAtEpochSec = System.currentTimeMillis() / 1000L
                )
                cachePublicProfile(loaded)
                if (loaded.id.isNotBlank()) syncContactsRelationshipCache(loaded.id, loaded.relationship)
                RepoResult.Success(loaded)
            } else if (cached != null) {
                RepoResult.Success(cached)
            } else {
                RepoResult.Failure("Profile unavailable right now.", newRef())
            }
        }.getOrElse {
            when {
                cached != null -> RepoResult.Success(cached)
                else -> RepoResult.Failure("Connect internet", newRef())
            }
        }
    }

    suspend fun searchProfileSuggestions(
        query: String,
        excludeUserId: String?,
        localContacts: List<ContactUser>,
        isOnline: Boolean
    ): List<UserSuggestion> {
        val cleanQuery = TelefamCore.sanitizePlainText(query, 40)
        val service = api
        if (isOnline && service != null) {
            val session = sessionStore.readSession()
            if (session != null) {
                val remote = runCatching {
                    val res = service.searchProfiles(
                        bearer = "Bearer ${session.accessToken}",
                        deviceSignal = deviceHash,
                        query = cleanQuery,
                        excludeId = excludeUserId
                    )
                    if (res.isSuccessful) {
                        res.body().orEmpty().map {
                            UserSuggestion(it.id, it.fullName, it.username, it.avatarPresetId)
                        }
                    } else null
                }.getOrNull()
                if (remote != null) return remote.filterNot { it.id == excludeUserId }
            }
        }
        // Fallback to cached Contacts & cached Public Profiles (safe offline/preview mode)
        val cachedProfiles = loadCachedPublicProfiles().map {
            UserSuggestion(it.id, it.fullName, it.username, it.avatarPresetId)
        }
        val fromContacts = localContacts.map {
            UserSuggestion(it.id, it.fullName, it.username, it.avatarPresetId)
        }
        return (fromContacts + cachedProfiles)
            .distinctBy { it.username.lowercase() }
            .filter { it.id != excludeUserId }
            .filter { TelefamCore.matchesUserSearch(it.fullName, it.username, cleanQuery) }
            .take(20)
    }

    suspend fun blockUser(targetProfile: PublicUserProfile, isOnline: Boolean): RepoResult<PublicUserProfile> {
        val service = api
        if (service != null) {
            if (!isOnline) return RepoResult.Failure("Connect internet", newRef())
            val session = sessionStore.readSession()
                ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())
            val ok = runCatching {
                service.blockUser("Bearer ${session.accessToken}", targetProfile.id).isSuccessful
            }.getOrDefault(false)
            if (!ok) return RepoResult.Failure("Unable to block user right now.", newRef())
        }
        val deltaFollower = if (targetProfile.relationship == RelationshipState.FOLLOWING || targetProfile.relationship == RelationshipState.FRIENDS) -1 else 0
        val updated = targetProfile.copy(
            isBlockedByMe = true,
            relationship = RelationshipState.NONE,
            followersCount = (targetProfile.followersCount + deltaFollower).coerceAtLeast(0)
        )
        cachePublicProfile(updated)
        if (updated.id.isNotBlank()) syncContactsRelationshipCache(updated.id, RelationshipState.NONE)
        return RepoResult.Success(updated)
    }

    suspend fun unblockUser(targetProfile: PublicUserProfile, isOnline: Boolean): RepoResult<PublicUserProfile> {
        val service = api
        var nextRel = RelationshipState.NONE
        if (service != null) {
            if (!isOnline) return RepoResult.Failure("Connect internet", newRef())
            val session = sessionStore.readSession()
                ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())
            val res = runCatching {
                service.unblockUser("Bearer ${session.accessToken}", targetProfile.id)
            }.getOrNull()
            if (res == null || !res.isSuccessful) {
                return RepoResult.Failure("Unable to unblock user right now.", newRef())
            }
            nextRel = RelationshipState.fromWire(res.body()?.relationship)
        }
        val updated = targetProfile.copy(
            isBlockedByMe = false,
            relationship = nextRel
        )
        cachePublicProfile(updated)
        if (updated.id.isNotBlank()) syncContactsRelationshipCache(updated.id, nextRel)
        return RepoResult.Success(updated)
    }

    suspend fun submitReport(
        targetUserId: String,
        reason: ReportReason,
        impersonatedUsername: String?,
        note: String,
        isOnline: Boolean
    ): RepoResult<String> {
        val impersonatedClean = impersonatedUsername?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (reason == ReportReason.IMPERSONATION && (impersonatedClean == null || !TelefamCore.isValidUsername(impersonatedClean))) {
            return RepoResult.Failure("Select a valid username being impersonated.", newRef())
        }
        val cleanNote = TelefamCore.sanitizePlainText(note, TelefamCore.REPORT_NOTE_MAX_LEN, allowNewlines = true).ifBlank { null }
        val service = api
        if (service == null) {
            return RepoResult.Failure("Reporting requires a live server connection.", newRef())
        }
        if (!isOnline) return RepoResult.Failure("Connect internet", newRef())
        val session = sessionStore.readSession()
            ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())
        return runCatching {
            val res = service.submitReport(
                bearer = "Bearer ${session.accessToken}",
                req = ReportCreateDto(
                    targetUserId = targetUserId,
                    reason = reason.wire,
                    impersonatedUsername = if (reason == ReportReason.IMPERSONATION) impersonatedClean else null,
                    note = cleanNote
                )
            )
            when {
                res.isSuccessful && res.body() != null -> RepoResult.Success(res.body()!!.reference)
                res.code() == 429 -> RepoResult.Failure("Try again later, limit reached", newRef(), 3600L)
                else -> RepoResult.Failure("Unable to submit report right now.", newRef())
            }
        }.getOrElse {
            RepoResult.Failure("Connect internet", newRef())
        }
    }

    suspend fun lookupPublicProfile(username: String, isOnline: Boolean): RepoResult<UserProfile> {
        return when (val res = fetchPublicProfile(username, null, isOnline)) {
            is RepoResult.Success -> {
                val p = res.data
                RepoResult.Success(
                    UserProfile(
                        fullName = p.fullName,
                        username = p.username,
                        location = p.location,
                        bio = p.bio,
                        avatarPresetId = p.avatarPresetId,
                        avatarAssetId = p.avatarAssetId,
                        followersCount = p.followersCount,
                        followingCount = p.followingCount,
                        backgroundPhotos = p.backgroundPhotos
                    )
                )
            }
            is RepoResult.Failure -> res
        }
    }

    suspend fun loadCachedChatPreferences(): ChatPreferences {
        val raw = sessionStore.readChatPreferences() ?: return ChatPreferences()
        val parsed = runCatching { chatPrefsAdapter.fromJson(raw) }.getOrNull() ?: return ChatPreferences()
        return ChatPreferences(
            onlineIndicator = TelefamCore.parseIndicatorVisibility(parsed.onlineIndicator).wire,
            typingIndicator = TelefamCore.parseIndicatorVisibility(parsed.typingIndicator).wire,
            readReceipts = TelefamCore.parseIndicatorVisibility(parsed.readReceipts).wire,
            lastSeen = TelefamCore.parseIndicatorVisibility(parsed.lastSeen).wire,
            whoCanMessage = TelefamCore.parseMessageAudience(parsed.whoCanMessage).wire,
            chatThemeId = TelefamCore.parseChatThemeId(parsed.chatThemeId).wire,
            updatedAtEpochSec = parsed.updatedAtEpochSec
        )
    }

    suspend fun fetchChatPreferences(isOnline: Boolean): RepoResult<ChatPreferences> {
        val cached = loadCachedChatPreferences()
        val service = api
        if (!isOnline || service == null) {
            return RepoResult.Success(cached)
        }
        val session = sessionStore.readSession()
            ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())
        return runCatching {
            val res = service.getChatPreferences("Bearer ${session.accessToken}")
            if (res.isSuccessful && res.body() != null) {
                val b = res.body()!!
                val clean = ChatPreferences(
                    onlineIndicator = TelefamCore.parseIndicatorVisibility(b.onlineIndicator).wire,
                    typingIndicator = TelefamCore.parseIndicatorVisibility(b.typingIndicator).wire,
                    readReceipts = TelefamCore.parseIndicatorVisibility(b.readReceipts).wire,
                    lastSeen = TelefamCore.parseIndicatorVisibility(b.lastSeen).wire,
                    whoCanMessage = TelefamCore.parseMessageAudience(b.whoCanMessage).wire,
                    chatThemeId = TelefamCore.parseChatThemeId(b.chatThemeId).wire,
                    updatedAtEpochSec = b.updatedAtEpochSec
                )
                sessionStore.saveChatPreferences(chatPrefsAdapter.toJson(clean))
                RepoResult.Success(clean)
            } else {
                RepoResult.Success(cached)
            }
        }.getOrElse {
            RepoResult.Success(cached)
        }
    }

    suspend fun updateChatPreferences(prefs: ChatPreferences, isOnline: Boolean): RepoResult<ChatPreferences> {
        if (!TelefamCore.isValidIndicatorVisibility(prefs.onlineIndicator) ||
            !TelefamCore.isValidIndicatorVisibility(prefs.typingIndicator) ||
            !TelefamCore.isValidIndicatorVisibility(prefs.readReceipts) ||
            !TelefamCore.isValidIndicatorVisibility(prefs.lastSeen) ||
            !TelefamCore.isValidMessageAudience(prefs.whoCanMessage) ||
            !TelefamCore.isValidChatThemeId(prefs.chatThemeId)
        ) {
            return RepoResult.Failure("Invalid privacy or theme selection.", newRef())
        }
        val now = System.currentTimeMillis() / 1000L
        val stamped = prefs.copy(updatedAtEpochSec = now)
        sessionStore.saveChatPreferences(chatPrefsAdapter.toJson(stamped))
        val service = api ?: return RepoResult.Success(stamped)
        if (!isOnline) {
            return RepoResult.Success(stamped)
        }
        val session = sessionStore.readSession()
            ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())
        return runCatching {
            val res = service.updateChatPreferences(
                bearer = "Bearer ${session.accessToken}",
                req = ChatPreferencesDto(
                    onlineIndicator = stamped.onlineIndicator,
                    typingIndicator = stamped.typingIndicator,
                    readReceipts = stamped.readReceipts,
                    lastSeen = stamped.lastSeen,
                    whoCanMessage = stamped.whoCanMessage,
                    chatThemeId = stamped.chatThemeId,
                    updatedAtEpochSec = stamped.updatedAtEpochSec
                )
            )
            when {
                res.isSuccessful && res.body() != null -> {
                    val b = res.body()!!
                    val authoritative = ChatPreferences(
                        onlineIndicator = TelefamCore.parseIndicatorVisibility(b.onlineIndicator).wire,
                        typingIndicator = TelefamCore.parseIndicatorVisibility(b.typingIndicator).wire,
                        readReceipts = TelefamCore.parseIndicatorVisibility(b.readReceipts).wire,
                        lastSeen = TelefamCore.parseIndicatorVisibility(b.lastSeen).wire,
                        whoCanMessage = TelefamCore.parseMessageAudience(b.whoCanMessage).wire,
                        chatThemeId = TelefamCore.parseChatThemeId(b.chatThemeId).wire,
                        updatedAtEpochSec = b.updatedAtEpochSec
                    )
                    sessionStore.saveChatPreferences(chatPrefsAdapter.toJson(authoritative))
                    RepoResult.Success(authoritative)
                }
                res.code() == 429 -> RepoResult.Failure("Try again later, limit reached", newRef(), 3600L)
                res.code() == 401 -> RepoResult.Failure("Session expired. Please sign in again.", newRef())
                else -> RepoResult.Failure("Unable to save settings right now.", newRef())
            }
        }.getOrElse {
            RepoResult.Failure("Connect internet", newRef())
        }
    }

    suspend fun fetchMessageRequests(isOnline: Boolean): RepoResult<List<MessageRequestItemDto>> {
        val service = api ?: return RepoResult.Success(emptyList())
        if (!isOnline) return RepoResult.Failure("Connect internet", newRef())
        val session = sessionStore.readSession()
            ?: return RepoResult.Failure("Session expired. Please sign in again.", newRef())
        return runCatching {
            val res = service.getMessageRequests("Bearer ${session.accessToken}")
            when {
                res.isSuccessful && res.body() != null -> RepoResult.Success(res.body()!!.items)
                res.code() == 401 -> RepoResult.Failure("Session expired. Please sign in again.", newRef())
                else -> RepoResult.Failure("Unable to load message requests.", newRef())
            }
        }.getOrElse {
            RepoResult.Failure("Connect internet", newRef())
        }
    }

    suspend fun signOut() {
        val session = sessionStore.readSession()
        if (session != null && refreshApi != null) {
            runCatching { refreshApi?.revokeToken(RefreshTokenDto(session.refreshToken, deviceHash)) }
        }
        sessionStore.clearSession()
    }
}
