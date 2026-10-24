package com.scampy_hippos.deals.viewmodel.coverVM

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.scampy_hippos.deals.data.database.AppDatabase
import com.scampy_hippos.deals.data.model.CartItemEntity
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.repository.CartRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShoppingCartViewModel(private val cartRepository: CartRepository) : ViewModel() {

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

    companion object {
        // Builds the repository from the app's Room database: viewModel(factory = ShoppingCartViewModel.Factory)
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val database = AppDatabase.getDatabase(this[APPLICATION_KEY]!!)
                ShoppingCartViewModel(
                    CartRepository(
                        favoriteRecipeDao = database.favoriteRecipeDao(),
                        cartItemDao = database.cartItemDao(),
                        pantryItemDao = database.pantryItemDao()
                    )
                )
            }
        }
    }
}
