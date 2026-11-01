package com.scampy_hippos.deals.viewmodel.coverVM

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.toFavoriteEntity
import com.scampy_hippos.deals.data.repository.CartRepository
import com.scampy_hippos.deals.data.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Recipes for the home screen's "You can make..." card: ones using the most of what's in the
 * pantry (newest items first), topped up with favourites and then random recipes so the card is
 * never empty while online.
 */
@HiltViewModel
class RecipeSuggestionsViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository,
    cartRepository: CartRepository
) : ViewModel() {

    companion object {
        const val SUGGESTION_COUNT = 3

        /** [first] then [extra], skipping recipes already included, up to [limit]. */
        fun pickSuggestions(
            first: List<FavoriteRecipeEntity>,
            extra: List<FavoriteRecipeEntity>,
            limit: Int = SUGGESTION_COUNT
        ): List<FavoriteRecipeEntity> = (first + extra).distinctBy { it.mealId }.take(limit)
    }

    // Only the ingredient names matter - changing an amount shouldn't search again
    private val pantryIngredients = cartRepository.pantryItems
        .map { items -> items.sortedByDescending { it.addedAtTimestamp }.map { it.ingredientName } }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val suggestions: StateFlow<List<FavoriteRecipeEntity>> =
        combine(pantryIngredients, recipeRepository.allFavorites) { pantry, favorites -> pantry to favorites }
            .mapLatest { (pantry, favorites) -> buildSuggestions(pantry, favorites) }
            // Lazily: kept while the app runs, so returning home doesn't search again or reshuffle
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private suspend fun buildSuggestions(
        pantry: List<String>,
        favorites: List<FavoriteRecipeEntity>
    ): List<FavoriteRecipeEntity> {
        val fromPantry = if (pantry.isEmpty()) emptyList()
            else recipeRepository.recipesUsing(pantry, SUGGESTION_COUNT).map { it.toFavoriteEntity() }

        val withFavorites = pickSuggestions(fromPantry, favorites)
        if (withFavorites.size >= SUGGESTION_COUNT) return withFavorites

        // Ask for a couple extra in case a random pick repeats one already shown
        val random = recipeRepository.randomRecipes(SUGGESTION_COUNT - withFavorites.size + 2)
            .map { it.toFavoriteEntity() }
        return pickSuggestions(withFavorites, random)
    }
}
