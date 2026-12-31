package com.aistudio.wasel.core.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aistudio.wasel.core.model.UserDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.waselSessionStore by preferencesDataStore(name = "wasel_secure_session")

data class StoredSession(
    val token: String,
    val user: UserDto,
)

/**
 * Encrypts the bearer JWT with an AndroidKeyStore AES-256/GCM key before storing in DataStore.
 * Never stores plaintext credentials or secrets on disk.
 */
class TokenStore(private val context: Context) {

    private object Keys {
        val TOKEN_CIPHER = stringPreferencesKey("token_cipher_b64")
        val TOKEN_IV = stringPreferencesKey("token_iv_b64")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_PHONE = stringPreferencesKey("user_phone")
        val USER_ROLE = stringPreferencesKey("user_role")
    }

    val sessionFlow: Flow<StoredSession?> = context.waselSessionStore.data.map { prefs ->
        val cipherB64 = prefs[Keys.TOKEN_CIPHER] ?: return@map null
        val ivB64 = prefs[Keys.TOKEN_IV] ?: return@map null
        val token = decrypt(cipherB64, ivB64) ?: return@map null
        StoredSession(
            token = token,
            user = UserDto(
                id = prefs[Keys.USER_ID].orEmpty(),
                name = prefs[Keys.USER_NAME].orEmpty(),
                email = prefs[Keys.USER_EMAIL].orEmpty(),
                phone = prefs[Keys.USER_PHONE].orEmpty(),
                role = prefs[Keys.USER_ROLE].orEmpty(),
            ),
        )
    }

    @Volatile
    private var cachedToken: String? = null

    suspend fun currentToken(): String? {
        cachedToken?.let { return it }
        val loaded = sessionFlow.first()?.token
        cachedToken = loaded
        return loaded
    }

    fun peekToken(): String? = cachedToken

    suspend fun saveSession(token: String, user: UserDto) {
        val (cipherB64, ivB64) = encrypt(token)
        cachedToken = token
        context.waselSessionStore.edit { prefs ->
            prefs[Keys.TOKEN_CIPHER] = cipherB64
            prefs[Keys.TOKEN_IV] = ivB64
            prefs[Keys.USER_ID] = user.id
            prefs[Keys.USER_NAME] = user.name
            prefs[Keys.USER_EMAIL] = user.email
            prefs[Keys.USER_PHONE] = user.phone
            prefs[Keys.USER_ROLE] = user.role
        }
    }

    suspend fun clear() {
        cachedToken = null
        context.waselSessionStore.edit { it.clear() }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plaintext: String): Pair<String, String> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP) to
            Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
    }

    private fun decrypt(cipherB64: String, ivB64: String): String? {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(Base64.decode(cipherB64, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "wasel_jwt_aes_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
