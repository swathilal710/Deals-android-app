package com.scampy_hippos.deals.data.model

/**
 * The signed-in user's own private details about a contact (stored in users/{me}/notes/{contactId}).
 * Only the owner can read these - the contact never sees what name, number or notes you saved.
 * A blank name means "use the contact's own display name".
 */
data class ContactInfo(
    val name: String = "",
    val phone: String = "",
    val notes: String = ""
)
