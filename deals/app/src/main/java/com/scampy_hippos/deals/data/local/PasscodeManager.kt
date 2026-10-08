package com.scampy_hippos.deals.data.local

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
// Import your specific bcrypt library lines:
import at.favre.lib.crypto.bcrypt.BCrypt

class PasscodeManager(context: Context) {

    companion object {
        private const val PREFS_FILE_NAME = "secure_passcode_prefs"
        private const val KEY_HASHED_PASSCODE = "hashed_passcode"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_TIMESTAMP = "lockout_timestamp"

        private const val MAX_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L // 30 seconds
    }

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        PREFS_FILE_NAME,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun isPasscodeSet(): Boolean {
        return prefs.contains(KEY_HASHED_PASSCODE)
    }

    /**
     * Hashes the 6-digit passcode using at.favre.lib bcrypt syntax.
     */
    fun savePasscode(passcode: String): Boolean {
        if (passcode.length != 6 || !passcode.all { it.isDigit() }) {
            return false
        }

        // at.favre.lib syntax: cost factor 12 is recommended for modern security
        val hashed = BCrypt.withDefaults().hashToString(12, passcode.toCharArray())

        prefs.edit()
            .putString(KEY_HASHED_PASSCODE, hashed)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_TIMESTAMP, 0L)
            .apply()
        return true
    }

    /**
     * Verifies the user's input against the stored at.favre.lib bcrypt hash.
     */
    fun verifyPasscode(inputPasscode: String): VerificationResult {
        val lockoutTime = prefs.getLong(KEY_LOCKOUT_TIMESTAMP, 0L)
        val currentTime = System.currentTimeMillis()

        if (lockoutTime > 0 && currentTime < lockoutTime) {
            val remainingMs = lockoutTime - currentTime
            return VerificationResult.LockedOut(remainingMs)
        }

        val storedHash = prefs.getString(KEY_HASHED_PASSCODE, null)
            ?: return VerificationResult.NoPasscodeSet

        // at.favre.lib syntax: verify returning a result object
        val bcryptResult = BCrypt.verifyer().verify(inputPasscode.toCharArray(), storedHash)
        val isMatch = bcryptResult.verified

        return if (isMatch) {
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_TIMESTAMP, 0L)
                .apply()
            VerificationResult.Success
        } else {
            val currentAttempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, currentAttempts)

            if (currentAttempts >= MAX_ATTEMPTS) {
                val newLockoutExpiration = System.currentTimeMillis() + LOCKOUT_DURATION_MS
                editor.putLong(KEY_LOCKOUT_TIMESTAMP, newLockoutExpiration)
                editor.apply()
                VerificationResult.LockedOut(LOCKOUT_DURATION_MS)
            } else {
                editor.apply()
                VerificationResult.InvalidPasscode(remainingAttempts = MAX_ATTEMPTS - currentAttempts)
            }
        }
    }

    fun clearPasscode() {
        prefs.edit().clear().apply()
    }

    sealed interface VerificationResult {
        object Success : VerificationResult
        object NoPasscodeSet : VerificationResult
        data class InvalidPasscode(val remainingAttempts: Int) : VerificationResult
        data class LockedOut(val remainingMs: Long) : VerificationResult
    }
}