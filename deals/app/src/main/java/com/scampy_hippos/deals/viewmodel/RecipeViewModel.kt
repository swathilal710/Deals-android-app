package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.toFavoriteEntity
import com.scampy_hippos.deals.data.repository.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Best practice: Pass the repository as a parameter so it can access the DB context properly
class RecipeViewModel(private val repository: RecipeRepository) : ViewModel() {

    // 1. Observable real-time stream of all user favorites directly from SQLite
    val favoriteRecipes: StateFlow<List<FavoriteRecipeEntity>> = repository.allFavorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Observable states the View listens to for network searches
    private val _recipes = MutableStateFlow<List<Meal>?>(emptyList())
    val recipes = _recipes.asStateFlow()

    // Loading state indicator for your UI spinner/loader
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    fun search(keyword: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = repository.searchRecipes(keyword)
                _recipes.value = result
            } catch (e: Exception) {
                _recipes.value = emptyList() // Gracefully catch network loss or API errors
            } finally {
                _isLoading.value = false
            }
        }
    }

    // 2. Adds or removes a recipe to/from Room local storage
    fun toggleFavorite(meal: Meal, isCurrentlyFavorite: Boolean) {
        viewModelScope.launch {
            if (isCurrentlyFavorite) {
                repository.removeFromFavorites(meal.idMeal)
            } else {
                repository.saveToFavorites(meal.toFavoriteEntity())
            }
        }
    }

    // 3. Exposes a live observation flow to check if a specific item is already favorited
    fun checkIsFavorite(mealId: String) = repository.checkIsFavorite(mealId)
}
