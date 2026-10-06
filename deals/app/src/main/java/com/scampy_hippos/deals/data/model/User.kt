package com.scampy_hippos.deals.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["username"], unique = true) // Ensures usernames are also unique across your app
    ]
)

data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val email: String,
    val username: String,
    val password: String, // Note: Production apps should always hash passwords (e.g., via BCrypt)
    val phoneNumber: String? = null
)