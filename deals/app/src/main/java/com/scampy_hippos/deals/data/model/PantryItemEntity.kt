package com.scampy_hippos.deals.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pantry_items")
data class PantryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ingredientName: String,
    val quantity: String, // e.g., "2 lbs", "3 bags", "Leftovers"
    val addedAtTimestamp: Long = System.currentTimeMillis()
)
