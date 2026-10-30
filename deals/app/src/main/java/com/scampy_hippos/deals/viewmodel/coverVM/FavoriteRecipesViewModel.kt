package com.scampy_hippos.deals.viewmodel.coverVM

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.repository.RecipeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class FavoriteRecipesViewModel @Inject constructor(private val recipeRepository: RecipeRepository) : ViewModel() {

    val favoritedRecipes: StateFlow<List<FavoriteRecipeEntity>> = recipeRepository.allFavorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveAsFavorite(recipe: FavoriteRecipeEntity) {
        viewModelScope.launch {
            recipeRepository.saveToFavorites(recipe)
        }
    }

    fun removeAsFavorite(mealId: String) {
        viewModelScope.launch {
            recipeRepository.removeFromFavorites(mealId)
        }
    }

    // Exposes a real-time downstream observer for a specific recipe detail page layout.
    // Returns a new Flow each call - in Compose, wrap it in remember(mealId) { ... }
    fun observeIsFavoriteStatus(mealId: String): Flow<Boolean> {
        return recipeRepository.checkIsFavorite(mealId)
    }
}
