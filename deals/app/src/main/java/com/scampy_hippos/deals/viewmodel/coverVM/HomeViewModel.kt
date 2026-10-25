package com.scampy_hippos.deals.viewmodel.coverVM

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.scampy_hippos.deals.data.database.AppDatabase
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.toFavoriteEntity // Assuming mapping extension exists
import com.scampy_hippos.deals.data.repository.RecipeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<Meal> = emptyList(),
    val errorMessage: String? = null
)

class HomeViewModel(private val recipeRepository: RecipeRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    private var searchJob: Job? = null

    fun executeSearch() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isBlank()) return

        // Cancel the previous search so a slow older response can't overwrite these results
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val results = recipeRepository.searchRecipes(query)
                _uiState.update {
                    it.copy(searchResults = results ?: emptyList(), isLoading = false)
                }
            } catch (e: CancellationException) {
                // Replaced by a newer search - leave the state to that one
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Network error occurred")
                }
            }
        }
    }

    fun toggleFavorite(meal: Meal, isCurrentlyFavorite: Boolean) {
        viewModelScope.launch {
            if (isCurrentlyFavorite) {
                recipeRepository.removeFromFavorites(meal.idMeal)
            } else {
                // If map extension isn't available, pass explicit parameters to entity constructor
                recipeRepository.saveToFavorites(meal.toFavoriteEntity())
            }
        }
    }

    companion object {
        // Builds the repository from the app's Room database: viewModel(factory = HomeViewModel.Factory)
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val database = AppDatabase.getDatabase(this[APPLICATION_KEY]!!)
                HomeViewModel(RecipeRepository(database.favoriteRecipeDao()))
            }
        }
    }
}
