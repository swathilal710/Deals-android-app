package com.scampy_hippos.deals.data.database

import com.scampy_hippos.deals.data.model.CartItem

import kotlinx.coroutines.flow.Flow


interface CartDao {
    fun getCartItems(): Flow<List<CartItem>>

    suspend fun insertOrUpdateItem(cartItem: CartItem)

    suspend fun removeCartItem(cartItem: CartItem)
}