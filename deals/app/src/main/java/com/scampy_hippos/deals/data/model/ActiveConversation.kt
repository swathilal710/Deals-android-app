package com.scampy_hippos.deals.data.model

data class ActiveConversation(
    val contact: ContactItem,
    val lastMessage: String = "",
    val lastTimestamp: Long = 0L
)

// Latest message in a chat room, keyed by contact id before it's paired up with the contact's profile
data class ConversationPreview(
    val lastMessage: String = "",
    val lastTimestamp: Long = 0L
)
