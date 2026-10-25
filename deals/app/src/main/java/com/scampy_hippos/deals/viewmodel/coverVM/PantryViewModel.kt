package com.scampy_hippos.deals.viewmodel.coverVM

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.PantryItemEntity
import com.scampy_hippos.deals.data.repository.CartRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PantryViewModel @Inject constructor(private val cartRepository: CartRepository) : ViewModel() {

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
}
