package com.scampy_hippos.deals.data.model

data class ContactItem(
    val id: String,
    val username: String,
    val name: String = "",
    val initials: String = "",
    val isTrusted: Boolean = true
)
