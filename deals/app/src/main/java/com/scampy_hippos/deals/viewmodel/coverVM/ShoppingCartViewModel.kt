package com.scampy_hippos.deals.viewmodel.coverVM

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.CartItemEntity
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.repository.CartRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ShoppingCartViewModel @Inject constructor(private val cartRepository: CartRepository) : ViewModel() {

    val activeCartItems: StateFlow<List<CartItemEntity>> = cartRepository.cartItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleCheckmark(item: CartItemEntity, isChecked: Boolean) {
        viewModelScope.launch {
            cartRepository.updateCartItem(item.copy(isChecked = isChecked))
        }
    }

    fun importRecipeIngredients(recipe: FavoriteRecipeEntity) {
        viewModelScope.launch {
            cartRepository.addIngredientsToCart(recipe)
        }
    }

    fun addManualItem(item: CartItemEntity) {
        viewModelScope.launch {
            cartRepository.addItemToCart(item)
        }
    }

    /** Tap-to-edit on the Grocery List: the item's amount, e.g. "2 lb" (blank for none). */
    fun changeAmount(item: CartItemEntity, measure: String) {
        viewModelScope.launch {
            cartRepository.updateCartItem(item.copy(measure = measure))
        }
    }

    fun deleteItem(item: CartItemEntity) {
        viewModelScope.launch {
            cartRepository.removeItemFromCart(item)
        }
    }

    fun wipeWholeCart() {
        viewModelScope.launch {
            cartRepository.clearCart()
        }
    }
}
