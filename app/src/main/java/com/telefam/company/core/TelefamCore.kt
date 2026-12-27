package com.telefam.company.core

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyManager
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class PhoneCheckResult(val valid: Boolean, val e164: String, val nationalDigits: String, val error: String?)
data class ResendLimitState(val allowed: Boolean, val retryAfterSeconds: Long, val remainingResends: Int)
data class ContactsQuotaDecision(val allowed: Boolean, val retryAfterSeconds: Long, val reasonCode: String)
data class RegionSignals(val countryIso: String, val localeTag: String, val tzOffsetMin: Int)

object TelefamCore {
    const val MAX_RESENDS_PER_HOUR = 2
    const val RESEND_COOLDOWN_SECONDS = 30L
    const val WINDOW_SECONDS = 3600L

    // Contacts multi-tier rate limits & refresh TTLs
    const val CONTACTS_MAX_PER_MIN = 10
    const val CONTACTS_MAX_PER_HOUR = 200
    const val CONTACTS_MAX_PER_DAY = 500
    const val CONTACTS_SUGGESTION_TTL_SEC = 3600L   // 1 hour
    const val CONTACTS_DIRECTORY_TTL_SEC = 86400L   // 24 hours

    // Owner Profile banner slideshow & HTTPS deep-link constants
    const val MAX_BACKGROUND_PHOTOS = 5
    const val BANNER_SLIDE_DURATION_MS = 5000L
    const val BANNER_DUST_DURATION_MS = 1200L
    const val MAX_CACHED_PUBLIC_PROFILES = 40
    const val REPORT_NOTE_MAX_LEN = 400
    const val PROFILE_LINK_HOST = "telefam.company"
    const val PROFILE_LINK_PREFIX = "https://telefam.company/u/"

    fun normalizePhone(dialCode: String, rawPhone: String): PhoneCheckResult {
        if (TelefamNativeBridge.isNativeLoaded) {
            val res = TelefamNativeBridge.nativeNormalizePhone(dialCode, rawPhone)
            val national = rawPhone.filter(Char::isDigit).trimStart('0')
            return if (res.startsWith("OK|")) {
                PhoneCheckResult(true, res.removePrefix("OK|"), national, null)
            } else {
                PhoneCheckResult(false, "", national, res.removePrefix("ERR|"))
            }
        }
        val dial = dialCode.filter(Char::isDigit)
        var national = rawPhone.filter(Char::isDigit)
        while (national.length > 6 && national.startsWith('0')) national = national.drop(1)
        if (dial.isEmpty() || dial.length > 4) return PhoneCheckResult(false, "", national, "INVALID_DIAL_CODE")
        val e164 = "+$dial$national"
        val total = dial.length + national.length
        return if (national.length < 6 || total < 8 || total > 15) {
            PhoneCheckResult(false, e164, national, "INVALID_PHONE_LENGTH")
        } else {
            PhoneCheckResult(true, e164, national, null)
        }
    }

    fun formatDisplayPhone(dialCode: String, rawPhone: String): String {
        val digits = rawPhone.filter(Char::isDigit).trimStart('0')
        val grouped = digits.chunked(3).joinToString(" ")
        return "$dialCode $grouped".trim()
    }

    fun sanitizePlainText(input: String, maxLen: Int, allowNewlines: Boolean = false): String {
        if (TelefamNativeBridge.isNativeLoaded) {
            return TelefamNativeBridge.nativeSanitizePlainText(input, maxLen, allowNewlines)
        }
        val sb = StringBuilder()
        var prevSpace = true
        var inTag = false
        for (c in input) {
            if (c == '<') { inTag = true; continue }
            if (c == '>') { inTag = false; continue }
            if (inTag || c == '\u0000') continue
            if (allowNewlines && c == '\n') {
                if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                prevSpace = true
            } else if (c.isWhitespace()) {
                if (!prevSpace && sb.isNotEmpty()) {
                    sb.append(' ')
                    prevSpace = true
                }
            } else if (c.code >= 0x20 && c.code != 0x7F) {
                sb.append(c)
                prevSpace = false
            }
            if (sb.length >= maxLen) break
        }
        return sb.toString().trim()
    }

    fun sanitizeUsername(input: String): String {
        if (TelefamNativeBridge.isNativeLoaded) {
            return TelefamNativeBridge.nativeSanitizeUsername(input)
        }
        return input.lowercase(Locale.ROOT)
            .filter { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '.' }
            .replace(Regex("\\.{2,}"), ".")
            .trim('.')
            .take(30)
    }

