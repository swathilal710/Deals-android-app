package com.scampy_hippos.deals.data.model

data class CartItem(
    val productId: String,
    val productName: String,
    val price: Double,
    var quantity: Int
)