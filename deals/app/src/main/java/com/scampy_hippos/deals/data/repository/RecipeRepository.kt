package com.scampy_hippos.deals.data.repository

import com.scampy_hippos.deals.data.remote.MealApiService
import javax.inject.Inject
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.database.FavoriteRecipeDao
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow

class RecipeRepository @Inject constructor(
    private val favoriteRecipeDao: FavoriteRecipeDao,
    private val apiService: MealApiService
) {

    // Exposes real-time list of favorites directly to the UI
    val allFavorites: Flow<List<FavoriteRecipeEntity>> = favoriteRecipeDao.getAllFavorites()

    fun checkIsFavorite(mealId: String): Flow<Boolean> {
        return favoriteRecipeDao.isRecipeFavorite(mealId)
    }

    suspend fun saveToFavorites(recipe: FavoriteRecipeEntity) {
        favoriteRecipeDao.insertFavorite(recipe)
    }

    suspend fun removeFromFavorites(mealId: String) {
        favoriteRecipeDao.deleteFavoriteById(mealId)
    }

    /**
     * Recipes whose name matches [keyword], followed by recipes that use it as an ingredient.
     * Both searches run at once; if only one of them fails, the other's results are still returned.
     * Ingredient matches only carry an id, name and thumbnail - see [lookupRecipe].
     */
    suspend fun searchRecipes(keyword: String): List<Meal> = coroutineScope {
        val byName = async { runCatching { apiService.searchRecipes(keyword).meals.orEmpty() } }
        // TheMealDB writes multi-word ingredients with underscores ("chicken_breast")
        val ingredient = keyword.trim().lowercase().replace(Regex("\\s+"), "_")
        val byIngredient = async { runCatching { apiService.filterByIngredient(ingredient).meals.orEmpty() } }

        val nameResult = byName.await()
        val ingredientResult = byIngredient.await()
        if (nameResult.isFailure && ingredientResult.isFailure) throw nameResult.exceptionOrNull()!!

        mergeSearchResults(nameResult.getOrDefault(emptyList()), ingredientResult.getOrDefault(emptyList()))
    }

    /** The full recipe (ingredients, instructions, category...), or null if TheMealDB doesn't have it. */
    suspend fun lookupRecipe(mealId: String): Meal? =
        apiService.lookupRecipe(mealId).meals?.firstOrNull { it.idMeal.isNotBlank() }

    companion object {
        /**
         * Name matches first, then ingredient matches not already listed.
         * Drops entries without an id - they can't be favourited (it's the Room primary key).
         */
        fun mergeSearchResults(byName: List<Meal>, byIngredient: List<Meal>): List<Meal> =
            (byName + byIngredient)
                .filter { it.idMeal.isNotBlank() }
                .distinctBy { it.idMeal }
    }
}
