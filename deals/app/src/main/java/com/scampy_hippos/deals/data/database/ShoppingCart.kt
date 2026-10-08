package com.scampy_hippos.deals.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_cart")
data class CartItem(
    @PrimaryKey val productId: String,
    val productName: String,
    val price: Double,
    var quantity: Int,
    val imageUrl: String
)