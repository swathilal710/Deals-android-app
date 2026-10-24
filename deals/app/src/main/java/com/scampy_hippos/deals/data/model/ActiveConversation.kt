package com.scampy_hippos.deals.data.model

data class ActiveConversation(
    val contact: ContactItem,
    val lastMessage: String = "",
    val lastTimestamp: Long = 0L
)
