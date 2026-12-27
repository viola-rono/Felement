package com.telefam.company.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.telefam.company.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.telefamPrefs by preferencesDataStore(name = "telefam_secure_prefs")

/**
 * Stores auth tokens, rotation metadata, and cached profile details encrypted via
 * Android Keystore AES-256-GCM so users stay signed in across restarts and offline launches.
 * Theme preference is stored unencrypted in DataStore.
 */
class EncryptedSessionStore(private val context: Context) {
    private val keyAlias = "telefam_session_aes_key"
    private val accessKey = stringPreferencesKey("enc_access_token")
    private val refreshKey = stringPreferencesKey("enc_refresh_token")
    private val expiresKey = stringPreferencesKey("enc_access_exp")
    private val refreshExpiresKey = stringPreferencesKey("enc_refresh_exp")
    private val familyKey = stringPreferencesKey("enc_token_family")
    private val lastRotatedKey = stringPreferencesKey("enc_last_rotated")
    private val userIdKey = stringPreferencesKey("enc_user_id")
    private val completedKey = stringPreferencesKey("profile_completed_flag")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val localProfileJsonKey = stringPreferencesKey("enc_profile_json")
    private val contactsCacheJsonKey = stringPreferencesKey("enc_contacts_json")
    private val contactsLastDirSyncKey = stringPreferencesKey("enc_contacts_dir_sync")
    private val contactsLastSuggestSyncKey = stringPreferencesKey("enc_contacts_suggest_sync")
    private val contactsHitsKey = stringPreferencesKey("enc_contacts_hits")
    private val publicProfilesCacheKey = stringPreferencesKey("enc_public_profiles_json")
    private val chatPrefsKey = stringPreferencesKey("enc_chat_prefs_json")

