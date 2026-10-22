package com.scampy_hippos.deals.data.model

import java.util.UUID

data class FundCard(
    val id: String = UUID.randomUUID().toString(),
    val cardType: String = "Credit/Debit",
    val title: String,
    val balance: String = "$0.00",
    val expiryDate: String = "None",
    val cardNumber: String = "",
    val pinOrCvv: String = "",
    val categoryFolder: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
