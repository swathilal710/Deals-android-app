package com.scampy_hippos.deals.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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
    private val cryptoDispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    private val appContext = context.applicationContext

    // Requirement: Kept in memory so it is wiped automatically on a "quick exit"
    @Volatile
    private var failedAttemptsMemory = 0

    companion object {
        private val KEY_HASHED_PASSCODE = stringPreferencesKey("hashed_passcode")
        private val KEY_LOCKOUT_TIMESTAMP = longPreferencesKey("lockout_timestamp")
        private val KEY_HAS_SKIPPED = booleanPreferencesKey("has_skipped_passcode")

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
        failedAttemptsMemory = 0
        appContext.dataStore.edit { preferences ->
            preferences[KEY_LOCKOUT_TIMESTAMP] = 0L
        }
        return@withContext true
    }

    /**
     * Safely reads, decrypts, and verifies the passcode.
     */
    suspend fun verifyPasscode(inputPasscode: String): VerificationResult = withContext(cryptoDispatcher) {
        val preferences = appContext.dataStore.data.first()
        val lockoutTime = preferences[KEY_LOCKOUT_TIMESTAMP] ?: 0L
        val currentTime = System.currentTimeMillis()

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
            failedAttemptsMemory = 0
            appContext.dataStore.edit { prefs ->
                prefs[KEY_LOCKOUT_TIMESTAMP] = 0L
            }
            VerificationResult.Success
        } else {
            failedAttemptsMemory += 1

            if (failedAttemptsMemory >= MAX_ATTEMPTS) {
                val newLockoutExpiration = System.currentTimeMillis() + LOCKOUT_DURATION_MS
                appContext.dataStore.edit { prefs ->
                    prefs[KEY_LOCKOUT_TIMESTAMP] = newLockoutExpiration
                }
                VerificationResult.LockedOut(LOCKOUT_DURATION_MS)
            } else {
                VerificationResult.InvalidPasscode(remainingAttempts = MAX_ATTEMPTS - failedAttemptsMemory)
            }
        }
    }

    /**
     * Requirement Met: Clears everything permanently out of dataStore on logout.
     */
    suspend fun clearPasscode() = withContext(cryptoDispatcher) {
        failedAttemptsMemory = 0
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
        data object Success : VerificationResult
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
        val currentTime = System.currentTimeMillis()
        return if (lockoutTime > 0 && currentTime < lockoutTime) lockoutTime - currentTime else 0L
    }

    /**
     * Exposes the current volatile failed attempts total count to the ViewModel layer.
     */
    fun getFailedAttemptsCount(): Int {
        return failedAttemptsMemory
    }

    /**
     * Clear active volatile failed attempts historical counters completely.
     * Fulfills Requirement: Wiped automatically on a "quick exit" or after successful notice readout.
     */
    fun clearFailedAttemptsMemory() {
        failedAttemptsMemory = 0
    }
}
