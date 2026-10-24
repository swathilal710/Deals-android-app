package com.scampy_hippos.deals.data.network

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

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

    // Estimated accuracy radius in metres (0 = unknown)
    val accuracy: Float = 0f,

    // When the device captured the fix, by the sender's clock (can be wrong if their clock is off)
    val timestamp: Long = System.currentTimeMillis(),

    // Filled in by Firestore when the write reaches the server - trusted for "last seen".
    // Null while the write is still pending locally.
    @ServerTimestamp
    val updatedAt: Date? = null
) {
    /**
     * "Live", or how long ago this location arrived. Sharing sends at least every couple of
     * minutes, so anything within LIVE_WINDOW_MILLIS still counts as live.
     */
    fun getMinutesAgoStatus(nowMillis: Long = System.currentTimeMillis()): String {
        val sentAt = updatedAt?.time ?: timestamp
        val diffMinutes = ((nowMillis - sentAt).coerceAtLeast(0) / 60_000).toInt()

        return when {
            nowMillis - sentAt < LIVE_WINDOW_MILLIS -> "Live"
            diffMinutes < 60 -> "Last seen $diffMinutes minutes ago"
            diffMinutes < 120 -> "Last seen 1 hour ago"
            diffMinutes < 24 * 60 -> "Last seen ${diffMinutes / 60} hours ago"
            diffMinutes < 48 * 60 -> "Last seen 1 day ago"
            else -> "Last seen ${diffMinutes / (24 * 60)} days ago"
        }
    }

    companion object {
        const val LIVE_WINDOW_MILLIS = 3 * 60_000L

        fun isValidCoordinate(latitude: Double, longitude: Double): Boolean =
            latitude.isFinite() && longitude.isFinite() &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0
    }
}
