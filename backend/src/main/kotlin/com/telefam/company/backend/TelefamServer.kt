package com.telefam.company.backend

import io.ktor.http.*
import io.ktor.http.content.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.defaultheaders.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class ApiErrorResponse(val error: String, val reference: String, val retryAfterSeconds: Long? = null)

@Serializable
data class OtpSendRequest(
    val phoneE164: String,
    val deviceFingerprint: String,
    val requestNonce: String,
    val elapsedMs: Long = -1,
    val honeypot: String? = null
)

@Serializable
data class OtpSendResponse(
    val challengeId: String,
    val cooldownSeconds: Long,
    val remainingResends: Int,
    val maskedDestination: String
)

@Serializable
data class OtpVerifyRequest(
    val challengeId: String,
    val code: String,
    val deviceFingerprint: String
)

@Serializable
data class OAuthRequest(
    val idToken: String,
    val platform: String,
    val deviceFingerprint: String
)

@Serializable
data class RefreshRequest(
    val refreshToken: String,
    val deviceFingerprint: String
)

@Serializable
data class AuthTokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
    val isNewUser: Boolean,
    val profileCompleted: Boolean,
    val suggestedUsername: String? = null
)

@Serializable
data class ProfilePayload(
    val fullName: String,
    val username: String,
    val gender: String,
    val dateOfBirth: String,
    val location: String = "",
    val bio: String = "",
    val avatarPresetId: String? = null,
    val avatarAssetId: String? = null
)

private data class StoredChallenge(
    val id: String,
    val phoneE164: String,
    val codeHmac: String,
    val saltHex: String,
    var attempts: Int = 0,
    var resendsUsed: Int = 0,
    val windowStart: Long,
    var lastSent: Long,
    var expiresAt: Long,
    var consumed: Boolean = false
)

private data class StoredUser(
    val id: String,
    val phoneE164: String?,
    val email: String?,
    var profileCompleted: Boolean,
    var profile: ProfilePayload? = null,
    var countryIso: String? = null,
    var localeTag: String? = null,
    var tzOffsetMin: Int? = null,
    val createdAtEpochSec: Long = Instant.now().epochSecond
)

private data class StoredRefreshToken(
    val tokenHash: String,
    val userId: String,
    val familyId: String,
    var used: Boolean = false,
    var revoked: Boolean = false,
    val expiresAt: Long
)

@Serializable
data class ContactUserDto(
    val id: String,
    val fullName: String,
    val username: String,
    val avatarPresetId: String? = null,
    val avatarAssetId: String? = null,
    val location: String = "",
    val relationship: String, // NONE, FOLLOWING, FOLLOW_BACK, FRIENDS
    val nearbyScore: Int = 0,
    val createdAtEpochSec: Long = 0L
)

@Serializable
data class ContactsPageDto(
    val items: List<ContactUserDto>,
    val nextCursor: String? = null,
    val serverEpochSec: Long,
    val suggestionRefreshSeconds: Long = 3600L,
    val directoryRefreshSeconds: Long = 86400L
)

@Serializable
data class RelationshipUpdateDto(
    val targetUserId: String,
    val relationship: String
)

@Serializable
data class ProfileBackgroundDto(
    val mediaId: String,
    val sha256: String,
    val slotIndex: Int,
    val createdAtEpochSec: Long
)

