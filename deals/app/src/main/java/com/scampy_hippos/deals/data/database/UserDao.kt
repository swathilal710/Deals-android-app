package com.scampy_hippos.deals.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.scampy_hippos.deals.data.model.User

@Dao
@JvmSuppressWildcards
interface UserDao {

    /**
     * Attempts to insert a new user profile.
     * Returns the unique row ID if successful, or -1 if the email already exists.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun registerUser(user: User): Long

    /**
     * Looks up a user purely by their unique email address.
     * Returns the User object if found, or null if no such email exists.
     */
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): User?
}