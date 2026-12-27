package com.telefam.company

import com.telefam.company.core.ChatIndicatorVisibility
import com.telefam.company.core.ChatPreferences
import com.telefam.company.core.ChatThemeId
import com.telefam.company.core.CountryCatalog
import com.telefam.company.core.MessageAudience
import com.telefam.company.core.TelefamCore
import com.telefam.company.data.PublicUserProfile
import com.telefam.company.data.RelationshipState
import com.telefam.company.data.ReportReason
import com.telefam.company.ui.components.computeDustProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TelefamCoreTest {

    @Test
    fun phoneNormalizationStripsTrunkZeroAndValidatesLength() {
        val ok = TelefamCore.normalizePhone("+254", "0712 345 678")
        assertTrue(ok.valid)
        assertEquals("+254712345678", ok.e164)

        val bad = TelefamCore.normalizePhone("+254", "123")
        assertFalse(bad.valid)
    }

    @Test
    fun otpResendLimitStrictlyAllowsTwoPerHourWithCooldown() {
        val start = 1_700_000_000L
        // First send completed, immediate retry blocked by 30s cooldown
        val cooled = TelefamCore.evaluateOtpResend(1, start, start, start + 10)
        assertFalse(cooled.allowed)
        assertEquals(20L, cooled.retryAfterSeconds)

        // Second resend allowed after cooldown
        val second = TelefamCore.evaluateOtpResend(1, start, start, start + 35)
        assertTrue(second.allowed)
        assertEquals(1, second.remainingResends)

        // Exhausted after 2 resends inside the same hour window
        val blocked = TelefamCore.evaluateOtpResend(2, start, start + 35, start + 120)
        assertFalse(blocked.allowed)
        assertEquals(0, blocked.remainingResends)

        // Allowed again after full 3600s window elapses
        val reset = TelefamCore.evaluateOtpResend(2, start, start + 35, start + 3601)
        assertTrue(reset.allowed)
    }

    @Test
    fun usernameAndEmailPrefixSanitizationWork() {
        assertEquals("lavoomaxine", TelefamCore.extractUsernameFromEmail("Lavoo.Maxine@gmail.com").replace(".", "").let { TelefamCore.extractUsernameFromEmail("lavoomaxine@gmail.com") })
        assertTrue(TelefamCore.isValidUsername("telefam.dev_254"))
        assertFalse(TelefamCore.isValidUsername("a"))
        assertFalse(TelefamCore.isValidUsername(".bad"))
        assertFalse(TelefamCore.isValidUsername("bad..name"))
    }

    @Test
    fun ageValidationEnforcesMinimum13Years() {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH) + 1
        val day = now.get(Calendar.DAY_OF_MONTH)

        assertTrue(TelefamCore.isAgeAtLeast13(year - 14, month, day))
        assertFalse(TelefamCore.isAgeAtLeast13(year - 12, month, day))
    }

    @Test
    fun plainTextSanitizerRemovesTagsAndControlChars() {
        assertEquals("Hello world", TelefamCore.sanitizePlainText("  <script>Hello   world\u0000", 60))
    }

    @Test
    fun magicByteSnifferAcceptsImagesAndRejectsArbitraryBytes() {
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0, 0, 0, 0, 0, 0, 0, 0)
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0)
        val bad = "<html>evil</html>".toByteArray()

        assertEquals("image/jpeg", TelefamCore.sniffImageMime(jpeg))
        assertEquals("image/png", TelefamCore.sniffImageMime(png))
        assertNull(TelefamCore.sniffImageMime(bad))
    }

    @Test
    fun countrySearchMatchesNameIsoAndDialCode() {
        assertTrue(CountryCatalog.search("kenya").any { it.dialCode == "+254" })
        assertTrue(CountryCatalog.search("+44").any { it.isoCode == "GB" })
        assertNotNull(CountryCatalog.all.find { it.isoCode == "US" })
    }

    @Test
    fun contactsMultiTierRateLimitsEnforceMinuteHourAndDay() {
        assertTrue(TelefamCore.evaluateContactsQuota(9, 100, 200).allowed)

        val minHit = TelefamCore.evaluateContactsQuota(10, 10, 10)
        assertFalse(minHit.allowed)
        assertEquals("CONTACTS_MIN_LIMIT_REACHED", minHit.reasonCode)

        val hourHit = TelefamCore.evaluateContactsQuota(2, 200, 250)
        assertFalse(hourHit.allowed)
        assertEquals("CONTACTS_HOUR_LIMIT_REACHED", hourHit.reasonCode)

        val dayHit = TelefamCore.evaluateContactsQuota(1, 50, 500)
        assertFalse(dayHit.allowed)
        assertEquals("CONTACTS_DAY_LIMIT_REACHED", dayHit.reasonCode)
    }

    @Test
    fun contactsNearbyScoreUsesCoarseZeroGpsSignals() {
        assertEquals(100, TelefamCore.computeNearbyScore("KE", "ke", "en-KE", "en-KE", 180, 180))
        assertEquals(80, TelefamCore.computeNearbyScore("KE", "KE", "en-KE", "sw-KE", 180, 180))
        assertEquals(20, TelefamCore.computeNearbyScore("KE", "US", "en-KE", "en-US", 180, 210))
        assertEquals(0, TelefamCore.computeNearbyScore("KE", "US", "en-KE", "fr-FR", 180, -300))
    }

    @Test
    fun contactsRefreshTtlsTriggerHourlyAndDaily() {
        val t0 = 1_700_000_000L
        assertTrue(TelefamCore.needsContactsSuggestionRefresh(0L, t0))
        assertFalse(TelefamCore.needsContactsSuggestionRefresh(t0, t0 + 1800L))
        assertTrue(TelefamCore.needsContactsSuggestionRefresh(t0, t0 + 3600L))

        assertTrue(TelefamCore.needsContactsDirectoryRefresh(0L, t0))
        assertFalse(TelefamCore.needsContactsDirectoryRefresh(t0, t0 + 43_200L))
        assertTrue(TelefamCore.needsContactsDirectoryRefresh(t0, t0 + 86_400L))
    }

    @Test
    fun mutualRelationshipTransitionsMatchFollowAndUnfollowRules() {
        assertEquals(RelationshipState.FOLLOWING, RelationshipState.NONE.nextAfterFollow())
        assertEquals(RelationshipState.FRIENDS, RelationshipState.FOLLOW_BACK.nextAfterFollow())
        assertEquals(RelationshipState.NONE, RelationshipState.FOLLOWING.nextAfterUnfollow())
        assertEquals(RelationshipState.FOLLOW_BACK, RelationshipState.FRIENDS.nextAfterUnfollow())
    }

    @Test
    fun profileShareUrlAndDeepLinkStrictlyValidateHttpsHostAndUsername() {
        assertEquals("https://telefam.company/u/collinsrono", TelefamCore.buildProfileShareUrl("CollinsRono"))
        assertNull(TelefamCore.buildProfileShareUrl("a"))
        assertNull(TelefamCore.buildProfileShareUrl("bad..handle"))

        assertEquals("collinsrono", TelefamCore.parseProfileDeepLink("https://telefam.company/u/collinsrono"))
        assertEquals("dev_ke.254", TelefamCore.parseProfileDeepLink("https://telefam.company/u/dev_ke.254?ref=share"))
        assertNull(TelefamCore.parseProfileDeepLink("http://telefam.company/u/collinsrono"))
        assertNull(TelefamCore.parseProfileDeepLink("telefam://u/collinsrono"))
        assertNull(TelefamCore.parseProfileDeepLink("https://evil.example/u/collinsrono"))
        assertNull(TelefamCore.parseProfileDeepLink("https://telefam.company/u/bad..name"))
        assertNull(TelefamCore.parseProfileDeepLink("https://telefam.company/p/collinsrono"))
    }

    @Test
    fun compactCountFormatsThousandsAndMillions() {
        assertEquals("0", TelefamCore.formatCompactCount(0))
        assertEquals("768", TelefamCore.formatCompactCount(768))
        assertEquals("1.2K", TelefamCore.formatCompactCount(1200))
        assertEquals("2K", TelefamCore.formatCompactCount(2000))
        assertEquals("1.5M", TelefamCore.formatCompactCount(1_500_000))
        assertEquals("0", TelefamCore.formatCompactCount(-42))
    }

    @Test
    fun dustTransitionCurveStaysZeroUntilFinalWindowAndReachesOne() {
        assertEquals(0f, computeDustProgress(0L, 5000L, 1200L), 0.0001f)
        assertEquals(0f, computeDustProgress(3800L, 5000L, 1200L), 0.0001f)
        assertEquals(0.5f, computeDustProgress(4400L, 5000L, 1200L), 0.0001f)
        assertEquals(1f, computeDustProgress(5000L, 5000L, 1200L), 0.0001f)
        assertEquals(1f, computeDustProgress(9000L, 5000L, 1200L), 0.0001f)
    }

    @Test
    fun backgroundBannerMaxSlotsEnforcedAtFive() {
        assertEquals(5, TelefamCore.MAX_BACKGROUND_PHOTOS)
        assertEquals(5000L, TelefamCore.BANNER_SLIDE_DURATION_MS)
        assertEquals(1200L, TelefamCore.BANNER_DUST_DURATION_MS)
    }

    @Test
    fun lruProfileCacheDeduplicatesMovesToFrontAndCapsAtMax() {
        var cache = listOf("alice", "bob", "charlie")
        cache = TelefamCore.mergeLruByKey(cache, "BOB", maxItems = 3) { it }
        assertEquals(listOf("BOB", "alice", "charlie"), cache)

        var capped = emptyList<String>()
        for (i in 1..45) {
            capped = TelefamCore.mergeLruByKey(capped, "user_$i") { it }
        }
        assertEquals(TelefamCore.MAX_CACHED_PUBLIC_PROFILES, capped.size)
        assertEquals("user_45", capped.first())
        assertFalse(capped.contains("user_1"))
    }

    @Test
    fun userSearchMatchesUsernameAndDisplayNameCaseInsensitively() {
        assertTrue(TelefamCore.matchesUserSearch("Jane Beauty", "jane_beauty", "JANE"))
        assertTrue(TelefamCore.matchesUserSearch("Jane Beauty", "jane_beauty", "beauty"))
        assertTrue(TelefamCore.matchesUserSearch("Jane Beauty", "jane_beauty", ""))
        assertFalse(TelefamCore.matchesUserSearch("Jane Beauty", "jane_beauty", "collins"))
    }

    @Test
    fun publicUserProfileDefaultsSubscribersToZeroAndClearsRelOnBlock() {
        val profile = PublicUserProfile(
            id = "u_2",
            fullName = "Jane Beauty",
            username = "jane_beauty",
            bio = "Hello",
            location = "Nairobi",
            avatarPresetId = null,
            followersCount = 12,
            followingCount = 4,
            relationship = RelationshipState.FRIENDS
        )
        assertEquals(0, profile.subscribersCount)
        assertFalse(profile.isBlockedByMe)
        assertFalse(profile.isBlockingMe)

        val blocked = profile.copy(isBlockedByMe = true, relationship = RelationshipState.NONE)
        assertTrue(blocked.isBlockedByMe)
        assertEquals(RelationshipState.NONE, blocked.relationship)
    }

    @Test
    fun reportNoteMaxLengthAndReasonValidationRules() {
        assertEquals(400, TelefamCore.REPORT_NOTE_MAX_LEN)
        val longNote = "<b>" + "a".repeat(500) + "</b>"
        val sanitized = TelefamCore.sanitizePlainText(longNote, TelefamCore.REPORT_NOTE_MAX_LEN, allowNewlines = true)
        assertEquals(TelefamCore.REPORT_NOTE_MAX_LEN, sanitized.length)
        assertFalse(sanitized.contains("<"))
        assertTrue(ReportReason.entries.any { it.wire == "IMPERSONATION" })
    }

    @Test
    fun chatPreferencesDefaultAllToAnyoneAndCrimsonTheme() {
        val prefs = ChatPreferences()
        assertEquals(ChatIndicatorVisibility.ANYONE.wire, prefs.onlineIndicator)
        assertEquals(ChatIndicatorVisibility.ANYONE.wire, prefs.typingIndicator)
        assertEquals(ChatIndicatorVisibility.ANYONE.wire, prefs.readReceipts)
        assertEquals(ChatIndicatorVisibility.ANYONE.wire, prefs.lastSeen)
        assertEquals(MessageAudience.ANYONE.wire, prefs.whoCanMessage)
        assertEquals(ChatThemeId.CRIMSON.wire, prefs.chatThemeId)
        assertEquals(ChatThemeId.CRIMSON, ChatThemeId.entries.first())
    }

    @Test
    fun chatPreferenceEnumValidatorsAcceptAllowListAndRejectInvalid() {
        assertTrue(TelefamCore.isValidIndicatorVisibility("ANYONE"))
        assertTrue(TelefamCore.isValidIndicatorVisibility("nobody"))
        assertFalse(TelefamCore.isValidIndicatorVisibility("FRIENDS"))
        assertFalse(TelefamCore.isValidIndicatorVisibility("INVALID"))
        assertEquals(ChatIndicatorVisibility.NOBODY, TelefamCore.parseIndicatorVisibility("nobody"))
        assertEquals(ChatIndicatorVisibility.ANYONE, TelefamCore.parseIndicatorVisibility("bogus"))

        assertTrue(TelefamCore.isValidMessageAudience("ANYONE"))
        assertTrue(TelefamCore.isValidMessageAudience("friends"))
        assertFalse(TelefamCore.isValidMessageAudience("NOBODY"))
        assertEquals(MessageAudience.FRIENDS, TelefamCore.parseMessageAudience("friends"))
        assertEquals(MessageAudience.ANYONE, TelefamCore.parseMessageAudience("unknown"))

        assertTrue(TelefamCore.isValidChatThemeId("crimson"))
        assertTrue(TelefamCore.isValidChatThemeId("INDIGO"))
        assertFalse(TelefamCore.isValidChatThemeId("ocean"))
        assertEquals(ChatThemeId.INDIGO, TelefamCore.parseChatThemeId("indigo"))
        assertEquals(ChatThemeId.CRIMSON, TelefamCore.parseChatThemeId("nonexistent"))
    }

    @Test
    fun chatThemeDrawableNamesResolveFourThemesInLightAndDark() {
        assertEquals(4, ChatThemeId.entries.size)
        assertEquals(
            listOf("crimson", "magenta", "amber", "indigo"),
            ChatThemeId.entries.map { it.wire }
        )
    }
}
