package com.scampy_hippos.deals

import com.scampy_hippos.deals.ui.location.sharingStatusText
import org.junit.Assert.assertEquals
import org.junit.Test

/** The line under Safety Net's "Share my location" switch. */
class SafetyNetStatusTest {

    @Test
    fun `off says nothing is shared, whoever is ticked`() {
        assertEquals("Off - your location isn't shared", sharingStatusText(isSharing = false, sharedWithCount = 0))
        assertEquals("Off - your location isn't shared", sharingStatusText(isSharing = false, sharedWithCount = 3))
    }

    @Test
    fun `on with nobody ticked warns that nobody can see you`() {
        assertEquals("On - but no contacts are ticked, so nobody can see you", sharingStatusText(isSharing = true, sharedWithCount = 0))
    }

    @Test
    fun `on counts the ticked contacts`() {
        assertEquals("On - 1 contact can see you while the app is open", sharingStatusText(isSharing = true, sharedWithCount = 1))
        assertEquals("On - 4 contacts can see you while the app is open", sharingStatusText(isSharing = true, sharedWithCount = 4))
    }
}
