package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.network.LocationPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class LocationPayloadTest {

    private val now = 1_800_000_000_000L
    private val minute = 60_000L

    private fun sentMinutesAgo(minutes: Long) =
        LocationPayload(updatedAt = Date(now - minutes * minute))

    @Test
    fun recentLocationIsLive() {
        assertEquals("Live", sentMinutesAgo(0).getMinutesAgoStatus(now))
        assertEquals("Live", sentMinutesAgo(2).getMinutesAgoStatus(now))
    }

    @Test
    fun olderLocationsShowMinutesHoursAndDays() {
        assertEquals("Last seen 5 minutes ago", sentMinutesAgo(5).getMinutesAgoStatus(now))
        assertEquals("Last seen 1 hour ago", sentMinutesAgo(90).getMinutesAgoStatus(now))
        assertEquals("Last seen 3 hours ago", sentMinutesAgo(3 * 60).getMinutesAgoStatus(now))
        assertEquals("Last seen 1 day ago", sentMinutesAgo(30 * 60).getMinutesAgoStatus(now))
        assertEquals("Last seen 4 days ago", sentMinutesAgo(4 * 24 * 60).getMinutesAgoStatus(now))
    }

    @Test
    fun serverTimeWinsOverSenderClock() {
        // Sender's clock says "just now" but the server received it 10 minutes ago
        val payload = LocationPayload(timestamp = now, updatedAt = Date(now - 10 * minute))
        assertEquals("Last seen 10 minutes ago", payload.getMinutesAgoStatus(now))
    }

    @Test
    fun fallsBackToSenderClockWhilePending() {
        val payload = LocationPayload(timestamp = now - 10 * minute, updatedAt = null)
        assertEquals("Last seen 10 minutes ago", payload.getMinutesAgoStatus(now))
    }

    @Test
    fun futureTimestampCountsAsLive() {
        val payload = LocationPayload(timestamp = now + 5 * minute)
        assertEquals("Live", payload.getMinutesAgoStatus(now))
    }

    @Test
    fun coordinateValidation() {
        assertTrue(LocationPayload.isValidCoordinate(53.5461, -113.4938))
        assertFalse(LocationPayload.isValidCoordinate(91.0, 0.0))
        assertFalse(LocationPayload.isValidCoordinate(0.0, -181.0))
        assertFalse(LocationPayload.isValidCoordinate(Double.NaN, 0.0))
    }
}
