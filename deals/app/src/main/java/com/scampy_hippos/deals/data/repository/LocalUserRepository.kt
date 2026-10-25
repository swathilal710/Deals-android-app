package com.scampy_hippos.deals.data.repository

import javax.inject.Inject
import com.scampy_hippos.deals.data.database.UserDao
import com.scampy_hippos.deals.data.model.User
import com.scampy_hippos.deals.util.PasswordHasher

class LocalUserRepository @Inject constructor(private val userDao: UserDao) {

    /**
     * Hashes the password first, then attempts to register the user.
     * @return The unique row ID (Long), or -1L if the email is already taken.
     */
    //suspend fun registerUser(email: String, plainTextPassword: String): Long {
        // 1. Encrypt the password before it ever touches your data entity
        //val hashedPassword = PasswordHasher.hashPassword(plainTextPassword)

        // 2. Build the User entity using the secure hash
        //val userWithHash = User(email = email, password = hashedPassword)

        // 3. Save it to the database using Room
        //return userDao.registerUser(userWithHash)
    //}

    /**
     * Fetches the user by email and cryptographically verifies the password hash.
     * @return The User object if credentials match, or null if invalid/not found.
     */
    suspend fun login(email: String, plainTextPassword: String): User? {
        // 1. Fetch the user profile by email only
        val user = userDao.getUserByEmail(email) ?: return null

        // 2. Verify that the entered plain-text password matches the database hash
        val isPasswordCorrect = PasswordHasher.verifyPassword(plainTextPassword, user.password)

        // 3. Return the user if correct, or null if incorrect
        return if (isPasswordCorrect) user else null
    }
}