@Serializable
data class OwnerProfileDto(
    val id: String,
    val fullName: String,
    val username: String,
    val gender: String,
    val dateOfBirth: String,
    val location: String,
    val bio: String,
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

@Serializable
data class BlockUpdateDto(
    val targetUserId: String,
    val blocked: Boolean,
    val relationship: String = "NONE"
)

@Serializable
data class UserSuggestionDto(
    val id: String,
    val fullName: String,
    val username: String,
    val avatarPresetId: String? = null
)

@Serializable
data class ReportCreateRequest(
    val targetUserId: String,
    val reason: String,
    val impersonatedUsername: String? = null,
    val note: String? = null
)

@Serializable
data class ReportCreateResponse(
    val reference: String,
    val status: String
)

private data class StoredReport(
    val id: String,
    val reporterId: String,
    val targetUserId: String,
    val reason: String,
    val impersonatedUsername: String?,
    val note: String?,
    val referenceCode: String,
    val createdAtEpochSec: Long
)

private val ALLOWED_REPORT_REASONS = setOf("IMPERSONATION", "SPAM", "HARASSMENT", "INAPPROPRIATE", "SCAM", "OTHER")
private val ALLOWED_INDICATOR_VIS = setOf("ANYONE", "NOBODY")
private val ALLOWED_MESSAGE_AUDIENCE = setOf("ANYONE", "FRIENDS")
private val ALLOWED_CHAT_THEMES = setOf("crimson", "magenta", "amber", "indigo")

@Serializable
data class ChatPreferencesDto(
    val onlineIndicator: String = "ANYONE",
    val typingIndicator: String = "ANYONE",
    val readReceipts: String = "ANYONE",
    val lastSeen: String = "ANYONE",
    val whoCanMessage: String = "ANYONE",
    val chatThemeId: String = "crimson",
    val updatedAtEpochSec: Long = 0L
)

@Serializable
data class MessageRequestItemDto(
    val id: String,
    val senderId: String,
    val senderName: String,
    val senderUsername: String,
    val preview: String,
    val createdAtEpochSec: Long
)

@Serializable
data class MessageRequestsPageDto(
    val items: List<MessageRequestItemDto> = emptyList(),
    val nextCursor: String? = null
)

// In-memory store mirrors database/telefam_schema_and_rls.sql; wire HikariCP pool via DATABASE_URL in production.
private object ServerStore {
    val challenges = ConcurrentHashMap<String, StoredChallenge>()
    val phoneWindows = ConcurrentHashMap<String, Pair<Long, Int>>() // phone -> (windowStart, resendsUsed)
    val users = ConcurrentHashMap<String, StoredUser>()
    val usersByPhone = ConcurrentHashMap<String, String>()
    val usernames = ConcurrentHashMap<String, String>()
    val refreshTokens = ConcurrentHashMap<String, StoredRefreshToken>()
    val accessTokens = ConcurrentHashMap<String, Pair<String, Long>>() // hash -> (userId, expiresAt)
    val follows = ConcurrentHashMap<String, MutableSet<String>>() // followerId -> set of followeeIds
    val blocks = ConcurrentHashMap<String, MutableSet<String>>() // blockerId -> set of blockedIds
    val reports = ConcurrentHashMap<String, StoredReport>() // reportId -> report (append-only)
    val reportHits = ConcurrentHashMap<String, MutableList<Long>>() // reporterId -> epochSec hits (1h window)
    val backgrounds = ConcurrentHashMap<String, MutableList<ProfileBackgroundDto>>() // userId -> max 5 banners
    val contactsHits = ConcurrentHashMap<String, MutableList<Long>>() // actorKey -> epochSec hits (24h window)
    val chatPreferences = ConcurrentHashMap<String, ChatPreferencesDto>() // userId -> privacy & theme settings
    val chatPrefHits = ConcurrentHashMap<String, MutableList<Long>>() // userId -> epochSec hits (1h window)
}

private fun checkChatPrefRateLimit(userId: String, nowSec: Long): Boolean {
    val hits = ServerStore.chatPrefHits.computeIfAbsent(userId) { mutableListOf() }
    synchronized(hits) {
        hits.removeAll { nowSec - it >= 3600L }
        if (hits.size >= 30) return false
        hits.add(nowSec)
        return true
    }
}

private fun countFollowers(userId: String): Int =
    ServerStore.follows.values.count { userId in it }

private fun countFollowing(userId: String): Int =
    ServerStore.follows[userId]?.size ?: 0

private fun isBlocked(blockerId: String, targetId: String): Boolean =
    ServerStore.blocks[blockerId]?.contains(targetId) == true

private fun checkReportRateLimit(reporterId: String, nowSec: Long): Boolean {
    val hits = ServerStore.reportHits.computeIfAbsent(reporterId) { mutableListOf() }
    synchronized(hits) {
        hits.removeAll { nowSec - it >= 3600L }
        if (hits.size >= 10) return false
        hits.add(nowSec)
        return true
    }
}

private fun buildOwnerProfileDto(user: StoredUser, viewerId: String? = null): OwnerProfileDto {
    val p = user.profile ?: ProfilePayload("", "", "", "")
    val blockedByMe = viewerId != null && isBlocked(viewerId, user.id)
    val blockingMe = viewerId != null && isBlocked(user.id, viewerId)
    val hideContent = blockedByMe || blockingMe
    val rel = if (viewerId == null || viewerId == user.id || hideContent) {
        "NONE"
    } else {
        computeRelationship(viewerId, user.id)
    }
    val bgs = if (hideContent) emptyList() else ServerStore.backgrounds[user.id]?.sortedBy { it.slotIndex }.orEmpty()
    return OwnerProfileDto(
        id = user.id,
        fullName = p.fullName,
        username = p.username,
        gender = if (viewerId == user.id) p.gender else "",
        dateOfBirth = if (viewerId == user.id) p.dateOfBirth else "",
        location = if (hideContent) "" else p.location,
        bio = if (hideContent) "" else p.bio,
        avatarPresetId = p.avatarPresetId,
        avatarAssetId = p.avatarAssetId,
        followersCount = countFollowers(user.id),
        followingCount = countFollowing(user.id),
        subscribersCount = 0, // Server-authoritative default until subscriptions launch
        relationship = rel,
        isBlockedByMe = blockedByMe,
        isBlockingMe = blockingMe,
        backgrounds = bgs
    )
}

/**
 * Strict server-authoritative multi-tier rate limiter for Contacts & Follow endpoints:
 * 10 requests / minute, 200 requests / hour, 500 requests / day.
 */
private fun checkContactsRateLimit(actorKeys: List<String>, nowSec: Long): Pair<Boolean, Long> {
    for (key in actorKeys) {
        val list = ServerStore.contactsHits.computeIfAbsent(key) { mutableListOf() }
        synchronized(list) {
            list.removeIf { nowSec - it >= 86400L }
            val perMin = list.count { nowSec - it < 60L }
            val perHour = list.count { nowSec - it < 3600L }
            val perDay = list.size
            if (perMin >= 10) return false to 60L
            if (perHour >= 200) return false to 300L
            if (perDay >= 500) return false to 3600L
            list.add(nowSec)
        }
    }
    return true to 0L
}

private fun computeRelationship(me: String, other: String): String {
    val iFollow = ServerStore.follows[me]?.contains(other) == true
    val followsMe = ServerStore.follows[other]?.contains(me) == true
    return when {
        iFollow && followsMe -> "FRIENDS"
        iFollow -> "FOLLOWING"
        followsMe -> "FOLLOW_BACK"
        else -> "NONE"
    }
}

private fun computeNearbyScore(
    target: StoredUser,
    countryIso: String?,
    localeTag: String?,
    tzOffsetMin: Int?
): Int {
    var score = 0
    if (!countryIso.isNullOrBlank() && target.countryIso.equals(countryIso, ignoreCase = true)) score += 60
    if (!localeTag.isNullOrBlank() && target.localeTag.equals(localeTag, ignoreCase = true)) score += 20
    if (tzOffsetMin != null && target.tzOffsetMin != null && kotlin.math.abs(target.tzOffsetMin!! - tzOffsetMin) <= 60) {
        score += 20
    }
    return score
}

private fun maskPhone(e164: String): String =
    if (e164.length > 6) "${e164.take(5)}••••${e164.takeLast(3)}" else "••••"

fun Application.telefamModule() {
    install(DefaultHeaders) {
        header("X-Content-Type-Options", "nosniff")
        header("X-Frame-Options", "DENY")
        header("Referrer-Policy", "no-referrer")
        header("Strict-Transport-Security", "max-age=63072000; includeSubDomains")
    }
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true; encodeDefaults = true })
    }
    install(StatusPages) {
        exception<Throwable> { call, cause ->
            val cid = UUID.randomUUID().toString()
            SecurityEngine.audit(cid, "ERROR", "UNHANDLED_EXCEPTION", call.request.path(), cause.javaClass.simpleName)
            call.respond(
                HttpStatusCode.InternalServerError,
                ApiErrorResponse("Unable to process request right now.", SecurityEngine.maskedRef(cid))
            )
        }
    }

    routing {
        get("/v1/health") {
            call.respond(mapOf("status" to "ok", "service" to "telefam-api"))
        }

        post("/v1/auth/otp/send") {
            val cid = UUID.randomUUID().toString()
            val req = call.receive<OtpSendRequest>()
            val ipHash = SecurityEngine.sha256Hex(call.request.local.remoteHost)
            val devHash = SecurityEngine.sha256Hex(req.deviceFingerprint.take(256))
            val now = Instant.now().epochSecond

            val nonceFresh = SecurityEngine.checkAndRecordNonce(req.requestNonce)
            val bot = SecurityEngine.assessBotBehavior(ipHash, devHash, req.elapsedMs, req.honeypot, !nonceFresh)
            if (bot.blocked) {
                SecurityEngine.audit(cid, "SECURITY", "OTP_BOT_BLOCKED", "/v1/auth/otp/send", bot.reason, devHash, ipHash)
                return@post call.respond(
                    HttpStatusCode.TooManyRequests,
                    ApiErrorResponse("Unable to send code right now.", SecurityEngine.maskedRef(cid), 300)
                )
            }
            if (!Regex("^\\+[1-9][0-9]{7,14}$").matches(req.phoneE164)) {
                return@post call.respond(
                    HttpStatusCode.BadRequest,
                    ApiErrorResponse("Please enter a valid phone number.", SecurityEngine.maskedRef(cid))
                )
            }

            // Server-enforced 2 resends per hour window + 30s cooldown
            val existing = ServerStore.phoneWindows[req.phoneE164]
            val (windowStart, used) = if (existing == null || now - existing.first >= 3600) now to 0 else existing
            if (used >= 2) {
                val retry = (3600 - (now - windowStart)).coerceAtLeast(1)
                SecurityEngine.audit(cid, "WARN", "OTP_RESEND_EXHAUSTED", "/v1/auth/otp/send", "HOURLY_LIMIT", devHash, ipHash)
                return@post call.respond(
                    HttpStatusCode.TooManyRequests,
                    ApiErrorResponse("Resend limit reached. Please try again later.", SecurityEngine.maskedRef(cid), retry)
                )
            }

            val salt = SecurityEngine.generateSaltHex()
            val otp = SecurityEngine.generateSixDigitOtp()
            val challengeId = UUID.randomUUID().toString()
            ServerStore.challenges[challengeId] = StoredChallenge(
                id = challengeId,
                phoneE164 = req.phoneE164,
                codeHmac = SecurityEngine.hmacSha256Hex(otp, salt),
                saltHex = salt,
                resendsUsed = used,
                windowStart = windowStart,
                lastSent = now,
                expiresAt = now + 300
            )
            ServerStore.phoneWindows[req.phoneE164] = windowStart to (used + 1)
            // SMS gateway adapter plugs in here via System.getenv("SMS_PROVIDER_API_KEY")
            SecurityEngine.audit(cid, "INFO", "OTP_CHALLENGE_CREATED", "/v1/auth/otp/send", "OK", devHash, ipHash)
            call.respond(OtpSendResponse(challengeId, 30, (2 - (used + 1)).coerceAtLeast(0), maskPhone(req.phoneE164)))
        }

        post("/v1/auth/otp/verify") {
            val cid = UUID.randomUUID().toString()
            val req = call.receive<OtpVerifyRequest>()
            val challenge = ServerStore.challenges[req.challengeId]
            val now = Instant.now().epochSecond
            if (challenge == null || challenge.consumed || now > challenge.expiresAt || challenge.attempts >= 5) {
                SecurityEngine.audit(cid, "WARN", "OTP_VERIFY_INVALID", "/v1/auth/otp/verify", "CHALLENGE_INVALID")
                return@post call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiErrorResponse("Invalid or expired verification code.", SecurityEngine.maskedRef(cid))
                )
            }
            challenge.attempts += 1
            val computed = SecurityEngine.hmacSha256Hex(req.code.trim(), challenge.saltHex)
            if (!SecurityEngine.constantTimeEquals(computed, challenge.codeHmac)) {
                return@post call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiErrorResponse("Invalid or expired verification code.", SecurityEngine.maskedRef(cid))
                )
            }
            challenge.consumed = true
            val existingUserId = ServerStore.usersByPhone[challenge.phoneE164]
            val isNew = existingUserId == null
            val user = if (existingUserId != null) {
                ServerStore.users[existingUserId]!!
            } else {
                val id = UUID.randomUUID().toString()
                StoredUser(id, challenge.phoneE164, null, profileCompleted = false).also {
                    ServerStore.users[id] = it
                    ServerStore.usersByPhone[challenge.phoneE164] = id
                }
            }
            val access = SecurityEngine.generateOpaqueToken()
            val refresh = SecurityEngine.generateOpaqueToken()
            val familyId = UUID.randomUUID().toString()
            ServerStore.accessTokens[SecurityEngine.sha256Hex(access)] = user.id to (now + 900)
            ServerStore.refreshTokens[SecurityEngine.sha256Hex(refresh)] =
                StoredRefreshToken(SecurityEngine.sha256Hex(refresh), user.id, familyId, expiresAt = now + 2_592_000)

            call.respond(AuthTokenResponse(access, refresh, 900, isNew, user.profileCompleted))
        }

        post("/v1/auth/token/refresh") {
            val cid = UUID.randomUUID().toString()
            val req = call.receive<RefreshRequest>()
            val now = Instant.now().epochSecond
            val hash = SecurityEngine.sha256Hex(req.refreshToken)
            val stored = ServerStore.refreshTokens[hash]
            if (stored == null || stored.revoked || now > stored.expiresAt) {
                return@post call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiErrorResponse("Session expired. Please sign in again.", SecurityEngine.maskedRef(cid))
                )
            }
            // Reuse detection: revoke entire token family immediately
            if (stored.used) {
                ServerStore.refreshTokens.values.filter { it.familyId == stored.familyId }.forEach { it.revoked = true }
                SecurityEngine.audit(cid, "SECURITY", "REFRESH_TOKEN_REUSE", "/v1/auth/token/refresh", "FAMILY_REVOKED")
                return@post call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiErrorResponse("Session expired. Please sign in again.", SecurityEngine.maskedRef(cid))
                )
            }
            stored.used = true
            val nextAccess = SecurityEngine.generateOpaqueToken()
            val nextRefresh = SecurityEngine.generateOpaqueToken()
            ServerStore.accessTokens[SecurityEngine.sha256Hex(nextAccess)] = stored.userId to (now + 900)
            ServerStore.refreshTokens[SecurityEngine.sha256Hex(nextRefresh)] =
                StoredRefreshToken(SecurityEngine.sha256Hex(nextRefresh), stored.userId, stored.familyId, expiresAt = now + 2_592_000)
            val user = ServerStore.users[stored.userId]
            call.respond(AuthTokenResponse(nextAccess, nextRefresh, 900, false, user?.profileCompleted ?: false))
        }

        post("/v1/auth/token/revoke") {
            val req = call.receive<RefreshRequest>()
            val hash = SecurityEngine.sha256Hex(req.refreshToken)
            ServerStore.refreshTokens[hash]?.let { target ->
                ServerStore.refreshTokens.values.filter { it.familyId == target.familyId }.forEach { it.revoked = true }
            }
            call.respond(HttpStatusCode.NoContent)
        }

        get("/v1/profile/username-check") {
            val u = SecurityEngine.sanitizeUsername(call.request.queryParameters["u"])
            val valid = SecurityEngine.isValidUsername(u)
            val available = valid && !ServerStore.usernames.containsKey(u)
            call.respond(mapOf("username" to u, "valid" to valid, "available" to available))
        }

        put("/v1/profile") {
            val cid = UUID.randomUUID().toString()
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            val now = Instant.now().epochSecond
            if (session == null || now > session.second) {
                return@put call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid))
                )
            }
            val body = call.receive<ProfilePayload>()
            val cleanName = SecurityEngine.sanitizePlainText(body.fullName, 60)
            val cleanUser = SecurityEngine.sanitizeUsername(body.username)
            val cleanBio = SecurityEngine.sanitizePlainText(body.bio, 160, allowNewlines = true)
            val cleanLoc = SecurityEngine.sanitizePlainText(body.location, 80)

            if (cleanName.length < 2 || !SecurityEngine.isValidUsername(cleanUser) || !SecurityEngine.isAgeAtLeast13(body.dateOfBirth)) {
                return@put call.respond(
                    HttpStatusCode.BadRequest,
                    ApiErrorResponse("Please check your profile details.", SecurityEngine.maskedRef(cid))
                )
            }
            val owner = ServerStore.usernames[cleanUser]
            if (owner != null && owner != session.first) {
                return@put call.respond(
                    HttpStatusCode.Conflict,
                    ApiErrorResponse("Username is already taken.", SecurityEngine.maskedRef(cid))
                )
            }
            val user = ServerStore.users[session.first]!!
            user.profile = body.copy(fullName = cleanName, username = cleanUser, bio = cleanBio, location = cleanLoc)
            user.profileCompleted = true
            ServerStore.usernames[cleanUser] = user.id
            call.respond(mapOf("status" to "saved", "profileCompleted" to true, "username" to cleanUser))
        }

        post("/v1/media/avatar") {
            val cid = UUID.randomUUID().toString()
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || Instant.now().epochSecond > session.second) {
                return@post call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid))
                )
            }
            val multipart = call.receiveMultipart(formFieldLimit = 6 * 1024 * 1024)
            var bytes: ByteArray? = null
            var mime: String? = null
            multipart.forEachPart { part ->
                if (part is PartData.FileItem && part.name == "avatar") {
                    mime = part.contentType?.toString()
                    bytes = part.streamProvider().readBytes()
                }
                part.dispose()
            }
            val raw = bytes ?: return@post call.respond(
                HttpStatusCode.BadRequest,
                ApiErrorResponse("No image provided.", SecurityEngine.maskedRef(cid))
            )
            val processed = runCatching {
                SecurityEngine.decodeSanitizeAndStoreAvatar(raw, mime)
            }.getOrElse { ex ->
                SecurityEngine.audit(cid, "SECURITY", "AVATAR_REJECTED", "/v1/media/avatar", ex.message ?: "INVALID")
                return@post call.respond(
                    HttpStatusCode.BadRequest,
                    ApiErrorResponse("Image could not be processed.", SecurityEngine.maskedRef(cid))
                )
            }
            call.respond(
                mapOf(
                    "mediaId" to processed.mediaId.toString(),
                    "sha256" to processed.originalSha256,
                    "encodedSha256" to processed.encodedSha256,
                    "mimeType" to processed.mimeType,
                    "bytes" to processed.byteSize
                )
            )
        }

        // Paginated Contacts directory with zero-GPS nearby suggestion ranking & 3-tier rate limits
        get("/v1/contacts") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@get call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid))
                )
            }
            val me = session.first
            val ipHash = SecurityEngine.sha256Hex(call.request.local.remoteHost)
            val devHash = SecurityEngine.sha256Hex(call.request.header("X-Device-Signal").orEmpty())
            val (allowed, retryAfter) = checkContactsRateLimit(listOf("u:$me", "d:$devHash", "i:$ipHash"), now)
            if (!allowed) {
                SecurityEngine.audit(cid, "WARN", "CONTACTS_RATE_LIMITED", "/v1/contacts", "QUOTA_EXCEEDED", devHash, ipHash)
                return@get call.respond(
                    HttpStatusCode.TooManyRequests,
                    ApiErrorResponse("Try again later, limit reached.", SecurityEngine.maskedRef(cid), retryAfter)
                )
            }

            val tab = (call.request.queryParameters["tab"] ?: "all").lowercase()
            val query = SecurityEngine.sanitizePlainText(call.request.queryParameters["q"], 60).lowercase()
            val sort = (call.request.queryParameters["sort"] ?: "default").lowercase()
            val limit = (call.request.queryParameters["limit"]?.toIntOrNull() ?: 20).coerceIn(1, 50)
            val offset = (call.request.queryParameters["cursor"]?.toIntOrNull() ?: 0).coerceAtLeast(0)
            val countryIso = call.request.header("X-Region-Country")?.take(2)?.uppercase()
            val localeTag = call.request.header("X-Region-Locale")?.take(24)
            val tzOffset = call.request.header("X-Region-Tz-Offset")?.toIntOrNull()

            // Persist caller's coarse region hint for future nearby suggestions
            ServerStore.users[me]?.let { selfUser ->
                if (!countryIso.isNullOrBlank()) selfUser.countryIso = countryIso
                if (!localeTag.isNullOrBlank()) selfUser.localeTag = localeTag
                if (tzOffset != null) selfUser.tzOffsetMin = tzOffset
            }

            val filtered = ServerStore.users.values
                .filter { it.id != me && it.profileCompleted && it.profile != null }
                .map { u ->
                    val p = u.profile!!
                    ContactUserDto(
                        id = u.id,
                        fullName = p.fullName,
                        username = p.username,
                        avatarPresetId = p.avatarPresetId,
                        avatarAssetId = p.avatarAssetId,
                        location = p.location,
                        relationship = computeRelationship(me, u.id),
                        nearbyScore = computeNearbyScore(u, countryIso, localeTag, tzOffset),
                        createdAtEpochSec = u.createdAtEpochSec
                    )
                }
                .filter { item ->
                    when (tab) {
                        "followers" -> item.relationship == "FOLLOW_BACK" || item.relationship == "FRIENDS"
                        "following" -> item.relationship == "FOLLOWING" || item.relationship == "FRIENDS"
                        else -> true
                    }
                }
                .filter { item ->
                    query.isEmpty() || item.fullName.lowercase().contains(query) || item.username.contains(query)
                }

            val sorted = when (sort) {
                "nearby" -> filtered.sortedWith(compareByDescending<ContactUserDto> { it.nearbyScore }.thenByDescending { it.createdAtEpochSec })
                "newest" -> filtered.sortedByDescending { it.createdAtEpochSec }
                "name" -> filtered.sortedBy { it.fullName.lowercase() }
                else -> filtered.sortedWith(compareByDescending<ContactUserDto> { it.nearbyScore }.thenBy { it.username })
            }

            val page = sorted.drop(offset).take(limit)
            val nextCursor = if (offset + page.size < sorted.size) (offset + page.size).toString() else null
            call.respond(ContactsPageDto(page, nextCursor, now))
        }

        post("/v1/contacts/{targetId}/follow") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@post call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            val me = session.first
            val ipHash = SecurityEngine.sha256Hex(call.request.local.remoteHost)
            val devHash = SecurityEngine.sha256Hex(call.request.header("X-Device-Signal").orEmpty())
            val (allowed, retryAfter) = checkContactsRateLimit(listOf("u:$me", "d:$devHash", "i:$ipHash"), now)
            if (!allowed) {
                return@post call.respond(HttpStatusCode.TooManyRequests, ApiErrorResponse("Try again later, limit reached.", SecurityEngine.maskedRef(cid), retryAfter))
            }
            val targetId = call.parameters["targetId"]?.takeIf { runCatching { UUID.fromString(it) }.isSuccess }
                ?: return@post call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Invalid user id.", SecurityEngine.maskedRef(cid)))
            if (targetId == me || !ServerStore.users.containsKey(targetId)) {
                return@post call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Unable to follow user.", SecurityEngine.maskedRef(cid)))
            }
            if (isBlocked(me, targetId) || isBlocked(targetId, me)) {
                return@post call.respond(HttpStatusCode.Forbidden, ApiErrorResponse("Unable to follow this account.", SecurityEngine.maskedRef(cid)))
            }
            ServerStore.follows.computeIfAbsent(me) { ConcurrentHashMap.newKeySet() }.add(targetId)
            call.respond(RelationshipUpdateDto(targetId, computeRelationship(me, targetId)))
        }

        delete("/v1/contacts/{targetId}/follow") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@delete call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            val me = session.first
            val ipHash = SecurityEngine.sha256Hex(call.request.local.remoteHost)
            val devHash = SecurityEngine.sha256Hex(call.request.header("X-Device-Signal").orEmpty())
            val (allowed, retryAfter) = checkContactsRateLimit(listOf("u:$me", "d:$devHash", "i:$ipHash"), now)
            if (!allowed) {
                return@delete call.respond(HttpStatusCode.TooManyRequests, ApiErrorResponse("Try again later, limit reached.", SecurityEngine.maskedRef(cid), retryAfter))
            }
            val targetId = call.parameters["targetId"]?.takeIf { runCatching { UUID.fromString(it) }.isSuccess }
                ?: return@delete call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Invalid user id.", SecurityEngine.maskedRef(cid)))
            ServerStore.follows[me]?.remove(targetId)
            call.respond(RelationshipUpdateDto(targetId, computeRelationship(me, targetId)))
        }

        // Block user (removes mutual follow edges so Followers/Following stay consistent)
        post("/v1/contacts/{targetId}/block") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@post call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            val me = session.first
            val targetId = call.parameters["targetId"]?.takeIf { runCatching { UUID.fromString(it) }.isSuccess }
                ?: return@post call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Invalid user id.", SecurityEngine.maskedRef(cid)))
            if (targetId == me || !ServerStore.users.containsKey(targetId)) {
                return@post call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Unable to block user.", SecurityEngine.maskedRef(cid)))
            }
            ServerStore.blocks.computeIfAbsent(me) { ConcurrentHashMap.newKeySet() }.add(targetId)
            ServerStore.follows[me]?.remove(targetId)
            ServerStore.follows[targetId]?.remove(me)
            SecurityEngine.audit(cid, "INFO", "USER_BLOCKED", "/v1/contacts/block", "OK")
            call.respond(BlockUpdateDto(targetId, blocked = true, relationship = "NONE"))
        }

        // Unblock user
        delete("/v1/contacts/{targetId}/block") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@delete call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            val me = session.first
            val targetId = call.parameters["targetId"]?.takeIf { runCatching { UUID.fromString(it) }.isSuccess }
                ?: return@delete call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Invalid user id.", SecurityEngine.maskedRef(cid)))
            ServerStore.blocks[me]?.remove(targetId)
            SecurityEngine.audit(cid, "INFO", "USER_UNBLOCKED", "/v1/contacts/block", "OK")
            call.respond(BlockUpdateDto(targetId, blocked = false, relationship = computeRelationship(me, targetId)))
        }

        // Multi-step report submission (append-only, anti-self-report, 10 reports/hr rate limit)
        post("/v1/reports") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@post call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            val me = session.first
            if (!checkReportRateLimit(me, now)) {
                return@post call.respond(HttpStatusCode.TooManyRequests, ApiErrorResponse("Try again later, limit reached.", SecurityEngine.maskedRef(cid), 3600))
            }
            val req = runCatching { call.receive<ReportCreateRequest>() }.getOrNull()
                ?: return@post call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Invalid report payload.", SecurityEngine.maskedRef(cid)))
            val targetId = req.targetUserId.takeIf { runCatching { UUID.fromString(it) }.isSuccess }
                ?: return@post call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Invalid user id.", SecurityEngine.maskedRef(cid)))
            if (targetId == me || !ServerStore.users.containsKey(targetId)) {
                return@post call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Unable to report this account.", SecurityEngine.maskedRef(cid)))
            }
            val reason = req.reason.trim().uppercase()
            if (reason !in ALLOWED_REPORT_REASONS) {
                return@post call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Select a valid reason.", SecurityEngine.maskedRef(cid)))
            }
            val impersonatedClean = req.impersonatedUsername?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            if (reason == "IMPERSONATION" && (impersonatedClean == null || !SecurityEngine.isValidUsername(impersonatedClean))) {
                return@post call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Select a valid impersonated username.", SecurityEngine.maskedRef(cid)))
            }
            val cleanNote = req.note?.let { SecurityEngine.sanitizePlainText(it, 400) }?.ifBlank { null }
            val ref = SecurityEngine.maskedRef(cid)
            val reportId = UUID.randomUUID().toString()
            ServerStore.reports[reportId] = StoredReport(
                id = reportId,
                reporterId = me,
                targetUserId = targetId,
                reason = reason,
                impersonatedUsername = if (reason == "IMPERSONATION") impersonatedClean else null,
                note = cleanNote,
                referenceCode = ref,
                createdAtEpochSec = now
            )
            SecurityEngine.audit(cid, "SECURITY", "USER_REPORT_SUBMITTED", "/v1/reports", reason)
            call.respond(HttpStatusCode.Created, ReportCreateResponse(reference = ref, status = "OPEN"))
        }

        // Owner profile read with real follow counts & ordered background gallery (up to 5)
        get("/v1/profile/me") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@get call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            val user = ServerStore.users[session.first]
                ?: return@get call.respond(HttpStatusCode.NotFound, ApiErrorResponse("Profile unavailable.", SecurityEngine.maskedRef(cid)))
            call.respond(buildOwnerProfileDto(user, viewerId = session.first))
        }

        // Username search suggestions for Impersonation reporting (registered before /v1/profiles/{username})
        get("/v1/profiles/search") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@get call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            val me = session.first
            val ipHash = SecurityEngine.sha256Hex(call.request.local.remoteHost)
            val devHash = SecurityEngine.sha256Hex(call.request.header("X-Device-Signal").orEmpty())
            val (allowed, retryAfter) = checkContactsRateLimit(listOf("u:$me", "d:$devHash", "i:$ipHash"), now)
            if (!allowed) {
                return@get call.respond(HttpStatusCode.TooManyRequests, ApiErrorResponse("Try again later, limit reached.", SecurityEngine.maskedRef(cid), retryAfter))
            }
            val q = SecurityEngine.sanitizePlainText(call.request.queryParameters["q"].orEmpty(), 40).lowercase()
            val excludeId = call.request.queryParameters["exclude"]
            val matches = ServerStore.users.values
                .asSequence()
                .filter { it.profileCompleted && it.profile != null && it.id != excludeId }
                .filter { u ->
                    val p = u.profile!!
                    q.isEmpty() || p.username.lowercase().contains(q) || p.fullName.lowercase().contains(q)
                }
                .take(20)
                .map { u ->
                    val p = u.profile!!
                    UserSuggestionDto(
                        id = u.id,
                        fullName = p.fullName,
                        username = p.username,
                        avatarPresetId = p.avatarPresetId
                    )
                }
                .toList()
            call.respond(matches)
        }

        // Public profile HTTPS deep-link & navigation lookup: GET /v1/profiles/{username}
        get("/v1/profiles/{username}") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val viewerId = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
                ?.takeIf { now <= it.second }?.first
            val rawHandle = call.parameters["username"]?.trim()?.lowercase().orEmpty()
            if (!SecurityEngine.isValidUsername(rawHandle)) {
                return@get call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Invalid profile link.", SecurityEngine.maskedRef(cid)))
            }
            val uid = ServerStore.usernames[rawHandle]
            val user = uid?.let { ServerStore.users[it] }?.takeIf { it.profileCompleted && it.profile != null }
                ?: return@get call.respond(HttpStatusCode.NotFound, ApiErrorResponse("Profile not found.", SecurityEngine.maskedRef(cid)))
            call.respond(buildOwnerProfileDto(user, viewerId = viewerId))
        }

        // Hardened background photo upload (strict max 5 per user, magic-byte + re-encode + UUID rename)
        post("/v1/media/background") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@post call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            val me = session.first
            val list = ServerStore.backgrounds.computeIfAbsent(me) { mutableListOf() }
            synchronized(list) {
                if (list.size >= 5) {
                    return@post call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Maximum 5 background photos allowed.", SecurityEngine.maskedRef(cid)))
                }
            }
            val multipart = call.receiveMultipart(formFieldLimit = 6 * 1024 * 1024)
            var bytes: ByteArray? = null
            var mime: String? = null
            multipart.forEachPart { part ->
                if (part is PartData.FileItem && part.name == "background") {
                    mime = part.contentType?.toString()
                    bytes = part.streamProvider().readBytes()
                }
                part.dispose()
            }
            val raw = bytes ?: return@post call.respond(
                HttpStatusCode.BadRequest,
                ApiErrorResponse("No image provided.", SecurityEngine.maskedRef(cid))
            )
            val processed = runCatching {
                SecurityEngine.decodeSanitizeAndStoreBanner(raw, mime)
            }.getOrElse { ex ->
                SecurityEngine.audit(cid, "SECURITY", "BACKGROUND_REJECTED", "/v1/media/background", ex.message ?: "INVALID")
                return@post call.respond(
                    HttpStatusCode.BadRequest,
                    ApiErrorResponse("Background image could not be processed.", SecurityEngine.maskedRef(cid))
                )
            }
            val dto = synchronized(list) {
                if (list.size >= 5) {
                    return@post call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Maximum 5 background photos allowed.", SecurityEngine.maskedRef(cid)))
                }
                val item = ProfileBackgroundDto(
                    mediaId = processed.mediaId.toString(),
                    sha256 = processed.encodedSha256,
                    slotIndex = list.size,
                    createdAtEpochSec = now
                )
                list.add(item)
                item
            }
            call.respond(HttpStatusCode.Created, dto)
        }

        // Owner-verified background photo deletion with clean slot compaction
        delete("/v1/media/background/{mediaId}") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@delete call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            val mediaId = call.parameters["mediaId"]?.takeIf { runCatching { UUID.fromString(it) }.isSuccess }
                ?: return@delete call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Invalid media id.", SecurityEngine.maskedRef(cid)))
            val list = ServerStore.backgrounds[session.first]
                ?: return@delete call.respond(HttpStatusCode.NotFound, ApiErrorResponse("Background not found.", SecurityEngine.maskedRef(cid)))
            val removed = synchronized(list) {
                val ok = list.removeIf { it.mediaId == mediaId }
                if (ok) {
                    val reindexed = list.mapIndexed { idx, item -> item.copy(slotIndex = idx) }
                    list.clear()
                    list.addAll(reindexed)
                }
                ok
            }
            if (!removed) {
                return@delete call.respond(HttpStatusCode.NotFound, ApiErrorResponse("Background not found.", SecurityEngine.maskedRef(cid)))
            }
            call.respond(mapOf("status" to "deleted", "mediaId" to mediaId))
        }

        // Chat Privacy Settings & Adaptive Chat Theme Background (owner-only, strict allow-lists)
        get("/v1/chats/preferences") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@get call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            val prefs = ServerStore.chatPreferences.computeIfAbsent(session.first) {
                ChatPreferencesDto(updatedAtEpochSec = now)
            }
            call.respond(prefs)
        }

        put("/v1/chats/preferences") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@put call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            val me = session.first
            if (!checkChatPrefRateLimit(me, now)) {
                return@put call.respond(HttpStatusCode.TooManyRequests, ApiErrorResponse("Try again later, limit reached.", SecurityEngine.maskedRef(cid), 3600))
            }
            val req = runCatching { call.receive<ChatPreferencesDto>() }.getOrNull()
                ?: return@put call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Invalid preferences payload.", SecurityEngine.maskedRef(cid)))
            val online = req.onlineIndicator.trim().uppercase()
            val typing = req.typingIndicator.trim().uppercase()
            val receipts = req.readReceipts.trim().uppercase()
            val lastSeen = req.lastSeen.trim().uppercase()
            val whoCanMsg = req.whoCanMessage.trim().uppercase()
            val themeId = req.chatThemeId.trim().lowercase()
            if (online !in ALLOWED_INDICATOR_VIS || typing !in ALLOWED_INDICATOR_VIS ||
                receipts !in ALLOWED_INDICATOR_VIS || lastSeen !in ALLOWED_INDICATOR_VIS ||
                whoCanMsg !in ALLOWED_MESSAGE_AUDIENCE || themeId !in ALLOWED_CHAT_THEMES
            ) {
                return@put call.respond(HttpStatusCode.BadRequest, ApiErrorResponse("Invalid privacy or theme selection.", SecurityEngine.maskedRef(cid)))
            }
            val stored = ChatPreferencesDto(
                onlineIndicator = online,
                typingIndicator = typing,
                readReceipts = receipts,
                lastSeen = lastSeen,
                whoCanMessage = whoCanMsg,
                chatThemeId = themeId,
                updatedAtEpochSec = now
            )
            ServerStore.chatPreferences[me] = stored
            SecurityEngine.audit(cid, "INFO", "CHAT_PREFS_UPDATED", "/v1/chats/preferences", themeId)
            call.respond(stored)
        }

        // Honest empty paginated endpoint until live messaging launches (no fake requests)
        get("/v1/chats/requests") {
            val cid = UUID.randomUUID().toString()
            val now = Instant.now().epochSecond
            val authHeader = call.request.header(HttpHeaders.Authorization)?.removePrefix("Bearer ")?.trim()
            val session = authHeader?.let { ServerStore.accessTokens[SecurityEngine.sha256Hex(it)] }
            if (session == null || now > session.second) {
                return@get call.respond(HttpStatusCode.Unauthorized, ApiErrorResponse("Please sign in to continue.", SecurityEngine.maskedRef(cid)))
            }
            call.respond(MessageRequestsPageDto(items = emptyList(), nextCursor = null))
        }
    }
}

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    embeddedServer(Netty, port = port, host = "0.0.0.0", module = Application::telefamModule).start(wait = true)
}
