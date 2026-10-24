package com.scampy_hippos.deals.data.model

enum class SupportConversationStatus {
    UNASSIGNED, // No support staff were available, waiting in the queue to be claimed
    OPEN,       // Delegated to a support staff member
    CLOSED
}

/**
 * An anonymous support thread between a User/Trusted User and Support Staff.
 * Deliberately holds no reference to the requester's uid - ownership only lives under
 * users/{uid}/support_conversations, so support staff can never trace a thread back to a person.
 */
data class SupportConversation(
    val id: String = "",
    val anonymousAlias: String = "",
    val assignedStaffId: String? = null,
    val status: SupportConversationStatus = SupportConversationStatus.UNASSIGNED,
    val createdAt: Long = 0L,
    val lastMessage: String = "",
    val lastTimestamp: Long = 0L
)