    fun isValidUsername(username: String): Boolean {
        if (TelefamNativeBridge.isNativeLoaded) {
            return TelefamNativeBridge.nativeIsValidUsername(username)
        }
        if (username.length !in 3..30) return false
        if (username.startsWith('.') || username.endsWith('.') || username.contains("..")) return false
        return username.all { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '.' }
    }

    fun extractUsernameFromEmail(email: String): String =
        sanitizeUsername(email.substringBefore('@'))

    fun isAgeAtLeast13(year: Int, monthOneBased: Int, day: Int): Boolean {
        val now = Calendar.getInstance()
        val ny = now.get(Calendar.YEAR)
        val nm = now.get(Calendar.MONTH) + 1
        val nd = now.get(Calendar.DAY_OF_MONTH)
        if (TelefamNativeBridge.isNativeLoaded) {
            return TelefamNativeBridge.nativeValidateAge13Plus(year, monthOneBased, day, ny, nm, nd)
        }
        if (year !in 1900..ny || monthOneBased !in 1..12 || day !in 1..31) return false
        var age = ny - year
        if (nm < monthOneBased || (nm == monthOneBased && nd < day)) age--
        return age >= 13
    }

    fun sha256Hex(value: String): String {
        if (TelefamNativeBridge.isNativeLoaded) {
            return TelefamNativeBridge.nativeSha256Hex(value)
        }
        return sha256Hex(value.toByteArray(Charsets.UTF_8))
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    fun evaluateOtpResend(
        resendsUsed: Int,
        windowStartSec: Long,
        lastSentSec: Long,
        nowSec: Long
    ): ResendLimitState {
        if (nowSec - windowStartSec >= WINDOW_SECONDS) {
            return ResendLimitState(true, 0, MAX_RESENDS_PER_HOUR)
        }
        val elapsed = nowSec - lastSentSec
        if (lastSentSec > 0 && elapsed < RESEND_COOLDOWN_SECONDS) {
            return ResendLimitState(false, RESEND_COOLDOWN_SECONDS - elapsed, (MAX_RESENDS_PER_HOUR - resendsUsed).coerceAtLeast(0))
        }
        if (resendsUsed >= MAX_RESENDS_PER_HOUR) {
            return ResendLimitState(false, (WINDOW_SECONDS - (nowSec - windowStartSec)).coerceAtLeast(1), 0)
        }
        return ResendLimitState(true, 0, MAX_RESENDS_PER_HOUR - resendsUsed)
    }

    fun backoffMillis(attempt: Int): Long {
        if (TelefamNativeBridge.isNativeLoaded) {
            return TelefamNativeBridge.nativeBackoffMillis(attempt)
        }
        val clamped = attempt.coerceIn(0, 8)
        return (600L * (1L shl clamped)).coerceAtMost(12_000L)
    }

    /**
     * Untrusted device fingerprint signal (never used alone for auth; only for server-side
     * rate limiting and anomaly correlation).
     */
    fun buildDeviceSignalHash(context: Context): String {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        val raw = listOf(
            "android",
            Build.MANUFACTURER,
            Build.MODEL,
            Build.VERSION.SDK_INT.toString(),
            Locale.getDefault().toLanguageTag(),
            androidId
        ).joinToString("|")
        return sha256Hex(raw)
    }

    /**
     * Zero-permission country detection using SIM ISO, network ISO, and device Locale fallback.
     * Defaults to Kenya (+254) matching reference branding if unavailable.
     */
    fun detectSuggestedCountry(context: Context): CountryItem {
        val tm = runCatching { context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager }.getOrNull()
        val simIso = tm?.simCountryIso?.uppercase(Locale.ROOT)?.takeIf { it.length == 2 }
        val netIso = tm?.networkCountryIso?.uppercase(Locale.ROOT)?.takeIf { it.length == 2 }
        val locIso = Locale.getDefault().country.uppercase(Locale.ROOT).takeIf { it.length == 2 }
        val candidate = simIso ?: netIso ?: locIso
        return candidate?.let { iso -> CountryCatalog.all.find { it.isoCode == iso } }
            ?: CountryCatalog.defaultKenya
    }

    fun sniffImageMime(bytes: ByteArray): String? {
        if (bytes.size < 12) return null
        return when {
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte() -> "image/jpeg"
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() -> "image/png"
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte() && bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
                bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte() -> "image/webp"
            else -> null
        }
    }

    /**
     * Multi-tier Contacts quota evaluator matching server and C++ engine rules:
     * 10 req/min, 200 req/hr, 500 req/day.
     */
    fun evaluateContactsQuota(
        hitsLastMinute: Int,
        hitsLastHour: Int,
        hitsLastDay: Int
    ): ContactsQuotaDecision {
        if (TelefamNativeBridge.isNativeLoaded) {
            val retrySec = TelefamNativeBridge.nativeEvaluateContactsQuota(
                hitsLastMinute, hitsLastHour, hitsLastDay
            )
            return if (retrySec <= 0) {
                ContactsQuotaDecision(true, 0L, "OK")
            } else {
                val reason = when {
                    hitsLastMinute >= CONTACTS_MAX_PER_MIN -> "CONTACTS_MIN_LIMIT_REACHED"
                    hitsLastHour >= CONTACTS_MAX_PER_HOUR -> "CONTACTS_HOUR_LIMIT_REACHED"
                    else -> "CONTACTS_DAY_LIMIT_REACHED"
                }
                ContactsQuotaDecision(false, retrySec.toLong(), reason)
            }
        }
        return when {
            hitsLastMinute >= CONTACTS_MAX_PER_MIN ->
                ContactsQuotaDecision(false, 60L, "CONTACTS_MIN_LIMIT_REACHED")
            hitsLastHour >= CONTACTS_MAX_PER_HOUR ->
                ContactsQuotaDecision(false, 300L, "CONTACTS_HOUR_LIMIT_REACHED")
            hitsLastDay >= CONTACTS_MAX_PER_DAY ->
                ContactsQuotaDecision(false, 3600L, "CONTACTS_DAY_LIMIT_REACHED")
            else -> ContactsQuotaDecision(true, 0L, "OK")
        }
    }

    /** Coarse zero-GPS nearby suggestion score (0..100). */
    fun computeNearbyScore(
        myCountry: String,
        targetCountry: String?,
        myLocale: String,
        targetLocale: String?,
        myTzOffsetMin: Int,
        targetTzOffsetMin: Int?
    ): Int {
        var score = 0
        if (myCountry.isNotBlank() && myCountry.equals(targetCountry, ignoreCase = true)) score += 60
        if (myLocale.isNotBlank() && myLocale.equals(targetLocale, ignoreCase = true)) score += 20
        if (targetTzOffsetMin != null && abs(myTzOffsetMin - targetTzOffsetMin) <= 60) score += 20
        return score
    }

    fun needsContactsSuggestionRefresh(lastSuggestSyncSec: Long, nowEpochSec: Long): Boolean =
        lastSuggestSyncSec <= 0L || (nowEpochSec - lastSuggestSyncSec) >= CONTACTS_SUGGESTION_TTL_SEC

    fun needsContactsDirectoryRefresh(lastDirSyncSec: Long, nowEpochSec: Long): Boolean =
        lastDirSyncSec <= 0L || (nowEpochSec - lastDirSyncSec) >= CONTACTS_DIRECTORY_TTL_SEC

    /** Zero-permission region signals (country ISO, locale tag, timezone offset in minutes). No GPS. */
    fun extractRegionSignals(context: Context): RegionSignals {
        val suggested = detectSuggestedCountry(context)
        val localeTag = Locale.getDefault().toLanguageTag()
        val tzOffsetMin = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60_000
        return RegionSignals(
            countryIso = suggested.isoCode.uppercase(Locale.ROOT),
            localeTag = localeTag,
            tzOffsetMin = tzOffsetMin
        )
    }

    /** Builds a validated HTTPS share URL (`https://telefam.company/u/{username}`). */
    fun buildProfileShareUrl(rawUsername: String): String? {
        val candidate = rawUsername.trim().lowercase(Locale.ROOT)
        return if (isValidUsername(candidate)) "$PROFILE_LINK_PREFIX$candidate" else null
    }

    /** Strictly parses incoming `https://telefam.company/u/{username}` links only. */
    fun parseProfileDeepLink(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return null
        val afterScheme = trimmed.substringAfter("://")
        val host = afterScheme.substringBefore('/').lowercase(Locale.ROOT)
        if (host != PROFILE_LINK_HOST) return null
        val path = afterScheme.substringAfter('/', "").substringBefore('?').substringBefore('#')
        if (!path.startsWith("u/")) return null
        val rest = path.removePrefix("u/")
        if ('/' in rest) return null
        val segment = rest.trim().lowercase(Locale.ROOT)
        return if (isValidUsername(segment)) segment else null
    }

    /** Formats integer counts compactly (e.g., 768 -> "768", 1200 -> "1.2K"). */
    fun formatCompactCount(count: Int): String {
        val safe = count.coerceAtLeast(0)
        return when {
            safe >= 1_000_000 -> String.format(Locale.US, "%.1fM", safe / 1_000_000.0).replace(".0M", "M")
            safe >= 1_000 -> String.format(Locale.US, "%.1fK", safe / 1_000.0).replace(".0K", "K")
            else -> safe.toString()
        }
    }

    /** Inserts/updates an item in an LRU list bounded to [maxItems], keeping newest first. */
    fun <T> mergeLruByKey(
        existing: List<T>,
        incoming: T,
        maxItems: Int = MAX_CACHED_PUBLIC_PROFILES,
        keyOf: (T) -> String
    ): List<T> {
        val key = keyOf(incoming).lowercase(Locale.ROOT)
        val filtered = existing.filterNot { keyOf(it).lowercase(Locale.ROOT) == key }
        return (listOf(incoming) + filtered).take(maxItems.coerceAtLeast(1))
    }

    /** Case-insensitive match helper for username & display name impersonation search. */
    fun matchesUserSearch(fullName: String, username: String, rawQuery: String): Boolean {
        val q = sanitizePlainText(rawQuery, 40).lowercase(Locale.ROOT)
        if (q.isEmpty()) return true
        return username.lowercase(Locale.ROOT).contains(q) || fullName.lowercase(Locale.ROOT).contains(q)
    }

    fun parseIndicatorVisibility(raw: String?): ChatIndicatorVisibility =
        when (raw?.trim()?.uppercase(Locale.ROOT)) {
            "NOBODY" -> ChatIndicatorVisibility.NOBODY
            else -> ChatIndicatorVisibility.ANYONE
        }

    fun parseMessageAudience(raw: String?): MessageAudience =
        when (raw?.trim()?.uppercase(Locale.ROOT)) {
            "FRIENDS" -> MessageAudience.FRIENDS
            else -> MessageAudience.ANYONE
        }

    fun parseChatThemeId(raw: String?): ChatThemeId =
        ChatThemeId.entries.firstOrNull { it.wire == raw?.trim()?.lowercase(Locale.ROOT) }
            ?: ChatThemeId.CRIMSON

    fun isValidIndicatorVisibility(raw: String?): Boolean =
        raw?.trim()?.uppercase(Locale.ROOT) in setOf("ANYONE", "NOBODY")

    fun isValidMessageAudience(raw: String?): Boolean =
        raw?.trim()?.uppercase(Locale.ROOT) in setOf("ANYONE", "FRIENDS")

    fun isValidChatThemeId(raw: String?): Boolean =
        raw?.trim()?.lowercase(Locale.ROOT) in ChatThemeId.entries.map { it.wire }.toSet()
}

enum class ChatIndicatorVisibility(val wire: String) {
    ANYONE("ANYONE"),
    NOBODY("NOBODY")
}

enum class MessageAudience(val wire: String) {
    ANYONE("ANYONE"),
    FRIENDS("FRIENDS")
}

enum class ChatThemeId(val wire: String) {
    CRIMSON("crimson"),
    MAGENTA("magenta"),
    AMBER("amber"),
    INDIGO("indigo")
}

@com.squareup.moshi.JsonClass(generateAdapter = true)
data class ChatPreferences(
    val onlineIndicator: String = ChatIndicatorVisibility.ANYONE.wire,
    val typingIndicator: String = ChatIndicatorVisibility.ANYONE.wire,
    val readReceipts: String = ChatIndicatorVisibility.ANYONE.wire,
    val lastSeen: String = ChatIndicatorVisibility.ANYONE.wire,
    val whoCanMessage: String = MessageAudience.ANYONE.wire,
    val chatThemeId: String = ChatThemeId.CRIMSON.wire,
    val updatedAtEpochSec: Long = 0L
)
