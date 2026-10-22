package com.scampy_hippos.deals.data.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class CheckInRequest(
    val id: String = "",
    val requesterId: String = "",
    val responderId: String = "",
    val status: String = "pending", // pending, completed, expired

    @ServerTimestamp
    val timestamp: Date? = null // Firestore handles server-side timing best with Date objects
)