    val themeMode: Flow<ThemeMode> = context.telefamPrefs.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[themeKey] ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.telefamPrefs.edit { it[themeKey] = mode.name }
    }

    suspend fun saveTokens(
        accessToken: String,
        refreshToken: String,
        expiresAtEpochSec: Long,
        userId: String,
        profileCompleted: Boolean,
        refreshExpiresAtEpochSec: Long = (System.currentTimeMillis() / 1000L) + 2_592_000L,
        familyId: String = java.util.UUID.randomUUID().toString(),
        lastRotatedEpochSec: Long = System.currentTimeMillis() / 1000L
    ) {
        context.telefamPrefs.edit { prefs ->
            prefs[accessKey] = encrypt(accessToken)
            prefs[refreshKey] = encrypt(refreshToken)
            prefs[expiresKey] = encrypt(expiresAtEpochSec.toString())
            prefs[refreshExpiresKey] = encrypt(refreshExpiresAtEpochSec.toString())
            prefs[familyKey] = encrypt(familyId)
            prefs[lastRotatedKey] = encrypt(lastRotatedEpochSec.toString())
            prefs[userIdKey] = encrypt(userId)
            prefs[completedKey] = if (profileCompleted) "1" else "0"
        }
    }

    suspend fun saveProfileSnapshot(json: String, completed: Boolean) {
        context.telefamPrefs.edit { prefs ->
            prefs[localProfileJsonKey] = encrypt(json)
            prefs[completedKey] = if (completed) "1" else "0"
        }
    }

    suspend fun readSession(): StoredSession? {
        val prefs = context.telefamPrefs.data.first()
        val encAccess = prefs[accessKey] ?: return null
        val encRefresh = prefs[refreshKey] ?: return null
        val encExp = prefs[expiresKey] ?: return null
        val encUid = prefs[userIdKey] ?: return null
        val now = System.currentTimeMillis() / 1000L
        return runCatching {
            StoredSession(
                accessToken = decrypt(encAccess),
                refreshToken = decrypt(encRefresh),
                expiresAtEpochSec = decrypt(encExp).toLong(),
                refreshExpiresAtEpochSec = prefs[refreshExpiresKey]?.let { decrypt(it).toLong() } ?: (now + 2_592_000L),
                familyId = prefs[familyKey]?.let(::decrypt).orEmpty(),
                lastRotatedEpochSec = prefs[lastRotatedKey]?.let { decrypt(it).toLong() } ?: now,
                userId = decrypt(encUid),
                profileCompleted = prefs[completedKey] == "1",
                profileJson = prefs[localProfileJsonKey]?.let(::decrypt)
            )
        }.getOrNull()
    }

    suspend fun clearSession() {
        context.telefamPrefs.edit { prefs ->
            prefs.remove(accessKey)
            prefs.remove(refreshKey)
            prefs.remove(expiresKey)
            prefs.remove(refreshExpiresKey)
            prefs.remove(familyKey)
            prefs.remove(lastRotatedKey)
            prefs.remove(userIdKey)
            prefs.remove(completedKey)
            prefs.remove(localProfileJsonKey)
            prefs.remove(contactsCacheJsonKey)
            prefs.remove(contactsLastDirSyncKey)
            prefs.remove(contactsLastSuggestSyncKey)
            prefs.remove(contactsHitsKey)
            prefs.remove(publicProfilesCacheKey)
            prefs.remove(chatPrefsKey)
        }
    }

    suspend fun saveContactsCache(json: String, dirSyncSec: Long, suggestSyncSec: Long) {
        context.telefamPrefs.edit { prefs ->
            prefs[contactsCacheJsonKey] = encrypt(json)
            prefs[contactsLastDirSyncKey] = encrypt(dirSyncSec.toString())
            prefs[contactsLastSuggestSyncKey] = encrypt(suggestSyncSec.toString())
        }
    }

    suspend fun readContactsCache(): CachedContactsMeta {
        val prefs = context.telefamPrefs.data.first()
        return runCatching {
            CachedContactsMeta(
                json = prefs[contactsCacheJsonKey]?.let(::decrypt),
                lastDirSyncSec = prefs[contactsLastDirSyncKey]?.let { decrypt(it).toLongOrNull() } ?: 0L,
                lastSuggestSyncSec = prefs[contactsLastSuggestSyncKey]?.let { decrypt(it).toLongOrNull() } ?: 0L
            )
        }.getOrDefault(CachedContactsMeta())
    }

    suspend fun readContactsHitTimestamps(): List<Long> {
        val prefs = context.telefamPrefs.data.first()
        val raw = prefs[contactsHitsKey]?.let { runCatching { decrypt(it) }.getOrNull() }.orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(',').mapNotNull { it.toLongOrNull() }
    }

    suspend fun saveContactsHitTimestamps(timestamps: List<Long>) {
        val encoded = timestamps.joinToString(",")
        context.telefamPrefs.edit { prefs ->
            prefs[contactsHitsKey] = encrypt(encoded)
        }
    }

    suspend fun savePublicProfilesCache(json: String) {
        context.telefamPrefs.edit { prefs ->
            prefs[publicProfilesCacheKey] = encrypt(json)
        }
    }

    suspend fun readPublicProfilesCache(): String? {
        val prefs = context.telefamPrefs.data.first()
        return prefs[publicProfilesCacheKey]?.let { runCatching { decrypt(it) }.getOrNull() }
    }

    suspend fun saveChatPreferences(json: String) {
        context.telefamPrefs.edit { prefs ->
            prefs[chatPrefsKey] = encrypt(json)
        }
    }

    suspend fun readChatPreferences(): String? {
        val prefs = context.telefamPrefs.data.first()
        return prefs[chatPrefsKey]?.let { runCatching { decrypt(it) }.getOrNull() }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(keyAlias, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP)
    }

    private fun decrypt(payload: String): String {
        val parts = payload.split(':')
        require(parts.size == 2)
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ct = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }
}

data class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSec: Long,
    val refreshExpiresAtEpochSec: Long,
    val familyId: String,
    val lastRotatedEpochSec: Long,
    val userId: String,
    val profileCompleted: Boolean,
    val profileJson: String?
)

data class CachedContactsMeta(
    val json: String? = null,
    val lastDirSyncSec: Long = 0L,
    val lastSuggestSyncSec: Long = 0L
)
