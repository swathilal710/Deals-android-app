package com.scampy_hippos.deals.data.repository

import com.scampy_hippos.deals.data.remote.MealApiService
import javax.inject.Inject
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.database.FavoriteRecipeDao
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

    // Drops entries without an id - they can't be favourited (it's the Room primary key)
    suspend fun searchRecipes(keyword: String): List<Meal>? {
        return apiService.searchRecipes(keyword).meals?.filter { it.idMeal.isNotBlank() }
    }
}
