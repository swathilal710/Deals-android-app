package com.scampy_hippos.deals.data.network

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

data class MessagePayload(
    val messageId: String = UUID.randomUUID().toString(),
    val senderId: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isAnonymous: Boolean = false,
    val recipientRole: String? = null
) {
    // Prefix tag used to identify a location message on the wire
    companion object {
        const val LOCATION_PREFIX = "[LOCATION_SHARE]"
    }

    /**
     * Checks if the message content represents a location share packet.
     */
    val isLocationMessage: Boolean
        get() = text.startsWith(LOCATION_PREFIX)

    /**
     * Parses the raw coordinate string back into a Pair of doubles (Latitude, Longitude).
     * Returns null if parsing fails or data is corrupted.
     */
    fun parseCoordinates(): Pair<Double, Double>? {
        if (!isLocationMessage) return null
        return try {
            // Removes "[LOCATION_SHARE] (" and ")" then splits by the comma
            val cleaned = text.removePrefix("$LOCATION_PREFIX (").removeSuffix(")")
            val parts = cleaned.split(",")
            val lat = parts[0].trim().toDouble()
            val lng = parts[1].trim().toDouble()
            Pair(lat, lng)
        } catch (e: Exception) {
            println("CHAT BACKEND ERROR: Failed to parse coordinates -> ${e.message}")
            null
        }
    }

    fun getFormattedDateTime(): String {
        val messageTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
        val timeString = messageTime.format(timeFormatter)
        val messageDay = messageTime.truncatedTo(ChronoUnit.DAYS)
        val today = now.truncatedTo(ChronoUnit.DAYS)
        val daysBetween = ChronoUnit.DAYS.between(messageDay, today)

        return when (daysBetween) {
            0L -> "Today $timeString"
            1L -> "Yesterday $timeString"
            else -> {
                val dateFormatter = DateTimeFormatter.ofPattern("MMM d")
                val dateString = messageTime.format(dateFormatter)
                "$dateString, $timeString"
            }
        }
    }
}
