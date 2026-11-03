package com.scampy_hippos.deals.viewmodel.coverVM

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.myRecipeIdOf
import com.scampy_hippos.deals.data.model.toFavoriteEntity
import com.scampy_hippos.deals.data.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecipeDetailsState(
    val recipe: FavoriteRecipeEntity? = null,
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false
)

/**
 * Fills in a recipe for the Recipe screen. Ingredient search results only have a name and
 * picture, so those are fetched in full; recipes that already have details are shown as-is.
 */
@HiltViewModel
class RecipeDetailsViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository
) : ViewModel() {

    private val _state = MutableStateFlow(RecipeDetailsState())
    val state: StateFlow<RecipeDetailsState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun show(recipe: FavoriteRecipeEntity) {
        loadJob?.cancel()
        // My Recipes aren't on TheMealDB - show them as they are, even if they're only a name
        if (recipe.hasDetails() || myRecipeIdOf(recipe.mealId) != null) {
            _state.value = RecipeDetailsState(recipe = recipe)
            return
        }

        _state.value = RecipeDetailsState(recipe = recipe, isLoading = true)
        loadJob = viewModelScope.launch {
            try {
                val full = recipeRepository.lookupRecipe(recipe.mealId)?.toFavoriteEntity()
                _state.value = if (full != null) RecipeDetailsState(recipe = full)
                    else RecipeDetailsState(recipe = recipe, loadFailed = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = RecipeDetailsState(recipe = recipe, loadFailed = true)
            }
        }
    }

    private fun FavoriteRecipeEntity.hasDetails() = ingredients.isNotEmpty() || instructions.isNotBlank()
}
