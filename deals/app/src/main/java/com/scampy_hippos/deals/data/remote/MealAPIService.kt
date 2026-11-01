package com.scampy_hippos.deals.data.remote

import retrofit2.http.GET
import retrofit2.http.Query
import com.scampy_hippos.deals.data.model.MealResponse

interface MealApiService {
    // Defines the search endpoint: search.php?s=keyword
    @GET("api/json/v1/1/search.php")
    suspend fun searchRecipes(
        @Query("s") keyword: String
    ): MealResponse

    // Recipes that use an ingredient: filter.php?i=chicken_breast
    // Only returns each recipe's id, name and thumbnail - use lookupRecipe for the rest
    @GET("api/json/v1/1/filter.php")
    suspend fun filterByIngredient(
        @Query("i") ingredient: String
    ): MealResponse

    // One full recipe by id: lookup.php?i=52772
    @GET("api/json/v1/1/lookup.php")
    suspend fun lookupRecipe(
        @Query("i") mealId: String
    ): MealResponse

    // One random full recipe: random.php
    @GET("api/json/v1/1/random.php")
    suspend fun randomRecipe(): MealResponse
}
