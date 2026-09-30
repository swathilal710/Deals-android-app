package com.scampy_hippos.deals.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.scampy_hippos.deals.data.model.User

@Dao
interface UserDao {
    // Returns row ID if successful, or -1/error if email conflict occurs
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun registerUser(user: User): Long

    // Returns the User object if credentials match, or null if invalid
    @Query("SELECT * FROM users WHERE email = :email AND password = :password LIMIT 1")
    suspend fun login(email: String, password: String): User?
}