package com.scampy_hippos.deals.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "secure_passcode_prefs")

class PasscodeManager(
    context: Context,
    // Add Dispatchers.Default for computationally heavy cryptographic operations (BCrypt)
    private val cryptoDispatcher: CoroutineDispatcher = Dispatchers.Default,
    // Current time in ms. Tests pass their own so they can move past the lockout without waiting
    private val clock: () -> Long = System::currentTimeMillis
) {

    private val appContext = context.applicationContext

    companion object {
        private val KEY_HASHED_PASSCODE = stringPreferencesKey("hashed_passcode")
        private val KEY_LOCKOUT_TIMESTAMP = longPreferencesKey("lockout_timestamp")
        private val KEY_HAS_SKIPPED = booleanPreferencesKey("has_skipped_passcode")

        // Wrong passcode attempts since the last successful unlock. Saved (not kept in memory) so
        // closing or killing the app can't hide failed attempts from the owner or reset the lockout.
        private val KEY_FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")

        private const val MAX_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L // 30 seconds
    }

    private val cryptoManager: CryptoManager by lazy { CryptoManager(appContext) }

    suspend fun isPasscodeSet(): Boolean = withContext(cryptoDispatcher) {
        val decryptedHash = getSecureString(KEY_HASHED_PASSCODE)
        return@withContext !decryptedHash.isNullOrEmpty()
    }

    /**
     * Hashes the 6-digit passcode and encrypts the resulting hash into the DataStore asynchronously.
     */
    suspend fun savePasscode(passcode: String): Boolean = withContext(cryptoDispatcher) {
        if (passcode.length != 6 || !passcode.all { it.isDigit() }) {
            return@withContext false
        }

        // Safe from main-thread blocking under Dispatchers.Default
        val hashed = BCrypt.withDefaults().hashToString(12, passcode.toCharArray())

        setSecureString(KEY_HASHED_PASSCODE, hashed)
        appContext.dataStore.edit { preferences ->
            preferences[KEY_LOCKOUT_TIMESTAMP] = 0L
            preferences[KEY_FAILED_ATTEMPTS] = 0
        }
        return@withContext true
    }

    /**
     * Safely reads, decrypts, and verifies the passcode.
     */
    suspend fun verifyPasscode(inputPasscode: String): VerificationResult = withContext(cryptoDispatcher) {
        val preferences = appContext.dataStore.data.first()
        val lockoutTime = preferences[KEY_LOCKOUT_TIMESTAMP] ?: 0L
        val currentTime = clock()

        if (lockoutTime > 0 && currentTime < lockoutTime) {
            val remainingMs = lockoutTime - currentTime
            return@withContext VerificationResult.LockedOut(remainingMs)
        }

        val storedHash = getSecureString(KEY_HASHED_PASSCODE)
            ?: return@withContext VerificationResult.NoPasscodeSet

        // BCrypt computation takes ~300ms. Safe here under cryptoDispatcher
        val bcryptResult = BCrypt.verifyer().verify(inputPasscode.toCharArray(), storedHash)
        val isMatch = bcryptResult.verified

        return@withContext if (isMatch) {
            // Report how many wrong guesses came before this unlock, then start counting afresh
            var previousFailedAttempts = 0
            appContext.dataStore.edit { prefs ->
                previousFailedAttempts = prefs[KEY_FAILED_ATTEMPTS] ?: 0
                prefs[KEY_FAILED_ATTEMPTS] = 0
                prefs[KEY_LOCKOUT_TIMESTAMP] = 0L
            }
            VerificationResult.Success(previousFailedAttempts)
        } else {
            // Count and (if needed) lock out in one write, so the two can't get out of step
            var failedAttempts = 0
            var lockedOut = false
            appContext.dataStore.edit { prefs ->
                failedAttempts = (prefs[KEY_FAILED_ATTEMPTS] ?: 0) + 1
                prefs[KEY_FAILED_ATTEMPTS] = failedAttempts
                if (failedAttempts >= MAX_ATTEMPTS) {
                    lockedOut = true
                    prefs[KEY_LOCKOUT_TIMESTAMP] = clock() + LOCKOUT_DURATION_MS
                }
            }

            if (lockedOut) {
                VerificationResult.LockedOut(LOCKOUT_DURATION_MS)
            } else {
                VerificationResult.InvalidPasscode(remainingAttempts = MAX_ATTEMPTS - failedAttempts)
            }
        }
    }

    /**
     * Requirement Met: Clears everything permanently out of dataStore on logout.
     */
    suspend fun clearPasscode() = withContext(cryptoDispatcher) {
        // Also wipes the failed attempt count along with everything else
        appContext.dataStore.edit { it.clear() }
    }

    suspend fun hasSkippedPasscode(): Boolean = withContext(cryptoDispatcher) {
        return@withContext appContext.dataStore.data.map { it[KEY_HAS_SKIPPED] ?: false }.first()
    }

    suspend fun setSkippedPasscode(skipped: Boolean) = withContext(cryptoDispatcher) {
        appContext.dataStore.edit { preferences ->
            preferences[KEY_HAS_SKIPPED] = skipped
        }
    }

    private suspend fun getSecureString(key: Preferences.Key<String>): String? {
        val encryptedBase64 = appContext.dataStore.data.map { it[key] }.first() ?: return null
        return try {
            cryptoManager.decrypt(encryptedBase64)
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun setSecureString(key: Preferences.Key<String>, value: String) {
        val encryptedBase64 = cryptoManager.encrypt(value)
        appContext.dataStore.edit { it[key] = encryptedBase64 }
    }

    sealed interface VerificationResult {
        data class Success(val previousFailedAttempts: Int) : VerificationResult
        data object NoPasscodeSet : VerificationResult
        data class InvalidPasscode(val remainingAttempts: Int) : VerificationResult
        data class LockedOut(val remainingMs: Long) : VerificationResult
    }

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

        // Updated flags to NO_WRAP to strip hidden line breaks
        fun encrypt(plaintext: String): String {
            val ciphertextBytes = aead.encrypt(plaintext.toByteArray(StandardCharsets.UTF_8), null)
            return android.util.Base64.encodeToString(ciphertextBytes, android.util.Base64.NO_WRAP)
        }

        fun decrypt(ciphertextBase64: String): String {
            val ciphertextBytes = android.util.Base64.decode(ciphertextBase64, android.util.Base64.NO_WRAP)
            val decryptedBytes = aead.decrypt(ciphertextBytes, null)
            return String(decryptedBytes, StandardCharsets.UTF_8)
        }
    }

    suspend fun getRemainingLockoutTime(): Long {
        val preferences = appContext.dataStore.data.first()
        val lockoutTime = preferences[KEY_LOCKOUT_TIMESTAMP] ?: 0L
        val currentTime = clock()
        return if (lockoutTime > 0 && currentTime < lockoutTime) lockoutTime - currentTime else 0L
    }

    /**
     * Wrong passcode attempts since the last successful unlock.
     */
    suspend fun getFailedAttemptsCount(): Int =
        appContext.dataStore.data.map { it[KEY_FAILED_ATTEMPTS] ?: 0 }.first()
}
