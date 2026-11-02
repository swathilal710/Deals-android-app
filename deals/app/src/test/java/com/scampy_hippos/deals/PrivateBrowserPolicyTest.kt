package com.scampy_hippos.deals

import com.scampy_hippos.deals.ui.browser.PrivateBrowserPolicy
import com.scampy_hippos.deals.ui.browser.PrivateBrowserPolicy.Decision
import com.scampy_hippos.deals.ui.browser.canadianBankLinks
import com.scampy_hippos.deals.ui.browser.edmontonShelterDirectoryLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which links the private browser opens, and what it shows as the site's address. */
class PrivateBrowserPolicyTest {

    @Test
    fun `secure pages open`() {
        assertEquals(Decision.LOAD, PrivateBrowserPolicy.decide("https://www.rbcroyalbank.com/"))
        assertEquals(Decision.LOAD, PrivateBrowserPolicy.decide("HTTPS://secure.example.ca/login?x=1"))
    }

    @Test
    fun `unencrypted pages are refused`() {
        assertEquals(Decision.BLOCK_INSECURE, PrivateBrowserPolicy.decide("http://www.td.com/"))
    }

    @Test
    fun `phone links open the dialer with the number`() {
        assertEquals(Decision.DIAL, PrivateBrowserPolicy.decide("tel:780-424-5875"))
        assertEquals("780-424-5875", PrivateBrowserPolicy.phoneNumber("tel:780-424-5875"))
        assertEquals("+18663313933", PrivateBrowserPolicy.phoneNumber("TEL:+18663313933"))
        assertNull(PrivateBrowserPolicy.blockedMessage(Decision.DIAL))
    }

    @Test
    fun `only phone links have a number to dial`() {
        assertNull(PrivateBrowserPolicy.phoneNumber("https://www.td.com/"))
        assertNull(PrivateBrowserPolicy.phoneNumber("tel:"))
        assertNull(PrivateBrowserPolicy.phoneNumber("mailto:help@bank.ca"))
    }

    @Test
    fun `links that would open another app are refused`() {
        listOf(
            "mailto:help@bank.ca",
            "intent://scan/#Intent;scheme=zxing;end",
            "market://details?id=com.bank.app",
            "file:///sdcard/statement.pdf",
            "javascript:alert(1)",
            "no-scheme-at-all"
        ).forEach { assertEquals(it, Decision.BLOCK_EXTERNAL, PrivateBrowserPolicy.decide(it)) }
    }

    @Test
    fun `refused links explain why, allowed ones don't`() {
        assertNull(PrivateBrowserPolicy.blockedMessage(Decision.LOAD))
        assertNotNull(PrivateBrowserPolicy.blockedMessage(Decision.BLOCK_INSECURE))
        assertNotNull(PrivateBrowserPolicy.blockedMessage(Decision.BLOCK_EXTERNAL))
    }

    @Test
    fun `the address shows the real site without www`() {
        assertEquals("rbcroyalbank.com", PrivateBrowserPolicy.displayHost("https://www.RBCRoyalBank.com/path?q=1"))
        assertEquals("secure.scotiabank.com", PrivateBrowserPolicy.displayHost("https://secure.scotiabank.com/login"))
    }

    @Test
    fun `a look-alike address shows its real host`() {
        // user@host tricks: the part before @ is not the site
        assertEquals("evil.example", PrivateBrowserPolicy.displayHost("https://www.td.com@evil.example/login"))
    }

    @Test
    fun `unreadable addresses show nothing rather than crashing`() {
        assertEquals("", PrivateBrowserPolicy.displayHost("not a url"))
        assertEquals("", PrivateBrowserPolicy.displayHost(""))
    }

    @Test
    fun `the shelter directory is a secure page`() {
        assertEquals(Decision.LOAD, PrivateBrowserPolicy.decide(edmontonShelterDirectoryLink.url))
        assertEquals("domesticshelters.org", PrivateBrowserPolicy.displayHost(edmontonShelterDirectoryLink.url))
    }

    @Test
    fun `every bank link is a secure page`() {
        assertTrue(canadianBankLinks.isNotEmpty())
        canadianBankLinks.forEach {
            assertEquals(it.name, Decision.LOAD, PrivateBrowserPolicy.decide(it.url))
            assertTrue(it.name, PrivateBrowserPolicy.displayHost(it.url).isNotEmpty())
        }
    }
}
