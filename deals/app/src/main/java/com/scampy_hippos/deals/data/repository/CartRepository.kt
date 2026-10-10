package com.scampy_hippos.deals.data.repository

import android.content.Context
import com.scampy_hippos.deals.data.database.CartDao
import com.scampy_hippos.deals.data.model.ProductItem
import com.scampy_hippos.deals.data.database.FavouriteDao
import com.scampy_hippos.deals.data.model.FavouriteItem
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


    // --- CSV PARSING OPERATIONS ---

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
                            productList.add(
                                ProductItem(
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
            productList
        }
    }
    // --- FAVORITES DATABASE OPERATIONS ---
    val favoriteItems: Flow<List<FavouriteItem>> = favouriteDao.getFavouriteItems()

    suspend fun addItemToFavorites(item: FavouriteItem) {
        withContext(Dispatchers.IO) {
            favouriteDao.insertFavourite(item)
        }
    }

    suspend fun removeItemFromFavorites(item: FavouriteItem) {
        withContext(Dispatchers.IO) {
            favouriteDao.removeFavourite(item)
        }
    }
}