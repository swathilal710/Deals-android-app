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

    /** A staple chip was tapped on: add it with no amount (the user can add one by tapping the item). */
    fun addStaple(name: String) {
        viewModelScope.launch {
            cartRepository.addItemToPantry(PantryItemEntity(ingredientName = name, quantity = ""))
        }
    }

    /** A staple chip was tapped off: remove every matching item, straight away. Pass them to [restore] to undo. */
    fun removeItems(items: List<PantryItemEntity>) {
        viewModelScope.launch {
            items.forEach { cartRepository.removeItemFromPantry(it) }
        }
    }

    /** Undo for [removeItems] - puts the items back as they were, amounts included. */
    fun restore(items: List<PantryItemEntity>) {
        viewModelScope.launch {
            items.forEach { cartRepository.addItemToPantry(it) }
        }
    }

    fun clearAllInventory() {
        viewModelScope.launch {
            cartRepository.clearPantry()
        }
    }
}
