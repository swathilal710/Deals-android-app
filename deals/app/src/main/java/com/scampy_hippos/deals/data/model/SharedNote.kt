package com.scampy_hippos.deals.data.model

/**
 * A copy of one of the owner's notes, shared with one Trusted User.
 * Stored at shared_notes/{noteId}_{recipientId}. It's a snapshot taken when shared;
 * deleting the original note removes every shared copy.
 */
data class SharedNote(
    val id: String = "",
    val ownerId: String = "",
    val recipientId: String = "",
    val noteId: String = "",
    val title: String = "",
    val content: String = "",
    val createdAtMillis: Long? = null
)
