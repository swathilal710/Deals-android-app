package com.scampy_hippos.deals.data.network

import java.util.UUID

/**
 * Data architecture representing a user's location transmission.
 * Note: All properties include default values, which is a strict requirement
 * for Firebase to automatically serialize and deserialize the data object.
 */
data class LocationPayload(
    // Unique identifier for the user sharing their tracking data
    val userId: String = "",

    // Precise physical coordinates
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,

    // Unix timestamp capturing exactly when the coordinates were recorded
    val timestamp: Long = System.currentTimeMillis()
)