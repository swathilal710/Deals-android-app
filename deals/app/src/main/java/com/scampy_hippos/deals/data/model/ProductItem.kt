package com.scampy_hippos.deals.data.model

import android.content.Context
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.IOException

// --- STEP 1: DATA MODEL ---
@Entity(tableName = "shopping_cart")
data class ProductItem(
    @PrimaryKey(autoGenerate = true) val cartId: Int = 0,
    val productImage: String,
    val brand: String,
    val title: String,
    val description: String,
    val packageSizing: String,
    val uom: String,
    val pricing: String,
    val category: String = "Other"
)

// --- STEP 2: CSV PARSER FUNCTION ---
fun loadProductsFromCsv(context: Context, fileName: String): List<ProductItem> {
    val productList = mutableListOf<ProductItem>()
    try {
        context.assets.open(fileName).bufferedReader().useLines { lines ->
            lines.drop(1).forEach { line ->
                val columns = line.split(",")
                if (columns.size >= 6) {
                    productList.add(
                        ProductItem(
                            // Leave cartId blank (defaults to 0), Room handles auto-generating it upon insertion!
                            productImage = columns[0].trim(),
                            brand = columns[1].trim(),
                            title = columns[2].trim(),
                            description = columns[3].trim(),
                            packageSizing = columns[4].trim(),
                            uom = columns[5].trim(),
                            pricing = columns.getOrNull(6)?.trim() ?: ""
                        )
                    )
                }
            }
        }
    } catch (e: IOException) {
        e.printStackTrace()
    }
    return productList
}