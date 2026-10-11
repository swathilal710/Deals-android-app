package com.scampy_hippos.deals.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import at.favre.lib.crypto.bcrypt.BCrypt
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplate
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.nio.charset.StandardCharsets

// Create an extension property for your DataStore instance
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "secure_passcode_prefs")

class PasscodeManager(context: Context) {

    private val appContext = context.applicationContext

    companion object {
        private val KEY_HASHED_PASSCODE = stringPreferencesKey("hashed_passcode")
        private val KEY_FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        private val KEY_LOCKOUT_TIMESTAMP = longPreferencesKey("lockout_timestamp")

        private const val MAX_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L // 30 seconds
    }

    // Handles hardware-backed AES256-GCM encryption/decryption keys via Google Tink
    private val cryptoManager: CryptoManager by lazy { CryptoManager(appContext) }

    suspend fun isPasscodeSet(): Boolean {
        val decryptedHash = getSecureString(KEY_HASHED_PASSCODE)
        return !decryptedHash.isNullOrEmpty()
    }

    /**
     * Hashes the 6-digit passcode and encrypts the resulting hash into the DataStore asynchronously.
     */
    suspend fun savePasscode(passcode: String): Boolean {
        if (passcode.length != 6 || !passcode.all { it.isDigit() }) {
            return false
        }

        val hashed = BCrypt.withDefaults().hashToString(12, passcode.toCharArray())

        setSecureString(KEY_HASHED_PASSCODE, hashed)
        appContext.dataStore.edit { preferences ->
            preferences[KEY_FAILED_ATTEMPTS] = 0
            preferences[KEY_LOCKOUT_TIMESTAMP] = 0L
        }
        return true
    }

    /**
     * Safely reads, decrypts, and verifies the passcode.
     */
    suspend fun verifyPasscode(inputPasscode: String): VerificationResult {
        val preferences = appContext.dataStore.data.first()
        val lockoutTime = preferences[KEY_LOCKOUT_TIMESTAMP] ?: 0L
        val currentTime = System.currentTimeMillis()

        if (lockoutTime > 0 && currentTime < lockoutTime) {
            val remainingMs = lockoutTime - currentTime
            return VerificationResult.LockedOut(remainingMs)
        }

        val storedHash = getSecureString(KEY_HASHED_PASSCODE)
            ?: return VerificationResult.NoPasscodeSet

        val bcryptResult = BCrypt.verifyer().verify(inputPasscode.toCharArray(), storedHash)
        val isMatch = bcryptResult.verified

        return if (isMatch) {
            appContext.dataStore.edit { prefs ->
                prefs[KEY_FAILED_ATTEMPTS] = 0
                prefs[KEY_LOCKOUT_TIMESTAMP] = 0L
            }
            VerificationResult.Success
        } else {
            val currentAttempts = (preferences[KEY_FAILED_ATTEMPTS] ?: 0) + 1

            if (currentAttempts >= MAX_ATTEMPTS) {
                val newLockoutExpiration = System.currentTimeMillis() + LOCKOUT_DURATION_MS
                appContext.dataStore.edit { prefs ->
                    prefs[KEY_FAILED_ATTEMPTS] = currentAttempts
                    prefs[KEY_LOCKOUT_TIMESTAMP] = newLockoutExpiration
                }
                VerificationResult.LockedOut(LOCKOUT_DURATION_MS)
            } else {
                appContext.dataStore.edit { prefs ->
                    prefs[KEY_FAILED_ATTEMPTS] = currentAttempts
                }
                VerificationResult.InvalidPasscode(remainingAttempts = MAX_ATTEMPTS - currentAttempts)
            }
        }
    }

    suspend fun clearPasscode() {
        appContext.dataStore.edit { it.clear() }
    }

    // Helper: Safely retrieves and decrypts a value using Tink
    private suspend fun getSecureString(key: Preferences.Key<String>): String? {
        val encryptedBase64 = appContext.dataStore.data.map { it[key] }.first() ?: return null
        return try {
            cryptoManager.decrypt(encryptedBase64)
        } catch (e: Exception) {
            null // Handle potential decryption errors safely (e.g. key tampering)
        }
    }

    // Helper: Encrypts and writes a value using Tink
    private suspend fun setSecureString(key: Preferences.Key<String>, value: String) {
        val encryptedBase64 = cryptoManager.encrypt(value)
        appContext.dataStore.edit { it[key] = encryptedBase64 }
    }

    sealed interface VerificationResult {
        data object Success : VerificationResult
        data object NoPasscodeSet : VerificationResult
        data class InvalidPasscode(val remainingAttempts: Int) : VerificationResult
        data class LockedOut(val remainingMs: Long) : VerificationResult
    }

    /**
     * Inner helper class managing Tink's hardware key handling infrastructure.
     */
    private class CryptoManager(context: Context) {
        private val aead: Aead

        init {
            AeadConfig.register()
            val keysetHandle = AndroidKeysetManager.Builder()
                .withSharedPref(context, "tink_keyset", "tink_prefs")
                .withKeyTemplate(KeyTemplate.createFrom(PredefinedAeadParameters.AES256_GCM))
                .withMasterKeyUri("android-keystore://passcode_manager_master_key")
                .build()
                .keysetHandle

            aead = keysetHandle.getPrimitive(Aead::class.java)
        }

        fun encrypt(plaintext: String): String {
            val ciphertextBytes = aead.encrypt(plaintext.toByteArray(StandardCharsets.UTF_8), null)
            return android.util.Base64.encodeToString(ciphertextBytes, android.util.Base64.DEFAULT)
        }

        fun decrypt(ciphertextBase64: String): String {
            val ciphertextBytes = android.util.Base64.decode(ciphertextBase64, android.util.Base64.DEFAULT)
            val decryptedBytes = aead.decrypt(ciphertextBytes, null)
            return String(decryptedBytes, StandardCharsets.UTF_8)
        }
    }
}