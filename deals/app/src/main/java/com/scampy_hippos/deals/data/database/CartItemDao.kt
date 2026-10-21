package com.scampy_hippos.deals.data.database

import androidx.room.*
import com.scampy_hippos.deals.data.model.CartItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CartItemDao {

    @Query("SELECT * FROM shopping_cart ORDER BY addedAtTimestamp DESC")
    fun getCartItems(): Flow<List<CartItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCartItems(items: List<CartItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSingleCartItem(item: CartItemEntity)

    @Update
    suspend fun updateCartItem(item: CartItemEntity)

    @Delete
    suspend fun removeCartItem(item: CartItemEntity)

    @Query("DELETE FROM shopping_cart")
    suspend fun clearAllCartItems()
}