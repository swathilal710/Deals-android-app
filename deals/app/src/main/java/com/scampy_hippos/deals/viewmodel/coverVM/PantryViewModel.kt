package com.scampy_hippos.deals.viewmodel.coverVM

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.scampy_hippos.deals.data.database.AppDatabase
import com.scampy_hippos.deals.data.model.PantryItemEntity
import com.scampy_hippos.deals.data.repository.CartRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PantryViewModel(private val cartRepository: CartRepository) : ViewModel() {

    // Converts cold SQLite stream directly into active UI state tracking
    val pantryItems: StateFlow<List<PantryItemEntity>> = cartRepository.pantryItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addNewIngredient(item: PantryItemEntity) {
        viewModelScope.launch {
            cartRepository.addItemToPantry(item)
        }
    }

    fun adjustStockQuantity(item: PantryItemEntity) {
        viewModelScope.launch {
            cartRepository.updatePantryItem(item)
        }
    }

    fun deleteFromPantry(item: PantryItemEntity) {
        viewModelScope.launch {
            cartRepository.removeItemFromPantry(item)
        }
    }

    fun clearAllInventory() {
        viewModelScope.launch {
            cartRepository.clearPantry()
        }
    }

    companion object {
        // Builds the repository from the app's Room database: viewModel(factory = PantryViewModel.Factory)
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val database = AppDatabase.getDatabase(this[APPLICATION_KEY]!!)
                PantryViewModel(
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
