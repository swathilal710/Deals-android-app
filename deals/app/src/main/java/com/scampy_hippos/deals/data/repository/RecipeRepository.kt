package com.scampy_hippos.deals.data.repository

import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.remote.RetrofitClient


class RecipeRepository {
    private val apiService = RetrofitClient.apiService

    suspend fun searchRecipes(keyword: String): List<Meal>? {
        return apiService.searchRecipes(keyword).meals
    }
}