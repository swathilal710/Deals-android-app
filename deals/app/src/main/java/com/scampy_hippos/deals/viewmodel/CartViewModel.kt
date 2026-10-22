package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.CartItemEntity
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.PantryItemEntity
import com.scampy_hippos.deals.data.model.toFavoriteEntity
import com.scampy_hippos.deals.data.repository.CartRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CartViewModel(private val repository: CartRepository) : ViewModel() {

    // ==========================================
    // 1. OBSERVABLE UI STATE STREAMS
    // ==========================================

    // Automatically observes and updates the UI whenever the local SQLite shopping cart table changes
    val cartItems: StateFlow<List<CartItemEntity>> = repository.cartItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Automatically observes and updates the UI with all favourited recipes
    val favoriteRecipes: StateFlow<List<FavoriteRecipeEntity>> = repository.allFavoriteRecipes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // State tracking for online recipe search results
    private val _recipes = MutableStateFlow<List<Meal>?>(emptyList())
    val recipes = _recipes.asStateFlow()

    // Loading indicator state for network API requests
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()
    val pantryItems: StateFlow<List<PantryItemEntity>> = repository.pantryItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==========================================
    // 2. RECIPE SEARCH & FAVORITES FUNCTIONS
    // ==========================================

    /**
     * Executes a remote network search using the repository and updates the UI state.
     */
    fun searchRecipes(keyword: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = repository.searchRecipes(keyword)
                _recipes.value = result
            } catch (e: Exception) {
                _recipes.value = emptyList() // Handles network failures gracefully
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Saves or removes a full recipe model to/from local storage.
     */
    fun toggleFavoriteRecipe(meal: Meal, isCurrentlyFavorite: Boolean) {
        viewModelScope.launch {
            if (isCurrentlyFavorite) {
                repository.removeFromFavorites(meal.idMeal)
            } else {
                repository.saveToFavorites(meal.toFavoriteEntity())
            }
        }
    }

    /**
     * Exposes a live observation flow to verify if a recipe card is already bookmarked.
     */
    fun checkIsFavorite(mealId: String) = repository.checkIsFavorite(mealId)

    // ==========================================
    // 3. SHOPPING CART CHECKLIST FUNCTIONS
    // ==========================================

    /**
     * Unpacks all structured ingredients inside a saved recipe and saves them instantly into the cart.
     */
    fun addRecipeIngredientsToCart(recipe: FavoriteRecipeEntity) {
        viewModelScope.launch {
            repository.addIngredientsToCart(recipe)
        }
    }

    /**
     * Toggles an item's checkmark state (isChecked) or updates line quantities inside the database.
     */
    fun toggleCartItemChecked(item: CartItemEntity) {
        viewModelScope.launch {
            val updatedItem = item.copy(isChecked = !item.isChecked)
            repository.updateCartItem(updatedItem)
        }
    }

    /**
     * Manually inserts an individual standalone item or custom text item directly into the checklist.
     */
    fun addCustomItemToCart(name: String, quantity: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val customItem = CartItemEntity(
                ingredientName = name.trim(),
                measure = quantity.trim(),
                sourceMealTitle = "Custom Item",
                isChecked = false
            )
            repository.addItemToCart(customItem)
        }
    }

    /**
     * Completely deletes an item row from the shopping cart.
     */
    fun removeIngredientFromCart(item: CartItemEntity) {
        viewModelScope.launch {
            repository.removeItemFromCart(item)
        }
    }

    /**
     * Wipes out every checklist entry inside the active database table.
     */
    fun clearWholeCart() {
        viewModelScope.launch {
            repository.clearCart()
        }
    }
    // ==========================================
    // 4. PANTRY INVENTORY FUNCTIONS
    // ==========================================

    /**
     * Manually logs a custom item or ingredient description directly into your pantry inventory list.
     */
    fun addIngredientToPantry(name: String, quantity: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newItem = PantryItemEntity(
                ingredientName = name.trim(),
                quantity = quantity.trim()
            )
            repository.addItemToPantry(newItem)
        }
    }

    /**
     * Updates a specific pantry item profile details or restocks quantitative numbers.
     */
    fun editPantryItemDetails(item: PantryItemEntity) {
        viewModelScope.launch {
            repository.updatePantryItem(item)
        }
    }

    /**
     * Permanently removes a singular structural entry out of the pantry view graph.
     */
    fun removeIngredientFromPantry(item: PantryItemEntity) {
        viewModelScope.launch {
            repository.removeItemFromPantry(item)
        }
    }

    /**
     * Clears the user's entire pantry inventory cache list at once.
     */
    fun clearWholePantry() {
        viewModelScope.launch {
            repository.clearPantry()
        }
    }
    // ==========================================
    // 5. SMART CROSS-REFERENCE LOGIC
    // ==========================================

    /**
     * Compares the active shopping cart against what is currently available in the pantry.
     * If an ingredient name matches, it automatically updates the shopping cart item to be checked off.
     */
    fun autoCheckItemsInPantry() {
        viewModelScope.launch {
            // 1. Get snapshot copies of the current lists from memory
            val currentCart = cartItems.value
            val currentPantry = pantryItems.value

            // 2. Extract and lowercase all pantry names into a high-speed lookup set
            val pantryItemNamesSet = currentPantry.map { it.ingredientName.lowercase().trim() }.toSet()

            // 3. Loop through unchecked cart entries and update them if they are found in stock at home
            currentCart.forEach { cartItem ->
                val cartIngredientNameClean = cartItem.ingredientName.lowercase().trim()

                if (!cartItem.isChecked && pantryItemNamesSet.contains(cartIngredientNameClean)) {
                    // Modify the checked property and save it straight back to Room
                    val preCheckedItem = cartItem.copy(isChecked = true)
                    repository.updateCartItem(preCheckedItem)
                }
            }
        }
    }
}
