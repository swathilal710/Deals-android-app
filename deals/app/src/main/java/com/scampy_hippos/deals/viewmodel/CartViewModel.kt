package com.scampy_hippos.deals.viewmodel

import com.scampy_hippos.deals.data.repository.CartRepository
import com.scampy_hippos.deals.data.model.CartItem
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CartViewModel(private val repository: CartRepository) : ViewModel() {

    val cartItems = repository.cartItems

    // Dynamically calculate total price using Flow operators
    val totalPrice = cartItems.map { items ->
        items.sumOf { it.price * it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    fun addItem(item: CartItem) {
        viewModelScope.launch { repository.addToCart(item) }
    }

    fun updateQuantity(item: CartItem, quantity: Int) {
        viewModelScope.launch { repository.updateQuantity(item, quantity) }
    }
}
