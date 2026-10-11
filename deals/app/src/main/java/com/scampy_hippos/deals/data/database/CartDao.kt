package com.scampy_hippos.deals.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.scampy_hippos.deals.data.model.ProductItem
import kotlinx.coroutines.flow.Flow

@Dao
interface CartDao {

    // Retrieves all products currently saved in the shopping cart table
    @Query("SELECT * FROM shopping_cart")
    fun getCartItems(): Flow<List<ProductItem>>

    // Inserts an item into the cart. If it already exists, it updates it.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateItem(productItem: ProductItem)

    // Removes a specific item from the cart table using its primary key (cartId)
    @Delete
    suspend fun removeCartItem(productItem: ProductItem)
}