package com.scampy_hippos.deals.viewmodel.coverVM

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.SecureEntrance
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.MealType
import com.scampy_hippos.deals.data.model.MyRecipeEntity
import com.scampy_hippos.deals.data.model.toFavoriteEntity // Assuming mapping extension exists
import com.scampy_hippos.deals.data.repository.MyRecipeRepository
import com.scampy_hippos.deals.data.repository.RecipeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<Meal> = emptyList(),
    // The user's own recipes that match, shown above the TheMealDB results
    val myRecipeResults: List<MyRecipeEntity> = emptyList(),
    // The query the current results (or "no results") belong to
    val searchedQuery: String = "",
    val errorMessage: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository,
    private val myRecipeRepository: MyRecipeRepository
) : ViewModel() {

    companion object {
        const val INGREDIENT_SEARCH_LIMIT = 50
    }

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

        // The safety-app code: show "No recipes found" straight away, without asking TheMealDB
        if (SecureEntrance.isCode(query)) {
            searchJob = null
            _uiState.update {
                it.copy(isLoading = false, errorMessage = null, searchedQuery = query, searchResults = emptyList(), myRecipeResults = emptyList())
            }
            return
        }
        searchJob = viewModelScope.launch {
            // My Recipes are on the phone, so they show straight away (and offline) while TheMealDB loads
            val mine = MyRecipeRepository.matching(myRecipeRepository.recipes.first(), query)
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    searchedQuery = query,
                    searchResults = emptyList(),
                    myRecipeResults = mine
                )
            }
            try {
                // "Breakfast", "Dessert"... browse those categories; "eggs, rice" (from "You can
                // make...") finds recipes using the most of them; anything else searches names/ingredients
                val mealType = MealType.fromQuery(query)
                val ingredients = RecipeRepository.parseIngredientList(query)
                val results = when {
                    mealType != null -> recipeRepository.recipesForMealType(mealType)
                    ingredients != null -> recipeRepository.recipesUsing(ingredients, INGREDIENT_SEARCH_LIMIT)
                    else -> recipeRepository.searchRecipes(query)
                }
                _uiState.update {
                    it.copy(searchResults = results, isLoading = false)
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

    /** Back to an empty search box with no results, cancelling any search still running. */
    fun clearSearch() {
        searchJob?.cancel()
        searchJob = null
        _uiState.value = HomeUiState()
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
}
