package com.scampy_hippos.deals.data.repository

import android.content.Context
import com.scampy_hippos.deals.data.database.CartDao
import com.scampy_hippos.deals.data.database.FavouriteDao
import com.scampy_hippos.deals.data.model.FavouriteItem
import com.scampy_hippos.deals.data.model.ProductItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.IOException

class CartRepository(
    private val context: Context,
    private val cartDao: CartDao,
    private val favouriteDao: FavouriteDao
) {

    // --- ROOM DATABASE OPERATIONS ---

    /**
     * Observes the list of items currently added to the shopping cart.
     * Room automatically updates this Flow whenever the database changes.
     */
    val cartItems: Flow<List<ProductItem>> = cartDao.getCartItems()

    /**
     * Adds an item to the shopping cart or updates it if it exists.
     */
    suspend fun addItemToCart(productItem: ProductItem) {
        withContext(Dispatchers.IO) {
            cartDao.insertOrUpdateItem(productItem)
        }
    }

    /**
     * Removes an item from the shopping cart.
     */
    suspend fun removeItemFromCart(productItem: ProductItem) {
        withContext(Dispatchers.IO) {
            cartDao.removeCartItem(productItem)
        }
    }

    // --- CSV PARSING OPERATIONS WITH AUTO-CATEGORIZATION ---

    /**
     * Reads the products catalog from your local assets CSV file.
     * Dispatchers.IO pushes the heavy file reading onto a safe background thread.
     */
    suspend fun loadCatalogFromCsv(fileName: String = "data.csv"): List<ProductItem> {
        return withContext(Dispatchers.IO) {
            val productList = mutableListOf<ProductItem>()
            try {
                context.assets.open(fileName).bufferedReader().useLines { lines ->
                    // Drop the header line: productImage, brand, title, description, packageSizing, uom, pricing
                    lines.drop(1).forEach { line ->
                        val columns = line.split(",")
                        if (columns.size >= 6) {
                            // Extract and clean the title string
                            val titleText = columns[2].trim()

                            // Automatically calculate the item's category based on its title text
                            val calculatedCategory = determineCategory(titleText)

                            productList.add(
                                ProductItem(
                                    productImage = columns[0].trim(),
                                    brand = columns[1].trim(),
                                    title = titleText,
                                    description = columns[3].trim(),
                                    packageSizing = columns[4].trim(),
                                    uom = columns[5].trim(),
                                    pricing = columns.getOrNull(6)?.trim() ?: "",
                                    category = calculatedCategory // Assigning the computed category string
                                )
                            )
                        }
                    }
                }
            } catch (e: IOException) {
                e.printStackTrace()
            }
            productList
        }
    }

    /**
     * Smart text matcher that handles mixed titles (like "milk chocolate")
     * and maps keywords to their structural categories automatically.
     */
    private fun determineCategory(title: String): String {
        val lowerTitle = title.lowercase()

        return when {
            // 1. SNACKS / CANDY EXCLUSIONS (Catches words like "milk chocolate" before the dairy checker sees it)
            lowerTitle.contains("chocolate") || lowerTitle.contains("candy") ||
                    lowerTitle.contains("chips") || lowerTitle.contains("cookie") -> "Groceries"

            // 2. ALTERNATIVE MILKS EXCLUSIONS
            lowerTitle.contains("almond milk") || lowerTitle.contains("coconut milk") -> "Groceries"

            // 3. DAIRY RULES
            lowerTitle.contains("milk") || lowerTitle.contains("cheese") ||
                    lowerTitle.contains("yogurt") || lowerTitle.contains("butter") ||
                    lowerTitle.contains("cream") -> "Dairy"

            // 4. PRODUCE RULES
            lowerTitle.contains("apple") || lowerTitle.contains("banana") ||
                    lowerTitle.contains("salad") || lowerTitle.contains("tomato") ||
                    lowerTitle.contains("berry") || lowerTitle.contains("potato") -> "Produce"

            // 5. MEAT & SEAFOOD RULES
            lowerTitle.contains("chicken") || lowerTitle.contains("beef") ||
                    lowerTitle.contains("pork") || lowerTitle.contains("salmon") ||
                    lowerTitle.contains("steak") || lowerTitle.contains("bacon") -> "Meat & Seafood"

            // 6. GENERAL PANTRY / GROCERIES CATCH-ALL
            lowerTitle.contains("bread") || lowerTitle.contains("cereal") ||
                    lowerTitle.contains("pasta") || lowerTitle.contains("rice") ||
                    lowerTitle.contains("sauce") -> "Groceries"

            // Fallback for items that don't match anything above
            else -> "Other"
        }
    }

    // --- FAVORITES DATABASE OPERATIONS ---

    /**
     * Observes the list of items saved to user Favourites.
     */
    val favoriteItems: Flow<List<FavouriteItem>> = favouriteDao.getFavouriteItems()

    /**
     * Saves a FavouriteItem object to the Room database table.
     */
    suspend fun addItemToFavorites(item: FavouriteItem) {
        withContext(Dispatchers.IO) {
            favouriteDao.insertFavourite(item)
        }
    }

    /**
     * Deletes a FavouriteItem object from the Room database table.
     */
    suspend fun removeItemFromFavorites(item: FavouriteItem) {
        withContext(Dispatchers.IO) {
            favouriteDao.removeFavourite(item)
        }
    }
}