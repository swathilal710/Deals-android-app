package com.scampy_hippos.deals.viewmodel.coverVM

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.scampy_hippos.deals.data.database.AppDatabase
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.repository.RecipeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoriteRecipesViewModel(private val recipeRepository: RecipeRepository) : ViewModel() {

    val favoritedRecipes: StateFlow<List<FavoriteRecipeEntity>> = recipeRepository.allFavorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    companion object {
        // Builds the repository from the app's Room database: viewModel(factory = FavoriteRecipesViewModel.Factory)
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val database = AppDatabase.getDatabase(this[APPLICATION_KEY]!!)
                FavoriteRecipesViewModel(RecipeRepository(database.favoriteRecipeDao()))
            }
        }
    }
}
