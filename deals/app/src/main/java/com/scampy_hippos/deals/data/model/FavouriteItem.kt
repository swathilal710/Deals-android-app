package com.scampy_hippos.deals.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favourites")
data class FavouriteItem(
    @PrimaryKey(autoGenerate = true) val favouriteId: Int = 0,
    val productImage: String,
    val brand: String,
    val title: String,
    val description: String,
    val packageSizing: String,
    val uom: String,
    val pricing: String,
    val category: String = "Other" //Default name
)