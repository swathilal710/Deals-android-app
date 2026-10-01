package com.scampy_hippos.deals.data.repository

import com.scampy_hippos.deals.data.database.CartDao
import com.scampy_hippos.deals.data.model.CartItem
import kotlinx.coroutines.flow.Flow


class CartRepository(
    private val cartDao: CartDao // 👈 Removed the apiService parameter here
) {
    // Expose local cart items to the ViewModel
    val cartItems: Flow<List<CartItem>> = cartDao.getCartItems()

    suspend fun addToCart(item: CartItem) {
        cartDao.insertOrUpdateItem(item)
    }

    suspend fun updateQuantity(item: CartItem, newQuantity: Int) {
        if (newQuantity <= 0) {
            cartDao.removeCartItem(item)
        } else {
            item.quantity = newQuantity
            cartDao.insertOrUpdateItem(item)
        }
    }
}