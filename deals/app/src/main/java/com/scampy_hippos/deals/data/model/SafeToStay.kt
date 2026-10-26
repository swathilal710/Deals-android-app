package com.scampy_hippos.deals.data.model

enum class SafeToStayStatus {
    NOT_SET,   // The contact hasn't chosen (or cleared it) - never treated as safe
    SAFE,
    NOT_SAFE
}

// A contact's "safe to stay" answer, from safety_status/{uid}
data class SafeToStay(
    val status: SafeToStayStatus = SafeToStayStatus.NOT_SET,
    val updatedAtMillis: Long? = null
) {
    // "Updated just now", "Updated 5m ago", "Updated 3h ago", "Updated 2d ago"
    fun updatedText(nowMillis: Long = System.currentTimeMillis()): String? {
        val updated = updatedAtMillis ?: return null
        val minutes = ((nowMillis - updated) / 60_000).coerceAtLeast(0)
        return when {
            minutes < 1 -> "Updated just now"
            minutes < 60 -> "Updated ${minutes}m ago"
            minutes < 24 * 60 -> "Updated ${minutes / 60}h ago"
            else -> "Updated ${minutes / (24 * 60)}d ago"
        }
    }
}
