package com.scampy_hippos.deals.util

import at.favre.lib.crypto.bcrypt.BCrypt

object PasswordHasher {

    /**
     * Hashes a plain-text password using the BCrypt algorithm.
     *
     * @param plainTextPassword The raw password string entered by the user.
     * @return A secure, 60-character hashed string containing the salt and algorithm version.
     */
    fun hashPassword(plainTextPassword: String): String {
        // A cost factor of 10 balances security and performance on mobile devices.
        // .toCharArray() is safer than passing a String as it minimizes cleartext data in memory.
        return BCrypt.withDefaults().hashToString(10, plainTextPassword.toCharArray())
    }

    /**
     * Verifies if an entered plain-text password matches a previously saved hash.
     *
     * @param plainTextPassword The raw password input to check.
     * @param hashedPasswordFromDb The secure hash retrieved from your Room database.
     * @return True if the password is correct, false otherwise.
     */
    fun verifyPassword(plainTextPassword: String, hashedPasswordFromDb: String): Boolean {
        val result = BCrypt.verifyer().verify(
            plainTextPassword.toCharArray(),
            hashedPasswordFromDb.toCharArray()
        )
        return result.verified
    }
}