package com.scampy_hippos.deals.ui.browser

import java.net.URI

/** Which pages the private browser will open. Kept free of Android classes so it can be unit tested. */
object PrivateBrowserPolicy {

    enum class Decision {
        LOAD,
        /** Plain http - a bank page should never be unencrypted */
        BLOCK_INSECURE,
        /** tel: - opens the phone app with the number filled in; the person still chooses to call */
        DIAL,
        /** mailto:, intent:, market: and the like - would leave the app (and leave a trace elsewhere) */
        BLOCK_EXTERNAL
    }

    fun decide(url: String): Decision = when (url.substringBefore(':', "").trim().lowercase()) {
        "https" -> Decision.LOAD
        "http" -> Decision.BLOCK_INSECURE
        "tel" -> Decision.DIAL
        else -> Decision.BLOCK_EXTERNAL
    }

    /** The number in a tel: link ("tel:780-424-5875" -> "780-424-5875"), or null if there isn't one. */
    fun phoneNumber(url: String): String? {
        if (decide(url) != Decision.DIAL) return null
        return url.substringAfter(':').substringBefore('?').trim().takeIf { number -> number.any { it.isDigit() } }
    }

    /** What the user sees under the title so they can check they're on the real site, e.g. "rbcroyalbank.com". */
    fun displayHost(url: String): String {
        val host = try {
            URI(url).host
        } catch (_: Exception) {
            null
        } ?: return ""
        return host.lowercase().removePrefix("www.")
    }

    /** The message shown when a link is refused, or null if it was allowed. */
    fun blockedMessage(decision: Decision): String? = when (decision) {
        Decision.LOAD, Decision.DIAL -> null
        Decision.BLOCK_INSECURE -> "That page isn't secure, so it wasn't opened."
        Decision.BLOCK_EXTERNAL -> "That link would open another app, so it wasn't opened."
    }

    const val DOWNLOAD_BLOCKED_MESSAGE = "Downloads are turned off here so nothing is saved on this phone."
}
