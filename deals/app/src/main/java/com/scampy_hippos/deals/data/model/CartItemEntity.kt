package com.scampy_hippos.deals.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_cart")
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ingredientName: String,
    val measure: String,
    val sourceMealTitle: String, // Handy to show the user which recipe this came from
    val isChecked: Boolean = false, // For a checklist UI style
    val addedAtTimestamp: Long = System.currentTimeMillis()
)
