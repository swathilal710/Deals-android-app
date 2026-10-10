package com.scampy_hippos.deals.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_cart")
data class ProductItem(
    val productImage: String,
    val brand: String,
    val title: String,
    val description: String,
    val packageSizing: String,
    val uom: String,
    val pricing: String
)