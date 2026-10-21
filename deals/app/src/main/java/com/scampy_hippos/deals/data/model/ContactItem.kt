package com.scampy_hippos.deals.data.model

enum class ContactStatus {
    TRUSTED,
    PENDING_RECEIVED, // Inbound request waiting for me to accept
    PENDING_SENT      // Outbound request I sent waiting for them
}

data class ContactItem(
    val id: String,
    val username: String,
    val name: String = "",
    val initials: String = "",
    val status: ContactStatus = ContactStatus.TRUSTED,
    val isSafeToStay: Boolean = true
) {
    val isTrusted: Boolean get() = status == ContactStatus.TRUSTED
    val isPending: Boolean get() = status != ContactStatus.TRUSTED
    val canAccept: Boolean get() = status == ContactStatus.PENDING_RECEIVED
}
